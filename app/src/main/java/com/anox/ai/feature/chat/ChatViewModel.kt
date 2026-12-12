package com.anox.ai.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anox.ai.core.connectivity.ConnectivityMonitor
import com.anox.ai.core.debug.CrashReporter
import com.anox.ai.core.search.SearchSource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** UI-facing message row. */
data class UiMessage(
    val id: String,
    val role: ChatRole,
    val content: String,
    val status: MessageStatus,
    val createdAt: Long = 0L,
    val attachments: List<EngineAttachment> = emptyList(),
    val sources: List<SearchSource> = emptyList(),
    val errorKind: com.anox.ai.core.designsystem.components.AnoxErrorKind? = null,
)

/**
 * Complete chat screen state (PRD 9): conversation, messages, composer
 * draft + pending attachments, generation phase and connectivity.
 */
data class ChatUiState(
    val conversations: List<EngineConversation> = emptyList(),
    val activeId: String? = null,
    val messages: List<UiMessage> = emptyList(),
    val generation: GenerationState = GenerationState.IDLE,
    val draft: String = "",
    val pendingAttachments: List<EngineAttachment> = emptyList(),
    val online: Boolean = true,
    val isEmptyConversation: Boolean = true,
    /** Selected preset for the active conversation (requirements §15). */
    val preset: ConversationPreset = ConversationPreset.DEFAULT,
    /** Web search progress phase (requirements §10). */
    val searchPhase: String? = null,
)

/**
 * Chat presentation layer. Talks only to [ChatEngine] (the real Arena-backed
 * engine in M2) and [ConnectivityObserver] — no network, no production
 * repositories.
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val engine: ChatEngine,
    connectivity: ConnectivityMonitor,
) : ViewModel() {

    init {
        CrashReporter.note("chat.viewmodel.init")
    }

    private val pendingAttachments = MutableStateFlow<List<EngineAttachment>>(emptyList())

    /**
     * Draft before any conversation exists (empty state). Once a
     * conversation is active the engine owns the draft per id.
     */
    private val bootstrapDraft = MutableStateFlow("")

    val uiState: StateFlow<ChatUiState> = combine(
        engine.state,
        connectivity.isOnline,
        pendingAttachments,
        bootstrapDraft,
    ) { state, online, attachments, bootstrap ->
        val messages = state.activeMessages.map { m ->
            UiMessage(
                id = m.id,
                role = m.role,
                content = m.content,
                status = m.status,
                createdAt = m.createdAt,
                attachments = m.attachments,
                sources = m.sources,
                errorKind = m.errorKind,
            )
        }
        ChatUiState(
            conversations = state.conversations,
            activeId = state.activeId,
            messages = messages,
            generation = state.generation,
            draft = state.activeId?.let { state.drafts[it] } ?: bootstrap,
            pendingAttachments = attachments,
            online = online,
            isEmptyConversation = state.activeId == null || messages.isEmpty(),
            preset = state.activeId?.let { state.presets[it] } ?: ConversationPreset.DEFAULT,
            searchPhase = engine.searchPhase.value,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState(),
    )

    // --- conversations -----------------------------------------------------

    fun newChat(): String = engine.createConversation()

    fun openConversation(id: String) = engine.openConversation(id)

    fun deleteConversation(id: String) = engine.deleteConversation(id)

    fun renameConversation(id: String, title: String) = engine.renameConversation(id, title)

    // --- preset (requirements §15) ----------------------------------------

    fun setPreset(preset: ConversationPreset) {
        val id = uiState.value.activeId ?: newChat()
        engine.setPreset(id, preset)
    }

    // --- composer ----------------------------------------------------------

    fun onDraftChange(text: String) {
        val id = uiState.value.activeId
        if (id == null) {
            bootstrapDraft.value = text
        } else {
            engine.setDraft(id, text)
        }
    }

    fun addAttachment(attachment: EngineAttachment) {
        pendingAttachments.update { current ->
            if (current.any { it.name == attachment.name }) current
            else current + attachment
        }
    }

    fun removeAttachment(name: String) {
        pendingAttachments.update { current -> current.filterNot { it.name == name } }
    }

    fun send() {
        val state = uiState.value
        if (state.draft.isBlank() && state.pendingAttachments.isEmpty()) return
        if (state.generation != GenerationState.IDLE) return
        engine.send(state.draft, state.pendingAttachments)
        bootstrapDraft.value = ""
        pendingAttachments.value = emptyList()
    }

    /**
     * Sends a starter prompt from the empty state directly (no draft
     * round-trip): the chip tap must work even before a conversation
     * exists, exactly like typing the same text and pressing send.
     */
    fun sendPrompt(prompt: String) {
        if (prompt.isBlank()) return
        if (uiState.value.generation != GenerationState.IDLE) return
        engine.send(prompt, emptyList())
        bootstrapDraft.value = ""
        pendingAttachments.value = emptyList()
    }

    fun stopGeneration() = engine.stop()

    fun regenerate() = engine.regenerate()

    fun editAndResend(messageId: String, newText: String) {
        engine.editAndResend(messageId, newText)
    }

    fun clearAll() {
        pendingAttachments.value = emptyList()
        bootstrapDraft.value = ""
        engine.clearAll()
    }

    private fun <T> MutableStateFlow<List<T>>.update(transform: (List<T>) -> List<T>) {
        value = transform(value)
    }
}
