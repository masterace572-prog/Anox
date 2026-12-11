package com.anox.ai.core.markdown

/**
 * Small, dependency-free markdown parser covering the subset Anox needs
 * for AI responses (PRD 9.2): headings, paragraphs, bold/italic/strike/
 * inline code/links, bullet and ordered lists (2-level), fenced code
 * blocks with language tags, pipe tables with alignment, block quotes and
 * thematic breaks.
 *
 * Deliberately conservative: unknown constructs fall back to plain text so
 * streaming partial documents never crash rendering.
 */
object MarkdownParser {

    fun parse(markdown: String): List<MdBlock> {
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val blocks = mutableListOf<MdBlock>()
        var i = 0

        while (i < lines.size) {
            val line = lines[i]

            // Fenced code block ------------------------------------------------
            val fence = FENCE_REGEX.find(line.trim())
            if (fence != null) {
                val lang = fence.groupValues[1].trim().ifBlank { null }
                val code = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    if (code.isNotEmpty()) code.append('\n')
                    code.append(lines[i])
                    i++
                }
                i++ // closing fence (or EOF)
                blocks += MdBlock.CodeBlock(lang, code.toString())
                continue
            }

            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // Thematic break ---------------------------------------------------
            if (HR_REGEX.matches(trimmed)) {
                blocks += MdBlock.ThematicBreak()
                i++
                continue
            }

            // Heading ----------------------------------------------------------
            val heading = HEADING_REGEX.find(line)
            if (heading != null) {
                val level = heading.groupValues[1].length.coerceIn(1, 6)
                val text = heading.groupValues[2].trim()
                blocks += MdBlock.Heading(level, parseInline(text))
                i++
                continue
            }

            // Block quote ------------------------------------------------------
            if (trimmed.startsWith(">")) {
                val quoteLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quoteLines += lines[i].trim().removePrefix(">").trim()
                    i++
                }
                blocks += parseQuote(quoteLines)
                continue
            }

            // Table ------------------------------------------------------------
            if (trimmed.contains('|') && i + 1 < lines.size &&
                TABLE_SEP_REGEX.matches(lines[i + 1].trim())
            ) {
                val headerCells = splitRow(trimmed)
                val alignments = splitRow(lines[i + 1].trim()).map { cell ->
                    val c = cell.trim()
                    when {
                        c.startsWith(":") && c.endsWith(":") -> TableAlign.CENTER
                        c.endsWith(":") -> TableAlign.RIGHT
                        c.startsWith(":") -> TableAlign.LEFT
                        else -> TableAlign.LEFT
                    }
                }
                i += 2
                val rows = mutableListOf<List<List<MdSpan>>>()
                while (i < lines.size && lines[i].trim().contains('|') &&
                    lines[i].trim().isNotEmpty()
                ) {
                    rows += splitRow(lines[i].trim()).map { parseInline(it) }
                    i++
                }
                blocks += MdBlock.Table(
                    header = headerCells.map { parseInline(it) },
                    alignments = alignments,
                    rows = rows,
                )
                continue
            }

            // Lists ------------------------------------------------------------
            val bullet = BULLET_REGEX.find(line)
            val ordered = ORDERED_REGEX.find(line)
            if (bullet != null || ordered != null) {
                val listLines = mutableListOf<String>()
                while (i < lines.size &&
                    (isBulletLine(lines[i]) || ORDERED_REGEX.find(lines[i]) != null)
                ) {
                    listLines += lines[i]
                    i++
                }
                blocks += parseList(listLines)
                continue
            }

