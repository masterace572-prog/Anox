package com.anox.ai.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Request
// ---------------------------------------------------------------------------

/**
 * POST /v1/chat/completions request body (OpenAI Chat Completions format).
 * Field set is deliberately minimal: the router ignores/fails on unsupported
 * options, and no undocumented parameters are sent.
 */
@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val stream: Boolean = false,
    @SerialName("max_tokens")
    val maxTokens: Int? = null,
)

@Serializable
data class ChatMessage(
    val role: String,
    val content: String,
) {
    companion object {
        const val ROLE_SYSTEM = "system"
        const val ROLE_USER = "user"
        const val ROLE_ASSISTANT = "assistant"
    }
}

// ---------------------------------------------------------------------------
// Streaming response (chat.completion.chunk)
// ---------------------------------------------------------------------------

@Serializable
data class ChatCompletionChunk(
    val id: String? = null,
    val choices: List<ChunkChoice> = emptyList(),
    val usage: CompletionUsage? = null,
    val error: ArenaErrorBody? = null,
)

@Serializable
data class ChunkChoice(
    val index: Int = 0,
    val delta: Delta? = null,
    @SerialName("finish_reason")
    val finishReason: String? = null,
)

@Serializable
data class Delta(
    val role: String? = null,
    val content: String? = null,
    /** Provider reasoning text, when the upstream model streams it. */
    @SerialName("reasoning_content")
    val reasoningContent: String? = null,
    /** Alternative reasoning field used by some providers. */
    val reasoning: String? = null,
)

@Serializable
data class CompletionUsage(
    @SerialName("prompt_tokens") val promptTokens: Int? = null,
    @SerialName("completion_tokens") val completionTokens: Int? = null,
    @SerialName("total_tokens") val totalTokens: Int? = null,
)

// ---------------------------------------------------------------------------
// GET /v1/models response (auth validation without generating a response)
// ---------------------------------------------------------------------------

@Serializable
data class ModelListResponse(
    val data: List<ModelInfo> = emptyList(),
)

@Serializable
data class ModelInfo(
    val id: String,
    @SerialName("object") val objectType: String? = null,
)

// ---------------------------------------------------------------------------
// Error envelope (verified format, platform.arena.ai/docs/errors)
// ---------------------------------------------------------------------------

@Serializable
data class ErrorEnvelope(
    val error: ArenaErrorBody? = null,
)

@Serializable
data class ArenaErrorBody(
    val code: String? = null,
    val message: String? = null,
    val type: String? = null,
    @SerialName("trace_id") val traceId: String? = null,
    @SerialName("billing_url") val billingUrl: String? = null,
)
