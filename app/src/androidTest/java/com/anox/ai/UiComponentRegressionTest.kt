package com.anox.ai

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.fetchSemanticsNode
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.scrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * M1.2 UI regression coverage for the shared components and layouts that
 * were refined this milestone. Runs on the emulator alongside the
 * onboarding-to-chat smoke test:
 *
 * - Button geometry: >= 44dp height and identical width in loading and
 *   idle states (a button must never collapse when the label is swapped
 *   for the loading indicator).
 * - Floating header / drawer: search field present, UI Preview reachable.
 * - Message actions: icon-only with accessible content descriptions and
 *   no visible labels.
 */
@RunWith(AndroidJUnit4::class)
class UiComponentRegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /**
     * Captures the current window as a PNG inside the app's private files
     * dir. The CI emulator step pulls these with `adb run-as` and uploads
     * them as artifacts for visual review.
     */
    private fun captureScreen(name: String) {
        val context = composeRule.activity.applicationContext
        // External files dir: readable by `adb shell` without run-as, so
        // the CI emulator step can pull the captures as artifacts.
        val dir = File(context.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        val image = composeRule.onRoot().captureToImage()
        File(dir, "$name.png").outputStream().use {
            image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        image.recycle()
    }

    /** Types a dummy key and connects, leaving the app on the chat screen. */
    private fun connectToChat() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule
                .onAllNodesWithText("Connect to Arena")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNode(
            androidx.compose.ui.test.hasSetTextAction() and
                androidx.compose.ui.test.hasTestTag("onboarding_key"),
        ).performTextInput("anox-test-key")
        composeRule.onNodeWithText("Connect").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule
                .onAllNodesWithText("What can I help with?")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun buttonsKeepStableDimensionsWhileLoading() {
        // Onboarding primary button: minimum height requirement.
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule
                .onAllNodesWithText("Connect to Arena")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        captureScreen("onboarding")
        composeRule.onNodeWithText("Connect")
            .assertHeightIsAtLeast(44.dp)

        // Reach the debug preview gallery and compare idle vs loading.
        connectToChat()
        captureScreen("chat_empty")
        composeRule.onNodeWithContentDescription("Open menu").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithContentDescription("Search conversations")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("UI Preview").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText("Buttons")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("Buttons").scrollTo()

        val idle = composeRule.onNodeWithTag("btn_width_idle")
        val loading = composeRule.onNodeWithTag("btn_width_loading")
        idle.assertHeightIsAtLeast(44.dp)
        loading.assertHeightIsAtLeast(44.dp)

        // Swapping the label for the loading indicator must not change the
        // button's width or height.
        val idleSize = idle.fetchSemanticsNode().size
        val loadingSize = loading.fetchSemanticsNode().size
        org.junit.Assert.assertEquals(
            "loading button must keep the idle button width",
            idleSize.width,
            loadingSize.width,
        )
        org.junit.Assert.assertEquals(
            "loading button must keep the idle button height",
            idleSize.height,
            loadingSize.height,
        )

        // Primary / outline / disabled variants share the same height.
        composeRule.onNodeWithTag("btn_primary").assertHeightIsAtLeast(44.dp)
        composeRule.onNodeWithTag("btn_outline").assertHeightIsAtLeast(44.dp)
        composeRule.onNodeWithTag("btn_disabled").assertHeightIsAtLeast(44.dp)
        captureScreen("preview_buttons")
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
        composeRule.onNodeWithContentDescription("Search conversations").assertExists()
        // The seeded history renders inside the drawer.
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText("Kotlin Flow exception handling")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("Kotlin Flow exception handling").scrollTo()
        composeRule.onNodeWithText("Kotlin Flow exception handling").assertExists()
    }

    @Test
    fun messageActionsAreIconOnlyAndAccessible() {
        connectToChat()
        composeRule.onNode(
            androidx.compose.ui.test.hasSetTextAction() and
                androidx.compose.ui.test.hasTestTag("composer_input"),
        ).performTextInput("hello")

        // Wait for the mock response to complete and the action row to appear.
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule
                .onAllNodesWithContentDescription("Copy response")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        // Accessible descriptions for every action.
        composeRule.onNodeWithContentDescription("Copy response").assertExists()
        composeRule.onNodeWithContentDescription("Regenerate response").assertExists()
        composeRule.onNodeWithContentDescription("Share response").assertExists()
        composeRule.onNodeWithContentDescription("More options").assertExists()

        // No visible labels on the action row.
        composeRule.onNodeWithText("Regenerate").assertDoesNotExist()
        composeRule.onNodeWithText("Share").assertDoesNotExist()
        composeRule.onNodeWithText("More").assertDoesNotExist()
        captureScreen("chat_with_reply")
    }
}
