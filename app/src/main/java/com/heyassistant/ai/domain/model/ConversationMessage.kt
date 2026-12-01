package com.heyassistant.ai.domain.model

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

enum class MessageInputSource {
    VOICE,
    TEXT,
    WAKE_WORD
}

data class ConversationMessage(
    val id: String,
    val sessionId: String,
    val role: MessageRole,
    val content: String,
    val timestampMillis: Long,
    val source: MessageInputSource = MessageInputSource.TEXT,
    val actionSummary: String? = null,
    val isError: Boolean = false
)

data class ConversationSession(
    val id: String,
    val title: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val lastMessagePreview: String = ""
)
