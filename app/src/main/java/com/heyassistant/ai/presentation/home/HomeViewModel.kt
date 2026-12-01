package com.heyassistant.ai.presentation.home

import android.content.Context
import com.heyassistant.ai.actions.PhoneActionExecutor
import com.heyassistant.ai.ai.conversation.ConversationManager
import com.heyassistant.ai.domain.model.ActionExecutionResult
import com.heyassistant.ai.domain.model.AssistantSettings
import com.heyassistant.ai.domain.model.AssistantState
import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.MessageInputSource
import com.heyassistant.ai.domain.model.MessageRole
import com.heyassistant.ai.domain.model.PhoneAction
import com.heyassistant.ai.domain.model.WakeWordStatus
import com.heyassistant.ai.domain.repository.ConversationRepository
import com.heyassistant.ai.domain.repository.SettingsRepository
import com.heyassistant.ai.domain.usecase.AssistantTurnResult
import com.heyassistant.ai.domain.usecase.ProcessUserInputUseCase
import com.heyassistant.ai.service.WakeWordForegroundService
import com.heyassistant.ai.utils.PermissionHelper
import com.heyassistant.ai.voice.recognition.VoiceRecognitionEvent
import com.heyassistant.ai.voice.recognition.VoiceRecognizer
import com.heyassistant.ai.voice.speech.SpeechSynthesizer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PendingConfirmation(
    val action: PhoneAction,
    val title: String,
    val detail: String
)

data class HomeUiState(
    val assistantState: AssistantState = AssistantState.Idle,
    val activeSessionId: String = "",
    val messages: List<ConversationMessage> = emptyList(),
    val inputText: String = "",
    val lastRecognizedSpeech: String = "",
    val latestAssistantReply: String = ConversationManager.DEFAULT_GREETING,
    val settings: AssistantSettings = AssistantSettings(),
    val wakeWordStatus: WakeWordStatus = WakeWordStatus.Disabled,
    val pendingConfirmation: PendingConfirmation? = null,
    val showMicRationale: Boolean = false
)

sealed interface HomeUiEvent {
    data object RequestRecordAudioPermission : HomeUiEvent
    data class ShowSnackbar(val message: String) : HomeUiEvent
}

