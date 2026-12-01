package com.heyassistant.ai.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.heyassistant.ai.domain.model.ConversationSession

@Entity(tableName = "conversation_sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val lastMessagePreview: String
) {
    fun toDomain(): ConversationSession = ConversationSession(
        id = id,
        title = title,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        lastMessagePreview = lastMessagePreview
    )

    companion object {
        fun fromDomain(session: ConversationSession): SessionEntity = SessionEntity(
            id = session.id,
            title = session.title,
            createdAtMillis = session.createdAtMillis,
            updatedAtMillis = session.updatedAtMillis,
            lastMessagePreview = session.lastMessagePreview
        )
    }
}
