package com.anox.ai.feature.chat

import com.anox.ai.core.search.SearchSource
import kotlinx.coroutines.flow.StateFlow

/**
 * Chat engine abstraction.
 *
 * M2 binds this to the real Arena-backed [com.anox.ai.feature.chat.arena.ArenaChatEngine]
 * — live streaming from Arena Router, Room-backed persistence, real error
 * handling. The UI layer talks only to this interface.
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
    /** Inline text content for pasted-text attachments (null for files). */
    val text: String? = null,
)

data class EngineMessage(
    val id: String,
    val role: ChatRole,
    val content: String,
    val status: MessageStatus,
    val createdAt: Long,
    val attachments: List<EngineAttachment> = emptyList(),
    /** Retrieved web sources attached to this assistant message (citations). */
    val sources: List<SearchSource> = emptyList(),
    /** User-facing error kind when status == FAILED; null otherwise. */
    val errorKind: com.anox.ai.core.designsystem.components.AnoxErrorKind? = null,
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
    /** Selected preset per conversation (persisted with the conversation). */
    val presets: Map<String, ConversationPreset> = emptyMap(),
) {
    val activeMessages: List<EngineMessage>
        get() = activeId?.let { messages[it] }.orEmpty()
}

interface ChatEngine {
    val state: StateFlow<ChatEngineState>

    /** Web-search progress phase (requirements §10): null = not searching. */
    val searchPhase: StateFlow<String?>

    /** Creates an empty conversation and makes it active; returns its id. */
    fun createConversation(): String

    fun openConversation(id: String)

    /** Sends the user message and begins a (real) response stream. */
    fun send(text: String, attachments: List<EngineAttachment>)

    /** Stops generation; partial assistant text is preserved as INTERRUPTED. */
    fun stop()

    /** Re-runs the last user message with a fresh response. */
    fun regenerate()

    /** Edits a user message's text and re-runs generation from that point. */
    fun editAndResend(messageId: String, newText: String)

    /** Sets the conversation preset (prompt preset, not a model). */
    fun setPreset(conversationId: String, preset: ConversationPreset)

    fun deleteConversation(id: String)

    fun renameConversation(id: String, title: String)

    fun setDraft(conversationId: String, draft: String)

    /** Clears every conversation (settings → clear history). */
    fun clearAll()
}
