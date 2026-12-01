package com.heyassistant.ai.voice.speech

import kotlinx.coroutines.flow.StateFlow

data class TtsVoiceOption(
    val name: String,
    val localeTag: String,
    val label: String
)

interface SpeechSynthesizer {
    val isSpeaking: StateFlow<Boolean>
    val availableVoices: StateFlow<List<TtsVoiceOption>>
    fun speak(
        text: String,
        utteranceId: String,
        languageTag: String,
        voiceName: String,
        speechRate: Float,
        speechPitch: Float,
        onComplete: ((String) -> Unit)? = null
    )
    fun stop()
    fun release()
}
