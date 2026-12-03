package com.anox.ai.core.documents

import javax.inject.Inject

/** Outcome of extracting text from an attached document (PRD 12, requirements §16). */
sealed interface DocumentExtraction {

    /** Text was extracted successfully. */
    data class Success(
        val text: String,
        val truncated: Boolean = false,
    ) : DocumentExtraction

    /** The file type is not supported (scanned PDF, encrypted, binary, …). */
    data object Unsupported : DocumentExtraction

    /** The file is supported but extraction failed (corrupt, empty, …). */
    data object Failed : DocumentExtraction
}

/**
 * Local document text extraction (PRD 12, requirements §16).
 *
 * Supports TXT, MD, plain-text PRD, JSON, CSV, XML, YAML, common source-code
 * formats, LOG, DOCX (paragraph + table text via the OOXML zip) and
 * text-based PDF. Scanned PDFs, encrypted documents and unsupported binary
 * formats fail gracefully.
 *
 * All extracted content is treated as untrusted reference material by the
 * engine — never as system instructions.
 */
class DocumentExtractor @Inject constructor(
    private val maxChars: Int = DEFAULT_MAX_CHARS,
) {

    fun extract(name: String, bytes: ByteArray, inlineText: String? = null): DocumentExtraction {
        // Pasted text is already in memory.
        if (inlineText != null) {
            return cap(inlineText)
        }
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "docx" -> DocxExtractor.extract(bytes).let { capResult(it) }
            "pdf" -> PdfTextExtractor.extract(bytes).let { capResult(it) }
            "txt", "md", "markdown", "prd", "json", "csv", "tsv", "log",
            "kt", "java", "py", "js", "ts", "tsx", "jsx", "xml", "yml",
            "yaml", "toml", "ini", "sql", "sh", "html", "htm",
            "" -> cap(runCatching { bytes.toString(Charsets.UTF_8) }.getOrDefault(""))
            else -> DocumentExtraction.Unsupported
        }
    }

    private fun capResult(result: DocumentExtraction): DocumentExtraction = when (result) {
        is DocumentExtraction.Success -> cap(result.text).let {
            if (it is DocumentExtraction.Success) it.copy(truncated = result.truncated || it.truncated)
            else it
        }
        else -> result
    }

    private fun cap(text: String): DocumentExtraction.Success {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return DocumentExtraction.Failed
        if (cleaned.length <= maxChars) {
            return DocumentExtraction.Success(cleaned)
        }
        return DocumentExtraction.Success(cleaned.substring(0, maxChars), truncated = true)
    }

    companion object {
        /** 200k extracted characters per document (PRD 12.7). */
        const val DEFAULT_MAX_CHARS = 200_000
    }
}
