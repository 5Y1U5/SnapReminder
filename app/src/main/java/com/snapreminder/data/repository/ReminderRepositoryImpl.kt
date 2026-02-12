package com.snapreminder.data.repository

import com.snapreminder.data.local.dao.ReminderDao
import com.snapreminder.data.local.entities.ReminderEntity
import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.Reminder
import com.snapreminder.domain.model.RepeatType
import com.snapreminder.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val dao: ReminderDao
) : ReminderRepository {

    override fun getActiveReminders(): Flow<List<Reminder>> =
        dao.getActiveReminders().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getById(id: Long): Reminder? =
        dao.getById(id)?.toDomain()

    override suspend fun insert(reminder: Reminder): Long =
        dao.insert(reminder.toEntity())

    override suspend fun update(reminder: Reminder) {
        dao.update(
            id = reminder.id,
            title = reminder.title,
            scheduledAt = reminder.scheduledAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            repeatType = reminder.repeatType.name,
            customRepeatConfig = reminder.customRepeatConfig?.toStorageString() ?: "",
            snoozeDuration = reminder.snoozeDuration
        )
    }

    override suspend fun updateScheduledAt(id: Long, scheduledAt: LocalDateTime) {
        dao.updateScheduledAt(
            id = id,
            scheduledAt = scheduledAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        )
    }

    override suspend fun markCompleted(id: Long) =
        dao.markCompleted(id)

    override suspend fun delete(id: Long) =
        dao.delete(id)

    override suspend fun deleteCompletedAndExpired() {
        val now = System.currentTimeMillis()
        dao.deleteCompletedAndExpired(now)
    }

    private fun ReminderEntity.toDomain() = Reminder(
        id = id,
        title = title,
        scheduledAt = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(scheduledAt),
            ZoneId.systemDefault()
        ),
        isCompleted = isCompleted,
        repeatType = try {
            RepeatType.valueOf(repeatType)
        } catch (e: Exception) {
            RepeatType.NONE
        },
        customRepeatConfig = if (customRepeatConfig.isNotBlank()) {
            CustomRepeatConfig.fromStorageString(customRepeatConfig)
        } else null,
        snoozeDuration = snoozeDuration
    )

    private fun Reminder.toEntity() = ReminderEntity(
        id = id,
        title = title,
        scheduledAt = scheduledAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        isCompleted = isCompleted,
        repeatType = repeatType.name,
        customRepeatConfig = customRepeatConfig?.toStorageString() ?: "",
        snoozeDuration = snoozeDuration
    )
}
