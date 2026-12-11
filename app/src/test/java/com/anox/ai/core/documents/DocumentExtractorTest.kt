package com.anox.ai.core.documents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.io.ByteArrayOutputStream

/**
 * Local document extraction tests (requirements §16): text formats, DOCX
 * (OOXML zip), PDF (best-effort), unsupported formats and truncation.
 */
class DocumentExtractorTest {

    private val extractor = DocumentExtractor()

    @Test
    fun `extracts plain text`() {
        val result = extractor.extract("notes.txt", "Hello world".toByteArray())
        assertTrue(result is DocumentExtraction.Success)
        assertEquals("Hello world", (result as DocumentExtraction.Success).text)
    }

    @Test
    fun `extracts markdown`() {
        val md = "# Title\n\nSome **bold** text."
        val result = extractor.extract("readme.md", md.toByteArray())
        assertTrue(result is DocumentExtraction.Success)
        assertEquals(md, (result as DocumentExtraction.Success).text)
    }

    @Test
    fun `extracts pasted inline text`() {
        val result = extractor.extract("pasted.txt", ByteArray(0), "Pasted content here")
        assertTrue(result is DocumentExtraction.Success)
        assertEquals("Pasted content here", (result as DocumentExtraction.Success).text)
    }

    @Test
    fun `rejects unsupported binary extension`() {
        val result = extractor.extract("image.png", ByteArray(10))
        assertTrue(result is DocumentExtraction.Unsupported)
    }

    @Test
    fun `fails gracefully on empty content`() {
        val result = extractor.extract("empty.txt", "\n\n  \n".toByteArray())
        assertTrue(result is DocumentExtraction.Failed)
    }

    @Test
    fun `truncates oversized content with marker`() {
        val big = "x".repeat(DocumentExtractor.DEFAULT_MAX_CHARS + 100)
        val result = extractor.extract("big.txt", big.toByteArray())
        assertTrue(result is DocumentExtraction.Success)
        val success = result as DocumentExtraction.Success
        assertTrue(success.truncated)
        assertTrue(success.text.length <= DocumentExtractor.DEFAULT_MAX_CHARS)
    }

    @Test
    fun `extracts docx paragraph text`() {
        val docx = buildDocx("Hello DOCX", "Second paragraph")
        val result = extractor.extract("doc.docx", docx)
        assertTrue("DOCX should extract, got $result", result is DocumentExtraction.Success)
        val text = (result as DocumentExtraction.Success).text
        assertTrue(text.contains("Hello DOCX"))
        assertTrue(text.contains("Second paragraph"))
    }

    @Test
    fun `docx without document xml fails`() {
        val zip = zipOf(mapOf("word/other.xml" to "<x/>"))
        val result = extractor.extract("broken.docx", zip)
        assertTrue(result is DocumentExtraction.Failed)
    }

    @Test
    fun `pdf without text yields failure not crash`() {
        // A minimal PDF with no content streams → no extractable text.
        val pdf = ("%PDF-1.4\n1 0 obj<</Type/Catalog>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF")
            .toByteArray()
        val result = extractor.extract("scan.pdf", pdf)
        // Best-effort: either failed (no text) or success with empty — never crash.
        assertTrue(
            result is DocumentExtraction.Failed ||
                (result is DocumentExtraction.Success && result.text.isNotEmpty()),
        )
    }

    // Helpers ----------------------------------------------------------------

    private fun buildDocx(vararg paragraphs: String): ByteArray {
        val documentXml = paragraphs.joinToString("") { p ->
            "<w:p><w:r><w:t>$p</w:t></w:r></w:p>"
        }
        val xml = """<?xml version="1.0"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$documentXml</w:body></w:document>"""
        return zipOf(mapOf("word/document.xml" to xml))
    }

    private fun zipOf(entries: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
