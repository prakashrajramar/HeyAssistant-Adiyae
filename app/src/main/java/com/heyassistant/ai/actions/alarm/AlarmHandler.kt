package com.heyassistant.ai.actions.alarm

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import com.heyassistant.ai.domain.model.ActionExecutionResult
import java.util.Locale

class AlarmHandler(
    private val context: Context
) {
    fun setAlarm(hour: Int, minute: Int, label: String?): ActionExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            if (!label.isNullOrBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
            }
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (intent.resolveActivity(context.packageManager) == null) {
            return ActionExecutionResult.Failure("No Clock app found to set an alarm.")
        }

        val formattedTime = formatTime(hour, minute)
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult.Success(
                spokenMessage = "Setting an alarm for $formattedTime.",
                actionSummary = "Alarm prepared for $formattedTime"
            )
        }.getOrElse {
            ActionExecutionResult.Failure("Could not open the Clock app to set the alarm.")
        }
    }

    fun setTimer(seconds: Int, label: String?): ActionExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            if (!label.isNullOrBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
            }
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (intent.resolveActivity(context.packageManager) == null) {
            return ActionExecutionResult.Failure("No Clock app found to start a timer.")
        }

        val humanDuration = formatDuration(seconds)
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult.Success(
                spokenMessage = "Starting a $humanDuration timer.",
                actionSummary = "Timer set for $humanDuration"
            )
        }.getOrElse {
            ActionExecutionResult.Failure("Could not start the timer.")
        }
    }

    private fun formatTime(hour24: Int, minute: Int): String {
        val period = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, period)
    }

    private fun formatDuration(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return buildList {
            if (hours > 0) add("$hours hour" + if (hours > 1) "s" else "")
            if (minutes > 0) add("$minutes minute" + if (minutes > 1) "s" else "")
            if (secs > 0) add("$secs second" + if (secs > 1) "s" else "")
        }.joinToString(" ")
    }
}
