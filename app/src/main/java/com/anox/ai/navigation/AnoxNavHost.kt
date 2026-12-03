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
import com.anox.ai.feature.onboarding.OnboardingScreen
import com.anox.ai.feature.preview.PreviewGalleryScreen
import com.anox.ai.feature.settings.ApiKeyScreen
import com.anox.ai.feature.settings.LicensesScreen
import com.anox.ai.feature.settings.SearchConfigScreen
import com.anox.ai.feature.settings.SettingsScreen
import com.anox.ai.feature.splash.SplashScreen

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val CHAT = "chat"
    const val SETTINGS = "settings"
    const val API_KEY = "api_key"
    const val LICENSES = "licenses"
    const val PREVIEW = "preview"
    const val SEARCH_CONFIG = "search_config"
    const val DOC_PREVIEW = "doc_preview/{uri}/{name}"
    fun docPreview(uri: String, name: String) = "doc_preview/${Uri.encode(uri)}/${Uri.encode(name)}"
}

/**
 * App navigation graph (PRD 12): splash decides onboarding vs chat on the
 * first frame; settings/key/licenses sit above chat; the debug preview
 * gallery is only linked when [debug] is true.
 */
@Composable
fun AnoxNavHost(
    debug: Boolean,
    navController: NavHostController = rememberNavController(),
) {
    val context = LocalContext.current
    NavHost(navController = navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = { playOnboarding ->
                val destination = if (playOnboarding) Routes.ONBOARDING else Routes.CHAT
                navController.navigate(destination) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            })
        }

        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onConnected = {
                    navController.navigate(Routes.CHAT) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.CHAT) {
            val viewModel: ChatViewModel = hiltViewModel()
            val app = context.applicationContext as com.anox.ai.AnoxApplication
            ChatScreen(
                viewModel = viewModel,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenPreview = if (debug) {
                    { navController.navigate(Routes.PREVIEW) }
                } else {
                    null
                },
                onOpenAttachment = { attachment ->
                    attachment.uri?.let { uri ->
                        navController.navigate(Routes.docPreview(uri, attachment.name))
                    }
                },
                ttsController = app.ttsController,
                voiceInputController = app.voiceInputController,
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenApiKey = { navController.navigate(Routes.API_KEY) },
                onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                onOpenSearchConfig = { navController.navigate(Routes.SEARCH_CONFIG) },
                onOpenPreview = if (debug) {
                    { navController.navigate(Routes.PREVIEW) }
                } else {
                    null
                },
                onCleared = {
                    Toast.makeText(context, R.string.settings_cleared, Toast.LENGTH_SHORT).show()
                },
            )
        }

        composable(Routes.API_KEY) {
            ApiKeyScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.SEARCH_CONFIG) {
            SearchConfigScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.LICENSES) {
            LicensesScreen(onBack = { navController.popBackStack() })
        }

        if (debug) {
            composable(Routes.PREVIEW) {
                PreviewGalleryScreen(onBack = { navController.popBackStack() })
            }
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
