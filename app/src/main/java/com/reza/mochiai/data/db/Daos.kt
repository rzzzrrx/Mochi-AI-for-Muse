package com.reza.mochiai.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentDao {
    @Query("SELECT * FROM connected_agents ORDER BY accountId")
    fun allAgents(): Flow<List<ConnectedAgentEntity>>

    @Query("SELECT * FROM connected_agents WHERE accountId = :id LIMIT 1")
    suspend fun agentById(id: String): ConnectedAgentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(agent: ConnectedAgentEntity)

    @Update
    suspend fun update(agent: ConnectedAgentEntity)

    @Query("DELETE FROM connected_agents WHERE accountId = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface RoomDao {
    @Query("SELECT * FROM chat_rooms ORDER BY updatedAt DESC")
    fun allRooms(): Flow<List<ChatRoomEntity>>

    @Query("SELECT * FROM chat_rooms WHERE isGroupRoom = 1 ORDER BY updatedAt DESC")
    fun groupRooms(): Flow<List<ChatRoomEntity>>

    @Query("SELECT * FROM chat_rooms WHERE roomId = :id LIMIT 1")
    suspend fun roomById(id: String): ChatRoomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(room: ChatRoomEntity)

    @Query("UPDATE chat_rooms SET updatedAt = :updatedAt WHERE roomId = :roomId")
    suspend fun touchRoom(roomId: String, updatedAt: Long)

    @Query("DELETE FROM chat_rooms WHERE roomId = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY timestamp ASC")
    fun messagesForRoom(roomId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun recentMessages(roomId: String, limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity)

    @Update
    suspend fun update(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE messageId = :messageId")
    suspend fun deleteById(messageId: String)

    @Query("DELETE FROM chat_messages WHERE roomId = :roomId")
    suspend fun deleteForRoom(roomId: String)
}

@Dao
interface CodingSessionDao {
    @Query("SELECT * FROM coding_sessions WHERE sessionId = :id LIMIT 1")
    suspend fun sessionById(id: String): CodingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: CodingSessionEntity)
}
