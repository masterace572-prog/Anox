package com.anox.ai.core.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withAnnotation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.rememberTickHaptic
import com.anox.ai.core.designsystem.theme.AnoxFonts
import com.anox.ai.core.designsystem.theme.AnoxPalette
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxBorder
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.core.designsystem.tokens.AnoxTypeScale

/**
 * AI response renderer (PRD 9.2, DESIGN_SYSTEM §5): markdown straight on
 * the conversation background — no cards, no bubbles, no avatars.
 * Typography: Inter for prose, JetBrains Mono for code, consistent
 * paragraph rhythm and 20dp gutters.
 */
@Composable
fun MarkdownText(
    content: String,
    modifier: Modifier = Modifier,
    copyCode: Boolean = true,
    onLinkClick: ((String) -> Unit)? = null,
) {
    // Strip search-citation markers ([1], [2], …) first — the retrieved
    // sources themselves live in the collapsed Sources section, so the raw
    // markers are noise. A citation-only line becomes empty and the parser
    // skips it, which removes the stray-paragraph "big empty gap".
    val blocks = remember(content) {
        MarkdownParser.parse(CitationCleaner.clean(content))
            .filterNot { isBlankBlock(it) }
    }
    // Blank / citation-only content renders nothing at all — no empty
    // Column, no padding, no gap. Callers show their own waiting/error
    // state for empty messages.
    if (blocks.isEmpty()) return
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        blocks.forEach { block -> MarkdownBlock(block, copyCode, onLinkClick) }
    }
}

/** True for blocks that would render as blank space (defensive: the parser
 *  already skips empty lines, but a cleaned citation-only paragraph could
 *  still slip through with empty spans). */
private fun isBlankBlock(block: MdBlock): Boolean = when (block) {
    is MdBlock.Paragraph -> block.spans.all { it.text.isBlank() }
    is MdBlock.Heading -> block.spans.all { it.text.isBlank() }
    is MdBlock.BulletItem -> block.spans.all { it.text.isBlank() }
    is MdBlock.NumberedItem -> block.spans.all { it.text.isBlank() }
    is MdBlock.TaskItem -> block.spans.all { it.text.isBlank() }
    is MdBlock.CodeBlock -> block.code.isBlank()
    is MdBlock.Table -> block.header.all { cell -> cell.all { it.text.isBlank() } } &&
        block.rows.all { row -> row.all { cell -> cell.all { it.text.isBlank() } } }
    is MdBlock.ThematicBreak -> false
    is MdBlock.Image -> false
}

@Composable
private fun MarkdownBlock(
    block: MdBlock,
    copyCode: Boolean,
    onLinkClick: ((String) -> Unit)?,
) {
    when (block) {
        is MdBlock.Heading -> HeadingBlock(block)
        is MdBlock.Paragraph -> ParagraphBlock(block, onLinkClick)
        is MdBlock.BulletItem -> ListItemBlock(block, onLinkClick)
        is MdBlock.NumberedItem -> ListItemBlock(block, onLinkClick)
        is MdBlock.TaskItem -> TaskItemBlock(block, onLinkClick)
        is MdBlock.CodeBlock -> CodeBlockView(block, copyCode)
        is MdBlock.Table -> TableView(block)
        is MdBlock.ThematicBreak -> ThematicBreakView()
        is MdBlock.Image -> ImageBlock(block, onLinkClick)
    }
}

// -----------------------------------------------------------------------------

@Composable
private fun HeadingBlock(block: MdBlock.Heading) {
    val palette = LocalAnoxPalette.current
    val style = when (block.level) {
        1 -> AnoxTypography.titleLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 21.sp,
            lineHeight = 28.sp,
        )
        2 -> AnoxTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        else -> AnoxTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
    }
    // Vertical rhythm: a little more space above a heading than below it,
    // but tight enough that headings never read as a "blank area".
    Text(
        text = buildSpans(block.spans, palette.inkPrimary, style),
        style = style,
        color = palette.inkPrimary,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun ParagraphBlock(block: MdBlock.Paragraph, onLinkClick: ((String) -> Unit)?) {
    val palette = LocalAnoxPalette.current
    val base = AnoxTypography.bodyLarge
    val content = @Composable {
        InlineSpansText(
            spans = block.spans,
            baseColor = palette.inkPrimary,
            baseStyle = base,
            onLinkClick = onLinkClick,
        )
    }
    // Tight rhythm: 4dp top/bottom + 2dp column spacing ≈ 10dp between
    // paragraphs — clean like ChatGPT/Grok, without the old 26dp gaps.
    if (block.quoteDepth > 0) {
        QuoteRow(depth = block.quoteDepth) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { content() }
        }
    } else {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { content() }
    }
}

