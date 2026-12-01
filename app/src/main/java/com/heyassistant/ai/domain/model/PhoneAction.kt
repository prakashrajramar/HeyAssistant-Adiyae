package com.heyassistant.ai.domain.model

enum class SettingsTarget(val label: String) {
    GENERAL("System Settings"),
    WIFI("Wi-Fi Settings"),
    BLUETOOTH("Bluetooth Settings"),
    SOUND("Sound Settings"),
    DISPLAY("Display Settings"),
    BATTERY("Battery Settings"),
    APP_PERMISSIONS("App Settings")
}

enum class VolumeDirection {
    UP,
    DOWN,
    MUTE,
    UNMUTE
}

enum class VolumeStream {
    MEDIA,
    RING,
    ALARM
}

sealed interface PhoneAction {
    val requiresConfirmation: Boolean get() = false

    data class OpenApp(val appNameQuery: String) : PhoneAction
    data class OpenSettings(val target: SettingsTarget) : PhoneAction
    data class SetAlarm(val hour: Int, val minute: Int, val label: String? = null) : PhoneAction
    data class SetTimer(val durationSeconds: Int, val label: String? = null) : PhoneAction
    data object ReadDateTime : PhoneAction
    data class WebSearch(val query: String) : PhoneAction
    data class OpenWebsite(val url: String) : PhoneAction
    data class NavigateMaps(val destination: String) : PhoneAction
    data class CreateReminder(val title: String, val triggerAtMillis: Long? = null) : PhoneAction
    data class AdjustVolume(
        val direction: VolumeDirection,
        val stream: VolumeStream = VolumeStream.MEDIA
    ) : PhoneAction

    data class CallPhone(val phoneNumberOrContact: String) : PhoneAction {
        override val requiresConfirmation: Boolean = true
    }

    data class ComposeSms(val recipient: String, val messageBody: String) : PhoneAction {
        override val requiresConfirmation: Boolean = true
    }
}

sealed interface ActionExecutionResult {
    data class Success(
        val spokenMessage: String,
        val actionSummary: String
    ) : ActionExecutionResult

    data class NeedsConfirmation(
        val action: PhoneAction,
        val title: String,
        val detail: String
    ) : ActionExecutionResult

    data class Failure(
        val reason: String
    ) : ActionExecutionResult
}
