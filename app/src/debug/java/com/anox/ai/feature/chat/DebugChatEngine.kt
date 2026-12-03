package com.anox.ai.feature.chat

import com.anox.ai.core.search.SearchSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Debug-only [ChatEngine] used by instrumentation tests on the emulator.
 *
 * Provides canned responses and seeded history so UI regression tests can
 * exercise the chat screen, message actions and drawer without a real Arena
 * credential or network. Never used in release builds.
 */
class DebugChatEngine : ChatEngine {

    private val _state = MutableStateFlow(ChatEngineState())
    override val state: StateFlow<ChatEngineState> = _state.asStateFlow()

    private val _searchPhase = MutableStateFlow<String?>(null)
    override val searchPhase: StateFlow<String?> = _searchPhase.asStateFlow()

    private val seedConversation = EngineConversation(
        id = "seed-1",
        title = "Kotlin Flow exception handling",
        createdAt = System.currentTimeMillis() - 3_600_000,
        updatedAt = System.currentTimeMillis() - 3_600_000,
    )

    init {
        val now = System.currentTimeMillis()
        _state.update {
            it.copy(
                conversations = listOf(seedConversation),
                activeId = seedConversation.id,
                messages = mapOf(
                    seedConversation.id to listOf(
                        EngineMessage(
                            id = "seed-u1",
                            role = ChatRole.USER,
                            content = "How do I handle exceptions in Flow?",
                            status = MessageStatus.COMPLETE,
                            createdAt = now - 1800_000,
                        ),
                        EngineMessage(
                            id = "seed-a1",
                            role = ChatRole.ASSISTANT,
                            content = "Use catch and onCompletion to handle exceptions in Flow pipelines.",
                            status = MessageStatus.COMPLETE,
                            createdAt = now - 1799_000,
                        ),
                    ),
                ),
                presets = mapOf(seedConversation.id to ConversationPreset.DEFAULT),
            )
        }
    }

    override fun createConversation(): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        _state.update {
            it.copy(
                conversations = listOf(EngineConversation(id, "New chat", now, now)) + it.conversations,
                activeId = id,
                messages = it.messages + (id to emptyList()),
                presets = it.presets + (id to ConversationPreset.DEFAULT),
            )
        }
        return id
    }

    override fun openConversation(id: String) {
        _state.update { it.copy(activeId = id) }
    }

    override fun send(text: String, attachments: List<EngineAttachment>) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val id = _state.value.activeId ?: createConversation()
        val now = System.currentTimeMillis()
        val userMsg = EngineMessage(
            id = UUID.randomUUID().toString(),
            role = ChatRole.USER,
            content = trimmed,
            status = MessageStatus.COMPLETE,
            createdAt = now,
            attachments = attachments,
        )
        _state.update {
            it.copy(
                messages = it.messages + (id to (it.messages[id].orEmpty() + userMsg)),
                generation = GenerationState.WAITING,
            )
        }
        // Canned assistant response.
        val assistantMsg = EngineMessage(
            id = UUID.randomUUID().toString(),
            role = ChatRole.ASSISTANT,
            content = "This is a debug canned response to the message: $trimmed",
            status = MessageStatus.COMPLETE,
            createdAt = now + 1,
        )
        _state.update {
            it.copy(
                messages = it.messages + (id to (it.messages[id].orEmpty() + assistantMsg)),
                generation = GenerationState.IDLE,
            )
        }
    }

    override fun stop() {
        _state.update { it.copy(generation = GenerationState.IDLE) }
    }

    override fun regenerate() {
        val id = _state.value.activeId ?: return
        val msgs = _state.value.messages[id].orEmpty()
        val lastUser = msgs.lastOrNull { it.role == ChatRole.USER } ?: return
        send(lastUser.content, emptyList())
    }

    override fun editAndResend(messageId: String, newText: String) {
        val id = _state.value.activeId ?: return
        _state.update { state ->
            val list = state.messages[id].orEmpty().map { msg ->
                if (msg.id == messageId) msg.copy(content = newText, status = MessageStatus.COMPLETE)
                else msg
            }
            state.copy(messages = state.messages + (id to list))
        }
        regenerate()
    }

    override fun setPreset(conversationId: String, preset: ConversationPreset) {
        _state.update { it.copy(presets = it.presets + (conversationId to preset)) }
    }

    override fun deleteConversation(id: String) {
        _state.update {
            it.copy(
                conversations = it.conversations.filterNot { c -> c.id == id },
                messages = it.messages - id,
                drafts = it.drafts - id,
                presets = it.presets - id,
                activeId = if (it.activeId == id) null else it.activeId,
                generation = if (it.activeId == id) GenerationState.IDLE else it.generation,
            )
        }
    }

    override fun renameConversation(id: String, title: String) {
        _state.update {
            it.copy(conversations = it.conversations.map { c ->
                if (c.id == id) c.copy(title = title.ifBlank { "New chat" }) else c
            })
        }
    }

    override fun setDraft(conversationId: String, draft: String) {
        _state.update { it.copy(drafts = it.drafts + (conversationId to draft)) }
    }

    override fun clearAll() {
        _state.value = ChatEngineState()
    }
}
