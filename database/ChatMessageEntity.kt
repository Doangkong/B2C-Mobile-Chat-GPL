package com.b2c.b2cmobilenew.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.b2c.b2cmobilenew.model.ChatMessage
import com.google.firebase.Timestamp

/**
 * Room Database 엔티티 (로컬 캐싱용)
 */
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey
    val id: String,
    val message: String,
    val senderId: String,
    val senderName: String,
    val timestampSeconds: Long,  // Timestamp를 Long으로 저장
    val timestampNanos: Int,     // Timestamp의 나노초 부분
    val storeId: String
) {
    /**
     * Entity → ChatMessage 변환
     */
    fun toChatMessage(): ChatMessage {
        return ChatMessage(
            id = id,
            message = message,
            senderId = senderId,
            senderName = senderName,
            timestamp = Timestamp(timestampSeconds, timestampNanos),
            storeId = storeId
        )
    }

    companion object {
        /**
         * ChatMessage → Entity 변환
         */
        fun fromChatMessage(chatMessage: ChatMessage): ChatMessageEntity {
            return ChatMessageEntity(
                id = chatMessage.id,
                message = chatMessage.message,
                senderId = chatMessage.senderId,
                senderName = chatMessage.senderName,
                timestampSeconds = chatMessage.timestamp.seconds,
                timestampNanos = chatMessage.timestamp.nanoseconds,
                storeId = chatMessage.storeId
            )
        }
    }
}
