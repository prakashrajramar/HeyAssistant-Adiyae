package com.heyassistant.ai.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeFormatterUtil {
    private val messageTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val sessionDateFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault())

    fun formatMessageTime(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(messageTimeFormatter)
    }

    fun formatSessionTime(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(sessionDateFormatter)
    }
}
