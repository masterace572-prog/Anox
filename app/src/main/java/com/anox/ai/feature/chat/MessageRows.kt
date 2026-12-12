package com.anox.ai.feature.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.animation.LocalMotionSettings
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.ErrorStateCompact
import com.anox.ai.core.designsystem.components.WaitingIndicator
import com.anox.ai.core.designsystem.components.rememberTickHaptic
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.core.markdown.MarkdownText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private sealed interface ListRow {
    /**
     * [topPadding] is the gap between this row and the row directly
     * below it (the newer neighbour): 6dp inside a same-role group,
     * 16dp at group/day boundaries, 16dp under the waiting row.
     */
    data class Message(val message: UiMessage, val topPadding: Dp) : ListRow
    /** Day pill: [topPadding] is the gap below it (newer side, 10dp). */
    data class Day(val epochDay: Long, val topPadding: Dp) : ListRow
    data object Waiting : ListRow
}

/** Calendar day (epoch-day) of a message timestamp, system time zone. */
private fun dayEpoch(createdAt: Long): Long =
    Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

/**
 * Conversation list (PRD 9): reversed LazyColumn so the newest content is
 * pinned to the bottom while streaming; user messages are compact matte
 * bubbles on the right, AI responses sit directly on the background with
 * markdown typography and a quiet action row. Rows are grouped (consecutive
 * same-role messages tighten to 6dp) with locale-aware day dividers, and
 * the first row starts below the floating header.
 */
@Composable
fun MessageList(
    state: ChatUiState,
    listState: LazyListState,
    onRegenerate: () -> Unit,
    onRetry: () -> Unit,
    onOpenAttachment: (EngineAttachment) -> Unit,
    onSpeak: ((String, String) -> Unit)? = null,
    onStopSpeak: () -> Unit = {},
    speakingId: String? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAnoxPalette.current
    val rows = remember(state.messages, state.generation) {
        val gapTight = 6.dp
        val gapNormal = 16.dp
        val gapPillBelow = 10.dp
        buildList {
            if (state.generation == GenerationState.WAITING) add(ListRow.Waiting)
            // Walking newest → oldest; `below*` describes the row added
            // last (the visually newer neighbour of the next message).
            var belowIsMessage = false
            var belowDay: Long? = null
            var belowRole: ChatRole? = null
            state.messages.asReversed().forEach { m ->
                val day = if (m.createdAt > 0) dayEpoch(m.createdAt) else null
                // Day change: insert the pill announcing the newer day
                // (the messages below the pill) between the two days.
                // Local copy keeps the smart cast legal (captured var).
                val newerDay = belowDay
                if (belowIsMessage && day != null && newerDay != null && day != newerDay) {
                    add(ListRow.Day(epochDay = newerDay, topPadding = gapPillBelow))
                    belowIsMessage = false
                    belowDay = null
                }
                val topPadding = if (
                    belowIsMessage && belowRole == m.role &&
                    day != null && day == belowDay
                ) {
                    gapTight
                } else {
                    gapNormal
                }
                add(ListRow.Message(m, topPadding))
                belowIsMessage = true
                belowDay = day
                belowRole = m.role
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = AnoxSpacing.messageGutter,
            end = AnoxSpacing.messageGutter,
            // Content begins under the floating header (56dp) plus a
            // small breathing gap; afterwards it scrolls underneath.
            top = ChatHeaderHeight + 8.dp,
            bottom = 8.dp,
        ),
        // No Arrangement.spacedBy: gaps are per-row (tight groups vs.
        // day boundaries) and carried by each row's topPadding.
        reverseLayout = true,
    ) {
        items(
            items = rows,
            key = {
                when (it) {
                    is ListRow.Message -> it.message.id
                    is ListRow.Day -> "day_${it.epochDay}"
                    ListRow.Waiting -> "__waiting__"
                }
            },
            contentType = {
                when (it) {
                    is ListRow.Message -> "message"
                    is ListRow.Day -> "day"
                    ListRow.Waiting -> "waiting"
                }
            },
        ) { row ->
            when (row) {
                ListRow.Waiting -> {
                    // Fade only — scaling the waiting row shifts the whole
                    // list and reads as a jump while the user is watching.
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(AnoxMotion.conversationChange)),
                    ) { WaitingIndicator() }
                }
                is ListRow.Day -> DayRow(
                    epochDay = row.epochDay,
                    topPadding = row.topPadding,
                )
                is ListRow.Message -> Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = row.topPadding),
                ) {
                    MessageRow(
                        message = row.message,
                        isLastAssistant = row.message.id == state.messages
                            .lastOrNull { m -> m.role == ChatRole.ASSISTANT }?.id,
                        onRegenerate = onRegenerate,
                        onRetry = onRetry,
                        onOpenAttachment = onOpenAttachment,
                        onSpeak = onSpeak,
                        onStopSpeak = onStopSpeak,
                        speakingId = speakingId,
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------

/**
 * Centered day pill between calendar days ("Today" / "Yesterday" /
 * locale-formatted date). Solid surface — no translucency, no lines —
 * so it stays legible while scrolling under the floating header.
 */
@Composable
private fun DayRow(epochDay: Long, topPadding: Dp) {
    val palette = LocalAnoxPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = topPadding),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(AnoxShape.radiusSm))
                .background(palette.surfaceContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = dayLabel(epochDay),
                style = AnoxTypography.labelSmall,
                color = palette.inkMuted,
            )
        }
    }
}

