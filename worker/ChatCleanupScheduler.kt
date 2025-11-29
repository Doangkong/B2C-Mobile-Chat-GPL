package com.b2c.b2cmobilenew.worker

import android.content.Context
import android.util.Log
import androidx.work.*
import java.util.concurrent.TimeUnit

/**
 * 채팅 메시지 정리 스케줄러
 *
 * - 매일 자정에 자동 실행
 * - 30일 지난 메시지 삭제
 */
object ChatCleanupScheduler {

    private const val TAG = "ChatCleanupScheduler"

    /**
     * 정기 정리 작업 시작
     *
     * @param context Context
     * @param storeId 상점 ID
     */
    fun scheduleCleanup(context: Context, storeId: String) {
        try {
            // 입력 데이터 생성
            val inputData = Data.Builder()
                .putString("storeId", storeId)
                .build()

            // 제약 조건 설정
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED) // 인터넷 연결 필요
                .setRequiresBatteryNotLow(true) // 배터리 충분할 때만
                .build()

            // 매일 자정에 실행되는 PeriodicWork 생성
            val cleanupRequest = PeriodicWorkRequestBuilder<ChatCleanupWorker>(
                repeatInterval = 1, // 1일마다
                repeatIntervalTimeUnit = TimeUnit.DAYS
            )
                .setInputData(inputData)
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL, // 재시도 시 지수 백오프
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            // WorkManager에 등록 (기존 작업 유지)
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                ChatCleanupWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, // 기존 작업이 있으면 유지
                cleanupRequest
            )

            Log.i(TAG, "✅ 채팅 정리 작업 스케줄링 완료 (매일 자정)")
        } catch (e: Exception) {
            Log.e(TAG, "❌ 스케줄링 실패: ${e.message}", e)
        }
    }

    /**
     * 정리 작업 즉시 실행 (테스트용)
     */
    fun runCleanupNow(context: Context, storeId: String) {
        try {
            val inputData = Data.Builder()
                .putString("storeId", storeId)
                .build()

            val cleanupRequest = OneTimeWorkRequestBuilder<ChatCleanupWorker>()
                .setInputData(inputData)
                .build()

            WorkManager.getInstance(context).enqueue(cleanupRequest)

            Log.i(TAG, "✅ 채팅 정리 작업 즉시 실행")
        } catch (e: Exception) {
            Log.e(TAG, "❌ 즉시 실행 실패: ${e.message}", e)
        }
    }

    /**
     * 정리 작업 취소
     */
    fun cancelCleanup(context: Context) {
        try {
            WorkManager.getInstance(context).cancelUniqueWork(ChatCleanupWorker.WORK_NAME)
            Log.i(TAG, "✅ 채팅 정리 작업 취소됨")
        } catch (e: Exception) {
            Log.e(TAG, "❌ 작업 취소 실패: ${e.message}", e)
        }
    }

    /**
     * 작업 상태 확인
     */
    fun getWorkInfo(context: Context) {
        WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkLiveData(ChatCleanupWorker.WORK_NAME)
            .observeForever { workInfos ->
                workInfos?.forEach { workInfo ->
                    Log.i(TAG, "📊 작업 상태: ${workInfo.state}")
                }
            }
    }
}
