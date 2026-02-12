package com.snapreminder.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import com.snapreminder.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AlarmService : Service() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createForegroundChannel()
    }

    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var currentReminderId: Long = -1
    private var currentTitle: String = ""
    private var currentSnoozeDuration: Int = 5

    // Auto-stop timeout (60 seconds)
    private val autoStopRunnable = Runnable {
        Log.d(TAG, "Auto-stopping service after timeout")
        stopVibration()
        stopSelf()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand called")

        currentReminderId = intent?.getLongExtra(EXTRA_REMINDER_ID, -1) ?: -1
        currentTitle = intent?.getStringExtra(EXTRA_REMINDER_TITLE) ?: "リマインダー"
        currentSnoozeDuration = intent?.getIntExtra(EXTRA_SNOOZE_DURATION, 5) ?: 5

        Log.d(TAG, "Processing reminder: id=$currentReminderId, title=$currentTitle, snooze=$currentSnoozeDuration")

        // Step 1: Acquire wake lock to wake up the device
        val powerManager = getSystemService(PowerManager::class.java)
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "SnapReminder:AlarmService"
        )
        wakeLock.acquire(60000L) // 60 seconds
        Log.d(TAG, "WakeLock acquired")

        // Step 2: Start as foreground service with notification (includes fullScreenIntent)
        val notification = createAlarmNotification(currentReminderId, currentTitle, currentSnoozeDuration)
        startForeground(FOREGROUND_NOTIFICATION_ID, notification)
        Log.d(TAG, "Foreground service started with notification")

        // Step 3: Start vibration
        startVibration()
        Log.d(TAG, "Vibration started")

        // Step 4: Set auto-stop timeout (60 seconds) - safety measure
        handler.removeCallbacks(autoStopRunnable)
        handler.postDelayed(autoStopRunnable, 60000L)

        if (currentReminderId != -1L) {
            // Step 5: Try to launch activity
            Log.d(TAG, "Attempting to launch full screen activity...")
            val launched = launchFullScreenActivity(currentReminderId, currentTitle, currentSnoozeDuration)

            if (!launched) {
                Log.w(TAG, "Direct activity launch failed, relying on fullScreenIntent in notification")
            }

            // Step 6: Retry with a delay as backup
            handler.postDelayed({
                Log.d(TAG, "Retry: Attempting to launch full screen activity...")
                launchFullScreenActivity(currentReminderId, currentTitle, currentSnoozeDuration)
            }, 500)
        }

        return START_NOT_STICKY
    }

    private fun startVibration() {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(VibratorManager::class.java)
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Vibrator::class.java)
            }

            val pattern = longArrayOf(0, 500, 200, 500, 200, 500, 1000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(pattern, 0),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start vibration", e)
        }
    }

    private fun stopVibration() {
        vibrator?.cancel()
        vibrator = null
    }

    private fun createForegroundChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                FOREGROUND_CHANNEL_ID,
                "アラーム",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "リマインダーアラーム"
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
                setSound(alarmSound, audioAttributes)
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created")
        }
    }

    private fun createAlarmNotification(reminderId: Long, title: String, snoozeDuration: Int): Notification {
        val fullScreenIntent = Intent(this, FullScreenNotificationActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(FullScreenNotificationActivity.EXTRA_REMINDER_ID, reminderId)
            putExtra(FullScreenNotificationActivity.EXTRA_REMINDER_TITLE, title)
            putExtra(FullScreenNotificationActivity.EXTRA_SNOOZE_DURATION, snoozeDuration)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            reminderId.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        return NotificationCompat.Builder(this, FOREGROUND_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSound(alarmSound)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 500))
            .build()
    }

    private fun launchFullScreenActivity(reminderId: Long, title: String, snoozeDuration: Int): Boolean {
        Log.d(TAG, "Launching full screen activity for reminder $reminderId")

        val fullScreenIntent = Intent(this, FullScreenNotificationActivity::class.java).apply {
            // Use minimal flags - too many flags can cause issues
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(FullScreenNotificationActivity.EXTRA_REMINDER_ID, reminderId)
            putExtra(FullScreenNotificationActivity.EXTRA_REMINDER_TITLE, title)
            putExtra(FullScreenNotificationActivity.EXTRA_SNOOZE_DURATION, snoozeDuration)
        }

        return try {
            startActivity(fullScreenIntent)
            Log.d(TAG, "Full screen activity started successfully")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start full screen activity: ${e.message}", e)
            false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(autoStopRunnable)
        stopVibration()
        Log.d(TAG, "Service destroyed")
    }

    companion object {
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_REMINDER_TITLE = "reminder_title"
        const val EXTRA_SNOOZE_DURATION = "snooze_duration"
        private const val TAG = "AlarmService"
        private const val FOREGROUND_CHANNEL_ID = "snapreminder_foreground"
        private const val FOREGROUND_NOTIFICATION_ID = 9999

        fun startService(context: Context, reminderId: Long, title: String, snoozeDuration: Int) {
            val intent = Intent(context, AlarmService::class.java).apply {
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_REMINDER_TITLE, title)
                putExtra(EXTRA_SNOOZE_DURATION, snoozeDuration)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /**
         * Check if the device is a Samsung device
         */
        fun isSamsungDevice(): Boolean {
            return Build.MANUFACTURER.equals("samsung", ignoreCase = true)
        }
    }
}
