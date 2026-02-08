package com.snapreminder.domain.usecase

import com.snapreminder.domain.model.Reminder
import com.snapreminder.domain.repository.ReminderRepository
import com.snapreminder.notification.AlarmScheduler
import java.time.LocalDateTime
import javax.inject.Inject

class UpdateReminderUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val alarmScheduler: AlarmScheduler
) {
    suspend operator fun invoke(reminder: Reminder): Result<Unit> = runCatching {
        require(reminder.title.isNotBlank()) { "Title cannot be empty" }
        require(reminder.scheduledAt.isAfter(LocalDateTime.now())) {
            "Scheduled time must be in the future"
        }

        reminderRepository.update(reminder)
        alarmScheduler.cancel(reminder.id)
        alarmScheduler.schedule(reminder.id, reminder.scheduledAt, reminder.title)
    }
}
