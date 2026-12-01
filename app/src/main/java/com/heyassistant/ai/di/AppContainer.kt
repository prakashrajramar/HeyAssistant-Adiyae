package com.heyassistant.ai.di

import android.content.Context
import com.heyassistant.ai.actions.PhoneActionExecutor
import com.heyassistant.ai.actions.alarm.AlarmHandler
import com.heyassistant.ai.actions.app.AppLaunchHandler
import com.heyassistant.ai.actions.navigation.NavigationHandler
import com.heyassistant.ai.actions.phone.PhoneAndSettingsHandler
import com.heyassistant.ai.ai.conversation.ConversationManager
import com.heyassistant.ai.ai.provider.BackendProxyAiProvider
import com.heyassistant.ai.ai.provider.OnDeviceFallbackAiProvider
import com.heyassistant.ai.data.auth.AuthSessionStore
import com.heyassistant.ai.data.auth.SupabaseAuthClient
import com.heyassistant.ai.data.local.db.HeyAssistantDatabase
import com.heyassistant.ai.data.local.prefs.SettingsDataStore
import com.heyassistant.ai.data.remote.BackendAiClient
import com.heyassistant.ai.data.repository.ConversationRepositoryImpl
import com.heyassistant.ai.data.repository.SettingsRepositoryImpl
import com.heyassistant.ai.domain.repository.ConversationRepository
import com.heyassistant.ai.domain.repository.SettingsRepository
import com.heyassistant.ai.domain.usecase.ProcessUserInputUseCase
import com.heyassistant.ai.voice.recognition.AndroidSpeechRecognizerEngine
import com.heyassistant.ai.voice.recognition.VoiceRecognizer
import com.heyassistant.ai.voice.speech.AndroidTtsEngine
import com.heyassistant.ai.voice.speech.SpeechSynthesizer
import com.heyassistant.ai.voice.wakeword.OpenWakeWordEngine
import com.heyassistant.ai.voice.wakeword.WakeWordEngine

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    // Supabase secure session storage
    private val authSessionStore: AuthSessionStore by lazy {
        AuthSessionStore(appContext)
    }

    // Supabase authentication
    val authClient: SupabaseAuthClient by lazy {
        SupabaseAuthClient(authSessionStore)
    }

    // Local Room database
    private val database: HeyAssistantDatabase by lazy {
        HeyAssistantDatabase.create(appContext)
    }

    // Application settings
    private val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(settingsDataStore)
    }

    // Conversation repository
    val conversationRepository: ConversationRepository by lazy {
        ConversationRepositoryImpl(database.conversationDao())
    }

    // Cloud AI backend client
    val backendAiClient: BackendAiClient by lazy {
        BackendAiClient(
            accessTokenProvider = {
                authClient.getAccessToken()
        }
    )
}

    // AI conversation manager
    val conversationManager: ConversationManager by lazy {
        ConversationManager(
            backendProvider = BackendProxyAiProvider(
                backendAiClient
            ),
            localProvider = OnDeviceFallbackAiProvider()
        )
    }

    // Android phone actions
    val phoneActionExecutor: PhoneActionExecutor by lazy {
        PhoneActionExecutor(
            appLaunchHandler = AppLaunchHandler(appContext),
            alarmHandler = AlarmHandler(appContext),
            navigationHandler = NavigationHandler(appContext),
            phoneAndSettingsHandler = PhoneAndSettingsHandler(
                appContext
            )
        )
    }

    // User input processing
    val processUserInputUseCase: ProcessUserInputUseCase by lazy {
        ProcessUserInputUseCase(
            actionExecutor = phoneActionExecutor,
            conversationManager = conversationManager
        )
    }

    // Speech recognition
    val voiceRecognizer: VoiceRecognizer by lazy {
        AndroidSpeechRecognizerEngine(appContext)
    }

    // Text-to-speech
    val speechSynthesizer: SpeechSynthesizer by lazy {
        AndroidTtsEngine(appContext)
    }

    // Hey Assistant wake word
    val wakeWordEngine: WakeWordEngine by lazy {
        OpenWakeWordEngine(appContext)
    }
}