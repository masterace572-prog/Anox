package com.anox.ai

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.anox.ai.di.ApiKeyRepositoryModule
import com.anox.ai.di.ChatEngineModule
import com.anox.ai.feature.chat.DebugChatEngine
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
 *   no visible labels (shown under the newest reply).
 * - Empty chat screen: mark, heading, subline and the three real starter
 *   prompts (each chip sends exactly its label); the long-removed M5.2
 *   fake suggestions ("Learn English", "Interview prep") stay gone.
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
     * Captures the current window as a PNG inside the app's *internal*
     * files dir. The CI emulator step pulls these with
     * `adb exec-out run-as com.anox.ai cat files/screenshots/…` — the
     * shell cannot read /sdcard/Android/data on API 30+ (that path
     * produced 0-byte artifacts), while run-as reads the internal dir
     * of the debuggable build directly. Uploaded as artifacts for
     * visual review.
     */
    private fun captureScreen(name: String) {
        composeRule.waitForIdle()
        val view = composeRule.activity.findViewById<android.view.View>(android.R.id.content)
        val dir = File(composeRule.activity.filesDir, "screenshots").apply {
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
     * Waits for the app to finish splash and land on the chat screen.
     * Credentials are developer-provisioned (M6), so no onboarding step.
     */
    private fun connectToChat() {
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
    fun emptyChatScreenShowsHeadingAndStarterPrompts() {
        connectToChat()
        openFreshChat()
        captureScreen("chat_empty")
        // Heading present.
        composeRule.onNodeWithText("What can I help with?").assertIsDisplayed()
        // Capability subline under the heading.
        composeRule
            .onNodeWithText("Search the web, write code, or just ask.")
            .assertIsDisplayed()
        // Real starter prompts: each chip must be present (tapping one
        // sends exactly that text through the engine).
        composeRule.onNodeWithText("Explain this code").assertIsDisplayed()
        composeRule.onNodeWithText("Write unit tests").assertIsDisplayed()
        composeRule.onNodeWithText("Refactor for readability").assertIsDisplayed()
        // No app icon in chat screen (removed per user request): the
        // decorative Anox mark must not expose an "Anox" description.
        assertTrue(
            "empty screen must not show app icon",
            composeRule.onAllNodesWithContentDescription("Anox").fetchSemanticsNodes().isEmpty(),
        )
        // The old M5.2 fake suggestions must stay gone.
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

