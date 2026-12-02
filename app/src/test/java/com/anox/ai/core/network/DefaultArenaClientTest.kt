package com.anox.ai.core.network

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * End-to-end client tests against a local MockWebServer — no Arena traffic,
 * no credits (PRD 25).
 */
class DefaultArenaClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client(apiKey: String? = "test-key"): DefaultArenaClient {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
        val provider = object : ApiKeyProvider {
            override suspend fun getApiKey(): String? = apiKey
        }
        return DefaultArenaClient(
            okHttpClient = okHttpClient,
            json = ArenaJson.default,
            baseUrl = server.url("/v1").toString(),
            apiKeyProvider = provider,
        )
    }

    private fun sseResponse(body: String) = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "text/event-stream")
        .setBody(body)

    private fun errorResponse(code: Int, body: String) = MockResponse()
        .setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    // -------------------------------------------------------------------------
    // Streaming
    // -------------------------------------------------------------------------

    @Test
    fun `happy path stream emits deltas finish and done`() = runBlocking {
        server.enqueue(sseResponse(Fixtures.STREAM_HAPPY))

        val events = client().streamChat(Fixtures.chatRequest()).toList()

        val content = events.filterIsInstance<ChatStreamEvent.ContentDelta>()
            .joinToString("") { it.text }
        assertEquals("Hello", content)

        val completed = events.filterIsInstance<ChatStreamEvent.Completed>()
        assertEquals(1, completed.size)
        assertEquals("stop", completed[0].finishReason)

        assertTrue(events.last() is ChatStreamEvent.Done)
        assertFalse(events.any { it is ChatStreamEvent.Failure })
        assertFalse(events.any { it is ChatStreamEvent.Interrupted })
    }

    @Test
    fun `streaming request carries verified headers and body`() = runBlocking {
        server.enqueue(sseResponse(Fixtures.STREAM_HAPPY))
        client().streamChat(Fixtures.chatRequest()).toList()

        val recorded = server.takeRequest()
        assertEquals("/v1/chat/completions", recorded.path)
        assertEquals("Bearer test-key", recorded.getHeader("Authorization"))
        assertEquals("text/event-stream", recorded.getHeader("Accept"))
        val contentType = recorded.getHeader("Content-Type")
        assertTrue(
            "unexpected Content-Type: $contentType",
            contentType != null && contentType.startsWith("application/json"),
        )

        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"coding-router-preview\""))
        assertTrue(body.contains("\"stream\":true"))
        assertTrue(body.contains("\"max_tokens\":4096"))
        assertTrue(body.contains("\"role\":\"system\""))
    }

    @Test
    fun `reasoning delta is surfaced only when server sends it`() = runBlocking {
        server.enqueue(sseResponse(Fixtures.STREAM_WITH_REASONING))

        val events = client().streamChat(Fixtures.chatRequest()).toList()

        val reasoning = events.filterIsInstance<ChatStreamEvent.ReasoningDelta>()
        assertEquals(listOf("thinking about it"), reasoning.map { it.text })
        val content = events.filterIsInstance<ChatStreamEvent.ContentDelta>()
            .joinToString("") { it.text }
        assertEquals("answer", content)
    }

    @Test
    fun `stream without done sentinel is interrupted with content preserved`() = runBlocking {
        server.enqueue(sseResponse(Fixtures.STREAM_INTERRUPTED))

        val events = client().streamChat(Fixtures.chatRequest()).toList()

        val content = events.filterIsInstance<ChatStreamEvent.ContentDelta>()
            .joinToString("") { it.text }
        assertEquals("partial answer", content)

        val terminal = events.last()
        assertTrue(terminal is ChatStreamEvent.Interrupted)
        assertTrue((terminal as ChatStreamEvent.Interrupted).hadPartialContent)
    }

    @Test
    fun `http 401 produces typed failure`() = runBlocking {
        server.enqueue(errorResponse(401, Fixtures.ERROR_401))

        val events = client().streamChat(Fixtures.chatRequest()).toList()

        assertEquals(1, events.size)
        val failure = events[0] as ChatStreamEvent.Failure
        assertEquals(ArenaApiError.Kind.UNAUTHORIZED, failure.error.kind)
        assertEquals("missing_or_invalid_bearer_token", failure.error.code)
        assertEquals("req_401", failure.error.traceId)
    }

    @Test
    fun `http 429 exposes retry-after countdown source`() = runBlocking {
        server.enqueue(
            errorResponse(429, Fixtures.ERROR_429).addHeader("Retry-After", "7"),
        )

        val events = client().streamChat(Fixtures.chatRequest()).toList()

        val failure = events[0] as ChatStreamEvent.Failure
        assertEquals(ArenaApiError.Kind.RATE_LIMITED, failure.error.kind)
        assertEquals(7L, failure.error.retryAfterSeconds)
    }

    @Test
    fun `malformed stream payload produces typed failure`() = runBlocking {
        server.enqueue(sseResponse(Fixtures.STREAM_MALFORMED))

        val events = client().streamChat(Fixtures.chatRequest()).toList()

        val failure = events.last() as ChatStreamEvent.Failure
        assertEquals(ArenaApiError.Kind.MALFORMED_STREAM, failure.error.kind)
    }

    @Test
    fun `mid-stream error payload produces typed failure`() = runBlocking {
        server.enqueue(sseResponse(Fixtures.STREAM_MID_ERROR))

        val events = client().streamChat(Fixtures.chatRequest()).toList()

        val failure = events.last() as ChatStreamEvent.Failure
        assertEquals(ArenaApiError.Kind.SERVER_ERROR, failure.error.kind)
        assertEquals("upstream_error", failure.error.code)
    }

    @Test
    fun `missing api key fails locally without network traffic`() = runBlocking {
        val events = client(apiKey = null).streamChat(Fixtures.chatRequest()).toList()

        assertEquals(1, events.size)
        val failure = events[0] as ChatStreamEvent.Failure
        assertEquals("missing_api_key", failure.error.code)
        assertEquals(0, server.requestCount)
    }

    // -------------------------------------------------------------------------
    // Non-streaming model discovery (auth check)
    // -------------------------------------------------------------------------

    @Test
    fun `list models validates auth without generating`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(Fixtures.MODELS_OK),
        )

        val models = client().listModels()

        assertEquals(listOf("coding-router-preview", "some-direct-model"), models)
        val recorded = server.takeRequest()
        assertEquals("/v1/models", recorded.path)
        assertEquals("Bearer test-key", recorded.getHeader("Authorization"))
        assertEquals("GET", recorded.method)
    }

    @Test
    fun `list models surfaces typed api error`() = runBlocking {
        server.enqueue(errorResponse(401, Fixtures.ERROR_401))

        try {
            client().listModels()
            throw AssertionError("expected ArenaApiException")
        } catch (e: ArenaApiException) {
            assertEquals(ArenaApiError.Kind.UNAUTHORIZED, e.error.kind)
        }
    }

    @Test
    fun `list models without key throws locally`() = runBlocking {
        try {
            client(apiKey = "  ").listModels()
            throw AssertionError("expected ArenaApiException")
        } catch (e: ArenaApiException) {
            assertEquals("missing_api_key", e.error.code)
        }
        assertEquals(0, server.requestCount)
    }
}
