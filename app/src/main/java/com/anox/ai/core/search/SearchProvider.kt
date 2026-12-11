package com.anox.ai.core.search

/**
 * Search provider abstraction (requirements §9).
 *
 * The provider only *retrieves information* — Arena Router remains the sole
 * inference provider and generates the final answer. Implementations must
 * never replace or augment inference.
 *
 * A provider is configured only when the developer has authorized a credential
 * (stored through the same Keystore-backed secure storage as the Arena key).
 * No shared search credential is embedded in the APK.
 */
interface SearchProvider {

    /** True when a valid provider credential is present and usable. */
    suspend fun isConfigured(): Boolean

    /**
     * Run one bounded search query. Implementations must enforce their own
     * result caps and never send private conversation details, credentials or
     * full uploaded documents — only the necessary query text.
     */
    suspend fun search(query: String, limit: Int): List<SearchResult>
}

/**
 * A no-op provider used when no search credential is configured. It reports
 * `configured = false` and returns nothing, so the app never pretends to
 * search when search is unavailable (requirements §10).
 */
object UnconfiguredSearchProvider : SearchProvider {
    override suspend fun isConfigured(): Boolean = false
    override suspend fun search(query: String, limit: Int): List<SearchResult> = emptyList()
}
