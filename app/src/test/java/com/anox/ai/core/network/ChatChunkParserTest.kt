package com.anox.ai.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatChunkParserTest {

    private val parser = ChatChunkParser()

    @Test
    fun `content delta is parsed`() {
        val payload =
            """{"id":"1","choices":[{"index":0,"delta":{"role":"assistant","content":"Hi"},"finish_reason":null}]}"""
        val result = parser.parse(payload)
        assertTrue(result is StreamPayload.Chunk)
        val chunk = (result as StreamPayload.Chunk).chunk
        assertEquals("Hi", chunk.choices[0].delta?.content)
        assertEquals(null, chunk.choices[0].finishReason)
    }

    @Test
    fun `finish reason is parsed`() {
        val payload = """{"id":"1","choices":[{"index":0,"delta":{},"finish_reason":"stop"}]}"""
        val chunk = (parser.parse(payload) as StreamPayload.Chunk).chunk
        assertEquals("stop", chunk.choices[0].finishReason)
    }

    @Test
    fun `length finish reason is parsed`() {
        val payload =
            """{"choices":[{"index":0,"delta":{"content":"x"},"finish_reason":"length"}]}"""
        val chunk = (parser.parse(payload) as StreamPayload.Chunk).chunk
        assertEquals("length", chunk.choices[0].finishReason)
    }

    @Test
    fun `reasoning fields are parsed when present`() {
        val payload =
            """{"choices":[{"index":0,"delta":{"reasoning_content":"step 1"},"finish_reason":null}]}"""
        val chunk = (parser.parse(payload) as StreamPayload.Chunk).chunk
        assertEquals("step 1", chunk.choices[0].delta?.reasoningContent)
    }

    @Test
    fun `done sentinel is recognized`() {
        assertEquals(StreamPayload.Done, parser.parse("[DONE]"))
        assertEquals(StreamPayload.Done, parser.parse("  [DONE]  "))
    }

    @Test
    fun `malformed json is reported not thrown`() {
        val result = parser.parse("{not json")
        assertTrue(result is StreamPayload.Malformed)
    }

    @Test
    fun `unknown fields are ignored`() {
        val payload =
            """{"id":"1","future_field":{"x":1},"choices":[{"index":0,"delta":{"content":"ok"},"finish_reason":null,"extra":true}]}"""
        val chunk = (parser.parse(payload) as StreamPayload.Chunk).chunk
        assertEquals("ok", chunk.choices[0].delta?.content)
    }

    @Test
    fun `usage-only chunk parses with empty choices`() {
        val payload = """{"id":"1","choices":[],"usage":{"prompt_tokens":1,"completion_tokens":2,"total_tokens":3}}"""
        val chunk = (parser.parse(payload) as StreamPayload.Chunk).chunk
        assertTrue(chunk.choices.isEmpty())
        assertEquals(3, chunk.usage?.totalTokens)
    }

    @Test
    fun `router model field does not break parsing`() {
        val payload =
            """{"id":"1","model":"arena-router","choices":[{"index":0,"delta":{"content":"x"}}]}"""
        val chunk = (parser.parse(payload) as StreamPayload.Chunk).chunk
        assertNotNull(chunk.choices)
    }

    @Test
    fun `mid-stream error payload surfaces the error body`() {
        val chunk = (parser.parse(Fixtures.STREAM_MID_ERROR.removePrefix("data: ").trim())
            as StreamPayload.Chunk).chunk
        assertNotNull(chunk.error)
        assertEquals("upstream_error", chunk.error?.code)
    }
}
