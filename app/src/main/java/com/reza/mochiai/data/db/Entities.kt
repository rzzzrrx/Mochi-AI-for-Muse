package com.reza.mochiai.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "connected_agents")
data class ConnectedAgentEntity(
    @PrimaryKey val accountId: String, // Slot id, e.g. "acc_1".."acc_5"
    val displayName: String,
    val handle: String,
    val speciality: String,            // "Design", "Coding", "Video & Photo", "Planning"
    val avatarUrl: String = "",
    val encryptedTokenKey: String = "", // Cookie file key in private storage
    val isConnected: Boolean = true,
)

@Entity(tableName = "chat_rooms")
data class ChatRoomEntity(
    @PrimaryKey val roomId: String,
    val title: String,
    val isGroupRoom: Boolean,          // false = 1-on-1 personal chat, true = multi-agent room
    val participantIds: String,        // Comma-separated connected accountIds
    val updatedAt: Long,
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val messageId: String,
    val roomId: String,
    val senderId: String,              // "user" or connected accountId
    val content: String,
    val mediaUri: String? = null,
    val timestamp: Long,
)

@Entity(tableName = "coding_sessions")
data class CodingSessionEntity(
    @PrimaryKey val sessionId: String,
    val workspaceMode: String,         // "PLANNING_SINGLE" or "CODING_CONSULT_DUAL"
    val topBox: String,                // "CODING" or "CONSULTING"
    val planMarkdown: String,
    val codeContent: String,
    val consultNotes: String,
)
