package com.b2c.b2cmobilenew.screen.chat

import androidx.compose.ui.graphics.Color

/**
 * 텔레그램 스타일 색상 테마
 */
object TelegramColors {
    // Primary Colors
    val TelegramBlue = Color(0xFF0088CC)
    val TelegramLightBlue = Color(0xFF51A8D6)
    val TelegramDarkBlue = Color(0xFF006699)

    // Message Bubbles
    val MyMessageBubble = Color(0xFFDCF8C6)  // 내 메시지 (연한 녹색)
    val OtherMessageBubble = Color(0xFFFFFFFF)  // 상대 메시지 (흰색)

    // Background
    val ChatBackground = Color(0xFFF5F5F5)  // 채팅 배경
    val InputBackground = Color(0xFFFFFFFF)  // 입력창 배경

    // Text Colors
    val MessageTextColor = Color(0xFF000000)
    val TimestampColor = Color(0x99000000)  // 반투명 검정
    val NicknameColor = Color(0xFF0088CC)

    // Other
    val DividerColor = Color(0xFFE0E0E0)
    val OnlineIndicator = Color(0xFF4CAF50)
}

/**
 * 사용자별 아바타 색상 생성
 */
object AvatarColors {
    private val colors = listOf(
        Color(0xFFE57373),  // Red
        Color(0xFFBA68C8),  // Purple
        Color(0xFF64B5F6),  // Blue
        Color(0xFF4DB6AC),  // Teal
        Color(0xFF81C784),  // Green
        Color(0xFFFFB74D),  // Orange
        Color(0xFF90A4AE),  // Blue Grey
        Color(0xFFA1887F)   // Brown
    )

    fun getColor(name: String): Color {
        val hash = name.hashCode()
        val index = Math.abs(hash % colors.size)
        return colors[index]
    }
}
