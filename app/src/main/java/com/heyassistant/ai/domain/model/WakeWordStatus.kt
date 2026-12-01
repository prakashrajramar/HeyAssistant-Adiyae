package com.heyassistant.ai.domain.model

sealed interface WakeWordStatus {

    data object Disabled : WakeWordStatus
    data object Listening : WakeWordStatus
    data object Stopped : WakeWordStatus
    data object MissingAccessKey : WakeWordStatus
    data object MissingModelFile : WakeWordStatus
    data object PermissionDenied : WakeWordStatus
    data class Error(val reason: String) : WakeWordStatus

    fun summaryLabel(): String = when (this) {

        Disabled ->
            "Off (Tap mic or Quick Tile to talk)"

        Listening ->
            "Active - Listening for \"Hey Assistant\""

        Stopped ->
            "Paused"

        MissingAccessKey ->
            "Legacy Picovoice AccessKey required"

        MissingModelFile ->
            "Setup required: Wake-word model files missing"

        PermissionDenied ->
            "Microphone permission required"

        is Error ->
            "Error: $reason"
    }
}