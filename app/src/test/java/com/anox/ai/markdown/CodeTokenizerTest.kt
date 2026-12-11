package com.anox.ai.markdown

import com.anox.ai.core.markdown.CodeTokenizer
import com.anox.ai.core.markdown.CodeTokenizer.TokenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeTokenizerTest {

    @Test
    fun `keywords strings comments and numbers are classified`() {
        val lines = CodeTokenizer.tokenize(
            """val total = 42 // trailing""",
            language = "kotlin",
        )
        val tokens = lines.single()
        assertTrue(tokens.any { it.text == "val" && it.kind == TokenKind.KEYWORD })
        assertTrue(tokens.any { it.text == "42" && it.kind == TokenKind.NUMBER })
        assertTrue(tokens.any { it.kind == TokenKind.COMMENT && it.text.contains("trailing") })
    }

    @Test
    fun `string literals stay intact including spaces`() {
        val source = "msg = \"hello world 42\""
        val tokens = CodeTokenizer.tokenize(source, "kotlin").single()
        val stringToken = tokens.first { it.kind == TokenKind.STRING }
        assertEquals("\"hello world 42\"", stringToken.text)
    }

    @Test
    fun `calls are marked as function tokens`() {
        val tokens = CodeTokenizer.tokenize("delay(100)", "kotlin").single()
        assertTrue(tokens.any { it.text == "delay" && it.kind == TokenKind.FUNCTION })
        assertTrue(tokens.any { it.text == "100" && it.kind == TokenKind.NUMBER })
    }

    @Test
    fun `line comments swallow the rest of the line`() {
        val tokens = CodeTokenizer.tokenize("x = 1  # note", "python").single()
        val comment = tokens.first { it.kind == TokenKind.COMMENT }
        assertEquals("# note", comment.text)
        assertTrue(tokens.none { it.text == "note" && it.kind == TokenKind.PLAIN })
    }

    @Test
    fun `block comments span lines`() {
        val lines = CodeTokenizer.tokenize("/* start\nstill comment */\nend", "c")
        assertTrue(lines[0].any { it.kind == TokenKind.COMMENT && it.text.contains("start") })
        assertTrue(lines[1].any { it.kind == TokenKind.COMMENT && it.text.contains("comment") })
        assertTrue(lines[2].any { it.text == "end" && it.kind == TokenKind.PLAIN })
    }

    @Test
    fun `empty lines produce a placeholder token`() {
        val lines = CodeTokenizer.tokenize("a\n\nb", "kotlin")
        assertEquals(3, lines.size)
        assertTrue(lines[1].single().text.isEmpty())
    }

    @Test
    fun `unknown language still tokenizes without throwing`() {
        val tokens = CodeTokenizer.tokenize("let x = 1;", "brainfuck")
        assertTrue(tokens.flatten().isNotEmpty())
    }
}
