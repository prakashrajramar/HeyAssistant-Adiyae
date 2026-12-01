package com.heyassistant.ai.domain.repository

import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.ConversationSession
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    fun observeSessions(): Flow<List<ConversationSession>>
    fun observeMessages(sessionId: String): Flow<List<ConversationMessage>>
    suspend fun getMessagesOnce(sessionId: String): List<ConversationMessage>
    suspend fun createSession(title: String = "New Conversation"): ConversationSession
    suspend fun ensureActiveSession(): ConversationSession
    suspend fun addMessage(message: ConversationMessage)
    suspend fun updateMessage(message: ConversationMessage)
    suspend fun deleteSession(sessionId: String)
    suspend fun clearAllHistory()
    suspend fun pruneOlderThan(cutoffEpochMillis: Long)
}
