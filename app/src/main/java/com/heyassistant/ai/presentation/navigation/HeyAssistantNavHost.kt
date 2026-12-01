package com.heyassistant.ai.presentation.navigation

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.heyassistant.ai.di.HeyAssistantViewModelFactory
import com.heyassistant.ai.presentation.history.HistoryScreen
import com.heyassistant.ai.presentation.history.HistoryViewModel
import com.heyassistant.ai.presentation.home.HomeScreen
import com.heyassistant.ai.presentation.home.HomeViewModel
import com.heyassistant.ai.presentation.settings.SettingsScreen
import com.heyassistant.ai.presentation.settings.SettingsViewModel

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

@Composable
fun HeyAssistantNavHost(
    listenTriggerNonce: Long,
    triggeredFromWakeWord: Boolean
) {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as Application
    val factory = HeyAssistantViewModelFactory(app)
    val homeViewModel: HomeViewModel = viewModel(factory = factory)

    LaunchedEffect(listenTriggerNonce) {
        if (listenTriggerNonce > 0L) {
            navController.popBackStack(Routes.HOME, inclusive = false)
            if (triggeredFromWakeWord) {
                homeViewModel.activateVoiceFromWakeWord()
            } else {
                homeViewModel.onMicOrOrbPressed()
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                viewModel = homeViewModel,
                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.HISTORY) {
            val historyViewModel: HistoryViewModel = viewModel(factory = factory)
            HistoryScreen(
                viewModel = historyViewModel,
                onSelectSession = { sessionId ->
                    homeViewModel.openSession(sessionId)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
            SettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
