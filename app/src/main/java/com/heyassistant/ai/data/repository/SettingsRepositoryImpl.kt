package com.heyassistant.ai.data.repository

import com.heyassistant.ai.data.local.prefs.SettingsDataStore
import com.heyassistant.ai.domain.model.AiProviderType
import com.heyassistant.ai.domain.model.AssistantSettings
import com.heyassistant.ai.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val dataStore: SettingsDataStore
) : SettingsRepository {

    override val settingsFlow: Flow<AssistantSettings> = dataStore.settingsFlow

    override suspend fun getSettingsOnce(): AssistantSettings = dataStore.getSettingsOnce()
    override suspend fun setWakeWordEnabled(enabled: Boolean) = dataStore.setWakeWordEnabled(enabled)
    override suspend fun setWakeWordSensitivity(sensitivity: Float) = dataStore.setWakeWordSensitivity(sensitivity)
    override suspend fun setLanguageTag(languageTag: String) = dataStore.setLanguageTag(languageTag)
    override suspend fun setVoiceName(voiceName: String) = dataStore.setVoiceName(voiceName)
    override suspend fun setSpeechRate(rate: Float) = dataStore.setSpeechRate(rate)
    override suspend fun setSpeechPitch(pitch: Float) = dataStore.setSpeechPitch(pitch)
    override suspend fun setAiProviderType(providerType: AiProviderType) = dataStore.setAiProviderType(providerType)
    override suspend fun setBackendBaseUrl(url: String) = dataStore.setBackendBaseUrl(url)
    override suspend fun setStoreConversationHistory(enabled: Boolean) = dataStore.setStoreConversationHistory(enabled)
    override suspend fun setConciseResponses(enabled: Boolean) = dataStore.setConciseResponses(enabled)
    override suspend fun setAutoSpeakResponses(enabled: Boolean) = dataStore.setAutoSpeakResponses(enabled)
    override suspend fun setAutoCleanupDays(days: Int) = dataStore.setAutoCleanupDays(days)
    override suspend fun setPicovoiceAccessKey(accessKey: String) = dataStore.setPicovoiceAccessKey(accessKey)
    override suspend fun getPicovoiceAccessKey(): String = dataStore.getPicovoiceAccessKey()
    override suspend fun setXiaomiBatteryPromptDismissed(dismissed: Boolean) = dataStore.setXiaomiBatteryPromptDismissed(dismissed)
}
