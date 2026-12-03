package com.anox.ai.markdown

import com.anox.ai.core.markdown.MdBlock
import com.anox.ai.core.markdown.MarkdownParser
import com.anox.ai.core.markdown.TableAlign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun `heading levels map to blocks`() {
        val blocks = MarkdownParser.parse("# One\n\n## Two\n\n### Three")
        val headings = blocks.filterIsInstance<MdBlock.Heading>()
        assertEquals(3, headings.size)
        assertEquals(1, headings[0].level)
        assertEquals(2, headings[1].level)
        assertEquals(3, headings[2].level)
        assertEquals("One", headings[0].spans.single().text)
    }

    @Test
    fun `paragraphs split on blank lines and join soft wraps`() {
        val blocks = MarkdownParser.parse("First line\ncontinues here\n\nSecond paragraph")
        val paragraphs = blocks.filterIsInstance<MdBlock.Paragraph>()
        assertEquals(2, paragraphs.size)
        assertEquals("First line continues here", paragraphs[0].spans.first().text)
        assertEquals("Second paragraph", paragraphs[1].spans.first().text)
    }

    @Test
    fun `inline bold italic strike code and links parse`() {
        val spans = MarkdownParser.parseInline(
            "mix **bold** *italic* ~~gone~~ `code` [docs](https://example.com)",
        )
        assertTrue(spans.any { it.bold && it.text == "bold" })
        assertTrue(spans.any { it.italic && it.text == "italic" })
        assertTrue(spans.any { it.strike && it.text == "gone" })
        assertTrue(spans.any { it.code && it.text == "code" })
        assertTrue(spans.any { it.link == "https://example.com" && it.text == "docs" })
    }

    @Test
    fun `escaped markers stay literal`() {
        val spans = MarkdownParser.parseInline("not \\*emphasis\\* here")
        assertEquals("not *emphasis* here", spans.joinToString("") { it.text })
        assertTrue(spans.none { it.italic })
    }

    @Test
    fun `bullet and ordered lists with nesting depth`() {
        val blocks = MarkdownParser.parse(
            "- alpha\n- beta\n  - nested\n\n1. first\n2. second",
        )
        val bullets = blocks.filterIsInstance<MdBlock.BulletItem>()
        val ordered = blocks.filterIsInstance<MdBlock.NumberedItem>()
        assertEquals(3, bullets.size)
        assertEquals(1, bullets[2].depth)
        assertEquals(2, ordered.size)
        assertEquals(1, ordered[0].number)
        assertEquals(2, ordered[1].number)
    }

    @Test
    fun `fenced code keeps language and body verbatim`() {
        val blocks = MarkdownParser.parse(
            "intro\n\n```kotlin\nval x = 1  // keep *stars*\n```\n\nafter",
        )
        val code = blocks.filterIsInstance<MdBlock.CodeBlock>().single()
        assertEquals("kotlin", code.language)
        assertEquals("val x = 1  // keep *stars*", code.code)
        assertTrue(blocks.first() is MdBlock.Paragraph)
        assertTrue(blocks.last() is MdBlock.Paragraph)
    }

    @Test
    fun `pipe table parses header alignments and rows`() {
        val blocks = MarkdownParser.parse(
            "| Name | Count |\n|:---|---:|\n| a | 1 |\n| b | 2 |",
        )
        val table = blocks.filterIsInstance<MdBlock.Table>().single()
        assertEquals(2, table.header.size)
        assertEquals(TableAlign.LEFT, table.alignments[0])
        assertEquals(TableAlign.RIGHT, table.alignments[1])
        assertEquals(2, table.rows.size)
        assertEquals("a", table.rows[0][0].single().text)
    }

    @Test
    fun `block quote stamps quote depth`() {
        val blocks = MarkdownParser.parse("> quoted line")
        val paragraph = blocks.filterIsInstance<MdBlock.Paragraph>().single()
        assertEquals(1, paragraph.quoteDepth)
        assertEquals("quoted line", paragraph.spans.first().text)
    }

    @Test
    fun `thematic break recognised but not a paragraph`() {
        val blocks = MarkdownParser.parse("above\n\n---\n\nbelow")
        assertTrue(blocks.any { it is MdBlock.ThematicBreak })
        assertEquals(2, blocks.filterIsInstance<MdBlock.Paragraph>().size)
        assertFalse(blocks.first() is MdBlock.ThematicBreak)
    }

    @Test
    fun `malformed markdown degrades to plain text without throwing`() {
        val blocks = MarkdownParser.parse("**unterminated\n`open\n[broken](\n| half row")
        assertTrue(blocks.isNotEmpty())
    }

    @Test
    fun `empty input yields no blocks`() {
        assertTrue(MarkdownParser.parse("").isEmpty())
        assertTrue(MarkdownParser.parse("   \n\n  ").isEmpty())
    }

    @Test
    fun `task list items parse as checked and unchecked`() {
        val blocks = MarkdownParser.parse("- [ ] unchecked item\n- [x] checked item\n- [X] also checked")
        val tasks = blocks.filterIsInstance<MdBlock.TaskItem>()
        assertEquals(3, tasks.size)
        assertFalse(tasks[0].checked)
        assertTrue(tasks[1].checked)
        assertTrue(tasks[2].checked)
        assertEquals("unchecked item", tasks[0].spans.joinToString("") { it.text })
    }

    @Test
    fun `task list renders as checkbox not raw marker text`() {
        // The raw [ ] / [x] marker must not appear as literal text in spans.
        val blocks = MarkdownParser.parse("- [x] completed task")
        val task = blocks.single() as MdBlock.TaskItem
        assertFalse(task.spans.any { it.text.contains("[x]") })
        assertTrue(task.checked)
    }

    @Test
    fun `task list mixed with regular bullets`() {
        val blocks = MarkdownParser.parse("- regular bullet\n- [ ] task\n- another bullet")
        val taskCount = blocks.count { it is MdBlock.TaskItem }
        val bulletCount = blocks.count { it is MdBlock.BulletItem }
        assertEquals(1, taskCount)
        assertEquals(2, bulletCount)
    }
}
