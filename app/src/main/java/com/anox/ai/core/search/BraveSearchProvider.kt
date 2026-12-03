package com.anox.ai.core.search

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Brave Search API provider (requirements §9, recommended candidate).
 *
 * Calls the documented Brave Search API and maps results to [SearchResult].
 * The provider retrieves information only — Arena Router generates the final
 * answer. The subscription token is a separate owner-provisioned credential
 * stored through the Keystore-backed [SearchCredentialStore]; it is never
 * embedded in the APK or logged.
 *
 * Documentation: https://api-dashboard.search.brave.com/documentation
 */
class BraveSearchProvider(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val credentialProvider: SearchCredentialProvider,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : SearchProvider {

    override val configured: Boolean
        get() = credentialProvider.hasKey()

    override suspend fun search(query: String, limit: Int): List<SearchResult> {
        val token = credentialProvider.getToken() ?: return emptyList()
        val safeLimit = limit.coerceIn(1, MAX_RESULTS)
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/res/v1/web/search?q=${encodeQuery(query)}&count=$safeLimit")
                .addHeader("X-Subscription-Token", token)
                .addHeader("Accept", "application/json")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string() ?: return@use emptyList()
                val parsed = try {
                    json.decodeFromString(BraveResponse.serializer(), body)
                } catch (e: Exception) {
                    return@use emptyList()
                }
                parsed.web.results.mapNotNull { r ->
                    if (r.url.isBlank()) return@mapNotNull null
                    SearchResult(
                        title = r.title.ifBlank { r.url },
                        url = r.url,
                        snippet = r.description,
                        siteName = r.siteName,
                    )
                }.take(safeLimit)
            }
        }
    }

    private fun encodeQuery(query: String): String =
        java.net.URLEncoder.encode(query, "UTF-8").replace("+", "%20")

    companion object {
        const val DEFAULT_BASE_URL = "https://api.search.brave.com"
        const val MAX_RESULTS = 10
    }
}

@Serializable
private data class BraveResponse(
    @SerialName("web") val web: BraveWeb,
)

@Serializable
private data class BraveWeb(
    @SerialName("results") val results: List<BraveResult> = emptyList(),
)

@Serializable
private data class BraveResult(
    val title: String = "",
    val url: String = "",
    val description: String = "",
    @SerialName("page_age") val pageAge: String? = null,
) {
    val siteName: String
        get() = run {
            val host = runCatching { java.net.URI(url).host }.getOrNull() ?: return ""
            host.removePrefix("www.")
        }
}
