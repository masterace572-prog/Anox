package com.anox.ai.core.search

import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlinx.coroutines.runBlocking

class TavilySearchProviderTest {

    private lateinit var server: MockWebServer
    private lateinit var okHttpClient: OkHttpClient
    private val json = Json { ignoreUnknownKeys = true }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        okHttpClient = OkHttpClient()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `is configured returns false when no credential`() {
        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider(null),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        assertFalse(runBlocking { provider.isConfigured() })
    }

    @Test
    fun `is configured returns true when credential present`() {
        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        assertTrue(runBlocking { provider.isConfigured() })
    }

    @Test
    fun `search parses results correctly`() {
        val responseBody = """
            {
              "results": [
                {
                  "title": "Test Result",
                  "url": "https://example.com/page",
                  "content": "This is the snippet content.",
                  "score": 0.95,
                  "published_date": "2026-12-01"
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setBody(responseBody).setResponseCode(200))

        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test query", 5) }

        assertEquals(1, results.size)
        assertEquals("Test Result", results[0].title)
        assertEquals("https://example.com/page", results[0].url)
        assertEquals("This is the snippet content.", results[0].snippet)
        assertEquals("example.com", results[0].siteName)
        assertEquals("2026-12-01", results[0].publishedAt)
    }

    @Test
    fun `search sends correct auth header and request body`() {
        val responseBody = """{"results":[]}"""
        server.enqueue(MockResponse().setBody(responseBody).setResponseCode(200))

        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        runBlocking { provider.search("test", 5) }

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertTrue(request.getHeader("Authorization") == "Bearer tvly-test-key")
        assertTrue(request.getHeader("Content-Type")!!.contains("application/json"))
        val body = request.body.readUtf8()
        assertTrue(body.contains("\"query\":\"test\""))
        assertTrue(body.contains("\"search_depth\":\"basic\""))
        assertTrue(body.contains("\"max_results\":5"))
        assertTrue(body.contains("\"include_answer\":false"))
        assertTrue(body.contains("\"include_images\":false"))
    }

    @Test
    fun `search returns empty on 401`() {
        server.enqueue(MockResponse().setResponseCode(401))
        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-bad-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test", 5) }
        assertTrue(results.isEmpty())
    }

    @Test
    fun `search returns empty on 429 rate limit`() {
        server.enqueue(MockResponse().setResponseCode(429))
        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test", 5) }
        assertTrue(results.isEmpty())
    }

    @Test
    fun `search returns empty on 500 server error`() {
        server.enqueue(MockResponse().setResponseCode(500))
        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test", 5) }
        assertTrue(results.isEmpty())
    }

    @Test
    fun `search returns empty on malformed response`() {
        server.enqueue(MockResponse().setBody("not json").setResponseCode(200))
        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test", 5) }
        assertTrue(results.isEmpty())
    }

    @Test
    fun `search returns empty when no credential`() {
        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider(null),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test", 5) }
        assertTrue(results.isEmpty())
    }

    @Test
    fun `search caps results at max`() {
        val responseBody = """
            {
              "results": [
                {"title":"A","url":"https://a.com","content":"a"},
                {"title":"B","url":"https://b.com","content":"b"},
                {"title":"C","url":"https://c.com","content":"c"},
                {"title":"D","url":"https://d.com","content":"d"},
                {"title":"E","url":"https://e.com","content":"e"},
                {"title":"F","url":"https://f.com","content":"f"}
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setBody(responseBody).setResponseCode(200))

        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test", 10) }
        assertEquals(5, results.size)
    }

    @Test
    fun `search filters out entries with blank url`() {
        val responseBody = """
            {
              "results": [
                {"title":"Valid","url":"https://valid.com","content":"content"},
                {"title":"Invalid","url":"","content":"bad"},
                {"title":"Also Valid","url":"https://also.com","content":"more"}
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setBody(responseBody).setResponseCode(200))

        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test", 5) }
        assertEquals(2, results.size)
    }

    @Test
    fun `search extracts site name from url`() {
        val responseBody = """
            {
              "results": [
                {"title":"Test","url":"https://www.example.co.in/page","content":"c"}
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setBody(responseBody).setResponseCode(200))

        val provider = TavilySearchProvider(
            okHttpClient, json, FakeCredentialProvider("tvly-test-key"),
            baseUrl = server.url("").toString().removeSuffix("/"),
        )
        val results = runBlocking { provider.search("test", 5) }
        assertEquals("example.co.in", results[0].siteName)
    }

    @Test
    fun `search default base url is tavily`() {
        assertEquals("https://api.tavily.com", TavilySearchProvider.DEFAULT_BASE_URL)
    }

    @Test
    fun `search max results is 5 for free credit optimization`() {
        assertEquals(5, TavilySearchProvider.MAX_RESULTS)
    }

    private class FakeCredentialProvider(private val token: String?) : SearchCredentialProvider {
        override suspend fun hasKey(): Boolean = token != null
        override suspend fun getToken(): String? = token
    }
}
