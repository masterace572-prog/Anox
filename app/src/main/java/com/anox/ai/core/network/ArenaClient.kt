package com.anox.ai.core.network

import kotlinx.coroutines.flow.Flow

/** Supplies the user's Arena API key for a request; never logged or persisted here. */
fun interface ApiKeyProvider {
    suspend fun getApiKey(): String?
}

/** Checked-style exception for non-streaming Arena calls. */
class ArenaApiException(
    val error: ArenaApiError,
) : Exception(error.message ?: error.userFacingMessage())

/**
 * Arena Router client (PRD 5).
 *
 * Single AI provider: every inference request goes to
 * `POST https://api.arena.ai/v1/chat/completions` with the fixed
 * `coding-router-preview` model. No provider switching, no model discovery UI.
 */
interface ArenaClient {

    /**
     * Streams one chat completion. The returned flow is cold and
     * cancellation-safe: cancelling collection cancels the underlying OkHttp
     * call (PRD: "Cancel active HTTP calls when generation is stopped").
     *
     * Emits [ChatStreamEvent] items and always terminates with a terminal
     * event before closing.
     */
    fun streamChat(request: ChatCompletionRequest): Flow<ChatStreamEvent>

    /**
     * `GET /v1/models` — validates authentication without generating a
     * response (and therefore without consuming credits). It does NOT
     * guarantee router inference will succeed (PRD 8).
     *
     * @throws ArenaApiException on missing key, transport or API failure.
     */
    suspend fun listModels(): List<String>
}
