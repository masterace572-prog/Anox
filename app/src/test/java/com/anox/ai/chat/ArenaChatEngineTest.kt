package com.anox.ai.chat

import com.anox.ai.core.database.AttachmentEntity
import com.anox.ai.core.database.AttachmentDao
import com.anox.ai.core.database.ConversationDao
import com.anox.ai.core.database.ConversationEntity
import com.anox.ai.core.documents.DocumentExtractor
import com.anox.ai.core.documents.FileContentReader
import com.anox.ai.core.network.ArenaJson
import com.anox.ai.core.network.ApiKeyProvider
import com.anox.ai.core.network.DefaultArenaClient
import com.anox.ai.core.search.PageFetcher
import com.anox.ai.core.search.SearchBehavior
import com.anox.ai.core.search.SearchProvider
import com.anox.ai.core.search.UnconfiguredSearchProvider
import com.anox.ai.domain.model.AnoxSettings
import com.anox.ai.domain.model.Conversation
import com.anox.ai.domain.model.Message
import com.anox.ai.domain.model.MessageStatus
import com.anox.ai.domain.model.MessageRole
import com.anox.ai.domain.repository.ChatRepository
import com.anox.ai.domain.repository.SettingsRepository
import com.anox.ai.feature.chat.ChatRole
import com.anox.ai.feature.chat.ConversationPreset
import com.anox.ai.feature.chat.EngineAttachment
import com.anox.ai.feature.chat.GenerationState
import com.anox.ai.feature.chat.MessageStatus as EngineStatus
import com.anox.ai.feature.chat.arena.ArenaChatEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * Real Arena-backed chat engine tests against a local MockWebServer
 * (requirements §20): live streaming, cancellation, persistence, presets,
 * fresh-install empty history. No Arena traffic, no credits.
 */
class ArenaChatEngineTest {

    private lateinit var server: MockWebServer
    private lateinit var engine: ArenaChatEngine

    // In-memory fakes ---------------------------------------------------------

    private class FakeChatRepository : ChatRepository {
        val conversations = mutableMapOf<String, Conversation>()
        val messages = mutableMapOf<String, MutableList<Message>>()
        val conversationsFlow = MutableStateFlow(emptyList<Conversation>())
        val messagesFlows = mutableMapOf<String, MutableStateFlow<List<Message>>>()

        override fun observeConversations(): Flow<List<Conversation>> = conversationsFlow
        override fun observeMessages(conversationId: String): Flow<List<Message>> =
            messagesFlows.getOrPut(conversationId) { MutableStateFlow(emptyList()) }

        override suspend fun getConversation(conversationId: String): Conversation? =
            conversations[conversationId]

        override suspend fun createConversation(title: String): Conversation {
            val now = System.currentTimeMillis()
            val conv = Conversation(UUID.randomUUID().toString(), title, now, now)
            conversations[conv.id] = conv
            conversationsFlow.value = conversations.values.toList()
            return conv
        }

        override suspend fun renameConversation(conversationId: String, title: String) {
            conversations[conversationId]?.let { c ->
                conversations[conversationId] = c.copy(title = title)
                conversationsFlow.value = conversations.values.toList()
            }
        }

        override suspend fun deleteConversation(conversationId: String) {
            conversations.remove(conversationId)
            messages.remove(conversationId)
            messagesFlows.remove(conversationId)
            conversationsFlow.value = conversations.values.toList()
        }

        override suspend fun deleteAllConversations() {
            conversations.clear()
            messages.clear()
            messagesFlows.clear()
            conversationsFlow.value = emptyList()
        }

        override suspend fun saveMessage(message: Message) {
            messages.getOrPut(message.conversationId) { mutableListOf() }.add(message)
            messagesFlows[message.conversationId]?.let { flow ->
                flow.value = messages[message.conversationId]!!.toList()
            }
        }

        override suspend fun updateMessageContent(
            messageId: String,
            content: String,
            status: MessageStatus,
        ) {
            messages.values.flatten().forEach { m ->
                if (m.id == messageId) {
                    // Replace the stored message with updated content/status.
                    val conv = m.conversationId
                    val list = messages[conv]!!
                    val idx = list.indexOfFirst { it.id == messageId }
                    if (idx >= 0) {
                        list[idx] = m.copy(content = content, status = status)
                        messagesFlows[conv]?.let { flow ->
                            flow.value = list.toList()
                        }
                    }
                }
            }
        }

        override suspend fun updateDraft(conversationId: String, draft: String?) = Unit
        override suspend fun updateScrollPosition(conversationId: String, position: Int) = Unit
        override suspend fun conversationCount(): Int = conversations.size
    }

