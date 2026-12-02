package com.anox.ai.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatCompletionRequestTest {

    private val json = ArenaJson.default

    @Test
    fun `request serializes the verified contract`() {
        val body = json.encodeToString(ChatCompletionRequest.serializer(), Fixtures.chatRequest())
        val root = Json.parseToJsonElement(body).jsonObject

        assertEquals("coding-router-preview", root["model"]!!.jsonPrimitive.content)
        assertEquals("true", root["stream"]!!.jsonPrimitive.content)
        assertEquals("4096", root["max_tokens"]!!.jsonPrimitive.content)

        val messages = root["messages"]!!.jsonArray
        assertEquals(2, messages.size)
        val system = messages[0].jsonObject
        assertEquals("system", system["role"]!!.jsonPrimitive.content)
        assertEquals(ArenaEndpoints.SYSTEM_PROMPT, system["content"]!!.jsonPrimitive.content)
        val user = messages[1].jsonObject
        assertEquals("user", user["role"]!!.jsonPrimitive.content)
        assertEquals("Explain Android development.", user["content"]!!.jsonPrimitive.content)
    }

    @Test
    fun `stream flag can be disabled for non-streaming calls`() {
        val body = json.encodeToString(
            ChatCompletionRequest.serializer(),
            Fixtures.chatRequest(stream = false),
        )
        val root = Json.parseToJsonElement(body).jsonObject
        assertEquals("false", root["stream"]!!.jsonPrimitive.content)
    }

    @Test
    fun `unknown response fields are ignored when parsing`() {
        val chunk = json.decodeFromString(
            ChatCompletionChunk.serializer(),
            """{"id":"x","unexpected":123,"choices":[{"index":0,"delta":{"content":"ok"}}]}""",
        )
        assertEquals("ok", chunk.choices[0].delta?.content)
    }
}
