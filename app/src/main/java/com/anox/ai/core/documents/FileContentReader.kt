package com.anox.ai.core.documents

/**
 * Reads local attachment content and persists extracted text.
 *
 * Abstracted so the chat engine is fully testable on the JVM (no Android
 * [android.content.Context] needed in unit tests) while production uses the
 * ContentResolver-backed implementation.
 */
interface FileContentReader {

    /** Reads the bytes of a content URI, or null when unreadable. */
    suspend fun readBytes(uri: String): ByteArray?

    /** Writes extracted text to a local file and returns its absolute path. */
    fun writeExtractedText(name: String, text: String): String
}
