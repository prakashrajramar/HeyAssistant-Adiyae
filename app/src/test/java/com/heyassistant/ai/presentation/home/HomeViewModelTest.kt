package com.heyassistant.ai.presentation.home

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.heyassistant.ai.actions.PhoneActionExecutor
import com.heyassistant.ai.actions.alarm.AlarmHandler
import com.heyassistant.ai.actions.app.AppLaunchHandler
import com.heyassistant.ai.actions.navigation.NavigationHandler
import com.heyassistant.ai.actions.phone.PhoneAndSettingsHandler
import com.heyassistant.ai.ai.conversation.ConversationManager
import com.heyassistant.ai.ai.provider.AiProvider
import com.heyassistant.ai.ai.provider.AiRequest
import com.heyassistant.ai.ai.provider.AiResult
import com.heyassistant.ai.domain.model.AiProviderType
import com.heyassistant.ai.domain.model.AssistantSettings
import com.heyassistant.ai.domain.model.AssistantState
import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.ConversationSession
import com.heyassistant.ai.domain.model.MessageRole
import com.heyassistant.ai.domain.repository.ConversationRepository
import com.heyassistant.ai.domain.repository.SettingsRepository
import com.heyassistant.ai.domain.usecase.ProcessUserInputUseCase
import com.heyassistant.ai.voice.recognition.VoiceRecognitionEvent
import com.heyassistant.ai.voice.recognition.VoiceRecognizer
import com.heyassistant.ai.voice.speech.SpeechSynthesizer
import com.heyassistant.ai.voice.speech.TtsVoiceOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRecognizer: FakeVoiceRecognizer
    private lateinit var fakeTts: FakeSpeechSynthesizer
    private lateinit var fakeConversationRepo: FakeConversationRepository
    private lateinit var fakeSettingsRepo: FakeSettingsRepository
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val app = ApplicationProvider.getApplicationContext<Application>()
        fakeRecognizer = FakeVoiceRecognizer()
        fakeTts = FakeSpeechSynthesizer()
        fakeConversationRepo = FakeConversationRepository()
        fakeSettingsRepo = FakeSettingsRepository()

        val executor = PhoneActionExecutor(
            appLaunchHandler = AppLaunchHandler(app),
            alarmHandler = AlarmHandler(app),
            navigationHandler = NavigationHandler(app),
            phoneAndSettingsHandler = PhoneAndSettingsHandler(app)
        )
        val fakeBackendProvider = object : AiProvider {
            override val providerId = "fake_backend"
            override suspend fun generateReply(request: AiRequest): AiResult =
                AiResult.Success("Answer for: ${request.userMessage}", "FakeAI")
        }
        val conversationManager = ConversationManager(fakeBackendProvider, fakeBackendProvider)
        val useCase = ProcessUserInputUseCase(executor, conversationManager)

        viewModel = HomeViewModel(
            appContext = app,
            conversationRepository = fakeConversationRepo,
            settingsRepository = fakeSettingsRepo,
            processUserInputUseCase = useCase,
            phoneActionExecutor = executor,
            voiceRecognizer = fakeRecognizer,
            speechSynthesizer = fakeTts
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `speech recognition result triggers AI response and speaking state`() = runTest {
        advanceUntilIdle()
        fakeRecognizer.eventsFlow.emit(VoiceRecognitionEvent.ReadyForSpeech)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.assistantState is AssistantState.Listening)

        fakeRecognizer.eventsFlow.emit(VoiceRecognitionEvent.PartialResult("Explain"))
        advanceUntilIdle()
        assertEquals(
            "Explain",
            (viewModel.uiState.value.assistantState as AssistantState.Listening).partialTranscript
        )

        fakeRecognizer.eventsFlow.emit(VoiceRecognitionEvent.FinalResult("Explain gravity"))
        advanceUntilIdle()

        assertEquals("Answer for: Explain gravity", viewModel.uiState.value.latestAssistantReply)
        assertTrue(viewModel.uiState.value.assistantState is AssistantState.Speaking)
        assertEquals(1, fakeTts.speakCalls)
    }

    @Test
    fun `sending new text stops active TTS immediately`() = runTest {
        advanceUntilIdle()
        viewModel.onInputTextChanged("What is Kotlin?")
        viewModel.onSendTypedText()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.assistantState is AssistantState.Speaking)

        viewModel.onInputTextChanged("And Compose?")
        viewModel.onSendTypedText()
        advanceUntilIdle()

        assertTrue(fakeTts.stopCalls >= 2)
        assertEquals("Answer for: And Compose?", viewModel.uiState.value.latestAssistantReply)
    }

    @Test
    fun `sensitive call command prompts for user confirmation before executing`() = runTest {
        advanceUntilIdle()
        viewModel.onInputTextChanged("Call +15551234567")
        viewModel.onSendTypedText()
        advanceUntilIdle()

        val pending = viewModel.uiState.value.pendingConfirmation
        assertNotNull(pending)
        assertEquals("Confirm Phone Call", pending?.title)

        viewModel.dismissPendingAction()
        advanceUntilIdle()
        assertEquals("Okay, I cancelled that action.", viewModel.uiState.value.latestAssistantReply)
    }

    @Test
    fun `recognition error transitions assistant to Error state`() = runTest {
        advanceUntilIdle()
        fakeRecognizer.eventsFlow.emit(
            VoiceRecognitionEvent.Error(code = 7, message = "No speech detected", isTimeoutOrNoMatch = true)
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value.assistantState
        assertTrue(state is AssistantState.Error)
        assertEquals("No speech detected", (state as AssistantState.Error).message)
    }

    private class FakeVoiceRecognizer : VoiceRecognizer {
        val eventsFlow = MutableSharedFlow<VoiceRecognitionEvent>(extraBufferCapacity = 16)
        override val events: Flow<VoiceRecognitionEvent> = eventsFlow
        override var isListening: Boolean = false
        override fun isAvailable(): Boolean = true
        override fun startListening(languageTag: String) { isListening = true }
        override fun stopListening() { isListening = false }
        override fun cancel() { isListening = false }
        override fun release() { isListening = false }
    }

    private class FakeSpeechSynthesizer : SpeechSynthesizer {
        override val isSpeaking = MutableStateFlow(false)
        override val availableVoices: StateFlow<List<TtsVoiceOption>> = MutableStateFlow(emptyList())
        var speakCalls = 0
        var stopCalls = 0

        override fun speak(
            text: String,
            utteranceId: String,
            languageTag: String,
            voiceName: String,
            speechRate: Float,
            speechPitch: Float,
            onComplete: ((String) -> Unit)?
        ) {
            speakCalls++
            isSpeaking.value = true
        }

        override fun stop() {
            stopCalls++
            isSpeaking.value = false
        }

        override fun release() = Unit
    }

    private class FakeConversationRepository : ConversationRepository {
        private val sessions = MutableStateFlow<List<ConversationSession>>(emptyList())
        private val messages = MutableStateFlow<List<ConversationMessage>>(emptyList())

        override fun observeSessions(): Flow<List<ConversationSession>> = sessions
        override fun observeMessages(sessionId: String): Flow<List<ConversationMessage>> =
            messages.map { list -> list.filter { it.sessionId == sessionId } }

        override suspend fun getMessagesOnce(sessionId: String): List<ConversationMessage> =
            messages.value.filter { it.sessionId == sessionId }

        override suspend fun createSession(title: String): ConversationSession {
            val session = ConversationSession(UUID.randomUUID().toString(), title, 1L, 1L)
            sessions.value = sessions.value + session
            return session
        }

        override suspend fun ensureActiveSession(): ConversationSession =
            sessions.value.firstOrNull() ?: createSession()

        override suspend fun addMessage(message: ConversationMessage) {
            messages.value = messages.value + message
        }

        override suspend fun updateMessage(message: ConversationMessage) {
            messages.value = messages.value.map { if (it.id == message.id) message else it }
        }

        override suspend fun deleteSession(sessionId: String) {
            sessions.value = sessions.value.filterNot { it.id == sessionId }
            messages.value = messages.value.filterNot { it.sessionId == sessionId }
        }

        override suspend fun clearAllHistory() {
            sessions.value = emptyList()
            messages.value = emptyList()
        }

        override suspend fun pruneOlderThan(cutoffEpochMillis: Long) = Unit
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val state = MutableStateFlow(AssistantSettings())
        private var key = ""
        override val settingsFlow: Flow<AssistantSettings> = state
        override suspend fun getSettingsOnce(): AssistantSettings = state.value
        override suspend fun setWakeWordEnabled(enabled: Boolean) { state.value = state.value.copy(wakeWordEnabled = enabled) }
        override suspend fun setWakeWordSensitivity(sensitivity: Float) { state.value = state.value.copy(wakeWordSensitivity = sensitivity) }
        override suspend fun setLanguageTag(languageTag: String) { state.value = state.value.copy(languageTag = languageTag) }
        override suspend fun setVoiceName(voiceName: String) { state.value = state.value.copy(voiceName = voiceName) }
        override suspend fun setSpeechRate(rate: Float) { state.value = state.value.copy(speechRate = rate) }
        override suspend fun setSpeechPitch(pitch: Float) { state.value = state.value.copy(speechPitch = pitch) }
        override suspend fun setAiProviderType(providerType: AiProviderType) { state.value = state.value.copy(aiProviderType = providerType) }
        override suspend fun setBackendBaseUrl(url: String) { state.value = state.value.copy(backendBaseUrl = url) }
        override suspend fun setStoreConversationHistory(enabled: Boolean) { state.value = state.value.copy(storeConversationHistory = enabled) }
        override suspend fun setConciseResponses(enabled: Boolean) { state.value = state.value.copy(conciseResponses = enabled) }
        override suspend fun setAutoSpeakResponses(enabled: Boolean) { state.value = state.value.copy(autoSpeakResponses = enabled) }
        override suspend fun setAutoCleanupDays(days: Int) { state.value = state.value.copy(autoCleanupDays = days) }
        override suspend fun setPicovoiceAccessKey(accessKey: String) { key = accessKey }
        override suspend fun getPicovoiceAccessKey(): String = key
        override suspend fun setXiaomiBatteryPromptDismissed(dismissed: Boolean) = Unit
    }
}
