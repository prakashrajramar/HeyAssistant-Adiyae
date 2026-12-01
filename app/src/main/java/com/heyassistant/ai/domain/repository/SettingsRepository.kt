package com.heyassistant.ai.domain.repository

import com.heyassistant.ai.domain.model.AiProviderType
import com.heyassistant.ai.domain.model.AssistantSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settingsFlow: Flow<AssistantSettings>
    suspend fun getSettingsOnce(): AssistantSettings
    suspend fun setWakeWordEnabled(enabled: Boolean)
    suspend fun setWakeWordSensitivity(sensitivity: Float)
    suspend fun setLanguageTag(languageTag: String)
    suspend fun setVoiceName(voiceName: String)
    suspend fun setSpeechRate(rate: Float)
    suspend fun setSpeechPitch(pitch: Float)
    suspend fun setAiProviderType(providerType: AiProviderType)
    suspend fun setBackendBaseUrl(url: String)
    suspend fun setStoreConversationHistory(enabled: Boolean)
    suspend fun setConciseResponses(enabled: Boolean)
    suspend fun setAutoSpeakResponses(enabled: Boolean)
    suspend fun setAutoCleanupDays(days: Int)
    suspend fun setPicovoiceAccessKey(accessKey: String)
    suspend fun getPicovoiceAccessKey(): String
    suspend fun setXiaomiBatteryPromptDismissed(dismissed: Boolean)
}
