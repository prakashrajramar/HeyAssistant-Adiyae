package com.heyassistant.ai.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.heyassistant.ai.BuildConfig
import com.heyassistant.ai.domain.model.AiProviderType
import com.heyassistant.ai.domain.model.AssistantSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.assistantDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hey_assistant_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_WORD_SENSITIVITY = floatPreferencesKey("wake_word_sensitivity")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val VOICE_NAME = stringPreferencesKey("voice_name")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val STORE_HISTORY = booleanPreferencesKey("store_history")
        val CONCISE_RESPONSES = booleanPreferencesKey("concise_responses")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val AUTO_CLEANUP_DAYS = intPreferencesKey("auto_cleanup_days")
        val PICOVOICE_KEY = stringPreferencesKey("picovoice_access_key")
        val XIAOMI_PROMPT_DISMISSED = booleanPreferencesKey("xiaomi_prompt_dismissed")
    }

    val settingsFlow: Flow<AssistantSettings> = context.assistantDataStore.data.map { prefs ->
        val provider = prefs[Keys.AI_PROVIDER]
            ?.let { runCatching { AiProviderType.valueOf(it) }.getOrNull() }
            ?: AiProviderType.BACKEND_PROXY

        AssistantSettings(
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            wakeWordSensitivity = (prefs[Keys.WAKE_WORD_SENSITIVITY] ?: 0.6f).coerceIn(0.1f, 0.95f),
            languageTag = prefs[Keys.LANGUAGE_TAG] ?: "en-US",
            voiceName = prefs[Keys.VOICE_NAME] ?: "",
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 2.0f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 1.0f).coerceIn(0.5f, 2.0f),
            aiProviderType = provider,
            backendBaseUrl = prefs[Keys.BACKEND_BASE_URL] ?: BuildConfig.DEFAULT_BACKEND_URL,
            storeConversationHistory = prefs[Keys.STORE_HISTORY] ?: true,
            conciseResponses = prefs[Keys.CONCISE_RESPONSES] ?: true,
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK] ?: true,
            autoCleanupDays = prefs[Keys.AUTO_CLEANUP_DAYS] ?: 30,
            hasPicovoiceKeyConfigured = !prefs[Keys.PICOVOICE_KEY].isNullOrBlank(),
            xiaomiBatteryPromptDismissed = prefs[Keys.XIAOMI_PROMPT_DISMISSED] ?: false
        )
    }

    suspend fun getSettingsOnce(): AssistantSettings = settingsFlow.first()

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.assistantDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setWakeWordSensitivity(sensitivity: Float) {
        context.assistantDataStore.edit { it[Keys.WAKE_WORD_SENSITIVITY] = sensitivity.coerceIn(0.1f, 0.95f) }
    }

    suspend fun setLanguageTag(languageTag: String) {
        context.assistantDataStore.edit { it[Keys.LANGUAGE_TAG] = languageTag }
    }

    suspend fun setVoiceName(voiceName: String) {
        context.assistantDataStore.edit { it[Keys.VOICE_NAME] = voiceName }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.assistantDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.assistantDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setAiProviderType(providerType: AiProviderType) {
        context.assistantDataStore.edit { it[Keys.AI_PROVIDER] = providerType.name }
    }

    suspend fun setBackendBaseUrl(url: String) {
        context.assistantDataStore.edit { it[Keys.BACKEND_BASE_URL] = url.trim().trimEnd('/') }
    }

    suspend fun setStoreConversationHistory(enabled: Boolean) {
        context.assistantDataStore.edit { it[Keys.STORE_HISTORY] = enabled }
    }

    suspend fun setConciseResponses(enabled: Boolean) {
        context.assistantDataStore.edit { it[Keys.CONCISE_RESPONSES] = enabled }
    }

    suspend fun setAutoSpeakResponses(enabled: Boolean) {
        context.assistantDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setAutoCleanupDays(days: Int) {
        context.assistantDataStore.edit { it[Keys.AUTO_CLEANUP_DAYS] = days.coerceAtLeast(0) }
    }

    suspend fun setPicovoiceAccessKey(accessKey: String) {
        context.assistantDataStore.edit { prefs ->
            val trimmed = accessKey.trim()
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.PICOVOICE_KEY)
            } else {
                prefs[Keys.PICOVOICE_KEY] = trimmed
            }
        }
    }

    suspend fun getPicovoiceAccessKey(): String {
        return context.assistantDataStore.data.first()[Keys.PICOVOICE_KEY].orEmpty()
    }

    suspend fun setXiaomiBatteryPromptDismissed(dismissed: Boolean) {
        context.assistantDataStore.edit { it[Keys.XIAOMI_PROMPT_DISMISSED] = dismissed }
    }
}
