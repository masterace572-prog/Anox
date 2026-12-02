package com.anox.ai.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.components.AnoxDialog
import com.anox.ai.core.designsystem.components.SettingsRow
import com.anox.ai.core.designsystem.theme.AnoxTypography
import com.anox.ai.core.designsystem.theme.LocalAnoxPalette
import com.anox.ai.core.designsystem.tokens.AnoxSpacing

private data class LicenseEntry(
    val nameRes: Int,
    val licenseRes: Int?,
    val licenseName: String,
    val rawRes: Int? = null,
)

private val entries = listOf(
    LicenseEntry(R.string.license_inter, R.string.license_inter, "SIL OFL 1.1", R.raw.license_inter_ofl),
    LicenseEntry(R.string.license_jetbrains, R.string.license_jetbrains, "SIL OFL 2.1", R.raw.license_jetbrainsmono_ofl),
    LicenseEntry(R.string.license_lottie, null, "Apache 2.0"),
    LicenseEntry(R.string.license_okhttp, null, "Apache 2.0"),
    LicenseEntry(R.string.license_kotlinx, null, "Apache 2.0"),
)

/** Open-source licenses (PRD 11.7): bundled fonts show full license text. */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val palette = LocalAnoxPalette.current
    var openRaw by remember { mutableStateOf<Int?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        SettingsHeader(
            title = stringResource(R.string.licenses_title),
            onBack = onBack,
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            entries.forEach { entry ->
                SettingsRow(
                    iconRes = R.drawable.ic_book_open,
                    title = stringResource(entry.nameRes),
                    subtitle = entry.licenseName,
                    onClick = entry.rawRes?.let { raw -> { openRaw = raw } },
                )
            }
            Spacer(Modifier.height(AnoxSpacing.xxxl))
        }
    }

    openRaw?.let { raw ->
        val context = androidx.compose.ui.platform.LocalContext.current
        val text = remember(raw, context) {
            runCatching {
                context.resources.openRawResource(raw).bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
        AnoxDialog(
            title = stringResource(R.string.licenses_title),
            onDismiss = { openRaw = null },
            content = {
                Text(
                    text = text,
                    style = AnoxTypography.labelSmall,
                    color = palette.inkSecondary,
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                )
            },
            confirmLabel = "Close",
            onConfirm = { openRaw = null },
        )
    }
}
