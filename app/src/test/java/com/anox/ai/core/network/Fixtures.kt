package com.anox.ai.core.network

/**
 * Synthetic Arena API fixtures for automated tests (PRD 25: use MockWebServer
 * and synthetic SSE fixtures instead of placing load on Arena).
 *
 * Shapes follow the verified OpenAI Chat Completions contract that Arena's
 * `/v1/chat/completions` speaks, plus the verified Arena error envelope from
 * https://platform.arena.ai/docs/errors.
 */
object Fixtures {

    /** Happy-path SSE body: role chunk, deltas, finish_reason, [DONE]. */
    val STREAM_HAPPY: String = listOf(
        """data: {"id":"chatcmpl-1","object":"chat.completion.chunk","model":"arena-router","choices":[{"index":0,"delta":{"role":"assistant","content":""},"finish_reason":null}]}""",
        "",
        """data: {"id":"chatcmpl-1","object":"chat.completion.chunk","model":"arena-router","choices":[{"index":0,"delta":{"content":"Hel"},"finish_reason":null}]}""",
        "",
        """data: {"id":"chatcmpl-1","object":"chat.completion.chunk","model":"arena-router","choices":[{"index":0,"delta":{"content":"lo"},"finish_reason":null}]}""",
        "",
        """data: {"id":"chatcmpl-1","object":"chat.completion.chunk","model":"arena-router","choices":[{"index":0,"delta":{},"finish_reason":"stop"}],"usage":{"prompt_tokens":10,"completion_tokens":2,"total_tokens":12}}""",
        "",
        "data: [DONE]",
        "",
    ).joinToString("\n")

    /** Stream carrying a documented reasoning delta before answer text. */
    val STREAM_WITH_REASONING: String = listOf(
        """data: {"id":"c2","choices":[{"index":0,"delta":{"reasoning_content":"thinking about it"},"finish_reason":null}]}""",
        "",
        """data: {"id":"c2","choices":[{"index":0,"delta":{"content":"answer"},"finish_reason":null}]}""",
        "",
        """data: {"id":"c2","choices":[{"index":0,"delta":{},"finish_reason":"stop"}]}""",
        "",
        "data: [DONE]",
        "",
    ).joinToString("\n")

    /** Stream that dies before the [DONE] sentinel (connection lost). */
    val STREAM_INTERRUPTED: String = listOf(
        """data: {"id":"c3","choices":[{"index":0,"delta":{"content":"partial answer"},"finish_reason":null}]}""",
        "",
    ).joinToString("\n")

    /** Stream whose payload is not valid JSON (integrity lost). */
    val STREAM_MALFORMED: String = "data: {this is not json\n\n"

    /** Mid-stream error object (some gateways emit errors inside the stream). */
    val STREAM_MID_ERROR: String =
        """data: {"error":{"code":"upstream_error","message":"provider failed","type":"server_error","trace_id":"req_mid"}}""" + "\n\n"

    // -------------------------------------------------------------------------
    // HTTP error envelopes
    // -------------------------------------------------------------------------

    val ERROR_401 = """{"error":{"code":"missing_or_invalid_bearer_token","message":"missing or invalid bearer token","type":"invalid_request_error","trace_id":"req_401"}}"""

    val ERROR_402 = """{"error":{"code":"paid_credits_required","message":"add funds https://billing.example","type":"invalid_request_error","trace_id":"req_402","billing_url":"https://platform.arena.ai/dashboard/billing"}}"""

    val ERROR_403 = """{"error":{"code":"organization_client_restricted","message":"client not allowed","type":"invalid_request_error","trace_id":"req_403"}}"""

    val ERROR_429 = """{"error":{"code":"rate_limit_exceeded","message":"rate limit exceeded","type":"invalid_request_error","trace_id":"req_429"}}"""

    val ERROR_500 = """{"error":{"code":"upstream_error","message":"provider failed","type":"server_error","trace_id":"req_500"}}"""

    val ERROR_422 = """{"error":{"code":"billing_unbounded_request","message":"set max output tokens","type":"invalid_request_error","trace_id":"req_422"}}"""

    /** GET /v1/models success body. */
    val MODELS_OK = """{"object":"list","data":[{"id":"coding-router-preview","object":"model"},{"id":"some-direct-model","object":"model"}]}"""

    fun chatRequest(
        stream: Boolean = true,
        maxTokens: Int? = ArenaEndpoints.DEFAULT_MAX_TOKENS,
    ) = ChatCompletionRequest(
        model = ArenaEndpoints.MODEL,
        messages = listOf(
            ChatMessage(ChatMessage.ROLE_SYSTEM, ArenaEndpoints.SYSTEM_PROMPT),
            ChatMessage(ChatMessage.ROLE_USER, "Explain Android development."),
        ),
        stream = stream,
        maxTokens = maxTokens,
    )
}
