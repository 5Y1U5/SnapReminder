package com.snapreminder.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.snapreminder.domain.repository.ReminderRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var reminderRepository: ReminderRepository

    @Inject
    lateinit var alarmScheduler: AlarmScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            rescheduleAllAlarms()
        }
    }

    private fun rescheduleAllAlarms() {
        scope.launch {
            val reminders = reminderRepository.getActiveReminders().first()
            reminders.forEach { reminder ->
                alarmScheduler.schedule(reminder.id, reminder.scheduledAt, reminder.title)
            }
        }
    }
}
