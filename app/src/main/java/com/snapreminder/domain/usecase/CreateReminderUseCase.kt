package com.snapreminder.domain.usecase

import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.Reminder
import com.snapreminder.domain.model.RepeatType
import com.snapreminder.domain.repository.InputHistoryRepository
import com.snapreminder.domain.repository.ReminderRepository
import com.snapreminder.notification.AlarmScheduler
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

class CreateReminderUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val historyRepository: InputHistoryRepository,
    private val alarmScheduler: AlarmScheduler
) {
    suspend operator fun invoke(
        title: String,
        date: LocalDate,
        time: LocalTime,
        repeatType: RepeatType = RepeatType.NONE,
        customRepeatConfig: CustomRepeatConfig? = null,
        snoozeDuration: Int = 5
    ): Result<Long> = runCatching {
        val scheduledAt = LocalDateTime.of(date, time)
        require(scheduledAt.isAfter(LocalDateTime.now())) {
            "Scheduled time must be in the future"
        }

        val reminder = Reminder(
            title = title.trim(),
            scheduledAt = scheduledAt,
            repeatType = repeatType,
            customRepeatConfig = customRepeatConfig,
            snoozeDuration = snoozeDuration
        )
        val id = reminderRepository.insert(reminder)

        alarmScheduler.schedule(id, scheduledAt, reminder.title, snoozeDuration)

        if (reminder.title.isNotBlank() && reminder.title != "リマインダー") {
            historyRepository.recordUsage(reminder.title)
        }

        id
    }
}
