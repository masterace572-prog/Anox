package com.anox.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.anox.ai.core.designsystem.components.AnoxButton
import com.anox.ai.core.designsystem.components.AnoxButtonStyle
import com.anox.ai.core.designsystem.theme.AnoxTheme
import com.anox.ai.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * M5.2 button geometry regression coverage. Tests that swapping a
 * button label for a loading indicator does not change the button's
 * dimensions. Uses an isolated compose rule — the app's MainActivity
 * already sets its own content.
 */
class ButtonGeometryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buttonsKeepStableDimensionsWhileLoading() {
        composeRule.setContent {
            ButtonGeometryTestComposable()
        }
        composeRule.waitForIdle()

        val idleSize = composeRule.onAllNodesWithTag("btn_width_idle")
            .fetchSemanticsNodes().first().size
        val loadingSize = composeRule.onAllNodesWithTag("btn_width_loading")
            .fetchSemanticsNodes().first().size
        composeRule.onNodeWithTag("btn_width_idle").assertHeightIsAtLeast(44.dp)
        composeRule.onNodeWithTag("btn_width_loading").assertHeightIsAtLeast(44.dp)
        assertEquals(
            "loading button must keep the idle button width",
            idleSize.width,
            loadingSize.width,
        )
        assertEquals(
            "loading button must keep the idle button height",
            idleSize.height,
            loadingSize.height,
        )

        composeRule.onNodeWithTag("btn_primary").assertHeightIsAtLeast(44.dp)
        composeRule.onNodeWithTag("btn_outline").assertHeightIsAtLeast(44.dp)
        composeRule.onNodeWithTag("btn_disabled").assertHeightIsAtLeast(44.dp)
    }
}

@Preview(showBackground = true)
@Composable
private fun ButtonGeometryTestComposable() {
    AnoxTheme(mode = ThemeMode.DARK) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnoxButton("Connect", {}, modifier = Modifier.testTag("btn_width_idle"))
            AnoxButton("Loading", {}, loading = true, modifier = Modifier.testTag("btn_width_loading"))
            AnoxButton("Primary", {}, modifier = Modifier.testTag("btn_primary"))
            AnoxButton("Outline", {}, style = AnoxButtonStyle.Outline, modifier = Modifier.testTag("btn_outline"))
            AnoxButton("Disabled", {}, enabled = false, modifier = Modifier.testTag("btn_disabled"))
        }
    }
}
