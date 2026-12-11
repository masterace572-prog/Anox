package com.anox.ai.core.network

/**
 * Arena API constants, verified against the official documentation
 * (https://platform.arena.ai/docs/api and /docs/errors, checked 2026-12-02).
 *
 * - OpenAI-compatible base URL: https://api.arena.ai/v1
 * - Endpoint: POST /v1/chat/completions (OpenAI Chat Completions format)
 * - Router model: coding-router-preview (fixed; Arena routes internally and
 *   reports "model": "arena-router" — the served model is never exposed)
 * - Auth: Authorization: Bearer <key>
 * - Streaming: "stream": true, delivered as SSE
 */
object ArenaEndpoints {

    /** Production base URL. HTTPS-only; cleartext is blocked by network policy. */
    const val BASE_URL = "https://api.arena.ai/v1"

    /** The single router model Anox is allowed to use (PRD 5.2: no model selector). */
    const val MODEL = "coding-router-preview"

    const val CHAT_COMPLETIONS_PATH = "/chat/completions"
    const val MODELS_PATH = "/models"

    /**
     * Application system instruction (PRD 5.1). Assembled as the first message
     * of every request; document content is appended as untrusted reference
     * material in milestone M3 (PRD 12.4).
     */
    const val SYSTEM_PROMPT =
        "You are Anox, a helpful AI assistant. Provide accurate, clear and well-structured responses."

    /**
     * Initial output token cap (PRD 5.1). Arena requires an upper bound on
     * request cost (422 billing_unbounded_request otherwise), so this is always
     * sent. Verify against current router limits during the API integration
     * milestone.
     */
    const val DEFAULT_MAX_TOKENS = 4096
}
