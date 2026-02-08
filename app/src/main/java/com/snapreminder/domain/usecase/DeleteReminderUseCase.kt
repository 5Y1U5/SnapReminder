package com.snapreminder.domain.usecase

import com.snapreminder.domain.repository.ReminderRepository
import com.snapreminder.notification.AlarmScheduler
import com.snapreminder.notification.NotificationHelper
import javax.inject.Inject

class DeleteReminderUseCase @Inject constructor(
    private val repository: ReminderRepository,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper
) {
    suspend operator fun invoke(id: Long) {
        alarmScheduler.cancel(id)
        notificationHelper.cancelNotification(id)
        repository.delete(id)
    }
}
