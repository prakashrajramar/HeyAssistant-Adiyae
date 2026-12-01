package com.heyassistant.ai.ai.provider

import com.heyassistant.ai.domain.model.AssistantSettings
import com.heyassistant.ai.domain.model.ConversationMessage

data class AiRequest(
    val userMessage: String,
    val conversationHistory: List<ConversationMessage>,
    val systemPrompt: String,
    val settings: AssistantSettings,
    val deviceTimeIso: String
)

sealed interface AiResult {
    data class Success(
        val reply: String,
        val providerLabel: String
    ) : AiResult

    data class Failure(
        val userMessage: String,
        val technicalDetail: String? = null
    ) : AiResult
}

interface AiProvider {
    val providerId: String
    suspend fun generateReply(request: AiRequest): AiResult
}
