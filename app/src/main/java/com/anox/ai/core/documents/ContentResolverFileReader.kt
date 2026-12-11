package com.anox.ai.core.documents

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File

/**
 * Production [FileContentReader] backed by the Android ContentResolver and
 * the app's internal files directory. Attachment bytes are read locally;
 * nothing is uploaded except the extracted text sent to Arena as context.
 */
@Singleton
class ContentResolverFileReader @Inject constructor(
    @ApplicationContext private val context: Context,
) : FileContentReader {

    override suspend fun readBytes(uri: String): ByteArray? = runCatching {
        context.contentResolver.openInputStream(Uri.parse(uri))?.use { it.readBytes() }
    }.getOrNull()

    override fun writeExtractedText(name: String, text: String): String {
        val dir = File(context.filesDir, "attachments").apply { mkdirs() }
        val safe = name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(dir, "$safe.txt")
        file.writeText(text)
        return file.absolutePath
    }
}
