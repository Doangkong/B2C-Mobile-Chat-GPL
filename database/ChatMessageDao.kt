package com.b2c.b2cmobilenew.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO (Data Access Object)
 *
 * 채팅 메시지의 로컬 데이터베이스 작업을 정의
 */
@Dao
interface ChatMessageDao {

    /**
     * 메시지 삽입 (충돌 시 교체)
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity)

    /**
     * 여러 메시지 한번에 삽입
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<ChatMessageEntity>)

    /**
     * 특정 storeId의 메시지 조회 (최신순)
     */
    @Query("SELECT * FROM chat_messages WHERE storeId = :storeId ORDER BY timestampSeconds DESC, timestampNanos DESC")
    fun getMessages(storeId: String): List<ChatMessageEntity>

    /**
     * 특정 storeId의 메시지 Flow로 실시간 조회
     */
    @Query("SELECT * FROM chat_messages WHERE storeId = :storeId ORDER BY timestampSeconds DESC, timestampNanos DESC")
    fun getMessagesFlow(storeId: String): Flow<List<ChatMessageEntity>>

    /**
     * 특정 timestamp 이후의 메시지만 조회 (새 메시지 가져오기)
     */
    @Query("""
        SELECT * FROM chat_messages
        WHERE storeId = :storeId
        AND (timestampSeconds > :afterSeconds
             OR (timestampSeconds = :afterSeconds AND timestampNanos > :afterNanos))
        ORDER BY timestampSeconds DESC, timestampNanos DESC
    """)
    suspend fun getMessagesAfter(
        storeId: String,
        afterSeconds: Long,
        afterNanos: Int
    ): List<ChatMessageEntity>

    /**
     * 30일 이전 메시지 삭제 (로컬 정리)
     */
    @Query("DELETE FROM chat_messages WHERE timestampSeconds < :cutoffTimestamp")
    suspend fun deleteOldMessages(cutoffTimestamp: Long)

    /**
     * 특정 storeId의 모든 메시지 삭제
     */
    @Query("DELETE FROM chat_messages WHERE storeId = :storeId")
    suspend fun deleteAllMessages(storeId: String)

    /**
     * 특정 메시지 삭제
     */
    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    /**
     * 전체 메시지 개수 조회
     */
    @Query("SELECT COUNT(*) FROM chat_messages")
    suspend fun getMessageCount(): Int

    /**
     * 특정 storeId의 메시지 개수 조회
     */
    @Query("SELECT COUNT(*) FROM chat_messages WHERE storeId = :storeId")
    suspend fun getMessageCount(storeId: String): Int

    /**
     * 가장 최근 메시지의 timestamp 조회
     */
    @Query("""
        SELECT timestampSeconds FROM chat_messages
        WHERE storeId = :storeId
        ORDER BY timestampSeconds DESC, timestampNanos DESC
        LIMIT 1
    """)
    suspend fun getLatestTimestamp(storeId: String): Long?
}