@Composable
private fun ListItemBlock(block: MdBlock, onLinkClick: ((String) -> Unit)?) {
    val palette = LocalAnoxPalette.current
    val base = AnoxTypography.bodyLarge

    val marker: String
    val spans: List<MdSpan>
    val depth: Int
    val quoteDepth: Int
    when (block) {
        is MdBlock.BulletItem -> {
            marker = if (block.marker in listOf("-", "*", "+")) "•" else block.marker
            spans = block.spans
            depth = block.depth
            quoteDepth = block.quoteDepth
        }
        is MdBlock.NumberedItem -> {
            marker = "${block.number}."
            spans = block.spans
            depth = block.depth
            quoteDepth = block.quoteDepth
        }
        else -> return
    }

    val row = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
        ) {
            Text(
                text = marker,
                style = base,
                color = palette.inkSecondary,
                modifier = Modifier.padding(
                    start = AnoxSpacing.sm + AnoxSpacing.md * depth.toFloat(),
                    end = AnoxSpacing.xs,
                ),
            )
            Box(Modifier.weight(1f)) {
                InlineSpansText(
                    spans = spans,
                    baseColor = palette.inkPrimary,
                    baseStyle = base,
                    onLinkClick = onLinkClick,
                )
            }
        }
    }

    if (quoteDepth > 0) QuoteRow(depth = quoteDepth) { row() } else row()
}

/**
 * Task list item (requirements §17 D): renders a real checkbox glyph
 * (☑/☐) instead of the raw `[x]` / `[ ]` marker text.
 */
@Composable
private fun TaskItemBlock(block: MdBlock.TaskItem, onLinkClick: ((String) -> Unit)?) {
    val palette = LocalAnoxPalette.current
    val base = AnoxTypography.bodyLarge
    val row = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
        ) {
            AnoxIcon(
                resId = if (block.checked) R.drawable.ic_check else R.drawable.ic_square,
                size = 16.dp,
                tint = if (block.checked) palette.inkPrimary else palette.inkTertiary,
                contentDescription = if (block.checked) "Checked" else "Unchecked",
                modifier = Modifier.padding(
                    start = AnoxSpacing.sm + AnoxSpacing.md * block.depth.toFloat(),
                    end = AnoxSpacing.xs,
                ),
            )
            Box(Modifier.weight(1f)) {
                InlineSpansText(
                    spans = block.spans,
                    baseColor = if (block.checked) palette.inkMuted else palette.inkPrimary,
                    baseStyle = base,
                    onLinkClick = onLinkClick,
                )
            }
        }
    }
    if (block.quoteDepth > 0) QuoteRow(depth = block.quoteDepth) { row() } else row()
}

/** Left hairline rail for block-quote depth (no background cards). The
 * rail stretches over the complete quoted block, not just its first line. */
@Composable
private fun QuoteRow(depth: Int, content: @Composable () -> Unit) {
    val palette = LocalAnoxPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = AnoxSpacing.sm * depth),
    ) {
        Box(
            Modifier
                .width(2.dp)
                .padding(vertical = 4.dp)
                .fillMaxHeight()
                .background(palette.inkMuted),
        )
        Box(Modifier.padding(start = 10.dp)) {
            content()
        }
    }
}

@Composable
private fun ThematicBreakView() {
    val palette = LocalAnoxPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .height(1.dp)
            .background(palette.border),
    )
}

