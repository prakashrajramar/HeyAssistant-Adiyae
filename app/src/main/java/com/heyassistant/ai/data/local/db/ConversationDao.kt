package com.heyassistant.ai.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversation_sessions ORDER BY updatedAtMillis DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM conversation_sessions ORDER BY updatedAtMillis DESC LIMIT 1")
    suspend fun getLatestSession(): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SessionEntity)

    @Query("UPDATE conversation_sessions SET title = :title, updatedAtMillis = :updatedAtMillis, lastMessagePreview = :preview WHERE id = :sessionId")
    suspend fun updateSessionMetadata(
        sessionId: String,
        title: String,
        updatedAtMillis: Long,
        preview: String
    )

    @Query("SELECT * FROM conversation_messages WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    fun observeMessages(sessionId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM conversation_messages WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    suspend fun getMessagesOnce(sessionId: String): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Update
    suspend fun updateMessage(message: MessageEntity)

    @Query("DELETE FROM conversation_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM conversation_sessions")
    suspend fun clearAllSessions()

    @Query("DELETE FROM conversation_sessions WHERE updatedAtMillis < :cutoffEpochMillis")
    suspend fun deleteSessionsOlderThan(cutoffEpochMillis: Long)
}
