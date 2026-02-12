package com.snapreminder.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    companion object {
        private const val TAG = "AlarmScheduler"
    }

    fun schedule(reminderId: Long, triggerAt: LocalDateTime, title: String, snoozeDuration: Int = 5) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmReceiver.EXTRA_REMINDER_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_DURATION, snoozeDuration)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = triggerAt
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        Log.d(TAG, "Scheduling alarm for reminder $reminderId at $triggerAt (${triggerAtMillis}ms)")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                scheduleExact(triggerAtMillis, pendingIntent)
                Log.d(TAG, "Scheduled exact alarm")
            } else {
                // Fallback: use inexact alarm (may be delayed by up to a few minutes)
                scheduleInexact(triggerAtMillis, pendingIntent)
                Log.w(TAG, "Exact alarm permission not granted, using inexact alarm")
            }
        } else {
            scheduleExact(triggerAtMillis, pendingIntent)
            Log.d(TAG, "Scheduled exact alarm (pre-S)")
        }
    }

    private fun scheduleExact(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent),
                pendingIntent
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to set alarm clock, falling back to setExactAndAllowWhileIdle", e)
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (e2: SecurityException) {
                Log.e(TAG, "Failed to set exact alarm, falling back to inexact", e2)
                scheduleInexact(triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun scheduleInexact(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        // Use setAndAllowWhileIdle as fallback - less precise but works without permission
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancel(reminderId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let {
            alarmManager.cancel(it)
            Log.d(TAG, "Cancelled alarm for reminder $reminderId")
        }
    }

    /**
     * Check if exact alarms can be scheduled.
     * Returns true on Android < S, or if permission is granted on S+.
     */
    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }
}
