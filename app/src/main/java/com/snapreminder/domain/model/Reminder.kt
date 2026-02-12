package com.snapreminder.domain.model

import java.time.LocalDateTime

data class Reminder(
    val id: Long = 0,
    val title: String,
    val scheduledAt: LocalDateTime,
    val isCompleted: Boolean = false,
    val repeatType: RepeatType = RepeatType.NONE,
    val customRepeatConfig: CustomRepeatConfig? = null,
    val snoozeDuration: Int = 5
)
