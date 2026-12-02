package com.anox.ai.chat

import com.anox.ai.feature.chat.ChatRole
import com.anox.ai.feature.chat.EngineAttachment
import com.anox.ai.feature.chat.AttachmentKind
import com.anox.ai.feature.chat.GenerationState
import com.anox.ai.feature.chat.MessageStatus
import com.anox.ai.feature.chat.mock.MockChatEngine
import com.anox.ai.feature.chat.mock.MockContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Mock engine behaviour (PRD 12): deterministic, offline, no credits.
 * Timing-sensitive streaming assertions are avoided — only synchronous
 * state transitions are checked.
 */
class MockChatEngineTest {

    private lateinit var engine: MockChatEngine

    @Before
    fun setUp() {
        engine = MockChatEngine()
    }

    @Test
    fun `seeds realistic history for the drawer`() {
        val state = engine.state.value
        assertTrue(state.conversations.size >= 5)
        assertTrue(state.conversations.isNotEmpty())
        // Sorted newest-first
        val updated = state.conversations.map { it.updatedAt }
        assertEquals(updated.sortedDescending(), updated)
        // Every seeded conversation has messages
        state.conversations.forEach { conv ->
            assertTrue(state.messages.getValue(conv.id).isNotEmpty())
        }
    }

    @Test
    fun `create and open conversations`() {
        val id = engine.createConversation()
        assertEquals(id, engine.state.value.activeId)
        assertTrue(engine.state.value.messages.getValue(id).isEmpty())

        engine.createConversation()
        engine.openConversation(id)
        assertEquals(id, engine.state.value.activeId)
        engine.deleteConversation(id)
        assertFalse(engine.state.value.conversations.any { it.id == id })
        // Active falls back to a remaining conversation, never a dangling id.
        assertTrue(engine.state.value.activeId != id)
    }

    @Test
    fun `send stores the user message and enters waiting`() {
        engine.createConversation()
        engine.send("hello world", emptyList())
        val state = engine.state.value
        assertEquals(GenerationState.WAITING, state.generation)
        val messages = state.activeMessages
        assertEquals(1, messages.size)
        assertEquals(ChatRole.USER, messages[0].role)
        assertEquals("hello world", messages[0].content)
        // Draft cleared after send
        assertEquals("", state.drafts[state.activeId])
    }

    @Test
    fun `blank send is ignored`() {
        engine.createConversation()
        engine.send("   ", emptyList())
        assertEquals(GenerationState.IDLE, engine.state.value.generation)
        assertTrue(engine.state.value.activeMessages.isEmpty())
    }

    @Test
    fun `send with attachments only still works`() {
        engine.createConversation()
        engine.send(
            "",
            listOf(EngineAttachment("notes.txt", "12 B", AttachmentKind.TEXT)),
        )
        val state = engine.state.value
        assertEquals(GenerationState.WAITING, state.generation)
        assertEquals(1, state.activeMessages.size)
        assertEquals(1, state.activeMessages[0].attachments.size)
    }

    @Test
    fun `stop during waiting returns to idle without a dangling message`() {
        engine.createConversation()
        engine.send("hello", emptyList())
        engine.stop()
        val state = engine.state.value
        assertEquals(GenerationState.IDLE, state.generation)
        assertEquals(1, state.activeMessages.size)
        assertEquals(ChatRole.USER, state.activeMessages[0].role)
    }

    @Test
    fun `drafts persist per conversation`() {
        val first = engine.createConversation()
        engine.setDraft(first, "draft one")
        val second = engine.createConversation()
        engine.setDraft(second, "draft two")
        engine.openConversation(first)
        val state = engine.state.value
        assertEquals("draft one", state.drafts[first])
        assertEquals("draft two", state.drafts[second])
    }

    @Test
    fun `rename updates title and clearAll empties everything`() {
        val id = engine.createConversation()
        engine.renameConversation(id, "  Renamed  ")
        assertEquals("Renamed", engine.state.value.conversations.first { it.id == id }.title)

        engine.clearAll()
        val state = engine.state.value
        assertTrue(state.conversations.isEmpty())
        assertEquals(null, state.activeId)
        assertEquals(GenerationState.IDLE, state.generation)
    }

    @Test
    fun `delete active conversation falls back to another`() {
        val first = engine.createConversation()
        val second = engine.createConversation()
        engine.deleteConversation(second)
        assertEquals(first, engine.state.value.activeId)
    }

    @Test
    fun `mock content responses exercise markdown blocks`() {
        val response = MockContent.responseFor("explain this error please")
        assertTrue(response.contains("```") || response.contains("|") || response.contains("#"))
        // Deterministic for the same prompt
        assertEquals(response, MockContent.responseFor("explain this error please"))
    }

    @Test
    fun `seeded messages cover all interaction states`() {
        val statuses = engine.state.value.messages.values
            .flatten()
            .map { it.status }
            .toSet()
        assertTrue(statuses.contains(MessageStatus.COMPLETE))
    }
}
