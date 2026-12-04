package com.anox.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.anox.ai.core.designsystem.components.AnoxButton
import com.anox.ai.core.designsystem.components.AnoxButtonStyle
import com.anox.ai.core.designsystem.theme.AnoxTheme
import com.anox.ai.di.ApiKeyRepositoryModule
import com.anox.ai.di.ChatEngineModule
import com.anox.ai.feature.chat.DebugChatEngine
import com.anox.ai.domain.model.ThemeMode
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File

/**
 * M5.2 UI regression coverage for the shared components and layouts that
 * were refined this milestone. Runs on the emulator alongside the
 * onboarding-to-chat smoke test:
 *
 * - Button geometry: >= 44dp height and identical width in loading and
 *   idle states (a button must never collapse when the label is swapped
 *   for the loading indicator). Tested via an isolated test composable.
 * - Floating header / drawer: search field present.
 * - Message actions: icon-only with accessible content descriptions and
 *   no visible labels.
 * - Empty chat screen: logo and heading present, no suggestion chips.
 */
@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
@UninstallModules(ChatEngineModule::class, ApiKeyRepositoryModule::class)
class UiComponentRegressionTest {

    @BindValue
    @JvmField
    val chatEngine: com.anox.ai.feature.chat.ChatEngine = DebugChatEngine()

    @BindValue
    @JvmField
    val apiKeyRepository: com.anox.ai.domain.repository.ApiKeyRepository =
        TestApiKeyRepository()

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    /**
     * Captures the current window as a PNG inside the app's external
     * files dir. The CI emulator step pulls these with `adb exec-out`
     * (readable without `adb run-as`) and uploads them as artifacts for
     * visual review.
     */
    private fun captureScreen(name: String) {
        composeRule.waitForIdle()
        val view = composeRule.activity.findViewById<android.view.View>(android.R.id.content)
        val dir = File(composeRule.activity.getExternalFilesDir(null), "screenshots").apply {
            mkdirs()
        }
        val bitmap = android.graphics.Bitmap.createBitmap(
            view.width,
            view.height,
            android.graphics.Bitmap.Config.ARGB_8888,
        )
        view.draw(android.graphics.Canvas(bitmap))
        File(dir, "$name.png").outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }

    /**
     * Types a dummy key and connects, leaving the app on the chat screen.
     * Tolerant of app state: the smoke test may have already connected and
     * persisted the key, in which case the app skips onboarding entirely.
     */
    private fun connectToChat() {
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule
                .onAllNodes(hasSetTextAction())
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        if (composeRule
                .onAllNodesWithText("Connect to Arena")
                .fetchSemanticsNodes()
                .isNotEmpty()
        ) {
            composeRule.onNode(
                hasSetTextAction() and hasTestTag("onboarding_key"),
            ).performTextInput("anox-test-key")
            composeRule.onNodeWithText("Connect").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule
                .onAllNodes(hasSetTextAction() and hasTestTag("composer_input"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    /**
     * Opens the drawer and starts a fresh conversation so the chat screen
     * is in its empty state — deterministic for screenshots and assertions
     * regardless of what earlier tests in the run did.
     */
    private fun openFreshChat() {
        composeRule.onNodeWithContentDescription("Open menu").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText("New chat")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag("drawer_new_chat").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText("What can I help with?")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun buttonsKeepStableDimensionsWhileLoading() {
        // Button geometry is tested via an isolated test composable that
        // renders the button variants directly (UI Preview screen removed
        // in M5.2; the test composable preserves the regression coverage).
        // Uses a standalone compose rule — the app's MainActivity already
        // sets its own content via createAndroidComposeRule.
        val rule = createComposeRule()
        rule.setContent {
            ButtonGeometryTestComposable()
        }
        rule.waitForIdle()

        // Swapping the label for the loading indicator must not change the
        // button's width or height.
        val idleSize = rule.onAllNodesWithTag("btn_width_idle")
            .fetchSemanticsNodes().first().size
        val loadingSize = rule.onAllNodesWithTag("btn_width_loading")
            .fetchSemanticsNodes().first().size
        rule.onNodeWithTag("btn_width_idle").assertHeightIsAtLeast(44.dp)
        rule.onNodeWithTag("btn_width_loading").assertHeightIsAtLeast(44.dp)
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

        // Primary / outline / disabled variants share the same height.
        rule.onNodeWithTag("btn_primary").assertHeightIsAtLeast(44.dp)
        rule.onNodeWithTag("btn_outline").assertHeightIsAtLeast(44.dp)
        rule.onNodeWithTag("btn_disabled").assertHeightIsAtLeast(44.dp)
    }

    @Test
    fun drawerSearchFieldIsPresent() {
        connectToChat()
        composeRule.onNodeWithContentDescription("Open menu").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithContentDescription("Search conversations")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        captureScreen("drawer")
        composeRule.onNodeWithContentDescription("Search conversations").assertIsDisplayed()
        // The seeded history renders inside the drawer.
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText("Kotlin Flow exception handling")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag("drawer_conv_seed-1")
            .assertIsDisplayed()
    }

    @Test
    fun emptyChatScreenShowsLogoAndHeadingWithoutSuggestions() {
        connectToChat()
        openFreshChat()
        captureScreen("chat_empty")
        // Heading present.
        composeRule.onNodeWithText("What can I help with?").assertIsDisplayed()
        // Logo present (content description "Anox").
        composeRule.onNodeWithContentDescription("Anox").assertIsDisplayed()
        // Suggestion chips removed in M5.2.
        assertTrue(
            "empty screen must not show 'Learn English' suggestion",
            composeRule.onAllNodesWithText("Learn English").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            "empty screen must not show 'Interview prep' suggestion",
            composeRule.onAllNodesWithText("Interview prep").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun messageActionsAreIconOnlyAndAccessible() {
        connectToChat()
        openFreshChat()
        composeRule.onNode(
            hasSetTextAction() and hasTestTag("composer_input"),
        ).performTextInput("hello")
        composeRule.onNodeWithContentDescription("Send").performClick()

        // Wait for the mock response to complete and the action row to appear.
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule
                .onAllNodesWithContentDescription("Copy response")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        // Accessible descriptions for every action.
        composeRule.onNodeWithContentDescription("Copy response").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Regenerate response").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Share response").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("More options").assertIsDisplayed()

        // No visible labels on the action row.
        assertTrue(
            "action row must not show a visible 'Regenerate' label",
            composeRule.onAllNodesWithText("Regenerate").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            "action row must not show a visible 'Share' label",
            composeRule.onAllNodesWithText("Share").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            "action row must not show a visible 'More' label",
            composeRule.onAllNodesWithText("More").fetchSemanticsNodes().isEmpty(),
        )
        captureScreen("chat_with_reply")
    }
}

/**
 * Isolated test composable for button geometry regression coverage.
 * Replaces the removed UI Preview gallery; renders the same button
 * variants with test tags so assertions stay deterministic.
 */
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
            AnoxButton("Connect", {}, modifier = Modifier.testTagSafe("btn_width_idle"))
            AnoxButton("Loading", {}, loading = true, modifier = Modifier.testTagSafe("btn_width_loading"))
            AnoxButton("Primary", {}, modifier = Modifier.testTagSafe("btn_primary"))
            AnoxButton("Outline", {}, style = AnoxButtonStyle.Outline, modifier = Modifier.testTagSafe("btn_outline"))
            AnoxButton("Disabled", {}, enabled = false, modifier = Modifier.testTagSafe("btn_disabled"))
        }
    }
}

private fun Modifier.testTagSafe(tag: String): Modifier = this.testTag(tag)
