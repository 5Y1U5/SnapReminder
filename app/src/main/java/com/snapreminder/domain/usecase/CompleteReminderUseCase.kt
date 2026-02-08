package com.snapreminder.domain.usecase

import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.RepeatInterval
import com.snapreminder.domain.model.RepeatType
import com.snapreminder.domain.repository.ReminderRepository
import com.snapreminder.notification.AlarmScheduler
import com.snapreminder.notification.NotificationHelper
import java.time.DayOfWeek
import java.time.LocalDateTime
import javax.inject.Inject

class CompleteReminderUseCase @Inject constructor(
    private val repository: ReminderRepository,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper
) {
    suspend operator fun invoke(id: Long) {
        alarmScheduler.cancel(id)
        notificationHelper.cancelNotification(id)

        val reminder = repository.getById(id)
        if (reminder != null && reminder.repeatType != RepeatType.NONE) {
            // Repeating reminder: reschedule to next occurrence
            val nextScheduledAt = if (reminder.repeatType == RepeatType.CUSTOM && reminder.customRepeatConfig != null) {
                calculateNextCustomOccurrence(reminder.scheduledAt, reminder.customRepeatConfig)
            } else {
                calculateNextOccurrence(reminder.scheduledAt, reminder.repeatType)
            }
            repository.updateScheduledAt(id, nextScheduledAt)
            alarmScheduler.schedule(id, nextScheduledAt, reminder.title)
        } else {
            // Non-repeating reminder: mark as completed
            repository.markCompleted(id)
        }
    }

    private fun calculateNextOccurrence(current: LocalDateTime, repeatType: RepeatType): LocalDateTime {
        val now = LocalDateTime.now()
        var next = when (repeatType) {
            RepeatType.NONE -> current
            RepeatType.DAILY -> current.plusDays(1)
            RepeatType.WEEKDAYS -> {
                var candidate = current.plusDays(1)
                while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                    candidate = candidate.plusDays(1)
                }
                candidate
            }
            RepeatType.WEEKLY -> current.plusWeeks(1)
            RepeatType.MONTHLY -> current.plusMonths(1)
            RepeatType.CUSTOM -> current // Handled separately
        }

        // Ensure next occurrence is in the future
        while (next.isBefore(now) || next.isEqual(now)) {
            next = when (repeatType) {
                RepeatType.NONE -> next
                RepeatType.DAILY -> next.plusDays(1)
                RepeatType.WEEKDAYS -> {
                    var candidate = next.plusDays(1)
                    while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                        candidate = candidate.plusDays(1)
                    }
                    candidate
                }
                RepeatType.WEEKLY -> next.plusWeeks(1)
                RepeatType.MONTHLY -> next.plusMonths(1)
                RepeatType.CUSTOM -> next
            }
        }

        return next
    }

    private fun calculateNextCustomOccurrence(current: LocalDateTime, config: CustomRepeatConfig): LocalDateTime {
        val now = LocalDateTime.now()
        var next = when (config.interval) {
            RepeatInterval.DAYS -> current.plusDays(config.frequency.toLong())
            RepeatInterval.WEEKS -> {
                if (config.selectedDays.isEmpty()) {
                    current.plusWeeks(config.frequency.toLong())
                } else {
                    findNextDayInWeek(current, config.selectedDays, config.frequency)
                }
            }
            RepeatInterval.MONTHS -> current.plusMonths(config.frequency.toLong())
        }

        // Ensure next occurrence is in the future
        while (next.isBefore(now) || next.isEqual(now)) {
            next = when (config.interval) {
                RepeatInterval.DAYS -> next.plusDays(config.frequency.toLong())
                RepeatInterval.WEEKS -> {
                    if (config.selectedDays.isEmpty()) {
                        next.plusWeeks(config.frequency.toLong())
                    } else {
                        findNextDayInWeek(next, config.selectedDays, config.frequency)
                    }
                }
                RepeatInterval.MONTHS -> next.plusMonths(config.frequency.toLong())
            }
        }

        return next
    }

    private fun findNextDayInWeek(current: LocalDateTime, selectedDays: Set<DayOfWeek>, weeksInterval: Int): LocalDateTime {
        val sortedDays = selectedDays.sortedBy { it.value }
        val currentDayIndex = sortedDays.indexOfFirst { it.value > current.dayOfWeek.value }

        return if (currentDayIndex != -1) {
            // Found a day later in the same week cycle
            val nextDay = sortedDays[currentDayIndex]
            val daysToAdd = nextDay.value - current.dayOfWeek.value
            current.plusDays(daysToAdd.toLong())
        } else {
            // Move to first day of next cycle
            val firstDay = sortedDays.first()
            val daysUntilEndOfWeek = 7 - current.dayOfWeek.value
            val daysToAdd = daysUntilEndOfWeek + firstDay.value + (weeksInterval - 1) * 7
            current.plusDays(daysToAdd.toLong())
        }
    }
}