            // Paragraph (until blank line or a new block construct) -------------
            val paragraph = StringBuilder(trimmed)
            i++
            while (i < lines.size) {
                val next = lines[i]
                val nextTrimmed = next.trim()
                if (nextTrimmed.isEmpty() ||
                    HEADING_REGEX.find(next) != null ||
                    FENCE_REGEX.find(nextTrimmed) != null ||
                    HR_REGEX.matches(nextTrimmed) ||
                    nextTrimmed.startsWith(">") ||
                    isBulletLine(next) ||
                    ORDERED_REGEX.find(next) != null
                ) {
                    break
                }
                paragraph.append(' ').append(nextTrimmed)
                i++
            }
            blocks += MdBlock.Paragraph(parseInline(paragraph.toString()))
        }

        return blocks
    }

    // -------------------------------------------------------------------------

    private fun parseQuote(quoteLines: List<String>): List<MdBlock> {
        // Re-parse the quoted content as markdown and stamp quoteDepth.
        val inner = parse(quoteLines.joinToString("\n"))
        return inner.map { block ->
            when (block) {
                is MdBlock.Paragraph -> block.copy(quoteDepth = block.quoteDepth + 1)
                is MdBlock.BulletItem -> block.copy(quoteDepth = block.quoteDepth + 1)
                is MdBlock.NumberedItem -> block.copy(quoteDepth = block.quoteDepth + 1)
                is MdBlock.ThematicBreak -> block.copy(quoteDepth = block.quoteDepth + 1)
                else -> block
            }
        }
    }

    private fun parseList(listLines: List<String>): List<MdBlock> {
        val items = mutableListOf<MdBlock>()
        for (line in listLines) {
            val indent = line.length - line.trimStart().length
            val depth = if (indent >= 2) 1 else 0
            val ordered = ORDERED_REGEX.find(line)
            if (ordered != null) {
                val number = ordered.groupValues[1].toIntOrNull() ?: 1
                val text = ordered.groupValues[2].trim()
                items += MdBlock.NumberedItem(parseInline(text), depth, number)
                continue
            }
            // Task list item: - [ ] / - [x] (requirements §17 D).
            val task = TASK_REGEX.find(line)
            if (task != null) {
                val checked = task.groupValues[1].equals("x", ignoreCase = true)
                val text = task.groupValues[2].trim()
                items += MdBlock.TaskItem(parseInline(text), depth, checked)
                continue
            }
            val bullet = BULLET_REGEX.find(line) ?: continue
            val marker = bullet.groupValues[1]
            val text = bullet.groupValues[2].trim()
            items += MdBlock.BulletItem(parseInline(text), depth, marker)
        }
        return items
    }

    private fun splitRow(row: String): List<String> {
        var r = row.trim()
        if (r.startsWith("|")) r = r.removePrefix("|")
        if (r.endsWith("|")) r = r.removeSuffix("|")
        return r.split("|").map { it.trim() }
    }

    // ---------------------------------------------------------------------
    // Inline parsing
    // ---------------------------------------------------------------------

    fun parseInline(text: String): List<MdSpan> {
        val spans = mutableListOf<MdSpan>()
        val sb = StringBuilder()
        var bold = false
        var italic = false
        var strike = false
        var i = 0

        fun flush() {
            if (sb.isNotEmpty()) {
                spans += MdSpan(sb.toString(), bold, italic, strike)
                sb.setLength(0)
            }
        }

        while (i < text.length) {
            val c = text[i]

            // Backslash escape
            if (c == '\\' && i + 1 < text.length) {
                sb.append(text[i + 1])
                i += 2
                continue
            }

            // Inline code
            if (c == '`') {
                val end = text.indexOf('`', i + 1)
                if (end > i) {
                    flush()
                    val codeText = text.substring(i + 1, end)
                    if (codeText.isNotEmpty()) {
                        spans += MdSpan(codeText, code = true)
                    }
                    i = end + 1
                    continue
                }
            }

            // Bold ** or __
            if (text.startsWith("**", i) || text.startsWith("__", i)) {
                flush()
                val marker = text.substring(i, i + 2)
                val end = text.indexOf(marker, i + 2)
                if (end > i) {
                    spans += MdSpan(
                        text.substring(i + 2, end),
                        bold = true,
                        italic = italic,
                        strike = strike,
                    )
                    i = end + 2
                    continue
                }
            }

            // Strike ~~
            if (text.startsWith("~~", i)) {
                flush()
                val end = text.indexOf("~~", i + 2)
                if (end > i) {
                    spans += MdSpan(
                        text.substring(i + 2, end),
                        bold = bold,
                        italic = italic,
                        strike = true,
                    )
                    i = end + 2
                    continue
                }
            }

            // Italic * or _
            if (c == '*' || c == '_') {
                val end = text.indexOf(c, i + 1)
                if (end > i + 1 && (end + 1 >= text.length || text[end + 1] != c)) {
                    flush()
                    spans += MdSpan(
                        text.substring(i + 1, end),
                        bold = bold,
                        italic = true,
                        strike = strike,
                    )
                    i = end + 1
                    continue
                }
            }

            // Link [text](url)
            if (c == '[') {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket > i && closeBracket + 1 < text.length &&
                    text[closeBracket + 1] == '('
                ) {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen > closeBracket) {
                        flush()
                        val label = text.substring(i + 1, closeBracket)
                        val url = text.substring(closeBracket + 2, closeParen)
                        spans += MdSpan(
                            label,
                            bold = bold,
                            italic = italic,
                            strike = strike,
                            link = url,
                        )
                        i = closeParen + 1
                        continue
                    }
                }
            }

            sb.append(c)
            i++
        }
        flush()
        return spans
    }

    private val FENCE_REGEX = Regex("^```([A-Za-z0-9+#\\-]*)\\s*$")
    private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.*)$")
    private val HR_REGEX = Regex("^(-{3,}|\\*{3,}|_{3,})$")
    private val BULLET_REGEX = Regex("^\\s*([-*+])\\s+(.*)$")
    private val TASK_REGEX = Regex("^\\s*[-*+]\\s+\\[([ xX])\\]\\s+(.*)$")
    private val ORDERED_REGEX = Regex("^\\s*(\\d+)[.)]\\s+(.*)$")
    private val TABLE_SEP_REGEX = Regex("^\\|?\\s*:?-{1,}:?\\s*(\\|\\s*:?-{1,}:?\\s*)*\\|?$")

    /** True when the line starts a bullet (including task items). */
    private fun isBulletLine(line: String): Boolean =
        BULLET_REGEX.find(line) != null || TASK_REGEX.find(line) != null
}
