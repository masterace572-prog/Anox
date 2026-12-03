package com.anox.ai.core.markdown

/**
 * Markdown document model produced by [parseMarkdown] and rendered by the
 * Compose markdown renderer (DESIGN_SYSTEM §5 "AI message typography").
 *
 * Pure Kotlin — no Android dependencies — so the parser is unit-testable
 * and shared with previews.
 */

data class MdSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val strike: Boolean = false,
    /** Inline code span — rendered in JetBrains Mono on a matte chip. */
    val code: Boolean = false,
    /** Link URL when this span is a link; null otherwise. */
    val link: String? = null,
)

enum class TableAlign { LEFT, CENTER, RIGHT }

sealed class MdBlock {
    data class Heading(val level: Int, val spans: List<MdSpan>) : MdBlock()

    data class Paragraph(val spans: List<MdSpan>, val quoteDepth: Int = 0) : MdBlock()

    data class BulletItem(
        val spans: List<MdSpan>,
        val depth: Int,
        val marker: String = "•",
        val quoteDepth: Int = 0,
    ) : MdBlock()

    /** Checkbox task item: `- [ ]` / `- [x]` (requirements §17 D). */
    data class TaskItem(
        val spans: List<MdSpan>,
        val depth: Int,
        val checked: Boolean,
        val quoteDepth: Int = 0,
    ) : MdBlock()

    data class NumberedItem(
        val spans: List<MdSpan>,
        val depth: Int,
        val number: Int,
        val quoteDepth: Int = 0,
    ) : MdBlock()

    data class CodeBlock(val language: String?, val code: String) : MdBlock()

    data class Table(
        val header: List<List<MdSpan>>,
        val alignments: List<TableAlign>,
        val rows: List<List<List<MdSpan>>>,
    ) : MdBlock()

    data class ThematicBreak(val quoteDepth: Int = 0) : MdBlock()

    /** Remote image — rendered as a compact placeholder (never fetched). */
    data class Image(val alt: String, val url: String) : MdBlock()
}
