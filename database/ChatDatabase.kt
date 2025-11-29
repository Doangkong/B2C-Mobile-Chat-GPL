package com.b2c.b2cmobilenew.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room Database
 *
 * 채팅 메시지 로컬 캐싱용 데이터베이스
 */
@Database(
    entities = [ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ChatDatabase : RoomDatabase() {

    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: ChatDatabase? = null

        /**
         * 싱글톤 패턴으로 데이터베이스 인스턴스 가져오기
         */
        fun getInstance(context: Context): ChatDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ChatDatabase::class.java,
                    "chat_database"
                )
                    .fallbackToDestructiveMigration() // 스키마 변경 시 기존 데이터 삭제 후 재생성
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}
