package com.heyassistant.ai.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SessionEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HeyAssistantDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao

    companion object {
        fun create(context: Context): HeyAssistantDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                HeyAssistantDatabase::class.java,
                "hey_assistant.db"
            ).fallbackToDestructiveMigration(dropAllTables = true).build()
        }
    }
}
