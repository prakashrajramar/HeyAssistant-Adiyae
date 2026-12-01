package com.heyassistant.ai.ai.conversation

import com.heyassistant.ai.ai.provider.AiProvider
import com.heyassistant.ai.ai.provider.AiRequest
import com.heyassistant.ai.ai.provider.AiResult
import com.heyassistant.ai.domain.model.AiProviderType
import com.heyassistant.ai.domain.model.AssistantSettings
import com.heyassistant.ai.domain.model.ConversationMessage
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class ConversationManager(
    private val backendProvider: AiProvider,
    private val localProvider: AiProvider
) {

    fun buildSystemPrompt(settings: AssistantSettings): String {
        val styleRule = if (settings.conciseResponses) {
            "Keep replies concise, clear, and easy to listen to aloud (usually 1 to 3 sentences unless the user asks for depth)."
        } else {
            "Provide thorough, well-structured answers while remaining natural and easy to follow."
        }
        return """
            You are Hey Assistant, a friendly, intelligent, helpful, natural, respectful, and conversational Android AI voice assistant.
            Do not use robotic stock phrasing. Respond naturally and directly.
            If you are uncertain about a fact or real-time detail, say so honestly instead of guessing.
            $styleRule
            Preferred user language tag: ${settings.languageTag}.
        """.trimIndent()
    }

    suspend fun ask(
        userMessage: String,
        history: List<ConversationMessage>,
        settings: AssistantSettings
    ): AiResult {
        val request = AiRequest(
            userMessage = userMessage,
            conversationHistory = history,
            systemPrompt = buildSystemPrompt(settings),
            settings = settings,
            deviceTimeIso = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        )

        return when (settings.aiProviderType) {
            AiProviderType.BACKEND_PROXY -> backendProvider.generateReply(request)
            AiProviderType.ON_DEVICE_ASSISTANT -> localProvider.generateReply(request)
        }
    }

    companion object {
        const val DEFAULT_GREETING = "Hello! I'm Hey Assistant. What can I do for you?"
    }
}
