package com.anox.ai.core.documents

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * DOCX text extraction (PRD 12.1) using only the JDK: a DOCX is a ZIP whose
 * `word/document.xml` holds the body. Paragraph (`w:p`) and table-cell
 * (`w:tc`) text is collected, with newlines between paragraphs. No external
 * library is required.
 */
internal object DocxExtractor {

    fun extract(bytes: ByteArray): DocumentExtraction {
        val documentXml = readEntry(bytes, "word/document.xml") ?: return DocumentExtraction.Failed
        return runCatching { parse(documentXml) }
            .getOrElse { DocumentExtraction.Failed }
    }

    private fun readEntry(bytes: ByteArray, entryName: String): String? {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == entryName) {
                    return zip.readBytes().toString(Charsets.UTF_8)
                }
                entry = zip.nextEntry
            }
        }
        return null
    }

    private fun parse(xml: String): DocumentExtraction.Success {
        val factory = DocumentBuilderFactory.newInstance()
        // Defend against XXE: disable external entities.
        runCatching {
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false)
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray()))
        val root = doc.documentElement

        val sb = StringBuilder()
        val paragraphs = root.getElementsByTagName("w:p")
        for (i in 0 until paragraphs.length) {
            val p = paragraphs.item(i) as org.w3c.dom.Element
            val text = textOf(p)
            if (text.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append('\n')
                sb.append(text)
            }
        }
        val result = sb.toString()
        return if (result.isEmpty()) DocumentExtraction.Failed
        else DocumentExtraction.Success(result)
    }

    /** Concatenates all `w:t` text nodes under the given element. */
    private fun textOf(element: org.w3c.dom.Element): String {
        val nodes = element.getElementsByTagName("w:t")
        val sb = StringBuilder()
        for (i in 0 until nodes.length) {
            sb.append(nodes.item(i).textContent ?: "")
        }
        return sb.toString()
    }
}
