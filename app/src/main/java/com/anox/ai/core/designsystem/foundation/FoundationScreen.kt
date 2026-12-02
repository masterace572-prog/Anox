package com.anox.ai.core.designsystem.foundation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anox.ai.R
import com.anox.ai.core.designsystem.theme.AnoxTheme
import com.anox.ai.domain.model.ThemeMode

/**
 * M0 application shell: centered Anox logomark and wordmark on the matte
 * background. This establishes the startup path (theme, edge-to-edge, Compose
 * rendering) without introducing placeholder features.
 *
 * Milestone M1 replaces this with the animated splash screen and the chat-first
 * navigation structure; no user-facing functionality is simulated here.
 */
@Composable
fun FoundationScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher),
            contentDescription = stringResource(id = R.string.app_name),
            modifier = Modifier.size(72.dp),
        )
        Text(
            text = stringResource(id = R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101010)
@Composable
private fun FoundationScreenDarkPreview() {
    AnoxTheme(mode = ThemeMode.DARK) {
        FoundationScreen()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F8F6)
@Composable
private fun FoundationScreenLightPreview() {
    AnoxTheme(mode = ThemeMode.LIGHT) {
        FoundationScreen()
    }
}
