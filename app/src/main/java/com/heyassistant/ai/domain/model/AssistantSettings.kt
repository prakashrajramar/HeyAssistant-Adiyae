package com.heyassistant.ai.domain.model

import com.heyassistant.ai.BuildConfig

enum class AiProviderType(val displayName: String, val description: String) {
    BACKEND_PROXY(
        displayName = "Secure Backend Proxy (HTTPS)",
        description = "Routes requests through your authenticated HTTPS proxy server."
    ),
    ON_DEVICE_ASSISTANT(
        displayName = "On-Device Local Mode",
        description = "Runs phone actions, date/time, and offline help without cloud calls."
    )
}

data class AssistantSettings(
    val wakeWordEnabled: Boolean = false,
    val wakeWordSensitivity: Float = 0.6f,
    val languageTag: String = "en-US",
    val voiceName: String = "",
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val aiProviderType: AiProviderType = AiProviderType.BACKEND_PROXY,
    val backendBaseUrl: String = BuildConfig.DEFAULT_BACKEND_URL,
    val storeConversationHistory: Boolean = true,
    val conciseResponses: Boolean = true,
    val autoSpeakResponses: Boolean = true,
    val autoCleanupDays: Int = 30,
    val hasPicovoiceKeyConfigured: Boolean = false,
    val xiaomiBatteryPromptDismissed: Boolean = false
)
