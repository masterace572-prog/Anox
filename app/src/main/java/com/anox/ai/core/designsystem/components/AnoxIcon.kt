package com.anox.ai.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.anox.ai.core.designsystem.tokens.AnoxIconSize
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette

/**
 * The single icon entry point (DESIGN_SYSTEM §4): every glyph comes from
 * the bundled Lucide-style vector set, rendered at a token size with the
 * neutral tint family — never raw multicolor drawables, never emoji.
 *
 * @param resId a drawable resource generated from the Lucide set.
 * @param contentDescription null only for decorative icons that have an
 *   adjacent visible label; buttons must always pass one.
 */
@Composable
fun AnoxIcon(
    resId: Int,
    modifier: Modifier = Modifier,
    size: Dp = AnoxIconSize.md,
    tint: Color = LocalAnoxPalette.current.inkPrimary,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(resId),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

/** Icon with an explicit content description (button helper). */
@Composable
fun AnoxIconButtonIcon(
    resId: Int,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = AnoxIconSize.lg,
    tint: Color = LocalAnoxPalette.current.inkPrimary,
) {
    AnoxIcon(
        resId = resId,
        modifier = modifier.semantics { contentDescription = description },
        size = size,
        tint = tint,
    )
}
