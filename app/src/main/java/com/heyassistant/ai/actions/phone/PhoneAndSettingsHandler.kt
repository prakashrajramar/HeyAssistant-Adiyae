package com.heyassistant.ai.actions.phone

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.heyassistant.ai.domain.model.ActionExecutionResult
import com.heyassistant.ai.domain.model.SettingsTarget
import com.heyassistant.ai.domain.model.VolumeDirection
import com.heyassistant.ai.domain.model.VolumeStream

class PhoneAndSettingsHandler(
    private val context: Context
) {
    fun openSettings(target: SettingsTarget): ActionExecutionResult {
        val intent = when (target) {
            SettingsTarget.GENERAL -> Intent(Settings.ACTION_SETTINGS)
            SettingsTarget.WIFI -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }
            SettingsTarget.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SettingsTarget.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            SettingsTarget.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            SettingsTarget.BATTERY -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            SettingsTarget.APP_PERMISSIONS -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult.Success(
                spokenMessage = "Opening ${target.label}.",
                actionSummary = "Opened ${target.label}"
            )
        }.getOrElse {
            ActionExecutionResult.Failure("Could not open ${target.label}.")
        }
    }

    fun createReminder(title: String, triggerAtMillis: Long?): ActionExecutionResult {
        val startMillis = triggerAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
        val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 1_800_000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (calendarIntent.resolveActivity(context.packageManager) == null) {
            return ActionExecutionResult.Failure("No Calendar or reminder app was found to save \"$title\".")
        }

        return runCatching {
            context.startActivity(calendarIntent)
            ActionExecutionResult.Success(
                spokenMessage = "Opening your calendar to save the reminder: $title.",
                actionSummary = "Reminder drafted: $title"
            )
        }.getOrElse {
            ActionExecutionResult.Failure("Unable to create reminder.")
        }
    }

    fun executeConfirmedCall(phoneNumberOrContact: String): ActionExecutionResult {
        val sanitizedNumber = phoneNumberOrContact.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (sanitizedNumber.isEmpty()) {
            // Open the dialer so the user can pick the contact safely without needing READ_CONTACTS.
            val dialerIntent = Intent(Intent.ACTION_DIAL).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(dialerIntent)
                ActionExecutionResult.Success(
                    spokenMessage = "Opening the phone dialer so you can select $phoneNumberOrContact.",
                    actionSummary = "Opened dialer for $phoneNumberOrContact"
                )
            }.getOrElse {
                ActionExecutionResult.Failure("No phone dialer app is available on this device.")
            }
        }

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:${Uri.encode(sanitizedNumber)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(intent)
            val summary = if (hasCallPermission) {
                "Calling $phoneNumberOrContact"
            } else {
                "Dialer opened for $phoneNumberOrContact"
            }
            ActionExecutionResult.Success(
                spokenMessage = if (hasCallPermission) {
                    "Calling $phoneNumberOrContact."
                } else {
                    "Opening the dialer with $phoneNumberOrContact."
                },
                actionSummary = summary
            )
        }.getOrElse {
            ActionExecutionResult.Failure("Unable to open the phone app for $phoneNumberOrContact.")
        }
    }

    fun executeConfirmedSmsCompose(recipient: String, messageBody: String): ActionExecutionResult {
        val numberPart = recipient.filter { it.isDigit() || it == '+' }
        val smsUri = if (numberPart.isNotEmpty()) {
            Uri.parse("smsto:${Uri.encode(numberPart)}")
        } else {
            Uri.parse("smsto:")
        }

        val intent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
            if (messageBody.isNotBlank()) {
                putExtra("sms_body", messageBody)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (intent.resolveActivity(context.packageManager) == null) {
            return ActionExecutionResult.Failure("No SMS messaging app found on this device.")
        }

        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult.Success(
                spokenMessage = "Opening your messaging app so you can review and send the message.",
                actionSummary = "SMS drafted for $recipient"
            )
        }.getOrElse {
            ActionExecutionResult.Failure("Unable to open the messaging app.")
        }
    }

    fun adjustVolume(direction: VolumeDirection, stream: VolumeStream): ActionExecutionResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult.Failure("Audio service unavailable.")

        val streamType = when (stream) {
            VolumeStream.MEDIA -> AudioManager.STREAM_MUSIC
            VolumeStream.RING -> AudioManager.STREAM_RING
            VolumeStream.ALARM -> AudioManager.STREAM_ALARM
        }

        val adjustFlag = when (direction) {
            VolumeDirection.UP -> AudioManager.ADJUST_RAISE
            VolumeDirection.DOWN -> AudioManager.ADJUST_LOWER
            VolumeDirection.MUTE -> AudioManager.ADJUST_MUTE
            VolumeDirection.UNMUTE -> AudioManager.ADJUST_UNMUTE
        }

        return runCatching {
            audioManager.adjustStreamVolume(streamType, adjustFlag, AudioManager.FLAG_SHOW_UI)
            val label = when (direction) {
                VolumeDirection.UP -> "Turning up ${stream.name.lowercase()} volume."
                VolumeDirection.DOWN -> "Turning down ${stream.name.lowercase()} volume."
                VolumeDirection.MUTE -> "Muting ${stream.name.lowercase()} volume."
                VolumeDirection.UNMUTE -> "Unmuting ${stream.name.lowercase()} volume."
            }
            ActionExecutionResult.Success(
                spokenMessage = label,
                actionSummary = label.removeSuffix(".")
            )
        }.getOrElse {
            ActionExecutionResult.Failure("Could not adjust volume due to device Do Not Disturb or policy restrictions.")
        }
    }
}
