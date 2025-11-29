package com.b2c.b2cmobilenew.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.b2c.b2cmobilenew.repository.CachedChatRepository

/**
 * 30일 지난 메시지 자동 삭제 Worker
 *
 * - 매일 자정에 실행
 * - Firebase + 로컬 DB 모두 정리
 * - 백그라운드에서 자동 실행
 */
class ChatCleanupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val repository = CachedChatRepository(context)

    companion object {
        const val TAG = "ChatCleanupWorker"
        const val WORK_NAME = "chat_cleanup_work"
    }

    override suspend fun doWork(): Result {
        return try {
            Log.i(TAG, "🧹 채팅 메시지 정리 작업 시작")

            // storeId를 InputData에서 가져오기 (없으면 전체 정리는 생략)
            val storeId = inputData.getString("storeId") ?: ""

            if (storeId.isEmpty()) {
                Log.w(TAG, "⚠️ storeId가 없어서 정리 작업 건너뜀")
                return Result.success()
            }

            // 30일 지난 메시지 삭제
            val (firebaseDeleted, localDeleted) = repository.deleteOldMessages(storeId)

            Log.i(TAG, "✅ 정리 완료: Firebase ${firebaseDeleted}개, 로컬 ${localDeleted}개 삭제")

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "❌ 정리 작업 실패: ${e.message}", e)

            // 3번까지 재시도
            if (runAttemptCount < 3) {
                Log.i(TAG, "🔄 재시도 (${runAttemptCount + 1}/3)")
                Result.retry()
            } else {
                Log.e(TAG, "❌ 최대 재시도 횟수 초과")
                Result.failure()
            }
        }
    }
}
