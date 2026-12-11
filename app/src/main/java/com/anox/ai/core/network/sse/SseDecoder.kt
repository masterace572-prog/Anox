package com.anox.ai.core.network.sse

/**
 * One decoded Server-Sent Events frame.
 *
 * @param event event type; defaults to "message" when the stream omits `event:`.
 * @param data payload with multi-line `data:` fields joined by '\n' (SSE spec).
 * @param id last event id seen before this frame, when provided.
 */
data class SseEvent(
    val event: String,
    val data: String,
    val id: String? = null,
)

/**
 * Incremental Server-Sent Events decoder (WHATWG SSE algorithm) built on
 * [Utf8StreamDecoder].
 *
 * Designed for PRD 5.3 streaming requirements:
 * - partial event buffering across network reads (call [feed] with any byte
 *   chunks; complete frames are returned as they assemble),
 * - multiple events inside a single network read,
 * - CR / LF / CRLF line endings,
 * - comment lines (`: ping` keep-alives) are ignored,
 * - `data:` accumulation across lines and dispatch on blank lines,
 * - [flush] at end of stream to surface any pending frame.
 *
 * Pure Kotlin: no OkHttp, no Android — independently unit-testable with
 * synthetic fixtures.
 */
class SseDecoder {

    private val utf8 = Utf8StreamDecoder()
    private val lineBuffer = StringBuilder()
    private var skipNextLf = false
    private var eventType: String? = null
    private val dataLines = mutableListOf<String>()
    private var lastEventId: String? = null

    /** Feeds raw bytes from the network; returns every frame completed by them. */
    fun feed(bytes: ByteArray): List<SseEvent> {
        val events = mutableListOf<SseEvent>()
        utf8.feed(bytes) { char -> consumeChar(char, events) }
        return events
    }

    /** Convenience overload for fully decoded text chunks. */
    fun feed(text: String): List<SseEvent> = feed(text.toByteArray(Charsets.UTF_8))

    /**
     * Signals end of stream. Emits a trailing partial line if the server
     * omitted the final newline, then dispatches any frame that still has data.
     */
    fun flush(): List<SseEvent> {
        val events = mutableListOf<SseEvent>()
        utf8.flushRemaining { char -> consumeChar(char, events) }
        if (lineBuffer.isNotEmpty()) {
            processLine(lineBuffer.toString(), events)
            lineBuffer.clear()
        }
        dispatchIfComplete(events)
        return events
    }

    private fun consumeChar(char: Char, events: MutableList<SseEvent>) {
        if (skipNextLf) {
            skipNextLf = false
            if (char == '\n') return
        }
        when (char) {
            '\r' -> {
                endLine(events)
                skipNextLf = true
            }
            '\n' -> endLine(events)
            else -> lineBuffer.append(char)
        }
    }

    private fun endLine(events: MutableList<SseEvent>) {
        val line = lineBuffer.toString()
        lineBuffer.setLength(0)
        processLine(line, events)
    }

    private fun processLine(line: String, events: MutableList<SseEvent>) {
        if (line.isEmpty()) {
            dispatchIfComplete(events)
            return
        }
        if (line.startsWith(":")) return // comment / keep-alive

        val colonIndex = line.indexOf(':')
        val field: String
        val value: String
        if (colonIndex == -1) {
            field = line
            value = ""
        } else {
            field = line.substring(0, colonIndex)
            var rawValue = line.substring(colonIndex + 1)
            if (rawValue.startsWith(" ")) rawValue = rawValue.substring(1)
            value = rawValue
        }

        when (field) {
            "event" -> eventType = value
            "data" -> dataLines.add(value)
            "id" -> if (!value.contains('\u0000')) lastEventId = value
            "retry" -> Unit // informational only; Anox reads Retry-After on HTTP errors
        }
    }

    private fun dispatchIfComplete(events: MutableList<SseEvent>) {
        if (dataLines.isEmpty()) {
            eventType = null
            return
        }
        events.add(
            SseEvent(
                event = eventType ?: "message",
                data = dataLines.joinToString("\n"),
                id = lastEventId,
            ),
        )
        dataLines.clear()
        eventType = null
    }
}
