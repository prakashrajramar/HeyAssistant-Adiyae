package com.heyassistant.ai.data.repository

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.heyassistant.ai.data.local.db.HeyAssistantDatabase
import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.MessageInputSource
import com.heyassistant.ai.domain.model.MessageRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConversationRepositoryTest {

    private lateinit var database: HeyAssistantDatabase
    private lateinit var repository: ConversationRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(context, HeyAssistantDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ConversationRepositoryImpl(database.conversationDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `persists messages and updates session title and preview`() = runTest {
        val session = repository.createSession()
        repository.addMessage(
            ConversationMessage(
                id = "m1",
                sessionId = session.id,
                role = MessageRole.USER,
                content = "Tell me about Android WorkManager",
                timestampMillis = 1000L,
                source = MessageInputSource.VOICE
            )
        )
        repository.addMessage(
            ConversationMessage(
                id = "m2",
                sessionId = session.id,
                role = MessageRole.ASSISTANT,
                content = "WorkManager schedules deferrable guaranteed background work.",
                timestampMillis = 2000L
            )
        )

        val messages = repository.getMessagesOnce(session.id)
        assertEquals(2, messages.size)

        val sessions = repository.observeSessions().first()
        assertEquals(1, sessions.size)
        assertEquals("Tell me about Android WorkManager", sessions.first().title)
        assertTrue(sessions.first().lastMessagePreview.contains("WorkManager"))
    }

    @Test
    fun `clearAllHistory removes all sessions and messages`() = runTest {
        val s = repository.createSession()
        repository.addMessage(
            ConversationMessage("m1", s.id, MessageRole.USER, "Hi", 100L)
        )
        repository.clearAllHistory()
        assertTrue(repository.observeSessions().first().isEmpty())
        assertTrue(repository.getMessagesOnce(s.id).isEmpty())
    }
}
