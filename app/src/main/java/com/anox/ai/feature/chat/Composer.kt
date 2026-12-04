package com.anox.ai.feature.chat

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.animation.LocalMotionSettings
import com.anox.ai.core.designsystem.animation.MotionSettings
import com.anox.ai.core.designsystem.components.AnoxIcon
import com.anox.ai.core.designsystem.components.AttachmentChip
import com.anox.ai.core.designsystem.components.rememberTickHaptic
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxBorder
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing

/**
 * Floating composer (PRD 10, highest-priority component): matte rounded
 * container with a thin neutral border, multiline input that grows to
 * 160dp then scrolls internally, attachment control, and a circular send
 * button that morphs into stop while generating. Keyboard-aware insets,
 * press feedback and a subtle haptic tick on send.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Composer(
    draft: String,
    onDraftChange: (String) -> Unit,
    attachments: List<EngineAttachment>,
    onRemoveAttachment: (String) -> Unit,
    onAttach: () -> Unit,
    generation: GenerationState,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onVoiceInput: (() -> Unit)? = null,
    isListening: Boolean = false,
    voicePartial: String = "",
    modifier: Modifier = Modifier,
) {
    val palette = LocalAnoxPalette.current
    val tick = rememberTickHaptic()
    val motion = LocalMotionSettings.current
    val containerShape = RoundedCornerShape(AnoxShape.composer)

    val canSend = (draft.isNotBlank() || attachments.isNotEmpty()) &&
        generation == GenerationState.IDLE
    val generating = generation != GenerationState.IDLE

    Column(
        modifier = modifier
            .windowInsetsPaddingSafe()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        AnimatedVisibility(
            visible = attachments.isNotEmpty(),
            enter = fadeIn(tween(AnoxMotion.attachmentAppear)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(AnoxMotion.attachmentAppear),
            ),
            exit = fadeOut(tween(AnoxMotion.attachmentAppear)),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AnoxSpacing.xxs),
                modifier = Modifier.padding(bottom = AnoxSpacing.xs),
            ) {
                attachments.forEach { attachment ->
                    AttachmentChip(
                        name = attachment.name,
                        sizeLabel = attachment.sizeLabel,
                        onRemove = {
                            if (motion.hapticsEnabled) tick()
                            onRemoveAttachment(attachment.name)
                        },
                        iconRes = if (attachment.kind == AttachmentKind.TEXT) {
                            R.drawable.ic_file_text
                        } else {
                            R.drawable.ic_file
                        },
                    )
                }
            }
        }

        // Listening indicator (requirements §14: premium listening UI)
        if (isListening) {
            ListeningIndicator(
                motion = motion,
                modifier = Modifier
                    .padding(horizontal = AnoxSpacing.xs, bottom = AnoxSpacing.xs),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(containerShape)
                .background(palette.surfaceContainer)
                .border(AnoxBorder.thin, palette.border, containerShape)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Attachment control
            ComposerIconBtn(
                onClick = onAttach,
                contentDescription = "Attach",
                enabled = !generating,
            ) {
                AnoxIcon(
                    R.drawable.ic_plus,
                    size = 20.dp,
                    tint = if (generating) palette.inkTertiary else palette.inkSecondary,
                )
            }

            // Voice input (requirements §14): compact mic, only shown when
            // the device supports recognition and permission is granted.
            if (onVoiceInput != null) {
                ComposerIconBtn(
                    onClick = onVoiceInput,
                    contentDescription = if (isListening) "Stop voice input" else "Voice input",
                    enabled = !generating && !isListening,
                ) {
                    AnoxIcon(
                        R.drawable.ic_mic,
                        size = 20.dp,
                        tint = if (isListening) palette.inkPrimary else palette.inkSecondary,
                    )
                }
            }

            // Input
            BasicTextField(
                value = if (isListening && draft.isEmpty()) voicePartial else draft,
                onValueChange = onDraftChange,
                enabled = !generating,
                textStyle = AnoxTypography.titleLarge.copy(color = palette.inkPrimary),
                cursorBrush = SolidColor(palette.inkPrimary),
                maxLines = 6,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    autoCorrect = true,
                    imeAction = ImeAction.Default,
                ),
                keyboardActions = KeyboardActions.Default,
                modifier = Modifier
                    .weight(1f)
                    .testTag("composer_input")
                    .padding(horizontal = AnoxSpacing.xs)
                    .heightIn(min = 36.dp, max = 160.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty() && voicePartial.isEmpty()) {
                            Text(
                                text = "Message Anox",
                                style = AnoxTypography.titleLarge,
                                color = palette.inkSecondary,
                            )
                        }
                        inner()
                    }
                },
            )

            // Send / stop
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            generating -> palette.inkPrimary
                            canSend -> palette.inkPrimary
                            else -> palette.surfaceContainerHighest
                        },
                    )
                    .then(
                        if (!generating && !canSend) {
                            Modifier.border(
                                AnoxBorder.thin,
                                palette.border,
                                CircleShape,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = generating || canSend,
                        role = Role.Button,
                        onClick = {
                            tick()
                            if (generating) onStop() else onSend()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = generating,
                    transitionSpec = {
                        (fadeIn(tween(AnoxMotion.iconTransition)) +
                            scaleIn(initialScale = 0.7f, animationSpec = tween(AnoxMotion.iconTransition)))
                            .togetherWith(
                                fadeOut(tween(AnoxMotion.iconTransition)) +
                                    scaleOut(targetScale = 0.7f, animationSpec = tween(AnoxMotion.iconTransition)),
                            )
                    },
                    label = "sendStop",
                ) { isStop ->
                    if (isStop) {
                        AnoxIcon(
                            R.drawable.ic_stop,
                            size = 18.dp,
                            tint = palette.inkOnPrimary,
                            contentDescription = "Stop generating",
                        )
                    } else {
                        AnoxIcon(
                            R.drawable.ic_send,
                            size = 18.dp,
                            tint = if (canSend) palette.inkOnPrimary else palette.inkTertiary,
                            contentDescription = "Send",
                        )
                    }
                }
            }
        }
    }
}

/** ime + navigation insets, unioned so they never stack. */
@Composable
private fun Modifier.windowInsetsPaddingSafe(): Modifier =
    this.then(
        Modifier.windowInsetsPadding(
            WindowInsets.ime.union(WindowInsets.navigationBars),
        ),
    )

@Composable
private fun ComposerIconBtn(
    onClick: () -> Unit,
    contentDescription: String,
    enabled: Boolean,
    icon: @Composable () -> Unit,
) {
    val palette = LocalAnoxPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        Modifier
            .size(40.dp)
            .scale(if (pressed && enabled) 0.94f else 1f)
            .clip(CircleShape)
            .background(
                if (pressed && enabled) palette.surfaceContainerHighest
                else palette.surfaceContainer,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }


/**
 * Compact "Listening…" indicator with a subtle monochrome pulse.
 * Animations are gated on [MotionSettings.animationsEnabled] to respect
 * the system reduced-motion preference (DESIGN_SYSTEM §7.6).
 */
@Composable
private fun ListeningIndicator(
    motion: MotionSettings,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAnoxPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val transition = rememberInfiniteTransition(label = "listening")
        val pulse by transition.animateFloat(
            initialValue = 0.6f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(800),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse",
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(palette.inkPrimary.copy(alpha = if (motion.animationsEnabled) pulse else 1f)),
        )
        Spacer(Modifier.size(AnoxSpacing.xs))
        Text(
            text = "Listening…",
            style = AnoxTypography.labelMedium,
            color = palette.inkSecondary,
        )
    }
}

}