package com.heyassistant.ai.di

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.heyassistant.ai.HeyAssistantApp
import com.heyassistant.ai.presentation.history.HistoryViewModel
import com.heyassistant.ai.presentation.home.HomeViewModel
import com.heyassistant.ai.presentation.settings.SettingsViewModel

class HeyAssistantViewModelFactory(
    private val app: Application
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val container = (app as HeyAssistantApp).container
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(
                appContext = app,
                conversationRepository = container.conversationRepository,
                settingsRepository = container.settingsRepository,
                processUserInputUseCase = container.processUserInputUseCase,
                phoneActionExecutor = container.phoneActionExecutor,
                voiceRecognizer = container.voiceRecognizer,
                speechSynthesizer = container.speechSynthesizer
            ) as T

            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> HistoryViewModel(
                conversationRepository = container.conversationRepository
            ) as T

            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(
                appContext = app,
                settingsRepository = container.settingsRepository,
                conversationRepository = container.conversationRepository,
                speechSynthesizer = container.speechSynthesizer,
                wakeWordEngine = container.wakeWordEngine
            ) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
