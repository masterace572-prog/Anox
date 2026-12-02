package com.anox.ai.core.network.sse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Utf8StreamDecoderTest {

    private fun decode(bytes: ByteArray, splitAt: Int = -1): String {
        val decoder = Utf8StreamDecoder()
        val out = StringBuilder()
        if (splitAt in 1 until bytes.size) {
            decoder.feed(bytes.copyOfRange(0, splitAt)) { out.append(it) }
            decoder.feed(bytes.copyOfRange(splitAt, bytes.size)) { out.append(it) }
        } else {
            decoder.feed(bytes) { out.append(it) }
        }
        decoder.flushRemaining { out.append(it) }
        return out.toString()
    }

    private fun assertSplitsRoundTrip(text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        for (split in 0..bytes.size) {
            assertEquals("split at $split", text, decode(bytes, split))
        }
        assertEquals("no split", text, decode(bytes))
    }

    @Test
    fun `ascii text decodes`() {
        assertEquals("hello, Anox", decode("hello, Anox".toByteArray()))
    }

    @Test
    fun `two-byte sequence split across feeds decodes`() {
        // "é" = C3 A9
        val bytes = byteArrayOf(0xC3.toByte(), 0xA9.toByte())
        assertEquals("é", decode(bytes, splitAt = 1))
    }

    @Test
    fun `three-byte sequence split across feeds decodes`() {
        // "中" = E4 B8 AD
        val bytes = byteArrayOf(0xE4.toByte(), 0xB8.toByte(), 0xAD.toByte())
        assertEquals("中", decode(bytes, splitAt = 1))
        assertEquals("中", decode(bytes, splitAt = 2))
    }

    @Test
    fun `four-byte sequence split across feeds decodes`() {
        // "🎉" = F0 9F 8E 89
        val bytes = byteArrayOf(0xF0.toByte(), 0x9F.toByte(), 0x8E.toByte(), 0x89.toByte())
        assertEquals("🎉", decode(bytes, splitAt = 1))
        assertEquals("🎉", decode(bytes, splitAt = 2))
        assertEquals("🎉", decode(bytes, splitAt = 3))
    }

    @Test
    fun `mixed text round-trips at every byte boundary`() {
        assertSplitsRoundTrip("Anox — café 中文 🎉 straight ascii")
    }

    @Test
    fun `invalid lead byte becomes replacement char`() {
        val out = decode(byteArrayOf(0xFF.toByte()))
        assertEquals("\uFFFD", out)
    }

    @Test
    fun `stray continuation byte becomes replacement char`() {
        val out = decode(byteArrayOf(0x80.toByte()))
        assertEquals("\uFFFD", out)
    }

    @Test
    fun `overlong encoding is rejected`() {
        // C0 AF is the classic overlong slash; must not decode to '/'.
        val out = decode(byteArrayOf(0xC0.toByte(), 0xAF.toByte()))
        assertTrue(out.none { it == '/' })
        assertTrue(out.all { it == '\uFFFD' })
    }

    @Test
    fun `utf-16 surrogate encoding is rejected`() {
        // ED A0 80 would encode U+D800 if accepted.
        val out = decode(byteArrayOf(0xED.toByte(), 0xA0.toByte(), 0x80.toByte()))
        assertTrue(out.none { it in '\uD800'..'\uDFFF' })
    }

    @Test
    fun `truncated sequence at end of stream becomes replacement char`() {
        val out = decode(byteArrayOf(0xC3.toByte()))
        assertEquals("\uFFFD", out)
    }

    @Test
    fun `truncated multibyte tail after valid text`() {
        val bytes = "ok".toByteArray() + byteArrayOf(0xE4.toByte())
        assertEquals("ok\uFFFD", decode(bytes))
    }

    @Test
    fun `null byte passes through`() {
        val out = decode(byteArrayOf(0x00, 0x61))
        assertEquals("\u0000a", out)
    }
}
