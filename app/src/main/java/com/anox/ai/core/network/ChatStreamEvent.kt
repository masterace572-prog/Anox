package com.anox.ai.core.network

/**
 * Events emitted while consuming a streaming chat completion.
 *
 * Terminal events (the flow closes right after one):
 * - [Done] — normal completion (`data: [DONE]` received).
 * - [Failure] — HTTP error, server-reported error, or broken payload.
 * - [Interrupted] — the connection dropped mid-stream; all text already
 *   emitted must be preserved by the UI and marked "interrupted" (PRD 16.4).
 */
sealed interface ChatStreamEvent {

    /** Incremental assistant answer text. */
    data class ContentDelta(val text: String) : ChatStreamEvent

    /**
     * Incremental reasoning text, only when the server actually streams it
     * (`delta.reasoning_content` / `delta.reasoning`). Never fabricated
     * (PRD 5.4); absent means the app shows only the processing indicator.
     */
    data class ReasoningDelta(val text: String) : ChatStreamEvent

    /** finish_reason observed (`stop`, `length`, `content_filter`, ...). */
    data class Completed(val finishReason: String?) : ChatStreamEvent

    /** Normal end of stream. */
    data object Done : ChatStreamEvent

    /** Stream ended early. [hadPartialContent] tells whether text was received. */
    data class Interrupted(val hadPartialContent: Boolean) : ChatStreamEvent

    /** Typed API/transport error. */
    data class Failure(val error: ArenaApiError) : ChatStreamEvent
}
