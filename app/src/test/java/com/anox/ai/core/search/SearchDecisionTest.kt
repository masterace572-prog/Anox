package com.anox.ai.core.search

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Search-decision heuristic tests (requirements §10): current-affairs and
 * source-request queries search; translation, grammar, creative, arithmetic
 * and summarization never do.
 */
class SearchDecisionTest {

    @Test
    fun `time-sensitive recruitment query triggers search`() {
        assertTrue(SearchDecision.shouldSearch("What are the latest cabin crew recruitment openings?"))
        assertTrue(SearchDecision.shouldSearch("Latest news about aviation regulations"))
        assertTrue(SearchDecision.shouldSearch("Is there a job vacancy for ground staff?"))
    }

    @Test
    fun `explicit source request triggers search`() {
        assertTrue(SearchDecision.shouldSearch("Give me sources for this claim"))
        assertTrue(SearchDecision.shouldSearch("Can you cite an official reference?"))
    }

    @Test
    fun `translation never triggers search`() {
        assertFalse(SearchDecision.shouldSearch("Translate this sentence to Hindi"))
        assertFalse(SearchDecision.shouldSearch("Translate to Punjabi please"))
    }

    @Test
    fun `grammar correction never triggers search`() {
        assertFalse(SearchDecision.shouldSearch("Correct my grammar: I goes to school"))
        assertFalse(SearchDecision.shouldSearch("Check my spelling and vocabulary"))
    }

    @Test
    fun `creative and drafting never trigger search`() {
        assertFalse(SearchDecision.shouldSearch("Draft a short message for my friend"))
        assertFalse(SearchDecision.shouldSearch("Write a poem about the sea"))
        assertFalse(SearchDecision.shouldSearch("Brainstorm ideas for a birthday gift"))
    }

    @Test
    fun `summarization never triggers search`() {
        assertFalse(SearchDecision.shouldSearch("Summarize this document for me"))
        assertFalse(SearchDecision.shouldSearch("Give me a summary of the chapter"))
    }

    @Test
    fun `blank input does not trigger search`() {
        assertFalse(SearchDecision.shouldSearch(""))
        assertFalse(SearchDecision.shouldSearch("   "))
    }

    @Test
    fun `general conversation does not trigger search`() {
        assertFalse(SearchDecision.shouldSearch("Hello, how are you?"))
        assertFalse(SearchDecision.shouldSearch("Tell me about yourself"))
    }

    @Test
    fun `skip topic overrides time-sensitive word`() {
        // "translate" contains no time-sensitive word, but "news" + "translate"
        // — the skip list wins.
        assertFalse(SearchDecision.shouldSearch("Translate the latest news to Hindi"))
    }

    @Test
    fun `research phrasing with factual query triggers search`() {
        // "tell me about X" + factual "what is" → searches for trusted info.
        assertTrue(SearchDecision.shouldSearch("Tell me about what is the capital of Japan"))
        assertTrue(SearchDecision.shouldSearch("Tell me about the history of aviation"))
    }

    @Test
    fun `research phrasing alone does not trigger without factual signal`() {
        // "tell me about yourself" — research phrasing, but not factual.
        assertFalse(SearchDecision.shouldSearch("Tell me about yourself"))
    }

    @Test
    fun `exam and result queries trigger search`() {
        assertTrue(SearchDecision.shouldSearch("When is the SSB interview exam date?"))
        assertTrue(SearchDecision.shouldSearch("What are the cutoff marks for the exam?"))
    }
}
