package com.anox.ai.core.markdown

/**
 * Removes search-citation markers (`[1]`, `[2]`, `[1][2]`, `[1, 2]`) from
 * AI markdown before rendering.
 *
 * Why this exists: when web search is on, the model often appends citation
 * markers that refer to the retrieved sources. The app already shows those
 * sources in a dedicated (collapsed) Sources section, so the raw `[1]`
 * tokens are pure noise in the chat — and when a marker lands alone on its
 * own line it renders as a stray paragraph with large vertical padding,
 * which reads as a "big empty gap" in the conversation.
 *
 * Rules (deliberately conservative so real text is never damaged):
 * - Only `[n]` where n is 1–2 digits (citations are small indices; this
 *   avoids eating things like `[100]` or `[2024]` in normal prose).
 * - Never touches fenced code blocks (``` … ```) or inline code (`…`).
 * - Never touches markdown links `[text](url)` (label is not digits-only),
 *   task markers `[ ]` / `[x]`, or any other bracketed text.
 * - Citation-only lines become empty lines, which the parser skips — so
 *   no empty paragraph (and no gap) is ever produced.
 *
 * Pure Kotlin — no Android dependencies — so it is unit-testable on the JVM.
 */
object CitationCleaner {

    // [1], [12], [1, 2], [1,2] — 1–2 digits per index.
    private val CITATION = Regex("""\[\s*\d{1,2}(?:\s*,\s*\d{1,2})*\s*\]""")

    // Space(s) immediately before sentence punctuation left behind after a
    // citation is removed, e.g. "text [1]." -> "text ."
    private val SPACE_BEFORE_PUNCT = Regex("""\s+([.,!?;:)])""")

    fun clean(markdown: String): String {
        if (markdown.isEmpty()) return markdown
        if (!CITATION.containsMatchIn(markdown)) return markdown

        val lines = markdown.split("\n")
        val out = StringBuilder(markdown.length)
        var inFence = false

        lines.forEachIndexed { index, line ->
            if (index > 0) out.append('\n')
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                inFence = !inFence
                out.append(line)
                return@forEachIndexed
            }
            if (inFence) {
                out.append(line)
                return@forEachIndexed
            }
            out.append(cleanLine(line))
        }
        return out.toString()
    }

    /**
     * Cleans one line, preserving inline-code segments (between backticks)
     * and the line's leading indentation (list depth depends on it).
     */
    private fun cleanLine(line: String): String {
        if (!CITATION.containsMatchIn(line)) return line

        // Split on backticks: odd-indexed parts are inline code — keep verbatim.
        val parts = line.split("`")
        val cleaned = parts.mapIndexed { index, part ->
            if (index % 2 == 1) part else cleanSegment(part, isLast = index == parts.lastIndex)
        }
        return cleaned.joinToString("`")
    }

    private fun cleanSegment(segment: String, isLast: Boolean): String {
        if (!CITATION.containsMatchIn(segment)) return segment

        // Preserve leading indentation (nested lists use 2-space steps).
        // For segments after inline code this is the separator space, which
        // must also survive — it is re-attached below.
        val leading = segment.takeWhile { it == ' ' || it == '\t' }
        val rest = segment.removePrefix(leading)

        var cleaned = CITATION.replace(rest, "")
        cleaned = SPACE_BEFORE_PUNCT.replace(cleaned, "$1")
        // Collapse the double space a removed mid-sentence citation leaves
        // ("a [1] b" -> "a  b" -> "a b"). Leading indent already stripped.
        cleaned = cleaned.replace(Regex(" {2,}"), " ")
        // A citation at the very start leaves a leading space ("[1] Hi").
        cleaned = cleaned.trimStart(' ')
        // A trailing citation leaves a trailing space ("Hi [1]") — but only
        // at the end of the line; a segment before inline code keeps its
        // separator space ("a [1] `code`" -> "a `code`").
        if (isLast) cleaned = cleaned.trimEnd()

        return leading + cleaned
    }
}
