package com.anox.ai.core.network.sse

/**
 * Incremental UTF-8 decoder for network byte streams.
 *
 * Handles the hard parts of PRD 5.3 ("correctly handle UTF-8 characters"):
 *
 * - Multi-byte sequences (2-4 bytes, including astral-plane characters such as
 *   emoji) split across arbitrary read boundaries.
 * - Invalid bytes and overlong encodings, replaced with U+FFFD following the
 *   Unicode "maximal subpart" convention.
 * - Truncated sequences at end of stream (U+FFFD via [flushRemaining]).
 *
 * Pure Kotlin with no Android dependencies, so it is unit-testable by feeding
 * the same payload split at every byte boundary.
 */
internal class Utf8StreamDecoder {

    private var expectedContinuations = 0
    private var bytesSeen = 0
    private var codePoint = 0
    private var leadByte = 0
    private var minSecondByte = MIN_CONT
    private var maxSecondByte = MAX_CONT

    /** Feeds raw bytes, emitting decoded [Char]s through [emit]. */
    fun feed(bytes: ByteArray, emit: (Char) -> Unit) {
        for (byte in bytes) {
            step(byte.toInt() and 0xFF, emit)
        }
    }

    /** Must be called at end of stream: an unfinished sequence becomes U+FFFD. */
    fun flushRemaining(emit: (Char) -> Unit) {
        if (expectedContinuations > 0) {
            reset()
            emit(REPLACEMENT)
        }
    }

    private fun reset() {
        expectedContinuations = 0
        bytesSeen = 0
        codePoint = 0
        leadByte = 0
        minSecondByte = MIN_CONT
        maxSecondByte = MAX_CONT
    }

    private fun step(value: Int, emit: (Char) -> Unit) {
        if (expectedContinuations == 0) {
            when {
                value <= 0x7F -> {
                    emit(value.toChar())
                }
                value in 0xC2..0xDF -> startSequence(value, 1)
                value in 0xE0..0xEF -> startSequence(value, 2)
                value in 0xF0..0xF4 -> startSequence(value, 3)
                else -> emit(REPLACEMENT) // stray continuation byte, or invalid lead (C0/C1/F5-FF)
            }
            return
        }

        // Tightened bounds (overlong/surrogate checks) apply only to the FIRST
        // continuation byte; later bytes of the sequence use 0x80..0xBF.
        val lower: Int
        val upper: Int
        if (bytesSeen == 0) {
            tightenBounds()
            lower = minSecondByte
            upper = maxSecondByte
        } else {
            lower = MIN_CONT
            upper = MAX_CONT
        }
        if (value < lower || value > upper) {
            // Broken sequence: one replacement for the maximal subpart consumed
            // so far, then reprocess this byte as a potential new lead byte.
            reset()
            emit(REPLACEMENT)
            step(value, emit)
            return
        }

        codePoint = (codePoint shl 6) or (value and 0x3F)
        bytesSeen++
        expectedContinuations--
        if (expectedContinuations == 0) {
            emitCodePoint(emit)
            reset()
        }
    }

    private fun startSequence(value: Int, continuations: Int) {
        leadByte = value
        expectedContinuations = continuations
        bytesSeen = 0
        minSecondByte = MIN_CONT
        maxSecondByte = MAX_CONT
        codePoint = when (continuations) {
            1 -> value and 0x1F
            2 -> value and 0x0F
            else -> value and 0x07
        }
    }

    private fun tightenBounds() {
        when (leadByte) {
            0xE0 -> minSecondByte = 0xA0 // exclude overlong U+0000..U+07FF
            0xED -> maxSecondByte = 0x9F // exclude UTF-16 surrogates U+D000..U+DFFF
            0xF0 -> minSecondByte = 0x90 // exclude overlong U+0000..U+FFFF
            0xF4 -> maxSecondByte = 0x8F // exclude code points above U+10FFFF
        }
    }

    private fun emitCodePoint(emit: (Char) -> Unit) {
        if (codePoint <= 0xFFFF) {
            emit(codePoint.toChar())
        } else {
            // Astral plane: emit the UTF-16 surrogate pair.
            for (char in Character.toChars(codePoint)) {
                emit(char)
            }
        }
    }

    companion object {
        private const val REPLACEMENT = '\uFFFD'
        private const val MIN_CONT = 0x80
        private const val MAX_CONT = 0xBF
    }
}
