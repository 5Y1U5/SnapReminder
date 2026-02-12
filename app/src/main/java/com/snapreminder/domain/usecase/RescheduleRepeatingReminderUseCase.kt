package com.snapreminder.domain.usecase

import com.snapreminder.domain.model.RepeatType
import com.snapreminder.domain.repository.ReminderRepository
import com.snapreminder.notification.AlarmScheduler
import java.time.DayOfWeek
import java.time.LocalDateTime
import javax.inject.Inject

class RescheduleRepeatingReminderUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val alarmScheduler: AlarmScheduler
) {
    suspend operator fun invoke(reminderId: Long): Result<Unit> = runCatching {
        val reminder = reminderRepository.getById(reminderId)
            ?: throw IllegalArgumentException("Reminder not found")

        if (reminder.repeatType == RepeatType.NONE) {
            return@runCatching
        }

        val nextScheduledAt = calculateNextOccurrence(reminder.scheduledAt, reminder.repeatType)

        reminderRepository.updateScheduledAt(reminderId, nextScheduledAt)
        alarmScheduler.schedule(reminderId, nextScheduledAt, reminder.title, reminder.snoozeDuration)
    }

    private fun calculateNextOccurrence(current: LocalDateTime, repeatType: RepeatType): LocalDateTime {
        return when (repeatType) {
            RepeatType.NONE -> current
            RepeatType.DAILY -> current.plusDays(1)
            RepeatType.WEEKDAYS -> {
                var next = current.plusDays(1)
                while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
                    next = next.plusDays(1)
                }
                next
            }
            RepeatType.WEEKLY -> current.plusWeeks(1)
            RepeatType.MONTHLY -> current.plusMonths(1)
            RepeatType.CUSTOM -> current // Handled separately
        }
    }
}
