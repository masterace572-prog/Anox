package com.anox.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M1.1 runtime smoke test — the exact path that crashed on device:
 * launch → splash → onboarding → dummy key → Connect → chat screen.
 *
 * If any component on that path throws (for example the missing
 * ACCESS_NETWORK_STATE SecurityException), the process dies and this test
 * fails, catching what JVM unit tests cannot.
 */
@RunWith(AndroidJUnit4::class)
class OnboardingToChatSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dummyKeyConnectReachesChatWithoutCrashing() {
        // First launch: animated splash (~1s) then onboarding.
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule
                .onAllNodesWithText("Connect to Arena")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("Connect to Arena").assertIsDisplayed()

        // Dummy key — M1 must accept it without any Arena request.
        composeRule.onNode(hasSetTextAction()).performTextInput("anox-test-key")
        composeRule.onNodeWithText("Connect").performClick()

        // The chat screen must compose: any uncaught exception on this
        // transition kills the process and fails the test.
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule
                .onAllNodesWithText("What can I help with?")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("What can I help with?").assertIsDisplayed()

        // Composer on the empty state is usable.
        composeRule.onNode(hasSetTextAction()).performTextInput("hello")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("hello").fetchSemanticsNodes().isNotEmpty())
    }
}
