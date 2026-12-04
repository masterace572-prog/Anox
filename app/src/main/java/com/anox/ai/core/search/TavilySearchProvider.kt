package com.anox.ai.core.search

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Tavily Search API provider (M5.1, requirements §9).
 *
 * Calls the documented Tavily Search API (POST https://api.tavily.com/search)
 * with Bearer authentication and maps results to [SearchResult]. Tavily is
 * used exclusively for retrieving web information — Arena Router remains the
 * sole AI inference provider (Tavily's AI answers are never used as a
 * substitute for Arena responses).
 *
 * Free-credit optimization (requirements §7):
 * - Basic search depth by default.
 * - Maximum 5 results per normal search.
 * - No images, no AI-generated answers, no raw content extraction.
 * - No duplicate searches — the caller enforces per-message dedup.
 *
 * Documentation: https://docs.tavily.com/documentation/api-reference/endpoint/search
 */
class TavilySearchProvider(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val credentialProvider: SearchCredentialProvider,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : SearchProvider {

    override suspend fun isConfigured(): Boolean = credentialProvider.hasKey()

    override suspend fun search(query: String, limit: Int): List<SearchResult> {
        val apiKey = credentialProvider.getToken() ?: return emptyList()
        val safeLimit = limit.coerceIn(1, MAX_RESULTS)
        return withContext(Dispatchers.IO) {
            val requestBody = json.encodeToString(
                TavilyRequest(
                    query = query,
                    search_depth = "basic",
                    max_results = safeLimit,
                    topic = "general",
                    include_answer = false,
                    include_raw_content = false,
                    include_images = false,
                    include_published_date = true,
                ),
            )
            val request = Request.Builder()
                .url("$baseUrl/search")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(requestBody.toRequestBody("application/json".toMediaType()))
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    // Log only the HTTP status code — never the API key or body.
                    if (com.anox.ai.BuildConfig.DEBUG) {
                        com.anox.ai.core.debug.CrashReporter.note(
                            "[TavilySearchProvider] HTTP ${response.code}",
                        )
                    }
                    return@use emptyList()
                }
                val body = response.body?.string() ?: return@use emptyList()
                val parsed = try {
                    json.decodeFromString(TavilyResponse.serializer(), body)
                } catch (e: Exception) {
                    if (com.anox.ai.BuildConfig.DEBUG) {
                        com.anox.ai.core.debug.CrashReporter.note(
                            "[TavilySearchProvider] parse error: ${e.javaClass.simpleName}",
                        )
                    }
                    return@use emptyList()
                }
                if (com.anox.ai.BuildConfig.DEBUG) {
                    com.anox.ai.core.debug.CrashReporter.note(
                        "[TavilySearchProvider] results=${parsed.results.size}",
                    )
                }
                parsed.results.mapNotNull { r ->
                    if (r.url.isBlank()) return@mapNotNull null
                    SearchResult(
                        title = r.title.ifBlank { r.url },
                        url = r.url,
                        snippet = r.content,
                        siteName = extractSiteName(r.url),
                        publishedAt = r.publishedDate,
                    )
                }.take(safeLimit)
            }
        }
    }

    private fun extractSiteName(url: String): String = run {
        val host = runCatching { java.net.URI(url).host }.getOrNull() ?: return ""
        host.removePrefix("www.")
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.tavily.com"
        const val MAX_RESULTS = 5
    }
}

@Serializable
private data class TavilyRequest(
    val query: String,
    @SerialName("search_depth") val search_depth: String,
    @SerialName("max_results") val max_results: Int,
    val topic: String,
    @SerialName("include_answer") val include_answer: Boolean,
    @SerialName("include_raw_content") val include_raw_content: Boolean,
    @SerialName("include_images") val include_images: Boolean,
    @SerialName("include_published_date") val include_published_date: Boolean,
)

@Serializable
private data class TavilyResponse(
    val results: List<TavilyResult> = emptyList(),
)

@Serializable
private data class TavilyResult(
    val title: String = "",
    val url: String = "",
    val content: String = "",
    @SerialName("score") val score: Double = 0.0,
    @SerialName("published_date") val publishedDate: String? = null,
)
