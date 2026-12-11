package com.anox.ai.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.animation.LocalMotionSettings
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette

/**
 * Waiting-for-response indicator (PRD 9.4): the orbiting-dots animation
 * with a quiet label — placed where the next AI message will appear,
 * never as a full-screen loader. Reduced motion falls back to the static
 * loader glyph.
 */
@Composable
fun WaitingIndicator(modifier: Modifier = Modifier, label: String? = null) {
    val palette = LocalAnoxPalette.current
    val text = label ?: stringResource(R.string.state_waiting)
    val reduced = !LocalMotionSettings.current.animationsEnabled

    Row(
        modifier = modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (reduced) {
            AnoxIcon(
                resId = R.drawable.ic_loader_line,
                size = 20.dp,
                tint = palette.inkMuted,
            )
        } else {
            // Same 20dp footprint as the reduced-motion fallback so the label
            // stays horizontally centred regardless of animation mode
            // (requirements §17 B).
            AnoxLottie(
                resId = R.raw.anox_waiting,
                modifier = Modifier.size(20.dp),
                loop = true,
                tint = palette.inkMuted,
                fallback = {
                    AnoxIcon(resId = R.drawable.ic_loader_line, size = 20.dp, tint = palette.inkMuted)
                },
            )
        }
        Text(
            text = text,
            style = AnoxTypography.labelMedium,
            color = palette.inkSecondary,
        )
    }
}

/**
 * Small processing indicator for attachment/document operations (loops
 * the breathing-document animation).
 */
@Composable
fun DocumentProcessingIndicator(modifier: Modifier = Modifier, label: String? = null) {
    val palette = LocalAnoxPalette.current
    val reduced = !LocalMotionSettings.current.animationsEnabled

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (reduced) {
            AnoxIcon(R.drawable.ic_file_text, Modifier.size(18.dp), tint = palette.inkMuted)
        } else {
            AnoxLottie(
                resId = R.raw.anox_doc_processing,
                modifier = Modifier.size(22.dp),
                loop = true,
                tint = palette.inkMuted,
                fallback = {
                    AnoxIcon(R.drawable.ic_file_text, Modifier.size(18.dp), tint = palette.inkMuted)
                },
            )
        }
        if (label != null) {
            Text(label, style = AnoxTypography.labelMedium, color = palette.inkSecondary)
        }
    }
}