@Composable
private fun dayLabel(epochDay: Long): String {
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    return when (epochDay) {
        todayEpoch -> stringResource(R.string.day_today)
        todayEpoch - 1 -> stringResource(R.string.day_yesterday)
        else -> remember(epochDay) {
            LocalDate.ofEpochDay(epochDay).format(
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM),
            )
        }
    }
}

// -----------------------------------------------------------------------------

@Composable
private fun MessageRow(
    message: UiMessage,
    isLastAssistant: Boolean,
    onRegenerate: () -> Unit,
    onRetry: () -> Unit,
    onOpenAttachment: (EngineAttachment) -> Unit,
    onSpeak: ((String, String) -> Unit)? = null,
    onStopSpeak: () -> Unit = {},
    speakingId: String? = null,
) {
    when (message.role) {
        ChatRole.USER -> UserBubble(message, onOpenAttachment)
        ChatRole.ASSISTANT -> AssistantBlock(
            message, isLastAssistant, onRegenerate, onRetry,
            onSpeak, onStopSpeak, speakingId,
        )
    }
}

@Composable
private fun UserBubble(
    message: UiMessage,
    onOpenAttachment: (EngineAttachment) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
    ) {
        if (message.attachments.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                message.attachments.forEach { attachment ->
                    AttachmentChipStatic(attachment, onOpenAttachment)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        // Skip the bubble entirely for a blank user message (e.g. an
        // attachment-only send) so no empty pill is left behind.
        if (message.content.isNotBlank()) {
            Box(
                Modifier
                    .widthIn(max = 320.dp)
                    .clip(RoundedCornerShape(AnoxShape.userBubble))
                    .background(palette.userMessage)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                // Long-press selects the text (copy comes from the
                // selection toolbar — standard top-app behaviour).
                SelectionContainer {
                    Text(
                        text = message.content,
                        style = AnoxTypography.bodyMedium,
                        color = palette.inkPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentChipStatic(
    attachment: EngineAttachment,
    onOpenAttachment: (EngineAttachment) -> Unit,
) {
    val palette = LocalAnoxPalette.current
    Row(
        Modifier
            .clip(RoundedCornerShape(AnoxShape.radiusXs))
            .background(palette.surfaceContainer)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = attachment.uri != null,
                onClick = { onOpenAttachment(attachment) },
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnoxIcon(R.drawable.ic_file, size = 14.dp, tint = palette.inkMuted)
        Text(
            text = attachment.name,
            style = AnoxTypography.labelSmall,
            color = palette.inkSecondary,
            maxLines = 1,
        )
        if (attachment.sizeLabel.isNotEmpty()) {
            Text(
                text = attachment.sizeLabel,
                style = AnoxTypography.labelSmall,
                color = palette.inkMuted,
            )
        }
    }
}

// -----------------------------------------------------------------------------

@Composable
private fun AssistantBlock(
    message: UiMessage,
    isLastAssistant: Boolean,
    onRegenerate: () -> Unit,
    onRetry: () -> Unit,
    onSpeak: ((String, String) -> Unit)? = null,
    onStopSpeak: () -> Unit = {},
    speakingId: String? = null,
) {
    // Cleaned content decides what is actually visible: a message that is
    // only citation markers ("[1]") cleans to blank and must render as
    // nothing (or the waiting indicator while streaming) — never as an
    // empty paragraph with padding, which is the "big empty gap" bug.
    val displayContent = remember(message.content) {
        com.anox.ai.core.markdown.CitationCleaner.clean(message.content)
    }
    val hasContent = displayContent.isNotBlank()
    val showError = message.status == MessageStatus.INTERRUPTED ||
        (message.status == MessageStatus.FAILED && message.errorKind != null)

    Column(Modifier.fillMaxWidth()) {
        if (!hasContent && message.status == MessageStatus.STREAMING) {
            WaitingIndicator()
        } else if (hasContent) {
            val linkContext = androidx.compose.ui.platform.LocalContext.current
            val clipboard = LocalClipboardManager.current
            // SelectionContainer: long-press selects assistant text for
            // copy (the action row now only sits under the newest reply).
            // Link taps inside still work — ClickableText keeps its own
            // pointer handling within the selection host.
            SelectionContainer {
                MarkdownText(
                    content = displayContent,
                    copyCode = true,
                    onLinkClick = { url ->
                        val opened = runCatching {
                            linkContext.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(url),
                                ),
                            )
                        }.isSuccess
                        // No browser available: copy the link instead of
                        // failing silently, so the tap still does
                        // something useful.
                        if (!opened) clipboard.setText(AnnotatedString(url))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (message.status == MessageStatus.STREAMING) {
                StreamingCaret()
            }
        }
        // !hasContent + COMPLETE renders nothing here — no empty text,
        // no spacer, no gap. Sources/errors below still show on their own.

        if (message.status == MessageStatus.INTERRUPTED) {
            if (hasContent) Spacer(Modifier.height(8.dp))
            ErrorStateCompact(
                kind = com.anox.ai.core.designsystem.components.AnoxErrorKind.INTERRUPTED,
                actionLabel = androidx.compose.ui.res.stringResource(R.string.action_retry),
                onAction = onRetry,
            )
        }

        if (message.status == MessageStatus.FAILED && message.errorKind != null) {
            if (hasContent) Spacer(Modifier.height(8.dp))
            ErrorStateCompact(
                kind = message.errorKind,
                actionLabel = null,
                onAction = null,
            )
        }

        // Action row only under the newest reply — older messages stay
        // clean (copy/share there comes from text selection instead).
        if (message.status == MessageStatus.COMPLETE && hasContent && isLastAssistant) {
            Spacer(Modifier.height(4.dp))
            MessageActions(
                content = message.content,
                isLastAssistant = isLastAssistant,
                onRegenerate = onRegenerate,
                onSpeak = onSpeak,
                onStopSpeak = onStopSpeak,
                isSpeaking = speakingId == message.id,
            )
        }

        if (message.sources.isNotEmpty()) {
            if (hasContent || showError) Spacer(Modifier.height(8.dp))
            SourcesSection(message.sources)
        }
    }
}

@Composable
private fun StreamingCaret() {
    val palette = LocalAnoxPalette.current
    val motion = LocalMotionSettings.current.animationsEnabled
    val transition = rememberInfiniteTransition(label = "caret")
    val alpha by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "caretAlpha",
    )
    Text(
        text = "▍",
        style = AnoxTypography.bodyLarge,
        color = palette.inkPrimary,
        modifier = Modifier
            .padding(top = 2.dp)
            // Reduced motion: solid caret (alpha forced to 1).
            .graphicsLayer { this.alpha = if (motion) alpha else 1f },
    )
}

// -----------------------------------------------------------------------------

@Composable
private fun MessageActions(
    content: String,
    isLastAssistant: Boolean,
    onRegenerate: () -> Unit,
    onSpeak: ((String, String) -> Unit)? = null,
    onStopSpeak: () -> Unit = {},
    isSpeaking: Boolean = false,
) {
    val palette = LocalAnoxPalette.current
    val clipboard = LocalClipboardManager.current
    val tick = rememberTickHaptic()
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ActionButton(
            icon = R.drawable.ic_copy,
            description = "Copy response",
            onClick = {
                tick()
                clipboard.setText(AnnotatedString(content))
            },
        )
        if (isLastAssistant) {
            ActionButton(
                icon = R.drawable.ic_refresh,
                description = "Regenerate response",
                onClick = {
                    tick()
                    onRegenerate()
                },
            )
        }
        val context = LocalContext.current
        ActionButton(
            icon = R.drawable.ic_share,
            description = "Share response",
            onClick = {
                tick()
                shareText(context, content)
            },
        )
        ActionButton(
            icon = if (isSpeaking) R.drawable.ic_volume_off else R.drawable.ic_volume,
            description = if (isSpeaking) "Stop reading" else "Read response aloud",
            onClick = {
                tick()
                if (isSpeaking) onStopSpeak()
                else onSpeak?.invoke(content, content)
            },
        )
        Box {
            ActionButton(
                icon = R.drawable.ic_more_horizontal,
                description = "More options",
                onClick = { menuOpen = true },
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = palette.surface,
                shape = RoundedCornerShape(AnoxShape.radiusSm),
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "Delete from here",
                            style = AnoxTypography.titleSmall,
                            color = palette.inkPrimary,
                        )
                    },
                    leadingIcon = {
                        AnoxIcon(R.drawable.ic_trash, size = 18.dp, tint = palette.inkSecondary)
                    },
                    onClick = {
                        menuOpen = false
                        // M1 preview: destructive list edits arrive with M2
                        // persistence; keep the affordance honest and inert.
                    },
                )
            }
        }
    }
}

/**
 * Icon-only message action (M1.2): compact 40dp matte target, 18dp glyph,
 * no visible label. The content description carries the action name for
 * TalkBack and long-press tooltips.
 */
@Composable
private fun ActionButton(
    icon: Int,
    description: String,
    onClick: () -> Unit,
) {
    val palette = LocalAnoxPalette.current
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(AnoxShape.radiusXs))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnoxIcon(icon, size = 18.dp, tint = palette.inkMuted, contentDescription = description)
    }
}

private fun shareText(context: android.content.Context, content: String) {
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, content)
    }
    runCatching {
        context.startActivity(android.content.Intent.createChooser(intent, null))
    }
}
