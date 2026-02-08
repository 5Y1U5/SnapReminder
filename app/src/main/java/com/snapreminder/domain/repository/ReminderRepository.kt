package com.snapreminder.domain.repository

import com.snapreminder.domain.model.Reminder
import kotlinx.coroutines.flow.Flow

interface ReminderRepository {
    fun getActiveReminders(): Flow<List<Reminder>>
    suspend fun getById(id: Long): Reminder?
    suspend fun insert(reminder: Reminder): Long
    suspend fun update(reminder: Reminder)
    suspend fun updateScheduledAt(id: Long, scheduledAt: java.time.LocalDateTime)
    suspend fun markCompleted(id: Long)
    suspend fun delete(id: Long)
    suspend fun deleteCompletedAndExpired()
}
