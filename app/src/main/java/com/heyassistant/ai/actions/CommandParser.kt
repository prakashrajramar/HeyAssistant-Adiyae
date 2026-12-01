package com.heyassistant.ai.actions

import com.heyassistant.ai.domain.model.PhoneAction
import com.heyassistant.ai.domain.model.SettingsTarget
import com.heyassistant.ai.domain.model.VolumeDirection
import com.heyassistant.ai.domain.model.VolumeStream
import java.util.Locale

/**
 * Pure Kotlin natural-language command parser for safe Android device actions.
 * Returns null if the utterance should be handled as a conversational AI query.
 */
object CommandParser {

    private val alarmRegex = Regex(
        """(?:set|create|add)\s+(?:an?\s+)?alarm\s+(?:for|at)\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?(?:\s+(?:labeled|called|named|for)\s+(.+))?""",
        RegexOption.IGNORE_CASE
    )
    private val wakeMeRegex = Regex(
        """wake\s+me\s+up\s+at\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?""",
        RegexOption.IGNORE_CASE
    )
    private val timerRegex = Regex(
        """(?:set|start)\s+(?:a\s+)?timer\s+(?:for\s+)?(\d+)\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)(?:\s+(?:for|called|named)\s+(.+))?""",
        RegexOption.IGNORE_CASE
    )
    private val navigateRegex = Regex(
        """^(?:navigate\s+to|directions\s+to|take\s+me\s+to|route\s+to)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val webSearchRegex = Regex(
        """^(?:search\s+(?:google\s+|the\s+web\s+|online\s+)?for|google|look\s+up)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val openWebsiteRegex = Regex(
        """^(?:open\s+website|open\s+site|go\s+to|visit)\s+(https?://\S+|(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(?:/\S*)?)$""",
        RegexOption.IGNORE_CASE
    )
    private val reminderRegex = Regex(
        """^(?:remind\s+me\s+to|create\s+(?:a\s+)?reminder\s+(?:to\s+)?|add\s+(?:a\s+)?reminder\s+(?:to\s+)?)(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val callRegex = Regex(
        """^(?:call|dial|phone)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val smsWithBodyRegex = Regex(
        """^(?:send\s+(?:an?\s+)?(?:sms|text|message)\s+to|text|sms|message)\s+(.+?)\s+(?:saying|that|with\s+message|:)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val smsOnlyRecipientRegex = Regex(
        """^(?:send\s+(?:an?\s+)?(?:sms|text)\s+to|text|sms)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val openAppRegex = Regex(
        """^(?:open|launch|start)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawInput: String): PhoneAction? {
        val text = rawInput.trim().replace(Regex("\\s+"), " ")
        if (text.isEmpty()) return null
        val lower = text.lowercase(Locale.ROOT)

        // 1. Date / Time
        if (isDateTimeQuery(lower)) {
            return PhoneAction.ReadDateTime
        }

        // 2. Alarms
        parseAlarm(text)?.let { return it }

        // 3. Timers
        parseTimer(text)?.let { return it }

        // 4. Volume control
        parseVolume(lower)?.let { return it }

        // 5. Maps navigation
        navigateRegex.matchEntire(text)?.let { match ->
            val destination = match.groupValues[1].trim()
            if (destination.isNotEmpty()) return PhoneAction.NavigateMaps(destination)
        }

        // 6. Open website
        openWebsiteRegex.matchEntire(text)?.let { match ->
            val rawUrl = match.groupValues[1].trim()
            val normalized = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true)) {
                rawUrl
            } else {
                "https://$rawUrl"
            }
            return PhoneAction.OpenWebsite(normalized)
        }

        // 7. Web search
        webSearchRegex.matchEntire(text)?.let { match ->
            val query = match.groupValues[1].trim()
            if (query.isNotEmpty()) return PhoneAction.WebSearch(query)
        }

        // 8. Reminders
        reminderRegex.matchEntire(text)?.let { match ->
            val title = match.groupValues[1].trim()
            if (title.isNotEmpty()) return PhoneAction.CreateReminder(title)
        }

        // 9. SMS compose (sensitive -> confirmation required)
        smsWithBodyRegex.matchEntire(text)?.let { match ->
            val recipient = match.groupValues[1].trim()
            val body = match.groupValues[2].trim()
            if (recipient.isNotEmpty()) {
                return PhoneAction.ComposeSms(recipient = recipient, messageBody = body)
            }
        }
        smsOnlyRecipientRegex.matchEntire(text)?.let { match ->
            val recipient = match.groupValues[1].trim()
            if (recipient.isNotEmpty()) {
                return PhoneAction.ComposeSms(recipient = recipient, messageBody = "")
            }
        }

        // 10. Phone call (sensitive -> confirmation required)
        callRegex.matchEntire(text)?.let { match ->
            val target = match.groupValues[1].trim()
            if (target.isNotEmpty() && !target.startsWith("it ", true)) {
                return PhoneAction.CallPhone(target)
            }
        }

        // 11. Settings shortcuts
        parseSettingsTarget(lower)?.let { target ->
            return PhoneAction.OpenSettings(target)
        }

        // 12. Open installed application
        openAppRegex.matchEntire(text)?.let { match ->
            val appQuery = match.groupValues[1].trim()
            if (appQuery.isNotEmpty() && !appQuery.contains(" ")) {
                return PhoneAction.OpenApp(appQuery)
            }
            // Also allow multi-word app names like "google maps", "play store", "youtube music"
            if (appQuery.isNotEmpty() && appQuery.split(" ").size <= 3 &&
                !appQuery.startsWith("the ", true)
            ) {
                return PhoneAction.OpenApp(appQuery)
            }
        }

        return null
    }

    private fun isDateTimeQuery(lower: String): Boolean {
        return lower in setOf(
            "what time is it",
            "what's the time",
            "tell me the time",
            "current time",
            "what date is it",
            "what's the date",
            "what's today's date",
            "what day is it",
            "tell me the date and time",
            "what is the date and time"
        ) || (lower.startsWith("what time is it") || lower.startsWith("what is the current time"))
    }

    private fun parseAlarm(text: String): PhoneAction.SetAlarm? {
        val match = alarmRegex.find(text) ?: wakeMeRegex.find(text) ?: return null
        val rawHour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
        val amPm = match.groupValues.getOrNull(3)?.lowercase(Locale.ROOT)?.replace(".", "").orEmpty()
        val label = match.groupValues.getOrNull(4)?.trim()?.takeIf { it.isNotEmpty() }

        if (rawHour !in 0..23 || minute !in 0..59) return null

        val hour24 = when {
            amPm == "pm" && rawHour in 1..11 -> rawHour + 12
            amPm == "am" && rawHour == 12 -> 0
            else -> rawHour
        }
        return PhoneAction.SetAlarm(hour = hour24, minute = minute, label = label)
    }

    private fun parseTimer(text: String): PhoneAction.SetTimer? {
        val match = timerRegex.find(text) ?: return null
        val amount = match.groupValues[1].toIntOrNull() ?: return null
        if (amount <= 0) return null
        val unit = match.groupValues[2].lowercase(Locale.ROOT)
        val seconds = when {
            unit.startsWith("hour") || unit.startsWith("hr") -> amount * 3600
            unit.startsWith("min") -> amount * 60
            else -> amount
        }
        val label = match.groupValues.getOrNull(3)?.trim()?.takeIf { it.isNotEmpty() }
        return PhoneAction.SetTimer(durationSeconds = seconds, label = label)
    }

    private fun parseVolume(lower: String): PhoneAction.AdjustVolume? {
        val stream = when {
            "alarm" in lower -> VolumeStream.ALARM
            "ring" in lower || "ringer" in lower -> VolumeStream.RING
            else -> VolumeStream.MEDIA
        }
        return when {
            ("volume" in lower || "sound" in lower) &&
                ("up" in lower || "increase" in lower || "raise" in lower || "louder" in lower) ->
                PhoneAction.AdjustVolume(VolumeDirection.UP, stream)

            ("volume" in lower || "sound" in lower) &&
                ("down" in lower || "decrease" in lower || "lower" in lower || "quieter" in lower) ->
                PhoneAction.AdjustVolume(VolumeDirection.DOWN, stream)

            "mute" in lower && ("volume" in lower || "media" in lower || "sound" in lower || lower == "mute") ->
                PhoneAction.AdjustVolume(VolumeDirection.MUTE, stream)

            "unmute" in lower ->
                PhoneAction.AdjustVolume(VolumeDirection.UNMUTE, stream)

            else -> null
        }
    }

    private fun parseSettingsTarget(lower: String): SettingsTarget? {
        if (!lower.contains("settings") && !lower.contains("wi-fi") && !lower.contains("wifi") && !lower.contains("bluetooth")) {
            return null
        }
        if (lower.startsWith("open ") || lower.startsWith("show ") || lower.startsWith("go to ")) {
            return when {
                "wifi" in lower || "wi-fi" in lower -> SettingsTarget.WIFI
                "bluetooth" in lower -> SettingsTarget.BLUETOOTH
                "sound" in lower || "volume" in lower -> SettingsTarget.SOUND
                "display" in lower || "brightness" in lower -> SettingsTarget.DISPLAY
                "battery" in lower -> SettingsTarget.BATTERY
                "permission" in lower || "app settings" in lower -> SettingsTarget.APP_PERMISSIONS
                "settings" in lower -> SettingsTarget.GENERAL
                else -> null
            }
        }
        return null
    }
}
