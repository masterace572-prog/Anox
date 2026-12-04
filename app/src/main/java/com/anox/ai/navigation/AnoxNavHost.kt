package com.anox.ai.navigation

import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.anox.ai.R
import com.anox.ai.feature.chat.ChatScreen
import com.anox.ai.feature.chat.ChatViewModel
import com.anox.ai.feature.docpreview.DocPreviewScreen
import com.anox.ai.feature.settings.LicensesScreen
import com.anox.ai.feature.settings.SettingsScreen
import com.anox.ai.feature.splash.SplashScreen

object Routes {
    const val SPLASH = "splash"
    const val CHAT = "chat"
    const val SETTINGS = "settings"
    const val LICENSES = "licenses"
    const val DOC_PREVIEW = "doc_preview/{uri}/{name}"
    fun docPreview(uri: String, name: String) = "doc_preview/${Uri.encode(uri)}/${Uri.encode(name)}"
}

/**
 * App navigation graph (M6 final): splash → chat → start chatting.
 *
 * Onboarding, API key entry, Arena configuration, Tavily configuration and
 * all credential management screens have been removed from the normal user
 * experience. Credentials are pre-provisioned by the developer at build
 * time via [com.anox.ai.core.security.ReleaseCredentialInjector].
 *
 * The debug flag now only gates the crash-report dialog — no preview
 * gallery or developer navigation remains in any build.
 */
@Composable
fun AnoxNavHost(
    debug: Boolean,
    navController: NavHostController = rememberNavController(),
) {
    val context = LocalContext.current
    NavHost(navController = navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = {
                navController.navigate(Routes.CHAT) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }

        composable(Routes.CHAT) {
            val viewModel: ChatViewModel = hiltViewModel()
            val entryPoint = AppEntryPoint.from(context)
            ChatScreen(
                viewModel = viewModel,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenAttachment = { attachment ->
                    attachment.uri?.let { uri ->
                        navController.navigate(Routes.docPreview(uri, attachment.name))
                    }
                },
                ttsController = entryPoint.ttsController,
                voiceInputController = entryPoint.voiceInputController,
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                onCleared = {
                    Toast.makeText(context, R.string.settings_cleared, Toast.LENGTH_SHORT).show()
                },
            )
        }

        composable(Routes.LICENSES) {
            LicensesScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.DOC_PREVIEW,
            arguments = listOf(
                navArgument("uri") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType },
            ),
        ) { entry ->
            val uri = entry.arguments?.getString("uri").orEmpty()
            val name = entry.arguments?.getString("name").orEmpty()
            DocPreviewScreen(
                uriString = uri,
                fallbackName = name,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
