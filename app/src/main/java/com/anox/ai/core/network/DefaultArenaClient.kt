package com.anox.ai.core.network

import com.anox.ai.core.network.sse.SseDecoder
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.Buffer
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * OkHttp-backed [ArenaClient].
 *
 * Streaming uses [channelFlow]: a producer coroutine reads the SSE body on the
 * IO dispatcher and `send`s events with proper backpressure, while
 * [awaitClose] cancels the OkHttp call the moment the collector stops —
 * satisfying "cancel active HTTP calls when generation is stopped" (PRD 5.3).
 *
 * Error mapping follows the verified Arena error contract (PRD 16):
 * HTTP status + `error.code` + `Retry-After` + `trace_id`/`X-Arena-Trace-ID`.
 * Authorization headers are never logged anywhere in this class.
 */
class DefaultArenaClient(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val baseUrl: String,
    private val apiKeyProvider: ApiKeyProvider,
) : ArenaClient {

    override fun streamChat(request: ChatCompletionRequest): Flow<ChatStreamEvent> = channelFlow {
        val apiKey = apiKeyProvider.getApiKey()
        if (apiKey.isNullOrBlank()) {
            send(ChatStreamEvent.Failure(ArenaApiError.missingApiKey()))
            close()
            return@channelFlow
        }

        val call = okHttpClient.newCall(buildChatRequest(request, apiKey, stream = true))

        launch(Dispatchers.IO) {
            var terminalSent = false
            var hadContent = false
            var responseStarted = false
            try {
                val response = call.execute()
                responseStarted = true
                response.use { resp ->
                    if (!resp.isSuccessful) {
                        send(
                            ChatStreamEvent.Failure(
                                ArenaErrorParser.parse(
                                    httpStatus = resp.code,
                                    body = resp.body?.string(),
                                    retryAfterHeader = resp.header("Retry-After"),
                                    traceIdHeader = resp.header("X-Arena-Trace-ID"),
                                ),
                            ),
                        )
                        terminalSent = true
                        return@use
                    }

                    val source = resp.body?.source()
                    if (source == null) {
                        send(ChatStreamEvent.Interrupted(hadPartialContent = false))
                        terminalSent = true
                        return@use
                    }

                    val decoder = SseDecoder()
                    val payloadParser = ChatChunkParser(json)
                    val scratch = Buffer()

                    suspend fun handle(payload: StreamPayload): Boolean {
                        when (payload) {
                            is StreamPayload.Done -> {
                                send(ChatStreamEvent.Done)
                                terminalSent = true
                                return true
                            }
                            is StreamPayload.Malformed -> {
                                send(
                                    ChatStreamEvent.Failure(
                                        ArenaApiError(
                                            kind = ArenaApiError.Kind.MALFORMED_STREAM,
                                            code = "malformed_stream",
                                            message = payload.reason,
                                        ),
                                    ),
                                )
                                terminalSent = true
                                return true
                            }
                            is StreamPayload.Chunk -> {
                                val chunk = payload.chunk
                                val errorBody = chunk.error
                                if (errorBody != null) {
                                    send(ChatStreamEvent.Failure(ArenaErrorParser.fromErrorBody(errorBody)))
                                    terminalSent = true
                                    return true
                                }
                                for (choice in chunk.choices) {
                                    val delta = choice.delta
                                    if (delta != null) {
                                        val reasoning = delta.reasoningContent ?: delta.reasoning
                                        if (!reasoning.isNullOrEmpty()) {
                                            send(ChatStreamEvent.ReasoningDelta(reasoning))
                                        }
                                        val content = delta.content
                                        if (!content.isNullOrEmpty()) {
                                            hadContent = true
                                            send(ChatStreamEvent.ContentDelta(content))
                                        }
                                    }
                                    val finishReason = choice.finishReason
                                    if (finishReason != null) {
                                        send(ChatStreamEvent.Completed(finishReason))
                                    }
                                }
                            }
                        }
                        return false
                    }

                    var done = false
                    while (!done) {
                        val read = source.read(scratch, READ_CHUNK_BYTES)
                        if (read == -1L) break
                        val bytes = scratch.readByteArray()
                        for (event in decoder.feed(bytes)) {
                            if (handle(payloadParser.parse(event.data))) {
                                done = true
                                break
                            }
                        }
                    }
                    if (!done) {
                        for (event in decoder.flush()) {
                            if (handle(payloadParser.parse(event.data))) {
                                done = true
                                break
                            }
                        }
                    }
                    if (!terminalSent) {
                        // EOF before [DONE]: interrupted stream — preserve text (PRD 16.4).
                        send(ChatStreamEvent.Interrupted(hadPartialContent = hadContent))
                        terminalSent = true
                    }
                }
            } catch (e: IOException) {
                if (!terminalSent) {
                    if (responseStarted) {
                        send(ChatStreamEvent.Interrupted(hadPartialContent = hadContent))
                    } else {
                        send(ChatStreamEvent.Failure(ArenaApiError.network(e.message)))
                    }
                    terminalSent = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!terminalSent) {
                    send(
                        ChatStreamEvent.Failure(
                            ArenaApiError(
                                kind = ArenaApiError.Kind.UNKNOWN,
                                code = "client_error",
                                message = e.message,
                            ),
                        ),
                    )
                    terminalSent = true
                }
            } finally {
                call.cancel()
                close()
            }
        }

        awaitClose { call.cancel() }
    }

    override suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider.getApiKey()
        if (apiKey.isNullOrBlank()) throw ArenaApiException(ArenaApiError.missingApiKey())

        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + ArenaEndpoints.MODELS_PATH)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Accept", "application/json")
            .get()
            .build()

        val response = suspendCancellableCoroutine<Response> { continuation ->
            val call = okHttpClient.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                ArenaApiException(ArenaApiError.network(e.message)),
                            )
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        if (continuation.isActive) {
                            continuation.resume(response)
                        }
                    }
                },
            )
        }

        response.use { resp ->
            if (!resp.isSuccessful) {
                throw ArenaApiException(
                    ArenaErrorParser.parse(
                        httpStatus = resp.code,
                        body = resp.body?.string(),
                        retryAfterHeader = resp.header("Retry-After"),
                        traceIdHeader = resp.header("X-Arena-Trace-ID"),
                    ),
                )
            }
            val text = resp.body?.string()
                ?: throw ArenaApiException(
                    ArenaApiError(kind = ArenaApiError.Kind.UNKNOWN, code = "empty_models_response"),
                )
            val parsed = try {
                json.decodeFromString(ModelListResponse.serializer(), text)
            } catch (e: Exception) {
                throw ArenaApiException(
                    ArenaApiError(
                        kind = ArenaApiError.Kind.UNKNOWN,
                        code = "malformed_models_response",
                        message = e.message,
                    ),
                )
            }
            parsed.data.map { it.id }
        }
    }

    private fun buildChatRequest(
        request: ChatCompletionRequest,
        apiKey: String,
        stream: Boolean,
    ): Request {
        val body = json
            .encodeToString(ChatCompletionRequest.serializer(), request.copy(stream = stream))
            .toRequestBody(JSON_MEDIA_TYPE)
        return Request.Builder()
            .url(baseUrl.trimEnd('/') + ArenaEndpoints.CHAT_COMPLETIONS_PATH)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Accept", if (stream) "text/event-stream" else "application/json")
            .post(body)
            .build()
    }

    companion object {
        /** RFC 8259: application/json implies UTF-8. */
        private val JSON_MEDIA_TYPE = "application/json".toMediaType()
        private const val READ_CHUNK_BYTES = 8192L
    }
}
