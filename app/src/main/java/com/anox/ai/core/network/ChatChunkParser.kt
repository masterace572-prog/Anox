package com.anox.ai.core.network

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Result of interpreting one SSE `data:` payload from the chat stream. */
sealed interface StreamPayload {
    data class Chunk(val chunk: ChatCompletionChunk) : StreamPayload

    /** `data: [DONE]` sentinel: normal stream completion. */
    data object Done : StreamPayload

    /** Payload was not valid JSON / not a chat chunk — stream integrity lost. */
    data class Malformed(val reason: String) : StreamPayload
}

/**
 * Parses individual SSE data payloads of POST /v1/chat/completions streams.
 *
 * Follows the OpenAI Chat Completions streaming contract that Arena's
 * OpenAI-compatible endpoint speaks: JSON `chat.completion.chunk` objects
 * terminated by a literal `[DONE]` sentinel. Unknown fields are ignored for
 * forward compatibility; a payload carrying an `error` object is surfaced as a
 * chunk so the client can convert it into a typed failure.
 *
 * Pure Kotlin + kotlinx.serialization: unit-testable without a server.
 */
class ChatChunkParser(
    private val json: Json = ArenaJson.default,
) {

    fun parse(data: String): StreamPayload {
        if (data.trim() == DONE_SENTINEL) return StreamPayload.Done
        return try {
            StreamPayload.Chunk(json.decodeFromString(ChatCompletionChunk.serializer(), data))
        } catch (e: SerializationException) {
            StreamPayload.Malformed("invalid JSON payload: ${e.message}")
        } catch (e: IllegalArgumentException) {
            StreamPayload.Malformed("invalid payload: ${e.message}")
        }
    }

    companion object {
        const val DONE_SENTINEL = "[DONE]"
    }
}
