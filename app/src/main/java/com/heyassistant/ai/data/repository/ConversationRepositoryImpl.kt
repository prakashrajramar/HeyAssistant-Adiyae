package com.heyassistant.ai.data.repository

import com.heyassistant.ai.data.local.db.ConversationDao
import com.heyassistant.ai.data.local.db.MessageEntity
import com.heyassistant.ai.data.local.db.SessionEntity
import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.ConversationSession
import com.heyassistant.ai.domain.model.MessageRole
import com.heyassistant.ai.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ConversationRepositoryImpl(
    private val dao: ConversationDao
) : ConversationRepository {

    override fun observeSessions(): Flow<List<ConversationSession>> =
        dao.observeSessions().map { list -> list.map { it.toDomain() } }

    override fun observeMessages(sessionId: String): Flow<List<ConversationMessage>> =
        dao.observeMessages(sessionId).map { list -> list.map { it.toDomain() } }

    override suspend fun getMessagesOnce(sessionId: String): List<ConversationMessage> =
        dao.getMessagesOnce(sessionId).map { it.toDomain() }

    override suspend fun createSession(title: String): ConversationSession {
        val now = System.currentTimeMillis()
        val session = ConversationSession(
            id = UUID.randomUUID().toString(),
            title = title,
            createdAtMillis = now,
            updatedAtMillis = now,
            lastMessagePreview = ""
        )
        dao.upsertSession(SessionEntity.fromDomain(session))
        return session
    }

    override suspend fun ensureActiveSession(): ConversationSession {
        val latest = dao.getLatestSession()
        return latest?.toDomain() ?: createSession()
    }

    override suspend fun addMessage(message: ConversationMessage) {
        dao.insertMessage(MessageEntity.fromDomain(message))
        val preview = message.content.replace('\n', ' ').take(90)
        val existingMessages = dao.getMessagesOnce(message.sessionId)
        val firstUserMessage = existingMessages.firstOrNull { it.role == MessageRole.USER.name }
        val title = firstUserMessage?.content?.replace('\n', ' ')?.take(40)?.ifBlank { "Conversation" }
            ?: "New Conversation"
        dao.updateSessionMetadata(
            sessionId = message.sessionId,
            title = title,
            updatedAtMillis = message.timestampMillis,
            preview = preview
        )
    }

    override suspend fun updateMessage(message: ConversationMessage) {
        dao.updateMessage(MessageEntity.fromDomain(message))
    }

    override suspend fun deleteSession(sessionId: String) {
        dao.deleteSession(sessionId)
    }

    override suspend fun clearAllHistory() {
        dao.clearAllSessions()
    }

    override suspend fun pruneOlderThan(cutoffEpochMillis: Long) {
        dao.deleteSessionsOlderThan(cutoffEpochMillis)
    }
}
