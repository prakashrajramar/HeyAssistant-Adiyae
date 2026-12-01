package com.heyassistant.ai.domain.model

/**
 * Represents the 5 core operational states of Hey Assistant.
 */
sealed interface AssistantState {
    data object Idle : AssistantState

    data class Listening(
        val partialTranscript: String = "",
        val audioLevelNormalized: Float = 0f
    ) : AssistantState

    data class Processing(
        val userTranscript: String
    ) : AssistantState

    data class Speaking(
        val responseText: String,
        val messageId: String
    ) : AssistantState

    data class Error(
        val message: String,
        val recoverable: Boolean = true
    ) : AssistantState
}