    private class FakeSettingsRepository : SettingsRepository {
        override val settings = flowOf(
            AnoxSettings(searchBehavior = SearchBehavior.OFF, searchAvailable = false),
        )
        override suspend fun setThemeMode(mode: com.anox.ai.domain.model.ThemeMode) = Unit
        override suspend fun setTextScale(scale: Float) = Unit
        override suspend fun setHapticsEnabled(enabled: Boolean) = Unit
        override suspend fun setExplanationLanguage(
            language: com.anox.ai.domain.model.ExplanationLanguage,
        ) = Unit
        override suspend fun setEnglishDifficulty(
            difficulty: com.anox.ai.domain.model.EnglishDifficulty,
        ) = Unit
        override suspend fun setSearchBehavior(behavior: SearchBehavior) = Unit
        override suspend fun setSearchAvailable(available: Boolean) = Unit
        override suspend fun setTtsVoice(voice: com.anox.ai.core.tts.TtsVoice) = Unit
        override suspend fun setTtsSpeed(speed: com.anox.ai.core.tts.TtsSpeed) = Unit
    }

    private class FakeConversationDao : ConversationDao {
        val store = mutableMapOf<String, ConversationEntity>()
        override fun observeAll(): Flow<List<ConversationEntity>> =
            flowOf(store.values.toList())
        override suspend fun getById(id: String): ConversationEntity? = store[id]
        override suspend fun upsert(conversation: ConversationEntity) {
            store[conversation.id] = conversation
        }
        override suspend fun update(conversation: ConversationEntity) { store[conversation.id] = conversation }
        override suspend fun rename(id: String, title: String, updatedAt: Long) {
            store[id]?.let { store[id] = it.copy(title = title, updatedAt = updatedAt) }
        }
        override suspend fun updateDraft(id: String, draft: String?, updatedAt: Long) = Unit
        override suspend fun updateScrollPosition(id: String, position: Int) = Unit
        override suspend fun delete(id: String) { store.remove(id) }
        override suspend fun deleteAll() { store.clear() }
        override suspend fun count(): Int = store.size
    }

    private class FakeAttachmentDao : AttachmentDao {
        val store = mutableListOf<AttachmentEntity>()
        override fun observeForConversation(conversationId: String): Flow<List<AttachmentEntity>> =
            flowOf(store.filter { it.conversationId == conversationId })
        override suspend fun getById(id: String): AttachmentEntity? =
            store.firstOrNull { it.id == id }
        override suspend fun upsert(attachment: AttachmentEntity) {
            store.removeAll { it.id == attachment.id }
            store.add(attachment)
        }
        override suspend fun attachToMessage(id: String, messageId: String) = Unit
        override suspend fun updateExtraction(id: String, status: String, textPath: String?) = Unit
        override suspend fun getInFlight(): List<AttachmentEntity> = emptyList()
        override suspend fun delete(id: String) { store.removeAll { it.id == id } }
    }

    private class FakeFileReader : FileContentReader {
        override suspend fun readBytes(uri: String): ByteArray? = null
        override fun writeExtractedText(name: String, text: String): String =
            "/tmp/$name.txt"
    }

    // Setup --------------------------------------------------------------------

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun makeEngine(searchProvider: SearchProvider = UnconfiguredSearchProvider): ArenaChatEngine {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
        val apiKeyProvider = object : ApiKeyProvider {
            override suspend fun getApiKey(): String? = "test-key"
        }
        val arenaClient = DefaultArenaClient(
            okHttpClient = okHttpClient,
            json = ArenaJson.default,
            baseUrl = server.url("/v1").toString(),
            apiKeyProvider = apiKeyProvider,
        )
        return ArenaChatEngine(
            arenaClient = arenaClient,
            chatRepository = FakeChatRepository(),
            conversationDao = FakeConversationDao(),
            attachmentDao = FakeAttachmentDao(),
            searchProvider = searchProvider,
            pageFetcher = PageFetcher(okHttpClient),
            settingsRepository = FakeSettingsRepository(),
            documentExtractor = DocumentExtractor(),
            fileReader = FakeFileReader(),
            apiKeyProvider = apiKeyProvider,
        )
    }

