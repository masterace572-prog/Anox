package com.anox.ai.core.documents

import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

/**
 * Best-effort text-based PDF extraction (PRD 12.1) using only the JDK.
 *
 * Handles the common case of simple, text-based PDFs: it locates content
 * streams, inflates `/FlateDecode` streams, and extracts text from the
 * `Tj`, `TJ`, `'` and `"` showing operators. Scanned (image-only) PDFs,
 * encrypted PDFs and PDFs with unusual encodings yield no text and are
 * reported as [DocumentExtraction.Failed] — Anox never claims OCR support
 * (requirements §16).
 *
 * This is deliberately conservative: it never executes PDF content and treats
 * all extracted text as untrusted reference material.
 */
internal object PdfTextExtractor {

    fun extract(bytes: ByteArray): DocumentExtraction {
        val text = runCatching { extractText(bytes) }.getOrDefault("")
        return if (text.trim().isEmpty()) DocumentExtraction.Failed
        else DocumentExtraction.Success(text.trim())
    }

    private fun extractText(bytes: ByteArray): String {
        val sb = StringBuilder()
        val content = String(bytes, Charsets.ISO_8859_1)

        // Find every stream...endstream block and try to read its content.
        var searchFrom = 0
        while (true) {
            val streamIdx = content.indexOf("stream", searchFrom)
            if (streamIdx < 0) break
            // The dictionary ends at the '>' before "stream".
            val dictStart = content.lastIndexOf("<<", streamIdx)
            val dict = if (dictStart >= 0) content.substring(dictStart, streamIdx) else ""
            val dataStart = content.indexOf('\n', streamIdx) + 1
            if (dataStart <= 0) break
            val endIdx = content.indexOf("endstream", dataStart)
            if (endIdx < 0) break
            val raw = content.substring(dataStart, endIdx)
            searchFrom = endIdx + "endstream".length

            val inflated = if (dict.contains("FlateDecode")) inflate(raw) else raw
            if (inflated != null) {
                appendShownText(sb, inflated)
            }
        }
        return sb.toString()
    }

    private fun inflate(raw: String): String? {
        val bytes = raw.toByteArray(Charsets.ISO_8859_1)
        val inflater = Inflater()
        try {
            inflater.setInput(bytes)
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (!inflater.finished()) {
                val n = inflater.inflate(buffer)
                if (n <= 0) break
                out.write(buffer, 0, n)
            }
            return out.toString(Charsets.ISO_8859_1)
        } catch (e: Exception) {
            return null
        } finally {
            inflater.end()
        }
    }

    /** Extracts text from Tj / TJ / ' / " operators in a content stream. */
    private fun appendShownText(sb: StringBuilder, stream: String) {
        var i = 0
        val len = stream.length
        while (i < len) {
            val c = stream[i]
            // Literal string ( ... )
            if (c == '(') {
                val str = readLiteralString(stream, i)
                if (str != null) {
                    // Look ahead for a showing operator.
                    val after = stream.substring(i + str.length + 1, minOf(len, i + str.length + 40))
                    if (after.matches(Regex("^\\s*(Tj|TJ|'|\")")) ||
                        after.matches(Regex("^\\s*\\[.*\\]\\s*TJ"))
                    ) {
                        appendWithBreak(sb, str)
                    }
                    i += str.length + 1
                    continue
                }
            }
            // Hex string < ... > followed by Tj
            if (c == '<' && i + 1 < len && stream[i + 1] != '<') {
                val hex = readHexString(stream, i)
                if (hex != null) {
                    val after = stream.substring(i + hex.length + 1, minOf(len, i + hex.length + 40))
                    if (after.matches(Regex("^\\s*(Tj|TJ|'|\")"))) {
                        appendWithBreak(sb, hex)
                    }
                    i += hex.length + 1
                    continue
                }
            }
            // Newline operator T* / TD / Td on its own → paragraph break.
            if (c == 'T' && i + 1 < len && (stream[i + 1] == '*' || stream[i + 1] == 'd')) {
                sb.append('\n')
                i += 2
                continue
            }
            i++
        }
    }

    private fun appendWithBreak(sb: StringBuilder, text: String) {
        if (sb.isNotEmpty() && !sb.endsWith("\n")) sb.append(' ')
        sb.append(text)
    }

    /** Reads a PDF literal string starting at the opening '('; returns text and length consumed. */
    private fun readLiteralString(s: String, start: Int): String? {
        val sb = StringBuilder()
        var i = start + 1
        var depth = 1
        while (i < s.length) {
            val c = s[i]
            if (c == '\\') {
                if (i + 1 < s.length) {
                    val next = s[i + 1]
                    when (next) {
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        '(', ')', '\\' -> sb.append(next)
                        in '0'..'7' -> {
                            // Up to 3 octal digits.
                            var oct = StringBuilder(next.toString())
                            var j = i + 2
                            while (j < s.length && s[j] in '0'..'7' && oct.length < 3) {
                                oct.append(s[j]); j++
                            }
                            sb.append(oct.toString().toInt(8).toChar())
                            i = j - 1
                        }
                        else -> sb.append(next)
                    }
                    i += 2
                    continue
                }
            } else if (c == '(') {
                depth++
                sb.append(c)
                i++
                continue
            } else if (c == ')') {
                depth--
                if (depth == 0) return sb.toString()
                sb.append(c)
                i++
                continue
            }
            sb.append(c)
            i++
        }
        return null
    }

    /** Reads a hex string <...>; returns decoded text and length consumed. */
    private fun readHexString(s: String, start: Int): String? {
        var i = start + 1
        val hex = StringBuilder()
        while (i < s.length && s[i] != '>') {
            val c = s[i]
            if (c in '0'..'9' || c in 'a'..'f' || c in 'A'..'F') hex.append(c)
            i++
        }
        if (i >= s.length) return null
        if (hex.length % 2 == 1) hex.append('0')
        return try {
            val bytes = hex.toString().chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            bytes.toString(Charsets.ISO_8859_1)
        } catch (e: Exception) {
            null
        }
    }
}
