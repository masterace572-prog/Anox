package com.anox.ai.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anox.ai.R
import com.anox.ai.core.designsystem.theme.AnoxTheme
import com.anox.ai.domain.model.ThemeMode

/**
 * Dark + light previews for the major components (PRD 15.3) — the visual
 * contract reviewers check without running the app.
 */

private const val PREVIEW_PADDING = 16

@Preview(name = "Buttons — Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Buttons — Light", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PreviewButtons() {
    AnoxTheme(mode = ThemeMode.DARK) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(PREVIEW_PADDING),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnoxButton("Primary action", onClick = {})
            AnoxButton("Outline", onClick = {}, style = AnoxButtonStyle.Outline)
            AnoxButton("Loading", onClick = {}, loading = true)
            AnoxButton("Disabled", onClick = {}, enabled = false)
        }
    }
}

@Preview(name = "Field + switch — Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Field + switch — Light", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PreviewFieldSwitch() {
    AnoxTheme(mode = ThemeMode.DARK) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(PREVIEW_PADDING),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnoxTextField(
                value = "",
                onValueChange = {},
                placeholder = "Message Anox",
                modifier = Modifier.fillMaxWidth(),
            )
            AnoxTextField(
                value = "sk-••••1234",
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                AnoxSwitch(checked = true, onCheckedChange = {})
                AnoxSwitch(checked = false, onCheckedChange = {}, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

@Preview(name = "Chips + banner — Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Chips + banner — Light", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PreviewChipsBanner() {
    AnoxTheme(mode = ThemeMode.DARK) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(PREVIEW_PADDING),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SuggestionChip("Explain an error", R.drawable.ic_lightbulb, onClick = {})
                SuggestionChip("Write code", R.drawable.ic_code, onClick = {})
            }
            AttachmentChip(name = "report.pdf", sizeLabel = "1.1 MB", onRemove = {})
            InlineBanner(
                title = "You're offline",
                description = "Connect to Wi-Fi or mobile data to continue.",
                iconRes = R.drawable.ic_wifi_off,
                actionLabel = "Try again",
                onAction = {},
                onDismiss = {},
            )
            ErrorStateCompact(AnoxErrorKind.RATE_LIMITED, rateLimitSeconds = 12, onAction = {})
            WaitingIndicator()
        }
    }
}

@Preview(name = "Settings rows — Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Settings rows — Light", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PreviewSettingsRows() {
    AnoxTheme(mode = ThemeMode.DARK) {
        Column(Modifier.fillMaxWidth()) {
            SectionHeader("Appearance")
            SettingsRow(iconRes = R.drawable.ic_sun, title = "Theme", value = "Dark", onClick = {})
            SettingsRow(iconRes = R.drawable.ic_type, title = "Text size", value = "100%", onClick = {})
            SettingsRow(
                iconRes = R.drawable.ic_vibrate,
                title = "Haptics",
                showDivider = false,
                trailing = { AnoxSwitch(checked = true, onCheckedChange = {}) },
            )
        }
    }
}

@Preview(name = "Logo — Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Logo — Light", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PreviewLogo() {
    AnoxTheme(mode = ThemeMode.DARK) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(PREVIEW_PADDING),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            AnoxMark(size = 48.dp, contentDescription = "Anox")
            AnoxMark(size = 24.dp)
            AnoxWordmark(fontSize = 20.sp)
        }
    }
}
