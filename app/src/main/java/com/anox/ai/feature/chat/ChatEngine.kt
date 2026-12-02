package com.anox.ai.feature.chat

import kotlinx.coroutines.flow.StateFlow

/**
 * Chat engine abstraction (PRD 12.1 mock architecture).
 *
 * M1 binds this to the local [com.anox.ai.feature.chat.mock.MockChatEngine]
 * — deterministic canned responses, zero network, zero Arena credits.
 * M2 swaps in the real Arena-backed implementation without touching UI
 * code. Nothing here imports network or production repositories.
 */

enum class ChatRole { USER, ASSISTANT }

enum class MessageStatus { COMPLETE, STREAMING, INTERRUPTED, FAILED }

enum class GenerationState { IDLE, WAITING, STREAMING }

enum class AttachmentKind { DOCUMENT, TEXT }

data class EngineAttachment(
    val name: String,
    val sizeLabel: String,
    val kind: AttachmentKind,
    /** Content URI for locally picked files; null for pasted text/seeds. */
    val uri: String? = null,
)

data class EngineMessage(
    val id: String,
    val role: ChatRole,
    val content: String,
    val status: MessageStatus,
    val createdAt: Long,
    val attachments: List<EngineAttachment> = emptyList(),
)

data class EngineConversation(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class ChatEngineState(
    val conversations: List<EngineConversation> = emptyList(),
    val activeId: String? = null,
    val messages: Map<String, List<EngineMessage>> = emptyMap(),
    val generation: GenerationState = GenerationState.IDLE,
    val drafts: Map<String, String> = emptyMap(),
) {
    val activeMessages: List<EngineMessage>
        get() = activeId?.let { messages[it] }.orEmpty()
}

interface ChatEngine {
    val state: StateFlow<ChatEngineState>

    /** Creates an empty conversation and makes it active; returns its id. */
    fun createConversation(): String

    fun openConversation(id: String)

    /** Sends the user message and begins a (mock) response stream. */
    fun send(text: String, attachments: List<EngineAttachment>)

    /** Stops generation; partial assistant text is preserved as INTERRUPTED. */
    fun stop()

    /** Re-runs the last user message with a fresh response. */
    fun regenerate()

    fun deleteConversation(id: String)

    fun renameConversation(id: String, title: String)

    fun setDraft(conversationId: String, draft: String)

    /** Clears every conversation (settings → clear history). */
    fun clearAll()
}
