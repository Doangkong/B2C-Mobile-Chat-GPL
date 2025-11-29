package com.b2c.b2cmobilenew.repository

import android.content.Context
import android.content.SharedPreferences

/**
 * 채팅 관련 사용자 설정 저장
 */
class ChatPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("chat_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_PERMISSION = "chat_permission"
        private const val KEY_NICKNAME = "chat_nickname"
    }

    /**
     * 채팅 권한 동의 여부 확인
     */
    fun hasPermission(): Boolean {
        return prefs.getBoolean(KEY_PERMISSION, false)
    }

    /**
     * 채팅 권한 동의 설정
     */
    fun setPermission(granted: Boolean) {
        prefs.edit().putBoolean(KEY_PERMISSION, granted).apply()
    }

    /**
     * 닉네임 가져오기
     */
    fun getNickname(): String {
        return prefs.getString(KEY_NICKNAME, "") ?: ""
    }

    /**
     * 닉네임 설정
     */
    fun setNickname(nickname: String) {
        prefs.edit().putString(KEY_NICKNAME, nickname).apply()
    }
}
