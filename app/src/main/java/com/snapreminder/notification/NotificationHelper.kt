package com.snapreminder.notification

import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.snapreminder.MainActivity
import com.snapreminder.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        // Changed channel ID to force new channel creation with sound enabled
        const val CHANNEL_ID = "snapreminder_alarms_v2"
        private const val CHANNEL_NAME = "リマインダー"
        private const val CHANNEL_DESCRIPTION = "リマインダー通知（音声・バイブレーション付き）"
        private const val TAG = "NotificationHelper"
    }

    fun createChannel() {
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_ALARM)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESCRIPTION
            enableLights(true)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
            setShowBadge(true)
            setSound(alarmSound, audioAttributes)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
        Log.d(TAG, "Notification channel created with sound")
    }

    fun showNotification(reminderId: Long, title: String, snoozeDuration: Int = 5) {
        val alwaysFullScreen = getAlwaysFullScreenSetting()
        val isScreenOn = isDeviceScreenOn()

        Log.d(TAG, "showNotification: alwaysFullScreen=$alwaysFullScreen, isScreenOn=$isScreenOn")

        if (alwaysFullScreen) {
            // Always show full screen - launch activity directly
            launchFullScreenActivity(reminderId, title, snoozeDuration)
        } else if (!isScreenOn) {
            // Screen off or locked - use full screen intent
            showFullScreenNotification(reminderId, title, snoozeDuration)
        } else {
            // Screen on and unlocked - show heads-up notification
            showHeadsUpNotification(reminderId, title)
        }
    }

    private fun getAlwaysFullScreenSetting(): Boolean {
        val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("always_full_screen", false)
    }

    fun getAlarmSoundUri(): Uri {
        val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
        val uriString = prefs.getString("alarm_sound_uri", null)
        return if (uriString != null) {
            try {
                Uri.parse(uriString)
            } catch (e: Exception) {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            }
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        }
    }

    private fun isDeviceScreenOn(): Boolean {
        val powerManager = context.getSystemService(PowerManager::class.java)
        val keyguardManager = context.getSystemService(KeyguardManager::class.java)
        val isInteractive = powerManager.isInteractive
        val isLocked = keyguardManager.isKeyguardLocked
        Log.d(TAG, "isDeviceScreenOn: isInteractive=$isInteractive, isLocked=$isLocked")
        return isInteractive && !isLocked
    }

    /**
     * Launch full screen activity directly (for alwaysFullScreen mode)
     */
    private fun launchFullScreenActivity(reminderId: Long, title: String, snoozeDuration: Int) {
        Log.d(TAG, "Launching full-screen activity directly for $reminderId")

        val fullScreenIntent = Intent(context, FullScreenNotificationActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra(FullScreenNotificationActivity.EXTRA_REMINDER_ID, reminderId)
            putExtra(FullScreenNotificationActivity.EXTRA_REMINDER_TITLE, title)
            putExtra(FullScreenNotificationActivity.EXTRA_SNOOZE_DURATION, snoozeDuration)
        }

        try {
            context.startActivity(fullScreenIntent)
            Log.d(TAG, "Full-screen activity launched successfully")

            // Also post a silent notification so user can see it in notification shade
            postSilentNotification(reminderId, title)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch full screen activity", e)
            // Fallback to notification
            showFullScreenNotification(reminderId, title, snoozeDuration)
        }
    }

    /**
     * Show notification from foreground service (fallback)
     */
    fun showNotificationFromService(reminderId: Long, title: String, snoozeDuration: Int) {
        val alwaysFullScreen = getAlwaysFullScreenSetting()
        if (alwaysFullScreen) {
            showFullScreenNotification(reminderId, title, snoozeDuration)
        } else {
            showHeadsUpNotification(reminderId, title)
        }
    }

    /**
     * Post a silent notification (public version for service)
     */
    fun postSilentNotificationPublic(reminderId: Long, title: String) {
        postSilentNotification(reminderId, title)
    }

    /**
     * Post a silent notification (no sound, no vibration) for the notification shade
     */
    private fun postSilentNotification(reminderId: Long, title: String) {
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setSilent(true)
            .setOngoing(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to post silent notification", e)
        }
    }

    private fun showHeadsUpNotification(reminderId: Long, title: String) {
        Log.d(TAG, "Showing heads-up notification for $reminderId")

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmSoundUri = getAlarmSoundUri()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setSound(alarmSoundUri)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to show notification", e)
        }
    }

    private fun showFullScreenNotification(reminderId: Long, title: String, snoozeDuration: Int = 5) {
        Log.d(TAG, "Showing full-screen notification for $reminderId")

        val fullScreenIntent = Intent(context, FullScreenNotificationActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra(FullScreenNotificationActivity.EXTRA_REMINDER_ID, reminderId)
            putExtra(FullScreenNotificationActivity.EXTRA_REMINDER_TITLE, title)
            putExtra(FullScreenNotificationActivity.EXTRA_SNOOZE_DURATION, snoozeDuration)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt() + 10000,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // No sound in notification - Activity will play it
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setSilent(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
            Log.d(TAG, "Full-screen notification posted")

            // Also try to launch activity directly as backup
            val keyguardManager = context.getSystemService(KeyguardManager::class.java)
            val powerManager = context.getSystemService(PowerManager::class.java)

            if (keyguardManager.isKeyguardLocked || !powerManager.isInteractive) {
                Log.d(TAG, "Device locked or screen off, launching activity directly")
                try {
                    context.startActivity(fullScreenIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to launch full screen activity directly", e)
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to show full-screen notification", e)
            showHeadsUpNotification(reminderId, title)
        }
    }

    fun cancelNotification(reminderId: Long) {
        NotificationManagerCompat.from(context).cancel(reminderId.toInt())
        Log.d(TAG, "Cancelled notification for $reminderId")
    }

    /**
     * Check if full screen intent permission is granted (Android 14+)
     */
    fun canUseFullScreenIntent(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager.canUseFullScreenIntent()
        } else {
            true
        }
    }
}