    private fun sseResponse(body: String) = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "text/event-stream")
        .setBody(body)

    private fun sseChunk(text: String) =
        "data: {\"choices\":[{\"delta\":{\"content\":\"$text\"}}]}\n\n"

    /** Polls until the predicate is true or the timeout elapses. */
    private fun awaitTrue(timeoutMs: Long = 3000, predicate: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return true
            Thread.sleep(10)
        }
        return predicate()
    }

    // Tests --------------------------------------------------------------------

    @Test
    fun `fresh install has empty conversation history`() {
        engine = makeEngine()
        val state = engine.state.value
        assertTrue(state.conversations.isEmpty())
        assertNull(state.activeId)
        assertEquals(GenerationState.IDLE, state.generation)
    }

    @Test
    fun `create conversation is empty and active`() {
        engine = makeEngine()
        val id = engine.createConversation()
        assertEquals(id, engine.state.value.activeId)
        assertTrue(engine.state.value.messages[id].orEmpty().isEmpty())
    }

    @Test
    fun `send streams a real response and persists both messages`() = runBlocking {
        engine = makeEngine()
        server.enqueue(
            sseResponse(
                sseChunk("Hello") + sseChunk(" world") + "data: [DONE]\n\n",
            ),
        )
        val id = engine.createConversation()
        engine.send("Hi there", emptyList())

        val completed = awaitTrue {
            engine.state.value.generation == GenerationState.IDLE &&
                engine.state.value.messages[id].orEmpty().any {
                    it.role == ChatRole.ASSISTANT && it.content == "Hello world"
                }
        }
        assertTrue("assistant response should stream and complete", completed)

        val messages = engine.state.value.messages[id].orEmpty()
        assertEquals(2, messages.size)
        assertEquals(ChatRole.USER, messages[0].role)
        assertEquals("Hi there", messages[0].content)
        assertEquals(ChatRole.ASSISTANT, messages[1].role)
        assertEquals("Hello world", messages[1].content)
        assertEquals(EngineStatus.COMPLETE, messages[1].status)
    }

    @Test
    fun `stop preserves partial response as interrupted`() = runBlocking {
        engine = makeEngine()
        // Server never sends [DONE]; the stream stays open.
        server.enqueue(sseResponse(sseChunk("partial answer")))
        val id = engine.createConversation()
        engine.send("Tell me something", emptyList())

        // Wait until some content arrives, then stop.
        awaitTrue {
            engine.state.value.messages[id].orEmpty()
                .any { it.role == ChatRole.ASSISTANT && it.content.isNotEmpty() }
        }
        engine.stop()

        val completed = awaitTrue {
            engine.state.value.generation == GenerationState.IDLE
        }
        assertTrue("generation should return to idle after stop", completed)

        val assistant = engine.state.value.messages[id].orEmpty()
            .last { it.role == ChatRole.ASSISTANT }
        assertEquals(EngineStatus.INTERRUPTED, assistant.status)
        assertTrue(assistant.content.isNotEmpty())
    }

    @Test
    fun `regenerate re-runs the last user message`() = runBlocking {
        engine = makeEngine()
        server.enqueue(sseResponse(sseChunk("first") + "data: [DONE]\n\n"))
        server.enqueue(sseResponse(sseChunk("second") + "data: [DONE]\n\n"))
        val id = engine.createConversation()
        engine.send("question", emptyList())
        awaitTrue {
            engine.state.value.generation == GenerationState.IDLE &&
                engine.state.value.messages[id].orEmpty().any {
                    it.role == ChatRole.ASSISTANT && it.content == "first"
                }
        }
        engine.regenerate()
        val regenerated = awaitTrue {
            engine.state.value.messages[id].orEmpty().any {
                it.role == ChatRole.ASSISTANT && it.content == "second"
            }
        }
        assertTrue("regenerate should produce a new response", regenerated)
    }

    @Test
    fun `preset is persisted per conversation`() {
        engine = makeEngine()
        val id = engine.createConversation()
        engine.setPreset(id, ConversationPreset.ENGLISH_TUTOR)
        assertEquals(
            ConversationPreset.ENGLISH_TUTOR,
            engine.state.value.presets[id],
        )
    }

    @Test
    fun `blank send is ignored`() {
        engine = makeEngine()
        engine.createConversation()
        engine.send("   ", emptyList())
        assertEquals(GenerationState.IDLE, engine.state.value.generation)
        assertTrue(engine.state.value.activeMessages.isEmpty())
    }

    @Test
    fun `delete conversation removes it from state`() {
        engine = makeEngine()
        val id = engine.createConversation()
        engine.deleteConversation(id)
        assertFalse(engine.state.value.conversations.any { it.id == id })
        assertNull(engine.state.value.messages[id])
    }

    @Test
    fun `editAndResend replaces user message and regenerates`() = runBlocking {
        engine = makeEngine()
        server.enqueue(sseResponse(sseChunk("answer one") + "data: [DONE]\n\n"))
        server.enqueue(sseResponse(sseChunk("answer two") + "data: [DONE]\n\n"))
        val id = engine.createConversation()
        engine.send("original", emptyList())
        awaitTrue {
            engine.state.value.generation == GenerationState.IDLE &&
                engine.state.value.messages[id].orEmpty().any {
                    it.role == ChatRole.ASSISTANT
                }
        }
        val userMessage = engine.state.value.messages[id].orEmpty()
            .first { it.role == ChatRole.USER }
        engine.editAndResend(userMessage.id, "edited question")
        val regenerated = awaitTrue {
            engine.state.value.messages[id].orEmpty().any {
                it.role == ChatRole.ASSISTANT && it.content == "answer two"
            }
        }
        assertTrue("edit and resend should regenerate", regenerated)
    }
}
