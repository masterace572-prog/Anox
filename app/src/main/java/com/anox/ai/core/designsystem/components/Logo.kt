package com.anox.ai.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anox.ai.core.designsystem.theme.AnoxFonts
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight

/**
 * The Anox logomark — an original abstract-geometric "A" built from a
 * chevron and a crossbar (DESIGN_SYSTEM §2.1, PRD 3). Drawn in Compose
 * from the same vertex math as `drawable/anox_mark.xml` so every rendering
 * stays identical: monochrome, rounded strokes, no gradients.
 *
 * @param size edge length of the square canvas (adaptive-safe: the mark
 *   occupies the middle band so launcher masks never clip it).
 */
@Composable
fun AnoxMark(
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    contentDescription: String? = null,
) {
    val strokePx = with(LocalDensity.current) { (2.4f / 24f * size).toPx() }
    val stroke = Stroke(width = strokePx)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
    ) {
        Canvas(Modifier.size(size)) {
            val s = this.size.minDimension / 24f
            // Same vertices as drawable/anox_mark.xml; round caps stay
            // inside the box (verified margin in DESIGN_SYSTEM §2.1).
            val chevron = Path().apply {
                moveTo(5.6f * s, 19f * s)
                lineTo(12f * s, 5.4f * s)
                lineTo(18.4f * s, 19f * s)
            }
            val crossbar = Path().apply {
                moveTo(8.7f * s, 14.4f * s)
                lineTo(15.3f * s, 14.4f * s)
            }
            drawPath(chevron, color, style = stroke)
            drawPath(crossbar, color, style = stroke)
        }
    }
}

/**
 * Anox wordmark (DESIGN_SYSTEM §2.2): "ANOX" in Inter Medium, all caps,
 * tracked +0.14em, monochrome. Never styled as an image or gradient.
 */
@Composable
fun AnoxWordmark(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.Medium,
) {
    Text(
        text = "ANOX",
        modifier = modifier,
        color = color,
        fontFamily = AnoxFonts.Inter,
        fontWeight = fontWeight,
        fontSize = fontSize,
        letterSpacing = (fontSize.value * 0.14f).sp,
    )
}
