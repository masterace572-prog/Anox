package com.anox.ai

import androidx.compose.ui.semantics.EditableText
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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

    /**
     * Waits for exactly one editable field and, if the count is off,
     * fails with the identity of every matched node (text, editable
     * text, content description) so CI annotations pinpoint the culprit.
     */
    private fun waitForSingleField(description: String) {
        val fields = composeRule.onAllNodes(hasSetTextAction())
        composeRule.waitUntil(timeoutMillis = 15_000) {
            fields.fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        val nodes = fields.fetchSemanticsNodes()
        if (nodes.size != 1) {
            val identities = nodes.joinToString(" || ") { node ->
                val text = node.config.getOrNull(SemanticsProperties.Text)
                    ?.joinToString("/") ?: "-"
                val editable = node.config.getOrNull(SemanticsProperties.EditableText)
                    ?.text ?: "-"
                val desc = node.config.getOrNull(SemanticsProperties.ContentDescription) ?: "-"
                "text=[$text] editable=[$editable] desc=[$desc]"
            }
            throw AssertionError(
                "$description: expected exactly 1 editable field, found ${nodes.size}: $identities",
            )
        }
        fields.onFirst()
    }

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
        waitForSingleField("onboarding").performTextInput("anox-test-key")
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
        waitForSingleField("chat composer").performTextInput("hello")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("hello").fetchSemanticsNodes().isNotEmpty())
    }
}
