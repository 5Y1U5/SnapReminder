package com.snapreminder.domain.model

import java.time.DayOfWeek

enum class RepeatType {
    NONE,       // 繰り返しなし
    DAILY,      // 毎日
    WEEKDAYS,   // 平日のみ
    WEEKLY,     // 毎週
    MONTHLY,    // 毎月
    CUSTOM;     // カスタム

    fun getDisplayName(): String = when (this) {
        NONE -> "なし"
        DAILY -> "毎日"
        WEEKDAYS -> "平日"
        WEEKLY -> "毎週"
        MONTHLY -> "毎月"
        CUSTOM -> "カスタム"
    }
}

enum class RepeatInterval {
    DAYS,
    WEEKS,
    MONTHS;

    fun getDisplayName(): String = when (this) {
        DAYS -> "日"
        WEEKS -> "週"
        MONTHS -> "ヶ月"
    }
}

data class CustomRepeatConfig(
    val interval: RepeatInterval = RepeatInterval.DAYS,
    val frequency: Int = 1,
    val selectedDays: Set<DayOfWeek> = emptySet() // Only used when interval is WEEKS
) {
    fun toDisplayString(): String {
        return when (interval) {
            RepeatInterval.DAYS -> "${frequency}日ごと"
            RepeatInterval.WEEKS -> {
                if (selectedDays.isEmpty()) {
                    "${frequency}週間ごと"
                } else {
                    val daysStr = selectedDays.sortedBy { it.value }.joinToString("") { dayToJapanese(it) }
                    "${frequency}週間ごと ($daysStr)"
                }
            }
            RepeatInterval.MONTHS -> "${frequency}ヶ月ごと"
        }
    }

    private fun dayToJapanese(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "月"
        DayOfWeek.TUESDAY -> "火"
        DayOfWeek.WEDNESDAY -> "水"
        DayOfWeek.THURSDAY -> "木"
        DayOfWeek.FRIDAY -> "金"
        DayOfWeek.SATURDAY -> "土"
        DayOfWeek.SUNDAY -> "日"
    }

    fun toStorageString(): String {
        val daysStr = selectedDays.joinToString(",") { it.value.toString() }
        return "${interval.name}|$frequency|$daysStr"
    }

    companion object {
        fun fromStorageString(str: String): CustomRepeatConfig {
            if (str.isBlank()) return CustomRepeatConfig()
            val parts = str.split("|")
            if (parts.size < 2) return CustomRepeatConfig()

            val interval = try {
                RepeatInterval.valueOf(parts[0])
            } catch (e: Exception) {
                RepeatInterval.DAYS
            }
            val frequency = parts[1].toIntOrNull() ?: 1
            val days = if (parts.size > 2 && parts[2].isNotBlank()) {
                parts[2].split(",").mapNotNull {
                    it.toIntOrNull()?.let { v -> DayOfWeek.of(v) }
                }.toSet()
            } else {
                emptySet()
            }
            return CustomRepeatConfig(interval, frequency, days)
        }
    }
}
