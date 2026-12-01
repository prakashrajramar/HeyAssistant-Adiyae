package com.heyassistant.ai.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.MessageInputSource
import com.heyassistant.ai.domain.model.MessageRole

@Entity(
    tableName = "conversation_messages",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId", "timestampMillis"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val content: String,
    val timestampMillis: Long,
    val source: String,
    val actionSummary: String?,
    val isError: Boolean
) {
    fun toDomain(): ConversationMessage = ConversationMessage(
        id = id,
        sessionId = sessionId,
        role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.ASSISTANT),
        content = content,
        timestampMillis = timestampMillis,
        source = runCatching { MessageInputSource.valueOf(source) }.getOrDefault(MessageInputSource.TEXT),
        actionSummary = actionSummary,
        isError = isError
    )

    companion object {
        fun fromDomain(message: ConversationMessage): MessageEntity = MessageEntity(
            id = message.id,
            sessionId = message.sessionId,
            role = message.role.name,
            content = message.content,
            timestampMillis = message.timestampMillis,
            source = message.source.name,
            actionSummary = message.actionSummary,
            isError = message.isError
        )
    }
}
