package com.heyassistant.ai.ai.provider

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Honest on-device fallback provider for offline mode or before a cloud backend URL is deployed.
 * Handles greetings, capabilities, date/time, and explains clearly when cloud AI is required.
 */
class OnDeviceFallbackAiProvider : AiProvider {

    override val providerId: String = "on_device_fallback"

    override suspend fun generateReply(request: AiRequest): AiResult {
        val text = request.userMessage.trim().lowercase(Locale.ROOT)
        val reply = when {
            text in listOf("hi", "hello", "hey", "hey assistant", "good morning", "good evening", "good afternoon") ->
                "Hello! I'm Hey Assistant. What can I do for you?"

            "who are you" in text || "your name" in text || "what can you do" in text || "help" == text ->
                "I'm Hey Assistant, your Android voice assistant. Right now I'm running in local mode, so I can open apps, set alarms and timers, tell the date and time, search the web, start navigation, compose messages with your confirmation, and adjust volume. Connect your HTTPS AI backend in Settings for full conversational AI."

            "thank" in text ->
                "You're welcome! Let me know anytime you need help."

            "time" in text || "date" in text || "day is it" in text -> {
                val now = LocalDateTime.now()
                val formatted = now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy 'at' h:mm a"))
                "It is $formatted."
            }

            else ->
                "I'm currently in On-Device Local Mode, so I can't answer general AI questions without an active HTTPS backend. You can still ask me to open apps, set alarms, start navigation, search the web, or configure your AI backend URL in Settings."
        }

        return AiResult.Success(
            reply = reply,
            providerLabel = "On-Device Local Mode"
        )
    }
}
