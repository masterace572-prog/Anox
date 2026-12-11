package com.anox.ai.core.network.sse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SseDecoderTest {

    private fun feedAll(decoder: SseDecoder, text: String, chunkSize: Int): List<SseEvent> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val events = mutableListOf<SseEvent>()
        var index = 0
        while (index < bytes.size) {
            val end = minOf(index + chunkSize, bytes.size)
            events += decoder.feed(bytes.copyOfRange(index, end))
            index = end
        }
        events += decoder.flush()
        return events
    }

    @Test
    fun `single event with default type`() {
        val decoder = SseDecoder()
        val events = decoder.feed("data: hello\n\n")
        assertEquals(1, events.size)
        assertEquals("message", events[0].event)
        assertEquals("hello", events[0].data)
    }

    @Test
    fun `explicit event type is captured`() {
        val decoder = SseDecoder()
        val events = decoder.feed("event: delta\ndata: 42\n\n")
        assertEquals(1, events.size)
        assertEquals("delta", events[0].event)
        assertEquals("42", events[0].data)
    }

    @Test
    fun `multiple events inside one network read`() {
        val decoder = SseDecoder()
        val events = decoder.feed("data: one\n\ndata: two\n\ndata: three\n\n")
        assertEquals(listOf("one", "two", "three"), events.map { it.data })
    }

    @Test
    fun `events split byte-by-byte across reads`() {
        val text = "event: chunk\ndata: {\"a\":1}\n\ndata: [DONE]\n\n"
        val events = feedAll(SseDecoder(), text, chunkSize = 1)
        assertEquals(2, events.size)
        assertEquals("chunk", events[0].event)
        assertEquals("{\"a\":1}", events[0].data)
        assertEquals("[DONE]", events[1].data)
    }

    @Test
    fun `crlf line endings dispatch correctly`() {
        val decoder = SseDecoder()
        val events = decoder.feed("data: windows\r\n\r\n")
        assertEquals(1, events.size)
        assertEquals("windows", events[0].data)
    }

    @Test
    fun `mixed line endings do not double-dispatch`() {
        val decoder = SseDecoder()
        val events = decoder.feed("data: a\r\n\r\ndata: b\n\n")
        assertEquals(listOf("a", "b"), events.map { it.data })
    }

    @Test
    fun `multi-line data joins with newline`() {
        val decoder = SseDecoder()
        val events = decoder.feed("data: line1\ndata: line2\ndata: line3\n\n")
        assertEquals("line1\nline2\nline3", events[0].data)
    }

    @Test
    fun `comment lines are ignored`() {
        val decoder = SseDecoder()
        val events = decoder.feed(": ping\n\ndata: real\n\n")
        assertEquals(1, events.size)
        assertEquals("real", events[0].data)
    }

    @Test
    fun `blank lines without data dispatch nothing`() {
        val decoder = SseDecoder()
        val events = decoder.feed("\n\n\n")
        assertTrue(events.isEmpty())
    }

    @Test
    fun `event type resets between events`() {
        val decoder = SseDecoder()
        val events = decoder.feed("event: first\ndata: 1\n\ndata: 2\n\n")
        assertEquals("first", events[0].event)
        assertEquals("message", events[1].event)
    }

    @Test
    fun `id field is retained`() {
        val decoder = SseDecoder()
        val events = decoder.feed("id: abc123\ndata: x\n\n")
        assertEquals("abc123", events[0].id)
    }

    @Test
    fun `only one leading space is stripped from values`() {
        val decoder = SseDecoder()
        val events = decoder.feed("data:  two spaces\n\n")
        assertEquals(" two spaces", events[0].data)
    }

    @Test
    fun `colon inside data is preserved`() {
        val decoder = SseDecoder()
        val events = decoder.feed("data: {\"url\":\"https://x\"}\n\n")
        assertEquals("{\"url\":\"https://x\"}", events[0].data)
    }

    @Test
    fun `utf-8 payload split mid-sequence survives`() {
        val text = "data: café 中文\n\n"
        val events = feedAll(SseDecoder(), text, chunkSize = 1)
        assertEquals("café 中文", events[0].data)
    }

    @Test
    fun `flush dispatches pending event without trailing blank line`() {
        val decoder = SseDecoder()
        assertTrue(decoder.feed("data: pending").isEmpty())
        val events = decoder.flush()
        assertEquals(1, events.size)
        assertEquals("pending", events[0].data)
    }

    @Test
    fun `flush after complete stream adds nothing`() {
        val decoder = SseDecoder()
        decoder.feed("data: done\n\n")
        assertTrue(decoder.flush().isEmpty())
    }

    @Test
    fun `retry field is ignored without error`() {
        val decoder = SseDecoder()
        val events = decoder.feed("retry: 1000\ndata: x\n\n")
        assertEquals(1, events.size)
        assertEquals("x", events[0].data)
    }
}
