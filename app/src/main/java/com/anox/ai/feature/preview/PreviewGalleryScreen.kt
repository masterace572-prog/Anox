package com.anox.ai.feature.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxButton
import com.anox.ai.core.designsystem.components.AnoxErrorKind
import com.anox.ai.core.designsystem.components.ErrorStateCompact
import com.anox.ai.core.designsystem.components.ErrorStateFull
import com.anox.ai.core.designsystem.components.InlineBanner
import com.anox.ai.core.designsystem.components.SuggestionChip
import com.anox.ai.core.designsystem.components.WaitingIndicator
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.feature.settings.SettingsHeader

/**
 * Debug-only design gallery (PRD 12.1): every error state, banner and
 * indicator on one screen so visual QA is possible without waiting for
 * failures to occur naturally. Compiled out of release navigation by the
 * BuildConfig.DEBUG gate at the route level.
 */
@Composable
fun PreviewGalleryScreen(onBack: () -> Unit) {
    val palette = LocalAnoxPalette.current
    var countdown by remember { mutableIntStateOf(14) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        SettingsHeader(title = stringResource(R.string.preview_title), onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AnoxSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AnoxSpacing.sm),
        ) {
            InlineBanner(
                title = stringResource(R.string.preview_disclaimer),
                iconRes = R.drawable.ic_info,
            )

            SectionLabel("Waiting / streaming")
            WaitingIndicator()

            SectionLabel("Suggestion chips")
            Row(horizontalArrangement = Arrangement.spacedBy(AnoxSpacing.xs)) {
                SuggestionChip(
                    text = "Explain an error",
                    iconRes = R.drawable.ic_lightbulb,
                    onClick = {},
                )
                SuggestionChip(text = "Write code", iconRes = R.drawable.ic_code, onClick = {})
            }

            SectionLabel("Buttons")
            Row(horizontalArrangement = Arrangement.spacedBy(AnoxSpacing.xs)) {
                AnoxButton("Primary", {})
                AnoxButton("Outline", {}, style = com.anox.ai.core.designsystem.components.AnoxButtonStyle.Outline)
                AnoxButton("Loading", {}, loading = true)
                AnoxButton("Disabled", {}, enabled = false)
            }

            SectionLabel("Inline errors (compact)")
            ErrorStateCompact(AnoxErrorKind.NO_INTERNET, onDismiss = {})
            ErrorStateCompact(AnoxErrorKind.INTERRUPTED, onAction = {})
            ErrorStateCompact(AnoxErrorKind.INVALID_API_KEY, onAction = {})
            ErrorStateCompact(AnoxErrorKind.INSUFFICIENT_CREDITS)
            ErrorStateCompact(
                AnoxErrorKind.RATE_LIMITED,
                rateLimitSeconds = countdown,
                onAction = {},
            )
            ErrorStateCompact(AnoxErrorKind.SERVER_UNAVAILABLE, onAction = {})
            ErrorStateCompact(AnoxErrorKind.DOC_UNSUPPORTED)
            ErrorStateCompact(AnoxErrorKind.DOC_TOO_LARGE)
            ErrorStateCompact(AnoxErrorKind.DOC_EXTRACTION_FAILED)

            SectionLabel("Countdown demo")
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                ErrorStateCompact(
                    AnoxErrorKind.RATE_LIMITED,
                    rateLimitSeconds = countdown,
                    modifier = Modifier.weight(1f),
                )
                AnoxButton("Tick", { countdown = (countdown - 1).coerceAtLeast(0) })
            }

            SectionLabel("Full-screen errors")
            ErrorStateFull(AnoxErrorKind.NO_INTERNET, onPrimaryAction = {})
            Spacer(Modifier.height(AnoxSpacing.lg))
            ErrorStateFull(AnoxErrorKind.SERVER_UNAVAILABLE, onPrimaryAction = {})
            Spacer(Modifier.height(AnoxSpacing.lg))
            ErrorStateFull(AnoxErrorKind.INVALID_API_KEY, onPrimaryAction = {})
            Spacer(Modifier.height(AnoxSpacing.xxxl))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = AnoxTypography.labelSmall,
        color = LocalAnoxPalette.current.inkSecondary,
        modifier = Modifier.padding(top = AnoxSpacing.sm),
    )
}
