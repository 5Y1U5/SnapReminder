package com.snapreminder.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminders",
    indices = [Index("scheduled_at")]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "scheduled_at")
    val scheduledAt: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "repeat_type", defaultValue = "NONE")
    val repeatType: String = "NONE",
    @ColumnInfo(name = "custom_repeat_config", defaultValue = "")
    val customRepeatConfig: String = "",
    @ColumnInfo(name = "snooze_duration", defaultValue = "5")
    val snoozeDuration: Int = 5
)
