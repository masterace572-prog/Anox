package com.anox.ai.chat

import com.anox.ai.core.connectivity.ConnectivityMonitor
import com.anox.ai.feature.chat.AttachmentKind
import com.anox.ai.feature.chat.ChatEngine
import com.anox.ai.feature.chat.ChatEngineState
import com.anox.ai.feature.chat.ChatRole
import com.anox.ai.feature.chat.ChatViewModel
import com.anox.ai.feature.chat.EngineAttachment
import com.anox.ai.feature.chat.EngineConversation
import com.anox.ai.feature.chat.EngineMessage
import com.anox.ai.feature.chat.GenerationState
import com.anox.ai.feature.chat.MessageStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * M1.1 regression coverage for the chat state the onboarding transition
 * lands on: initial empty state, pre-conversation draft, send path,
 * connectivity flag.
 */
class ChatViewModelTest {

    private class FakeEngine : ChatEngine {
        override val state = MutableStateFlow(ChatEngineState())
        override val searchPhase = MutableStateFlow<String?>(null)
        private var nextId = 0

        override fun createConversation(): String {
            val id = "conv-${nextId++}"
            val now = System.currentTimeMillis()
            state.update {
                it.copy(
                    conversations = listOf(EngineConversation(id, "New chat", now, now)) +
                        it.conversations,
                    activeId = id,
                    messages = it.messages + (id to emptyList()),
                )
            }
            return id
        }

        override fun openConversation(id: String) {
            state.update { if (it.conversations.any { c -> c.id == id }) it.copy(activeId = id) else it }
        }

        override fun send(text: String, attachments: List<EngineAttachment>) {
            val activeId = state.value.activeId ?: createConversation()
            val message = EngineMessage(
                id = "msg-${nextId++}",
                role = ChatRole.USER,
                content = text,
                status = MessageStatus.COMPLETE,
                createdAt = System.currentTimeMillis(),
                attachments = attachments,
            )
            state.update {
                val existing = it.messages[activeId].orEmpty()
                it.copy(
                    messages = it.messages + (activeId to (existing + message)),
                    generation = GenerationState.IDLE,
                    drafts = it.drafts + (activeId to ""),
                )
            }
        }

        override fun stop() = Unit
        override fun regenerate() = Unit

        override fun editAndResend(messageId: String, newText: String) = Unit

        override fun setPreset(conversationId: String, preset: com.anox.ai.feature.chat.ConversationPreset) = Unit

        override fun deleteConversation(id: String) {
            state.update { it.copy(conversations = it.conversations.filterNot { c -> c.id == id }) }
        }

        override fun renameConversation(id: String, title: String) = Unit

        override fun setDraft(conversationId: String, draft: String) {
            state.update { it.copy(drafts = it.drafts + (conversationId to draft)) }
        }

        override fun clearAll() {
            state.value = ChatEngineState()
        }
    }

    private class FakeConnectivity(online: Boolean) : ConnectivityMonitor {
        val mutable = MutableStateFlow(online)
        override val isOnline: Flow<Boolean> = mutable
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.collect(viewModel: ChatViewModel): Job =
        launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

    @Test
    fun `initial state after transition is empty online chat`() = runTest {
        val viewModel = ChatViewModel(FakeEngine(), FakeConnectivity(true))
        val job = collect(viewModel)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEmptyConversation)
        assertNull(state.activeId)
        assertEquals(GenerationState.IDLE, state.generation)
        assertEquals("", state.draft)
        assertTrue(state.online)
        job.cancel()
    }

    @Test
    fun `bootstrap draft updates ui state before any conversation exists`() = runTest {
        val viewModel = ChatViewModel(FakeEngine(), FakeConnectivity(true))
        val job = collect(viewModel)
        advanceUntilIdle()

        viewModel.onDraftChange("typing before any chat")
        advanceUntilIdle()

        assertEquals("typing before any chat", viewModel.uiState.value.draft)
        job.cancel()
    }

    @Test
    fun `send from empty state creates conversation and clears draft`() = runTest {
        val engine = FakeEngine()
        val viewModel = ChatViewModel(engine, FakeConnectivity(true))
        val job = collect(viewModel)
        advanceUntilIdle()

        viewModel.onDraftChange("first message")
        advanceUntilIdle()
        viewModel.send()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.conversations.size)
        assertEquals(1, state.messages.size)
        assertEquals("first message", state.messages[0].content)
        assertEquals(ChatRole.USER, state.messages[0].role)
        assertEquals("", state.draft)
        assertEquals(GenerationState.IDLE, state.generation)
        job.cancel()
    }

    @Test
    fun `offline connectivity is reflected for the inline banner`() = runTest {
        val connectivity = FakeConnectivity(true)
        val viewModel = ChatViewModel(FakeEngine(), connectivity)
        val job = collect(viewModel)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.online)

        connectivity.mutable.value = false
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.online)
        job.cancel()
    }

    @Test
    fun `attachments can be added and removed before send`() = runTest {
        val viewModel = ChatViewModel(FakeEngine(), FakeConnectivity(true))
        val job = collect(viewModel)
        advanceUntilIdle()

        viewModel.addAttachment(EngineAttachment("notes.txt", "12 B", AttachmentKind.TEXT))
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.pendingAttachments.size)

        viewModel.removeAttachment("notes.txt")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.pendingAttachments.isEmpty())
        job.cancel()
    }
}
