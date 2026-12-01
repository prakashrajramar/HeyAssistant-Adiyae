package com.heyassistant.ai.voice.recognition

import kotlinx.coroutines.flow.Flow

sealed interface VoiceRecognitionEvent {
    data object ReadyForSpeech : VoiceRecognitionEvent
    data object BeginningOfSpeech : VoiceRecognitionEvent
    data class RmsChanged(val normalizedLevel: Float) : VoiceRecognitionEvent
    data class PartialResult(val text: String) : VoiceRecognitionEvent
    data class FinalResult(val text: String) : VoiceRecognitionEvent
    data class Error(val code: Int, val message: String, val isTimeoutOrNoMatch: Boolean = false) : VoiceRecognitionEvent
}

interface VoiceRecognizer {
    val events: Flow<VoiceRecognitionEvent>
    val isListening: Boolean
    fun isAvailable(): Boolean
    fun startListening(languageTag: String)
    fun stopListening()
    fun cancel()
    fun release()
}
