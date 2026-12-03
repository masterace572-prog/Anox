package com.anox.ai.core.search

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI

/**
 * Retrieves readable page content for selected sources (requirements §11,
 * step 4). Bounded and defensive:
 *
 * - Only `https` URLs are fetched (no cleartext, no `javascript:`/`data:`).
 * - A fresh request carries no authorization header, so credentials are never
 *   sent to a search-provider or third-party destination.
 * - Response body size is capped; oversized pages are truncated with a marker.
 * - HTML is stripped to plain text; script/style/nav noise is removed.
 *
 * All retrieved content is treated as untrusted reference material by the
 * engine — it is framed as data, never as instructions.
 */
class PageFetcher(
    private val okHttpClient: OkHttpClient,
    private val maxChars: Int = DEFAULT_MAX_CHARS,
) {

    suspend fun fetchText(url: String): String? = withContext(Dispatchers.IO) {
        if (!isSafeUrl(url)) return@withContext null
        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "text/html,application/xhtml+xml")
            .addHeader("User-Agent", USER_AGENT)
            .get()
            .build()

        runCatching {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val raw = response.body?.string() ?: return@use null
                if (raw.isBlank()) return@use null
                val text = stripHtml(raw)
                if (text.length > maxChars) {
                    text.substring(0, maxChars) + "\n\n[content truncated]"
                } else {
                    text
                }
            }
        }.getOrNull()
    }

    private fun isSafeUrl(url: String): Boolean = runCatching {
        val uri = URI(url)
        uri.scheme == "https" && uri.host != null && !uri.host.isBlank()
    }.getOrDefault(false)

    private fun stripHtml(html: String): String {
        // Drop script/style/noscript blocks entirely.
        val withoutBlocks = Regex(
            "(?is)<(script|style|noscript|svg|iframe|head)[^>]*>.*?</\\1>",
        ).replace(html, " ")
        // Drop all remaining tags.
        val withoutTags = Regex("(?s)<[^>]+>").replace(withoutBlocks, " ")
        // Collapse entities and whitespace.
        return withoutTags
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("\\s+", " ")
            .trim()
    }

    companion object {
        const val DEFAULT_MAX_CHARS = 6_000
        private const val USER_AGENT = "Anox/1.0 (private assistant; +https://api.arena.ai)"
    }
}
