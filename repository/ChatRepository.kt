package com.b2c.b2cmobilenew.repository

import android.util.Log
import com.b2c.b2cmobilenew.model.ChatMessage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Calendar

object ChatRepository {
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val chatCollection by lazy { firestore.collection("chats") }

    private const val MESSAGE_LIMIT = 30 // 최근 30개만 로드
    private const val MESSAGE_RETENTION_DAYS = 7 // 7일 보관

    /**
     * 메시지 전송
     */
    suspend fun sendMessage(
        message: String,
        senderId: String,
        senderName: String,
        storeId: String
    ): Boolean {
        return try {
            val chatMessage = hashMapOf(
                "message" to message,
                "senderId" to senderId,
                "senderName" to senderName,
                "timestamp" to Timestamp.now(),
                "storeId" to storeId
            )

            chatCollection.add(chatMessage).await()
            Log.i("ChatRepository", "✅ 메시지 전송 완료")
            true
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ 메시지 전송 실패: ${e.message}")
            false
        }
    }

    /**
     * 메시지 목록 실시간 감지 (Flow) - 최근 30개만 로드
     */
    fun observeMessages(storeId: String): Flow<List<ChatMessage>> = callbackFlow {
        if (storeId.isEmpty()) {
            Log.w("ChatRepository", "⚠️ storeId가 비어있습니다")
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        Log.i("ChatRepository", "🔍 메시지 수신 시작: storeId=$storeId (최근 ${MESSAGE_LIMIT}개)")

        try {
            // Firebase 초기화 확인
            try {
                com.google.firebase.FirebaseApp.getInstance()
                Log.i("ChatRepository", "✅ Firebase 초기화 확인됨")
            } catch (e: Exception) {
                Log.e("ChatRepository", "❌ Firebase 초기화 안됨: ${e.message}", e)
                trySend(emptyList())
                close(e)
                return@callbackFlow
            }

            val listener = chatCollection
                .whereEqualTo("storeId", storeId)
                .orderBy("timestamp", Query.Direction.DESCENDING) // 최신순 정렬
                .limit(MESSAGE_LIMIT.toLong()) // 최근 30개만
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("ChatRepository", "❌ 메시지 수신 실패: ${error.message}", error)
                        // 에러가 발생해도 Flow를 닫지 않고 빈 리스트 전송
                        trySend(emptyList())
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        Log.i("ChatRepository", "✅ 메시지 수신 성공: ${snapshot.documents.size}개")
                        val messages = snapshot.documents.mapNotNull { doc ->
                            try {
                                ChatMessage(
                                    id = doc.id,
                                    message = doc.getString("message") ?: "",
                                    senderId = doc.getString("senderId") ?: "",
                                    senderName = doc.getString("senderName") ?: "익명",
                                    timestamp = doc.getTimestamp("timestamp") ?: Timestamp.now(),
                                    storeId = doc.getString("storeId") ?: ""
                                )
                            } catch (e: Exception) {
                                Log.e("ChatRepository", "메시지 파싱 실패: ${e.message}", e)
                                null
                            }
                        }.sortedBy { it.timestamp.toDate() } // 오래된 것부터 (역순)
                        trySend(messages)
                    }
                }

            awaitClose {
                try {
                    listener.remove()
                    Log.i("ChatRepository", "✅ 리스너 제거 완료")
                } catch (e: Exception) {
                    Log.e("ChatRepository", "리스너 제거 실패: ${e.message}", e)
                }
            }
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ 메시지 관찰 시작 실패: ${e.message}", e)
            trySend(emptyList())
            close(e)
        }
    }

    /**
     * 7일 지난 오래된 메시지 자동 삭제
     */
    suspend fun deleteOldMessages(storeId: String): Int {
        return try {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -MESSAGE_RETENTION_DAYS)
            val cutoffDate = Timestamp(calendar.time)

            val snapshot = chatCollection
                .whereEqualTo("storeId", storeId)
                .whereLessThan("timestamp", cutoffDate)
                .get()
                .await()

            var deletedCount = 0
            snapshot.documents.forEach { doc ->
                try {
                    doc.reference.delete().await()
                    deletedCount++
                } catch (e: Exception) {
                    Log.e("ChatRepository", "메시지 삭제 실패: ${doc.id}", e)
                }
            }

            Log.i("ChatRepository", "✅ 오래된 메시지 ${deletedCount}개 삭제 완료")
            deletedCount
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ 오래된 메시지 삭제 실패: ${e.message}", e)
            0
        }
    }

    /**
     * 메시지 삭제 (본인 메시지만)
     */
    suspend fun deleteMessage(messageId: String): Boolean {
        return try {
            chatCollection.document(messageId).delete().await()
            Log.i("ChatRepository", "✅ 메시지 삭제 완료")
            true
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ 메시지 삭제 실패: ${e.message}")
            false
        }
    }
}
