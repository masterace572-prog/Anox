package com.anox.ai.markdown

import com.anox.ai.core.markdown.CitationCleaner
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Guards the citation cleanup that keeps `[1]`-style search markers out of
 * the rendered chat (they live in the collapsed Sources section instead).
 */
class CitationCleanerTest {

    @Test
    fun `trailing citation is removed`() {
        assertEquals("Hello world", CitationCleaner.clean("Hello world [1]"))
    }

    @Test
    fun `citation-only line becomes empty so parser skips it`() {
        assertEquals("", CitationCleaner.clean("[1]"))
        assertEquals("\n\nHello", CitationCleaner.clean("[1]\n\nHello"))
    }

    @Test
    fun `adjacent citations are all removed`() {
        assertEquals("Text more", CitationCleaner.clean("Text [1][2] more"))
        assertEquals("Text", CitationCleaner.clean("Text [1, 2]"))
    }

    @Test
    fun `citation before punctuation leaves no stray space`() {
        assertEquals("Done.", CitationCleaner.clean("Done [1]."))
    }

    @Test
    fun `leading citation is removed`() {
        assertEquals("Hello", CitationCleaner.clean("[1] Hello"))
    }

    @Test
    fun `fenced code blocks are preserved verbatim`() {
        val input = "Intro [1]\n\n```kotlin\nval x = arr[1] // keep [2]\n```\n\nAfter [3]"
        val expected = "Intro\n\n```kotlin\nval x = arr[1] // keep [2]\n```\n\nAfter"
        assertEquals(expected, CitationCleaner.clean(input))
    }

    @Test
    fun `inline code is preserved`() {
        assertEquals("Use `[1]` here", CitationCleaner.clean("Use `[1]` here [2]"))
    }

    @Test
    fun `citation before inline code keeps its separator space`() {
        assertEquals("a `code` b", CitationCleaner.clean("a [1] `code` b"))
    }

    @Test
    fun `markdown links and task markers are untouched`() {
        assertEquals(
            "See [docs](https://example.com)",
            CitationCleaner.clean("See [docs](https://example.com)"),
        )
        assertEquals("- [ ] todo", CitationCleaner.clean("- [ ] todo"))
        assertEquals("- [x] done", CitationCleaner.clean("- [x] done"))
    }

    @Test
    fun `large bracketed numbers are not treated as citations`() {
        assertEquals("Price [100] total", CitationCleaner.clean("Price [100] total"))
        assertEquals("Year [2024] report", CitationCleaner.clean("Year [2024] report"))
    }

    @Test
    fun `text without citations is unchanged`() {
        val input = "Plain **bold** text\n\n- item one\n- item two"
        assertEquals(input, CitationCleaner.clean(input))
    }

    @Test
    fun `empty and blank input pass through`() {
        assertEquals("", CitationCleaner.clean(""))
        assertEquals("   \n\n  ", CitationCleaner.clean("   \n\n  "))
    }
}
