package com.snapreminder.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_REMINDER_TITLE = "reminder_title"
        const val EXTRA_SNOOZE_DURATION = "snooze_duration"
        private const val TAG = "AlarmReceiver"
    }

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1)
        val title = intent.getStringExtra(EXTRA_REMINDER_TITLE) ?: "リマインダー"
        val snoozeDuration = intent.getIntExtra(EXTRA_SNOOZE_DURATION, 5)

        Log.d(TAG, "Alarm received: id=$reminderId, title=$title, snooze=$snoozeDuration")

        if (reminderId != -1L) {
            // Check if always full screen is enabled
            val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
            val alwaysFullScreen = prefs.getBoolean("always_full_screen", false)

            Log.d(TAG, "alwaysFullScreen=$alwaysFullScreen")

            if (alwaysFullScreen) {
                // Use foreground service to launch activity
                Log.d(TAG, "Starting AlarmService for full screen")
                try {
                    AlarmService.startService(context, reminderId, title, snoozeDuration)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start AlarmService, falling back to notification", e)
                    // Fallback: show regular notification if service fails
                    notificationHelper.showNotification(reminderId, title, snoozeDuration)
                }
            } else {
                // Use regular notification
                Log.d(TAG, "Showing notification")
                notificationHelper.showNotification(reminderId, title, snoozeDuration)
            }
        } else {
            Log.e(TAG, "Invalid reminder ID received")
        }
    }
}
