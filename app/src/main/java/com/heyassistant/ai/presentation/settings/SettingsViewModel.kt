package com.heyassistant.ai.presentation.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heyassistant.ai.domain.model.AiProviderType
import com.heyassistant.ai.domain.model.AssistantSettings
import com.heyassistant.ai.domain.model.WakeWordStatus
import com.heyassistant.ai.domain.repository.ConversationRepository
import com.heyassistant.ai.domain.repository.SettingsRepository
import com.heyassistant.ai.service.WakeWordForegroundService
import com.heyassistant.ai.utils.PermissionHelper
import com.heyassistant.ai.utils.XiaomiCompatibilityHelper
import com.heyassistant.ai.voice.speech.SpeechSynthesizer
import com.heyassistant.ai.voice.speech.TtsVoiceOption
import com.heyassistant.ai.voice.wakeword.WakeWordEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LanguageOption(val tag: String, val label: String)

data class SettingsUiState(
    val settings: AssistantSettings = AssistantSettings(),
    val availableVoices: List<TtsVoiceOption> = emptyList(),
    val micPermissionGranted: Boolean = false,
    val notificationPermissionGranted: Boolean = true,
    val isWakeWordServiceRunning: Boolean = false,
    val wakeWordStatus: WakeWordStatus = WakeWordStatus.Disabled,
    val hasCustomWakeWordModel: Boolean = false,
    val isXiaomiDevice: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = true,
    val statusBanner: String? = null
)

class SettingsViewModel(
    private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val conversationRepository: ConversationRepository,
    private val speechSynthesizer: SpeechSynthesizer,
    private val wakeWordEngine: WakeWordEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    val supportedLanguages = listOf(
        LanguageOption("en-US", "English (United States)"),
        LanguageOption("en-GB", "English (United Kingdom)"),
        LanguageOption("hi-IN", "Hindi (India)"),
        LanguageOption("es-ES", "Spanish (Spain)"),
        LanguageOption("fr-FR", "French (France)"),
        LanguageOption("de-DE", "German (Germany)"),
        LanguageOption("ja-JP", "Japanese (Japan)")
    )

    init {
        refreshDiagnostics()

        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            speechSynthesizer.availableVoices.collect { voices ->
                _uiState.update { it.copy(availableVoices = voices) }
            }
        }
        viewModelScope.launch {
            WakeWordForegroundService.serviceRunning.collect { running ->
                _uiState.update { it.copy(isWakeWordServiceRunning = running) }
            }
        }
        viewModelScope.launch {
            WakeWordForegroundService.wakeWordStatus.collect { status ->
                _uiState.update { it.copy(wakeWordStatus = status) }
            }
        }
    }

    fun refreshDiagnostics() {
        _uiState.update {
            it.copy(
                micPermissionGranted = PermissionHelper.hasRecordAudioPermission(appContext),
                notificationPermissionGranted = PermissionHelper.hasNotificationPermission(appContext),
                hasCustomWakeWordModel = wakeWordEngine.hasCustomKeywordAsset(),
                isXiaomiDevice = XiaomiCompatibilityHelper.isXiaomiOrRedmiDevice(),
                ignoringBatteryOptimizations = XiaomiCompatibilityHelper.isIgnoringBatteryOptimizations(appContext)
            )
        }
    }

    
fun setWakeWordEnabled(enabled: Boolean) {
    viewModelScope.launch {

        if (!enabled) {
            settingsRepository.setWakeWordEnabled(false)
            WakeWordForegroundService.stop(appContext)

            _uiState.update {
                it.copy(
                    statusBanner = "Wake-word listening disabled."
                )
            }

            return@launch
        }

        if (!PermissionHelper.hasRecordAudioPermission(appContext)) {

            WakeWordForegroundService.updateExternalStatus(
                WakeWordStatus.PermissionDenied
            )

            _uiState.update {
                it.copy(
                    statusBanner = "Grant microphone permission before enabling wake-word listening."
                )
            }

            return@launch
        }

        if (!wakeWordEngine.hasCustomKeywordAsset()) {

            WakeWordForegroundService.updateExternalStatus(
                WakeWordStatus.MissingModelFile
            )

            _uiState.update {
                it.copy(
                    statusBanner = "OpenWakeWord ONNX models are missing from assets/models."
                )
            }

            return@launch
        }

        try {

            settingsRepository.setWakeWordEnabled(true)

            WakeWordForegroundService.start(appContext)

            _uiState.update {
                it.copy(
                    statusBanner = "Starting offline OpenWakeWord engine..."
                )
            }

        } catch (e: Exception) {

            settingsRepository.setWakeWordEnabled(false)

            WakeWordForegroundService.updateExternalStatus(
                WakeWordStatus.Error(
                    e.message ?: "Unable to start wake-word service"
                )
            )

            _uiState.update {
                it.copy(
                    statusBanner = "Unable to start wake-word listening."
                )
            }
        }
    }
}


    fun setWakeWordSensitivity(sensitivity: Float) {
        viewModelScope.launch {
            settingsRepository.setWakeWordSensitivity(sensitivity)
        }
    }

    fun savePicovoiceAccessKey(rawKey: String) {
        viewModelScope.launch {
            settingsRepository.setPicovoiceAccessKey(rawKey)
            _uiState.update {
                it.copy(
                    statusBanner = if (rawKey.isBlank()) {
                        "Picovoice AccessKey cleared."
                    } else {
                        "Picovoice AccessKey saved locally (hidden for security)."
                    }
                )
            }
        }
    }

    fun setLanguageTag(tag: String) {
        viewModelScope.launch {
            settingsRepository.setLanguageTag(tag)
        }
    }

    fun setVoiceName(voiceName: String) {
        viewModelScope.launch {
            settingsRepository.setVoiceName(voiceName)
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            settingsRepository.setSpeechRate(rate)
        }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch {
            settingsRepository.setSpeechPitch(pitch)
        }
    }

    fun previewVoice() {
        val current = _uiState.value.settings
        speechSynthesizer.stop()
        speechSynthesizer.speak(
            text = "Hello! I'm Hey Assistant. This is how my voice sounds right now.",
            utteranceId = "voice_preview_${System.currentTimeMillis()}",
            languageTag = current.languageTag,
            voiceName = current.voiceName,
            speechRate = current.speechRate,
            speechPitch = current.speechPitch
        )
    }

    fun setAiProviderType(type: AiProviderType) {
        viewModelScope.launch {
            settingsRepository.setAiProviderType(type)
        }
    }

    fun setBackendBaseUrl(url: String) {
        viewModelScope.launch {
            settingsRepository.setBackendBaseUrl(url)
            _uiState.update { it.copy(statusBanner = "Backend URL updated.") }
        }
    }

    fun setStoreConversationHistory(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setStoreConversationHistory(enabled)
        }
    }

    fun setConciseResponses(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setConciseResponses(enabled)
        }
    }

    fun setAutoSpeakResponses(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoSpeakResponses(enabled)
        }
    }

    fun setAutoCleanupDays(days: Int) {
        viewModelScope.launch {
            settingsRepository.setAutoCleanupDays(days)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            conversationRepository.clearAllHistory()
            _uiState.update { it.copy(statusBanner = "All local conversation history cleared.") }
        }
    }

    fun openBatterySettings() {
        XiaomiCompatibilityHelper.openBatteryOptimizationSettings(appContext)
    }

    fun openMiuiAutostart() {
        XiaomiCompatibilityHelper.openMiuiAutostartSettings(appContext)
    }

    fun openAppPermissionSettings() {
        val intent = android.content.Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", appContext.packageName, null)
        ).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }
}
