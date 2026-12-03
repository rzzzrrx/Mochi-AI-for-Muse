package com.reza.mochiai.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConnectedAgentEntity::class,
        ChatRoomEntity::class,
        ChatMessageEntity::class,
        CodingSessionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MochiDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao
    abstract fun roomDao(): RoomDao
    abstract fun messageDao(): MessageDao
    abstract fun codingSessionDao(): CodingSessionDao

    companion object {
        @Volatile
        private var INSTANCE: MochiDatabase? = null

        fun get(context: Context): MochiDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MochiDatabase::class.java,
                    "mochi.db",
                ).build().also { INSTANCE = it }
            }
    }
}
