package com.anox.ai.feature.chat.mock

import com.anox.ai.feature.chat.ChatEngine
import com.anox.ai.feature.chat.ChatEngineState
import com.anox.ai.feature.chat.ChatRole
import com.anox.ai.feature.chat.EngineAttachment
import com.anox.ai.feature.chat.EngineConversation
import com.anox.ai.feature.chat.EngineMessage
import com.anox.ai.feature.chat.GenerationState
import com.anox.ai.feature.chat.MessageStatus
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Local mock chat engine (PRD 12): deterministic, fully offline, zero
 * Arena credits. Simulates WAITING → STREAMING with human-paced token
 * cadence so the conversation UI can be judged realistically.
 *
 * Isolated from production repositories and the Arena network stack —
 * only this file knows the content is canned.
 */
@Singleton
class MockChatEngine @Inject constructor() : ChatEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var streamJob: Job? = null
    private var nextId = 0

    private val _state = MutableStateFlow(seedState())
    override val state: StateFlow<ChatEngineState> = _state.asStateFlow()

    private fun seedState(): ChatEngineState {
        val now = System.currentTimeMillis()
        val seeds = MockContent.seed(now)
        val conversations = mutableListOf<EngineConversation>()
        val messages = mutableMapOf<String, List<EngineMessage>>()
        for (seed in seeds) {
            val id = "conv-${nextId++}"
            val createdAt = now - seed.ageMillis
            conversations += EngineConversation(
                id = id,
                title = seed.title,
                createdAt = createdAt,
                updatedAt = createdAt + seed.messages.size * 60_000L,
            )
            messages[id] = seed.messages.mapIndexed { index, m ->
                EngineMessage(
                    id = "msg-$id-$index",
                    role = m.role,
                    content = m.content,
                    status = m.status,
                    createdAt = createdAt + index * 60_000L,
                    attachments = m.attachments,
                )
            }
        }
        return ChatEngineState(
            conversations = conversations.sortedByDescending { it.updatedAt },
            activeId = null,
            messages = messages,
        )
    }

    override fun createConversation(): String {
        val id = "conv-${nextId++}"
        val now = System.currentTimeMillis()
        _state.update {
            it.copy(
                conversations = listOf(
                    EngineConversation(id, "New chat", now, now),
                ) + it.conversations,
                activeId = id,
                messages = it.messages + (id to emptyList()),
            )
        }
        return id
    }

    override fun openConversation(id: String) {
        _state.update { if (it.conversations.any { c -> c.id == id }) it.copy(activeId = id) else it }
    }

    override fun send(text: String, attachments: List<EngineAttachment>) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && attachments.isEmpty()) return
        if (_state.value.generation != GenerationState.IDLE) return

        val activeId = _state.value.activeId ?: createConversation()
        val now = System.currentTimeMillis()
        val userMessage = EngineMessage(
            id = "msg-${nextId++}",
            role = ChatRole.USER,
            content = trimmed,
            status = MessageStatus.COMPLETE,
            createdAt = now,
            attachments = attachments,
        )

        _state.update { state ->
            val existing = state.messages[activeId].orEmpty()
            val title = if (existing.isEmpty() && trimmed.isNotEmpty()) {
                trimmed.take(48).let { if (trimmed.length > 48) "$it…" else it }
            } else {
                state.conversations.find { it.id == activeId }?.title ?: "New chat"
            }
            state.copy(
                messages = state.messages + (activeId to (existing + userMessage)),
                generation = GenerationState.WAITING,
                conversations = state.conversations.map { c ->
                    if (c.id == activeId) c.copy(title = title, updatedAt = now) else c
                },
                drafts = state.drafts + (activeId to ""),
            )
        }
        startStream(activeId, MockContent.responseFor(trimmed))
    }

    override fun stop() {
        val job = streamJob ?: return
        job.cancel()
        streamJob = null
        _state.update { state ->
            val activeId = state.activeId ?: return@update state
            val msgs = state.messages[activeId].orEmpty()
            val last = msgs.lastOrNull()
            val updated = if (last != null && last.role == ChatRole.ASSISTANT &&
                last.status == MessageStatus.STREAMING
            ) {
                msgs.dropLast(1) +
                    last.copy(status = MessageStatus.INTERRUPTED)
            } else {
                msgs
            }
            state.copy(
                messages = state.messages + (activeId to updated),
                generation = GenerationState.IDLE,
            )
        }
    }

    override fun regenerate() {
        val state = _state.value
        val activeId = state.activeId ?: return
        if (state.generation != GenerationState.IDLE) return
        val msgs = state.messages[activeId].orEmpty()
        val lastUser = msgs.lastOrNull { it.role == ChatRole.USER } ?: return
        // Drop everything after the last user message, then re-stream.
        val cutAt = msgs.indexOfLast { it.id == lastUser.id }
        _state.update {
            it.copy(
                messages = it.messages + (activeId to msgs.subList(0, cutAt + 1)),
                generation = GenerationState.WAITING,
            )
        }
        startStream(activeId, MockContent.responseFor(lastUser.content))
    }

    override fun deleteConversation(id: String) {
        if (state.value.activeId == id) streamJob?.cancel()
        _state.update { state ->
            val remaining = state.conversations.filterNot { it.id == id }
            state.copy(
                conversations = remaining,
                messages = state.messages - id,
                drafts = state.drafts - id,
                activeId = if (state.activeId == id) remaining.firstOrNull()?.id else state.activeId,
                generation = if (state.activeId == id) GenerationState.IDLE else state.generation,
            )
        }
    }

    override fun renameConversation(id: String, title: String) {
        val clean = title.trim().ifBlank { "New chat" }
        _state.update { state ->
            state.copy(
                conversations = state.conversations.map {
                    if (it.id == id) it.copy(title = clean) else it
                },
            )
        }
    }

    override fun setDraft(conversationId: String, draft: String) {
        _state.update { it.copy(drafts = it.drafts + (conversationId to draft)) }
    }

    override fun clearAll() {
        streamJob?.cancel()
        _state.value = ChatEngineState()
    }

    // -------------------------------------------------------------------------

    private fun startStream(conversationId: String, response: String) {
        streamJob = scope.launch {
            // WAITING phase — the orbiting-dots indicator owns this beat.
            delay(WAITING_MS)
            val assistantId = "msg-${nextId++}"
            _state.update { state ->
                val msgs = state.messages[conversationId].orEmpty()
                state.copy(
                    messages = state.messages + (conversationId to (msgs + EngineMessage(
                        id = assistantId,
                        role = ChatRole.ASSISTANT,
                        content = "",
                        status = MessageStatus.STREAMING,
                        createdAt = System.currentTimeMillis(),
                    ))),
                    generation = GenerationState.STREAMING,
                )
            }

            val tokens = tokenize(response)
            for (token in tokens) {
                if (!isActive) return@launch
                delay(TOKEN_MS)
                _state.update { state ->
                    val msgs = state.messages[conversationId].orEmpty()
                    val idx = msgs.indexOfLast { it.id == assistantId }
                    if (idx < 0) return@update state
                    val updated = msgs.toMutableList()
                    val current = updated[idx]
                    updated[idx] = current.copy(content = current.content + token)
                    state.copy(messages = state.messages + (conversationId to updated))
                }
            }

            _state.update { state ->
                val msgs = state.messages[conversationId].orEmpty()
                val idx = msgs.indexOfLast { it.id == assistantId }
                if (idx < 0) return@update state
                val updated = msgs.toMutableList()
                updated[idx] = updated[idx].copy(status = MessageStatus.COMPLETE)
                state.copy(
                    messages = state.messages + (conversationId to updated),
                    generation = GenerationState.IDLE,
                )
            }
        }
    }

    /** Splits into word-ish tokens keeping newlines so layout advances naturally. */
    private fun tokenize(text: String): List<String> {
        val tokens = mutableListOf<String>()
        val parts = text.split(Regex("(?<=\\s)"))
        for (part in parts) {
            if (part.isNotEmpty()) tokens += part
        }
        return tokens.ifEmpty { listOf(text) }
    }

    private companion object {
        const val WAITING_MS = 700L
        const val TOKEN_MS = 28L
    }
}
