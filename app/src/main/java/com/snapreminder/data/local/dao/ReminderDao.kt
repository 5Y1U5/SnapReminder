package com.snapreminder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import com.snapreminder.data.local.entities.ReminderEntity

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE is_completed = 0 ORDER BY scheduled_at ASC")
    fun getActiveReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): ReminderEntity?

    @Insert
    suspend fun insert(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET title = :title, scheduled_at = :scheduledAt, repeat_type = :repeatType, custom_repeat_config = :customRepeatConfig, snooze_duration = :snoozeDuration WHERE id = :id")
    suspend fun update(id: Long, title: String, scheduledAt: Long, repeatType: String, customRepeatConfig: String, snoozeDuration: Int)

    @Query("UPDATE reminders SET scheduled_at = :scheduledAt WHERE id = :id")
    suspend fun updateScheduledAt(id: Long, scheduledAt: Long)

    @Query("UPDATE reminders SET is_completed = 1 WHERE id = :id")
    suspend fun markCompleted(id: Long)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM reminders WHERE (is_completed = 1 OR scheduled_at < :beforeTime) AND repeat_type = 'NONE'")
    suspend fun deleteCompletedAndExpired(beforeTime: Long)
}
