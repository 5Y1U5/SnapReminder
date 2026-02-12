package com.snapreminder.domain.model

import androidx.compose.ui.graphics.Color

enum class NotificationThemeColor(
    val displayName: String,
    val backgroundColor: Color,
    val textColor: Color = Color.White
) {
    LIGHT_BLUE(
        displayName = "ライトブルー",
        backgroundColor = Color(0xFF87CEEB),
        textColor = Color(0xFF1A1A1A)
    ),
    BLUE(
        displayName = "ブルー",
        backgroundColor = Color(0xFF2196F3),
        textColor = Color.White
    ),
    GREEN(
        displayName = "緑",
        backgroundColor = Color(0xFF4CAF50),
        textColor = Color.White
    ),
    PINK(
        displayName = "ピンク",
        backgroundColor = Color(0xFFE91E63),
        textColor = Color.White
    ),
    YELLOW(
        displayName = "黄色",
        backgroundColor = Color(0xFFFFEB3B),
        textColor = Color(0xFF1A1A1A)
    ),
    ORANGE(
        displayName = "橙",
        backgroundColor = Color(0xFFFF9800),
        textColor = Color(0xFF1A1A1A)
    ),
    GRAY(
        displayName = "グレー",
        backgroundColor = Color(0xFF607D8B),
        textColor = Color.White
    ),
    BLACK(
        displayName = "ブラック",
        backgroundColor = Color(0xFF1A1A1A),
        textColor = Color.White
    );

    companion object {
        fun fromName(name: String): NotificationThemeColor {
            return entries.find { it.name == name } ?: BLACK
        }
    }
}