@Composable
private fun ImageBlock(block: MdBlock.Image, onLinkClick: ((String) -> Unit)?) {
    val palette = LocalAnoxPalette.current
    val click = rememberUpdatedState(onLinkClick)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(vertical = AnoxSpacing.xs)
            .then(
                if (block.url.startsWith("http")) {
                    Modifier.clickable { click.value?.invoke(block.url) }
                } else {
                    Modifier
                },
            ),
    ) {
        AnoxIcon(R.drawable.ic_file, Modifier.size(16.dp), tint = palette.inkMuted)
        Column(Modifier.padding(start = 8.dp)) {
            Text(
                block.alt.ifBlank { "Image" },
                style = AnoxTypography.labelMedium,
                color = palette.inkSecondary,
            )
            if (block.url.isNotEmpty()) {
                Text(
                    block.url,
                    style = AnoxTypography.labelSmall,
                    color = palette.inkMuted,
                    textDecoration = TextDecoration.Underline,
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Tables
// -----------------------------------------------------------------------------

@Composable
private fun TableView(block: MdBlock.Table) {
    val palette = LocalAnoxPalette.current
    val cellStyle = AnoxTypography.labelMedium.copy(lineHeight = 18.sp)

    Column(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            block.header.forEach { cell ->
                Text(
                    text = buildSpans(cell, palette.inkPrimary, cellStyle),
                    style = cellStyle,
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 96.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
        TableRule()
        block.rows.forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { cell ->
                    Text(
                        text = buildSpans(cell, palette.inkSecondary, cellStyle),
                        style = cellStyle,
                        color = palette.inkSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 96.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
            TableRule()
        }
    }
}

@Composable
private fun TableRule() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalAnoxPalette.current.border),
    )
}

// -----------------------------------------------------------------------------
// Code blocks
// -----------------------------------------------------------------------------

@Composable
private fun CodeBlockView(block: MdBlock.CodeBlock, copyCode: Boolean) {
    val palette = LocalAnoxPalette.current
    val clipboard = LocalClipboardManager.current
    val tick = rememberTickHaptic()
    var copied by remember { mutableStateOf(false) }
    // Revert "Copied" after a beat so the feedback reads as a receipt,
    // not a permanent state (the old code never reset it).
    LaunchedEffect(copied) {
        if (copied) {
            delay(1_600)
            copied = false
        }
    }
    val shape = RoundedCornerShape(AnoxShape.radiusXs)
    val mono = AnoxTypography.labelLarge

    val codeAnnotated = remember(block.code, block.language, palette) {
        buildTokenizedAnnotatedString(block, palette)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(shape)
            .background(palette.surfaceElevated)
            .border(AnoxBorder.thin, palette.border, shape),
    ) {
        if (block.language != null || copyCode) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = block.language ?: "code",
                    style = AnoxTypography.labelSmall,
                    color = palette.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                if (copyCode) {
                    val source = rememberUpdatedState(block.code)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(AnoxShape.radiusXs))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    tick()
                                    clipboard.setText(AnnotatedString(source.value))
                                    copied = true
                                },
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        AnoxIcon(
                            resId = if (copied) R.drawable.ic_check else R.drawable.ic_copy,
                            size = 14.dp,
                            tint = if (copied) palette.inkPrimary else palette.inkSecondary,
                            contentDescription = "Copy code",
                        )
                        Text(
                            text = if (copied) "Copied" else "Copy",
                            style = AnoxTypography.labelSmall,
                            color = palette.inkSecondary,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = codeAnnotated,
                style = mono,
                color = palette.inkPrimary,
                softWrap = false,
            )
        }
    }
}

private fun buildTokenizedAnnotatedString(
    block: MdBlock.CodeBlock,
    palette: AnoxPalette,
): AnnotatedString = buildAnnotatedString {
    val lines = CodeTokenizer.tokenize(block.code, block.language)
    lines.forEachIndexed { index, tokens ->
        if (index > 0) append('\n')
        tokens.forEach { token ->
            val style = when (token.kind) {
                CodeTokenizer.TokenKind.PLAIN ->
                    SpanStyle(color = palette.inkPrimary)
                CodeTokenizer.TokenKind.KEYWORD ->
                    SpanStyle(color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                CodeTokenizer.TokenKind.FUNCTION ->
                    SpanStyle(color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                CodeTokenizer.TokenKind.STRING ->
                    SpanStyle(color = palette.inkSecondary)
                CodeTokenizer.TokenKind.NUMBER ->
                    SpanStyle(color = palette.inkSecondary)
                CodeTokenizer.TokenKind.COMMENT ->
                    SpanStyle(color = palette.inkMuted, fontStyle = FontStyle.Italic)
            }
            withStyle(style) { append(token.text) }
        }
    }
}

// -----------------------------------------------------------------------------
// Inline spans
// -----------------------------------------------------------------------------

/**
 * Builds the annotated string for inline spans using the live palette —
 * code spans switch to JetBrains Mono on a matte chip; links underline.
 */
@Composable
fun buildSpans(
    spans: List<MdSpan>,
    baseColor: Color,
    baseStyle: androidx.compose.ui.text.TextStyle,
): AnnotatedString {
    val palette = LocalAnoxPalette.current
    return buildAnnotatedString {
        spans.forEach { span ->
            val style = SpanStyle(
                color = if (span.code || span.link != null) palette.inkPrimary else baseColor,
                fontWeight = if (span.bold) FontWeight.SemiBold else null,
                fontStyle = if (span.italic) FontStyle.Italic else null,
                textDecoration = when {
                    span.link != null -> TextDecoration.Underline
                    span.strike -> TextDecoration.LineThrough
                    else -> null
                },
                fontFamily = if (span.code) AnoxFonts.Mono else null,
                fontSize = if (span.code) AnoxTypeScale.code else TextUnit.Unspecified,
                background = if (span.code) palette.surfaceElevated else Color.Unspecified,
            )
            withStyle(style) { append(span.text) }
        }
    }
}

/**
 * Renders inline spans as a single flowing text. Link spans carry a
 * string annotation so the whole paragraph wraps and selects as one
 * paragraph (like ChatGPT/Grok) instead of breaking into per-span boxes
 * with artificial gaps between them.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalTextApi::class)
@Composable
private fun InlineSpansText(
    spans: List<MdSpan>,
    baseColor: Color,
    baseStyle: androidx.compose.ui.text.TextStyle,
    onLinkClick: ((String) -> Unit)?,
) {
    val palette = LocalAnoxPalette.current
    val annotated = remember(spans, baseColor, palette) {
        buildClickableAnnotatedString(spans, baseColor, palette)
    }
    val hasLink = spans.any { it.link != null }
    if (hasLink && onLinkClick != null) {
        ClickableText(
            text = annotated,
            style = baseStyle.copy(color = baseColor),
            onClick = { offset ->
                annotated
                    .getStringAnnotations(LINK_ANNOTATION, offset, offset)
                    .firstOrNull()
                    ?.item
                    ?.let(onLinkClick)
            },
        )
    } else {
        Text(
            text = annotated,
            style = baseStyle.copy(color = baseColor),
        )
    }
}

private const val LINK_ANNOTATION = "anox_link"

@OptIn(ExperimentalTextApi::class)
private fun buildClickableAnnotatedString(
    spans: List<MdSpan>,
    baseColor: Color,
    palette: AnoxPalette,
): AnnotatedString = buildAnnotatedString {
    spans.forEach { span ->
        val style = SpanStyle(
            color = if (span.code || span.link != null) palette.inkPrimary else baseColor,
            fontWeight = if (span.bold) FontWeight.SemiBold else null,
            fontStyle = if (span.italic) FontStyle.Italic else null,
            textDecoration = when {
                span.link != null -> TextDecoration.Underline
                span.strike -> TextDecoration.LineThrough
                else -> null
            },
            fontFamily = if (span.code) AnoxFonts.Mono else null,
            fontSize = if (span.code) AnoxTypeScale.code else TextUnit.Unspecified,
            background = if (span.code) palette.surfaceElevated else Color.Unspecified,
        )
        if (span.link != null) {
            withAnnotation(LINK_ANNOTATION, span.link) {
                withStyle(style) { append(span.text) }
            }
        } else {
            withStyle(style) { append(span.text) }
        }
    }
}
