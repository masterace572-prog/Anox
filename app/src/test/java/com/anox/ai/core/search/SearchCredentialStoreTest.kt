package com.anox.ai.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test

class SearchCredentialStoreTest {

    @Test
    fun `search decision should search for time-sensitive query`() {
        assertTrue(SearchDecision.shouldSearch("current cabin crew recruitment in India"))
    }

    @Test
    fun `search decision should search for source request`() {
        assertTrue(SearchDecision.shouldSearch("find official sources for aviation regulations"))
    }

    @Test
    fun `search decision should not search for translation`() {
        assertFalse(SearchDecision.shouldSearch("translate this sentence to Hindi"))
    }

    @Test
    fun `search decision should not search for grammar correction`() {
        assertFalse(SearchDecision.shouldSearch("correct my grammar in this paragraph"))
    }

    @Test
    fun `search decision should not search for summarization`() {
        assertFalse(SearchDecision.shouldSearch("summarize this document"))
    }

    @Test
    fun `search decision should not search for blank text`() {
        assertFalse(SearchDecision.shouldSearch(""))
    }

    @Test
    fun `search decision should not search for practice`() {
        assertFalse(SearchDecision.shouldSearch("practice English conversation with me"))
    }

    @Test
    fun `tavily search provider constants`() {
        assertEquals("https://api.tavily.com", TavilySearchProvider.DEFAULT_BASE_URL)
        assertEquals(5, TavilySearchProvider.MAX_RESULTS)
    }

    @Test
    fun `tavily search provider free-credit optimization caps at 5`() {
        assertEquals(5, TavilySearchProvider.MAX_RESULTS)
    }

    @Test
    fun `search result includes published date field`() {
        val result = SearchResult(
            title = "Test",
            url = "https://example.com",
            snippet = "snippet",
            siteName = "example.com",
            publishedAt = "2026-12-01",
        )
        assertEquals("2026-12-01", result.publishedAt)
    }

    @Test
    fun `search provider interface contract`() {
        // Verify the interface exists and has the expected methods
        val provider: SearchProvider = object : SearchProvider {
            override suspend fun isConfigured(): Boolean = false
            override suspend fun search(query: String, limit: Int): List<SearchResult> = emptyList()
        }
        runBlocking {
            assertFalse(provider.isConfigured())
            assertTrue(provider.search("test", 5).isEmpty())
        }
    }

    @Test
    fun `search credential provider interface contract`() {
        val provider: SearchCredentialProvider = object : SearchCredentialProvider {
            override suspend fun hasKey(): Boolean = false
            override suspend fun getToken(): String? = null
        }
        runBlocking {
            assertFalse(provider.hasKey())
            assertNull(provider.getToken())
        }
    }
}
