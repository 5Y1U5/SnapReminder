package com.snapreminder.domain.usecase

import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.QuickDate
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
        date: QuickDate,
        time: LocalTime,
        customDate: LocalDate? = null,
        repeatType: RepeatType = RepeatType.NONE,
        customRepeatConfig: CustomRepeatConfig? = null
    ): Result<Long> = runCatching {
        require(title.isNotBlank()) { "Title cannot be empty" }

        val actualDate = if (date == QuickDate.CUSTOM && customDate != null) {
            customDate
        } else {
            date.toLocalDate()
        }
        val scheduledAt = LocalDateTime.of(actualDate, time)
        require(scheduledAt.isAfter(LocalDateTime.now())) {
            "Scheduled time must be in the future"
        }

        val reminder = Reminder(
            title = title.trim(),
            scheduledAt = scheduledAt,
            repeatType = repeatType,
            customRepeatConfig = customRepeatConfig
        )
        val id = reminderRepository.insert(reminder)

        alarmScheduler.schedule(id, scheduledAt, reminder.title)
        historyRepository.recordUsage(reminder.title)

        id
    }
}