class HomeViewModel(
    private val appContext: Context,
    private val conversationRepository: ConversationRepository,
    private val settingsRepository: SettingsRepository,
    private val processUserInputUseCase: ProcessUserInputUseCase,
    private val phoneActionExecutor: PhoneActionExecutor,
    private val voiceRecognizer: VoiceRecognizer,
    private val speechSynthesizer: SpeechSynthesizer
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _uiEvents = MutableSharedFlow<HomeUiEvent>(extraBufferCapacity = 8)
    val uiEvents: SharedFlow<HomeUiEvent> = _uiEvents.asSharedFlow()

    private var sessionObserverJob: Job? = null
    private var activeProcessingJob: Job? = null
    private var activeInputSource: MessageInputSource = MessageInputSource.VOICE
    private var lastUserPromptForRetry: String? = null

    init {
        observeSettings()
        observeVoiceEvents()
        observeTtsState()
        observeWakeWordStatus()
        initializeSession()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    private fun observeWakeWordStatus() {
        viewModelScope.launch {
            WakeWordForegroundService.wakeWordStatus.collect { status ->
                _uiState.update { it.copy(wakeWordStatus = status) }
            }
        }
        viewModelScope.launch {
            WakeWordForegroundService.wakeWordDetections.collect {
                activateVoiceFromWakeWord()
            }
        }
    }

    private fun observeTtsState() {
        viewModelScope.launch {
            speechSynthesizer.isSpeaking.collect { speaking ->
                val current = _uiState.value.assistantState
                if (!speaking && current is AssistantState.Speaking) {
                    _uiState.update { it.copy(assistantState = AssistantState.Idle) }
                }
            }
        }
    }

    private fun observeVoiceEvents() {
        viewModelScope.launch {
            voiceRecognizer.events.collect { event ->
                when (event) {
                    VoiceRecognitionEvent.ReadyForSpeech -> {
                        _uiState.update {
                            it.copy(assistantState = AssistantState.Listening())
                        }
                    }

                    VoiceRecognitionEvent.BeginningOfSpeech -> Unit

                    is VoiceRecognitionEvent.RmsChanged -> {
                        val current = _uiState.value.assistantState
                        if (current is AssistantState.Listening) {
                            _uiState.update {
                                it.copy(
                                    assistantState = current.copy(audioLevelNormalized = event.normalizedLevel)
                                )
                            }
                        }
                    }

                    is VoiceRecognitionEvent.PartialResult -> {
                        _uiState.update {
                            it.copy(
                                lastRecognizedSpeech = event.text,
                                assistantState = AssistantState.Listening(
                                    partialTranscript = event.text,
                                    audioLevelNormalized = (it.assistantState as? AssistantState.Listening)
                                        ?.audioLevelNormalized ?: 0.35f
                                )
                            )
                        }
                    }

                    is VoiceRecognitionEvent.FinalResult -> {
                        _uiState.update { it.copy(lastRecognizedSpeech = event.text) }
                        processSubmittedInput(event.text, activeInputSource)
                    }

                    is VoiceRecognitionEvent.Error -> {
                        _uiState.update {
                            it.copy(
                                assistantState = AssistantState.Error(
                                    message = event.message,
                                    recoverable = true
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun initializeSession() {
        viewModelScope.launch {
            val session = conversationRepository.ensureActiveSession()
            bindSession(session.id)
        }
    }

    fun openSession(sessionId: String) {
        if (sessionId.isBlank()) return
        bindSession(sessionId)
    }

    fun startNewConversation() {
        speechSynthesizer.stop()
        voiceRecognizer.cancel()
        viewModelScope.launch {
            val session = conversationRepository.createSession("New Conversation")
            bindSession(session.id)
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.Idle,
                    lastRecognizedSpeech = "",
                    latestAssistantReply = ConversationManager.DEFAULT_GREETING
                )
            }
        }
    }

    fun clearCurrentConversation() {
        val sessionId = _uiState.value.activeSessionId
        speechSynthesizer.stop()
        viewModelScope.launch {
            if (sessionId.isNotBlank()) {
                conversationRepository.deleteSession(sessionId)
            }
            val newSession = conversationRepository.createSession("New Conversation")
            bindSession(newSession.id)
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.Idle,
                    messages = emptyList(),
                    lastRecognizedSpeech = "",
                    latestAssistantReply = ConversationManager.DEFAULT_GREETING
                )
            }
        }
    }

    private fun bindSession(sessionId: String) {
        sessionObserverJob?.cancel()
        _uiState.update { it.copy(activeSessionId = sessionId) }
        sessionObserverJob = viewModelScope.launch {
            conversationRepository.observeMessages(sessionId).collect { messages ->
                val latestAssistant = messages.lastOrNull { it.role == MessageRole.ASSISTANT }?.content
                    ?: ConversationManager.DEFAULT_GREETING
                val latestUser = messages.lastOrNull { it.role == MessageRole.USER }?.content.orEmpty()
                _uiState.update {
                    it.copy(
                        messages = messages,
                        latestAssistantReply = latestAssistant,
                        lastRecognizedSpeech = latestUser.ifBlank { it.lastRecognizedSpeech }
                    )
                }
            }
        }
    }

    fun onInputTextChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun onSendTypedText() {
        val text = _uiState.value.inputText.trim()
        if (text.isEmpty()) return
        _uiState.update { it.copy(inputText = "", lastRecognizedSpeech = text) }
        processSubmittedInput(text, MessageInputSource.TEXT)
    }

    fun onSuggestionClicked(prompt: String) {
        _uiState.update { it.copy(lastRecognizedSpeech = prompt) }
        processSubmittedInput(prompt, MessageInputSource.TEXT)
    }

    fun onMicOrOrbPressed() {
        when (_uiState.value.assistantState) {
            is AssistantState.Speaking -> {
                stopSpeaking()
            }
            is AssistantState.Listening -> {
                voiceRecognizer.stopListening()
            }
            is AssistantState.Processing -> Unit
            AssistantState.Idle, is AssistantState.Error -> {
                startVoiceListening(MessageInputSource.VOICE)
            }
        }
    }

    fun activateVoiceFromWakeWord() {
        if (_uiState.value.assistantState is AssistantState.Listening ||
            _uiState.value.assistantState is AssistantState.Processing
        ) {
            return
        }
        startVoiceListening(MessageInputSource.WAKE_WORD)
    }

    private fun startVoiceListening(source: MessageInputSource) {
        speechSynthesizer.stop()

        if (!PermissionHelper.hasRecordAudioPermission(appContext)) {
            _uiState.update { it.copy(showMicRationale = true) }
            return
        }

        if (!voiceRecognizer.isAvailable()) {
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.Error(
                        "On-device or Google speech recognition is unavailable. You can still type below."
                    )
                )
            }
            return
        }

        activeInputSource = source
        _uiState.update {
            it.copy(assistantState = AssistantState.Listening(partialTranscript = "", audioLevelNormalized = 0.1f))
        }
        voiceRecognizer.startListening(_uiState.value.settings.languageTag)
    }

    fun dismissMicRationale() {
        _uiState.update { it.copy(showMicRationale = false) }
    }

    fun requestMicrophonePermission() {
        _uiState.update { it.copy(showMicRationale = false) }
        _uiEvents.tryEmit(HomeUiEvent.RequestRecordAudioPermission)
    }

    fun onMicrophonePermissionResult(granted: Boolean) {
        if (granted) {
            startVoiceListening(MessageInputSource.VOICE)
        } else {
            _uiEvents.tryEmit(
                HomeUiEvent.ShowSnackbar("Microphone denied. Type messages or grant access in Settings.")
            )
        }
    }

    fun stopSpeaking() {
        speechSynthesizer.stop()
        if (_uiState.value.assistantState is AssistantState.Speaking) {
            _uiState.update { it.copy(assistantState = AssistantState.Idle) }
        }
    }

    fun retryLastPrompt() {
        val prompt = lastUserPromptForRetry
            ?: _uiState.value.messages.lastOrNull { it.role == MessageRole.USER }?.content
            ?: return
        processSubmittedInput(prompt, MessageInputSource.TEXT)
    }

    fun speakMessage(message: ConversationMessage) {
        if (message.content.isBlank()) return
        speechSynthesizer.stop()
        val settings = _uiState.value.settings
        _uiState.update {
            it.copy(
                assistantState = AssistantState.Speaking(
                    responseText = message.content,
                    messageId = message.id
                )
            )
        }
        speechSynthesizer.speak(
            text = message.content,
            utteranceId = message.id,
            languageTag = settings.languageTag,
            voiceName = settings.voiceName,
            speechRate = settings.speechRate,
            speechPitch = settings.speechPitch
        ) {
            _uiState.update { state ->
                if (state.assistantState is AssistantState.Speaking) {
                    state.copy(assistantState = AssistantState.Idle)
                } else {
                    state
                }
            }
        }
    }

    fun confirmPendingAction() {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null) }

        viewModelScope.launch {
            val result = phoneActionExecutor.execute(pending.action, confirmed = true)
            when (result) {
                is ActionExecutionResult.Success -> {
                    recordAndSpeakAssistantReply(
                        text = result.spokenMessage,
                        actionSummary = result.actionSummary,
                        isError = false
                    )
                }
                is ActionExecutionResult.Failure -> {
                    recordAndSpeakAssistantReply(
                        text = result.reason,
                        actionSummary = null,
                        isError = true
                    )
                }
                is ActionExecutionResult.NeedsConfirmation -> Unit
            }
        }
    }

    fun dismissPendingAction() {
        _uiState.update { it.copy(pendingConfirmation = null) }
        viewModelScope.launch {
            recordAndSpeakAssistantReply(
                text = "Okay, I cancelled that action.",
                actionSummary = "Cancelled by user",
                isError = false
            )
        }
    }

    private fun processSubmittedInput(userText: String, source: MessageInputSource) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return

        // Stop active speech immediately whenever a new request starts
        speechSynthesizer.stop()
        voiceRecognizer.cancel()
        lastUserPromptForRetry = trimmed

        activeProcessingJob?.cancel()
        activeProcessingJob = viewModelScope.launch {
            val settings = settingsRepository.getSettingsOnce()
            val sessionId = _uiState.value.activeSessionId.ifBlank {
                val session = conversationRepository.ensureActiveSession()
                bindSession(session.id)
                session.id
            }

            val userMsg = ConversationMessage(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                role = MessageRole.USER,
                content = trimmed,
                timestampMillis = System.currentTimeMillis(),
                source = source
            )
            appendMessage(userMsg, persist = settings.storeConversationHistory)

            _uiState.update {
                it.copy(assistantState = AssistantState.Processing(userTranscript = trimmed))
            }

            val historySnapshot = _uiState.value.messages
            when (val turnResult = processUserInputUseCase(trimmed, historySnapshot, settings)) {
                is AssistantTurnResult.ConfirmationRequired -> {
                    _uiState.update {
                        it.copy(
                            assistantState = AssistantState.Idle,
                            pendingConfirmation = PendingConfirmation(
                                action = turnResult.action,
                                title = turnResult.title,
                                detail = turnResult.detail
                            )
                        )
                    }
                }
                is AssistantTurnResult.Reply -> {
                    recordAndSpeakAssistantReply(
                        text = turnResult.text,
                        actionSummary = turnResult.actionSummary,
                        isError = turnResult.isError
                    )
                }
            }
        }
    }

    private suspend fun recordAndSpeakAssistantReply(
        text: String,
        actionSummary: String?,
        isError: Boolean
    ) {
        val settings = _uiState.value.settings
        val sessionId = _uiState.value.activeSessionId
        val assistantMsg = ConversationMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = MessageRole.ASSISTANT,
            content = text,
            timestampMillis = System.currentTimeMillis(),
            actionSummary = actionSummary,
            isError = isError
        )
        appendMessage(assistantMsg, persist = settings.storeConversationHistory)

        _uiState.update { it.copy(latestAssistantReply = text) }

        if (settings.autoSpeakResponses) {
            speakMessage(assistantMsg)
        } else {
            _uiState.update {
                it.copy(
                    assistantState = if (isError) {
                        AssistantState.Error(text)
                    } else {
                        AssistantState.Idle
                    }
                )
            }
        }
    }

    private suspend fun appendMessage(message: ConversationMessage, persist: Boolean) {
        if (persist) {
            conversationRepository.addMessage(message)
        } else {
            _uiState.update { state ->
                state.copy(messages = state.messages + message)
            }
        }
    }

    override fun onCleared() {
        voiceRecognizer.release()
        super.onCleared()
    }
}
