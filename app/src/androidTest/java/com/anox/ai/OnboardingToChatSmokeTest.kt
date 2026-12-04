package com.anox.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dagger.hilt.android.testing.HiltAndroidRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.android.testing.BindValue
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.anox.ai.di.ApiKeyRepositoryModule
import com.anox.ai.di.ChatEngineModule
import com.anox.ai.feature.chat.DebugChatEngine
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Before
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
@dagger.hilt.android.testing.HiltAndroidTest
@UninstallModules(ChatEngineModule::class, ApiKeyRepositoryModule::class)
class OnboardingToChatSmokeTest {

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

    /**
     * Captures the current window as a PNG in the app's external files dir
     * so the CI emulator step can pull it as an artifact (M1.2).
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

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun dummyKeyConnectReachesChatWithoutCrashing() {
        // First launch: animated splash (~1s) then onboarding. If a prior
        // test in this run already connected and persisted the key, the app
        // skips onboarding and lands on chat directly — tolerate both.
        // Any editable field covers both screens: the onboarding key field
        // and the chat composer. Robust regardless of persisted app state.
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
            composeRule.onNodeWithText("Connect to Arena").assertIsDisplayed()
            captureScreen("onboarding")

            // Dummy key — M1 must accept it without any Arena request.
            composeRule.onNodeWithTag("onboarding_key").performTextInput("anox-test-key")
            composeRule.onNodeWithText("Connect").performClick()
        }

        // The chat screen must compose: any uncaught exception on this
        // transition kills the process and fails the test. The composer
        // field is present whether the conversation is empty or not.
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule
                .onAllNodes(hasSetTextAction() and hasTestTag("composer_input"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction() and hasTestTag("composer_input"))
            .assertIsDisplayed()

        // Composer on the chat screen is usable.
        composeRule.onNodeWithTag("composer_input").performTextInput("hello")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("hello").fetchSemanticsNodes().isNotEmpty())
    }
}
