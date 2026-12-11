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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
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

private sealed interface ListRow {
    data class Message(val message: UiMessage) : ListRow
    data object Waiting : ListRow
}

/**
 * Conversation list (PRD 9): reversed LazyColumn so the newest content is
 * pinned to the bottom while streaming; user messages are compact matte
 * bubbles on the right, AI responses sit directly on the background with
 * markdown typography and a quiet action row. Smooth entrance animations
 * on each row; reduced-motion falls back to instant appearance.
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
        buildList {
            if (state.generation == GenerationState.WAITING) add(ListRow.Waiting)
            state.messages.asReversed().forEach { add(ListRow.Message(it)) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = AnoxSpacing.messageGutter,
            end = AnoxSpacing.messageGutter,
            top = AnoxSpacing.sm,
            bottom = AnoxSpacing.sm,
        ),
        verticalArrangement = Arrangement.spacedBy(AnoxSpacing.md),
        reverseLayout = true,
    ) {
        items(
            items = rows,
            key = {
                when (it) {
                    is ListRow.Message -> it.message.id
                    ListRow.Waiting -> "__waiting__"
                }
            },
            contentType = {
                when (it) {
                    is ListRow.Message -> "message"
                    ListRow.Waiting -> "waiting"
                }
            },
        ) { row ->
            when (row) {
                ListRow.Waiting -> {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(AnoxMotion.conversationChange)) +
                            scaleIn(
                                initialScale = 0.95f,
                                animationSpec = tween(AnoxMotion.conversationChange),
                            ),
                    ) { WaitingIndicator() }
                }
                is ListRow.Message -> MessageRow(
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
            Row(horizontalArrangement = Arrangement.spacedBy(AnoxSpacing.xxs)) {
                message.attachments.forEach { attachment ->
                    AttachmentChipStatic(attachment, onOpenAttachment)
                }
            }
            Spacer(Modifier.height(AnoxSpacing.xxs))
        }
        Box(
            Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(AnoxShape.userBubble))
                .background(palette.userMessage)
                .padding(horizontal = 16.dp, vertical = 11.dp),
        ) {
            Text(
                text = message.content,
                style = AnoxTypography.bodyMedium,
                color = palette.inkPrimary,
            )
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
    val palette = LocalAnoxPalette.current

    Column(Modifier.fillMaxWidth()) {
        if (message.content.isEmpty() && message.status == MessageStatus.STREAMING) {
            WaitingIndicator()
        } else {
            val linkContext = androidx.compose.ui.platform.LocalContext.current
            MarkdownText(
                content = message.content,
                copyCode = true,
                onLinkClick = { url ->
                    runCatching {
                        linkContext.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(url),
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (message.status == MessageStatus.STREAMING) {
                StreamingCaret()
            }
        }

        if (message.status == MessageStatus.INTERRUPTED) {
            Spacer(Modifier.height(AnoxSpacing.sm))
            ErrorStateCompact(
                kind = com.anox.ai.core.designsystem.components.AnoxErrorKind.INTERRUPTED,
                actionLabel = androidx.compose.ui.res.stringResource(R.string.action_retry),
                onAction = onRetry,
            )
        }

        if (message.status == MessageStatus.FAILED && message.errorKind != null) {
            Spacer(Modifier.height(AnoxSpacing.sm))
            ErrorStateCompact(
                kind = message.errorKind,
                actionLabel = null,
                onAction = null,
            )
        }

        if (message.status == MessageStatus.COMPLETE && message.content.isNotEmpty()) {
            Spacer(Modifier.height(AnoxSpacing.xs))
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
            Spacer(Modifier.height(AnoxSpacing.sm))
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

    Row(verticalAlignment = Alignment.CenterVertically) {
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
            ) {
                DropdownMenuItem(
                    text = { Text("Delete from here") },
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
