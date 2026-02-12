package com.snapreminder.notification

import android.app.KeyguardManager
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snapreminder.data.preferences.UserPreferencesRepository
import com.snapreminder.domain.model.NotificationThemeColor
import com.snapreminder.domain.usecase.CompleteReminderUseCase
import com.snapreminder.presentation.theme.SnapReminderTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt

@AndroidEntryPoint
class FullScreenNotificationActivity : ComponentActivity() {

    companion object {
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_REMINDER_TITLE = "reminder_title"
        const val EXTRA_SNOOZE_DURATION = "snooze_duration"
        private const val TAG = "FullScreenNotification"
    }

    @Inject
    lateinit var alarmScheduler: AlarmScheduler

    @Inject
    lateinit var completeReminderUseCase: CompleteReminderUseCase

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    private var reminderId: Long = -1
    private var reminderTitle: String = ""
    private var snoozeDuration: Int = 5

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupFullScreen()

        reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1)
        reminderTitle = intent.getStringExtra(EXTRA_REMINDER_TITLE) ?: "リマインダー"
        snoozeDuration = intent.getIntExtra(EXTRA_SNOOZE_DURATION, 5)

        Log.d(TAG, "onCreate: reminderId=$reminderId, title=$reminderTitle")

        val themeColor = userPreferencesRepository.getNotificationThemeColorSync()

        // Start alarm sound and vibration
        startAlarmSound()
        startVibration()

        setContent {
            SnapReminderTheme(darkTheme = false) {
                FullScreenNotificationScreen(
                    title = reminderTitle,
                    snoozeDuration = snoozeDuration,
                    themeColor = themeColor,
                    onSnooze = { snoozeReminder() },
                    onDismiss = { dismissReminder() }
                )
            }
        }
    }

    private fun setupFullScreen() {
        // Enable showing over lock screen - call these BEFORE setContentView
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        // Add window flags for all versions - be aggressive with flags
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        )

        // Request to dismiss keyguard
        val keyguardManager = getSystemService(KeyguardManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            keyguardManager?.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    Log.d(TAG, "Keyguard dismissed successfully")
                }
                override fun onDismissError() {
                    Log.e(TAG, "Keyguard dismiss error")
                }
                override fun onDismissCancelled() {
                    Log.d(TAG, "Keyguard dismiss cancelled")
                }
            })
        }

        // Wake up the device
        val powerManager = getSystemService(android.os.PowerManager::class.java)
        @Suppress("DEPRECATION")
        val wakeLock = powerManager.newWakeLock(
            android.os.PowerManager.FULL_WAKE_LOCK or
            android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP or
            android.os.PowerManager.ON_AFTER_RELEASE,
            "SnapReminder:FullScreenNotification"
        )
        wakeLock.acquire(60000L) // 60 seconds

        Log.d(TAG, "Full screen setup complete")
    }

    private fun startAlarmSound() {
        try {
            val alarmUri = notificationHelper.getAlarmSoundUri()
            Log.d(TAG, "Playing alarm sound: $alarmUri")

            ringtone = RingtoneManager.getRingtone(this, alarmUri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                // Set audio attributes for alarm
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                // Set volume to max
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    volume = 1.0f
                }

                play()
                Log.d(TAG, "Alarm sound started")
            }

            if (ringtone == null) {
                Log.e(TAG, "Failed to get ringtone for URI: $alarmUri")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play alarm sound", e)
        }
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

            // Vibration pattern: wait, vibrate, wait, vibrate... (repeating)
            val pattern = longArrayOf(0, 500, 200, 500, 200, 500, 1000)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(pattern, 0), // 0 = repeat from start
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
            Log.d(TAG, "Vibration started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start vibration", e)
        }
    }

    private fun stopAlarmSound() {
        try {
            ringtone?.stop()
            ringtone = null
            Log.d(TAG, "Alarm sound stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop alarm sound", e)
        }
    }

    private fun stopVibration() {
        try {
            vibrator?.cancel()
            vibrator = null
            Log.d(TAG, "Vibration stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop vibration", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlarmSound()
        stopVibration()
    }

    private fun snoozeReminder() {
        Log.d(TAG, "Snoozing reminder $reminderId for $snoozeDuration minutes")
        stopAlarmSound()
        stopVibration()

        if (reminderId != -1L) {
            val snoozeTime = LocalDateTime.now().plusMinutes(snoozeDuration.toLong())
            alarmScheduler.schedule(reminderId, snoozeTime, reminderTitle, snoozeDuration)
            notificationHelper.cancelNotification(reminderId)
        }
        stopAlarmService()
        finish()
    }

    private fun dismissReminder() {
        Log.d(TAG, "Dismissing reminder $reminderId")
        stopAlarmSound()
        stopVibration()

        if (reminderId != -1L) {
            notificationHelper.cancelNotification(reminderId)
            CoroutineScope(Dispatchers.IO).launch {
                completeReminderUseCase(reminderId)
            }
        }
        stopAlarmService()
        finish()
    }

    private fun stopAlarmService() {
        try {
            val intent = Intent(this, AlarmService::class.java)
            stopService(intent)
            Log.d(TAG, "AlarmService stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop AlarmService", e)
        }
    }
}

@Composable
fun FullScreenNotificationScreen(
    title: String,
    snoozeDuration: Int = 5,
    themeColor: NotificationThemeColor = NotificationThemeColor.BLACK,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentTime = remember { LocalTime.now() }
    val timeFormatter = DateTimeFormatter.ofPattern("H:mm")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColor.backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Reminder label with icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "🔔",
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "リマインダー",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = themeColor.textColor.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Large time display
            Text(
                text = currentTime.format(timeFormatter),
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                color = themeColor.textColor,
                letterSpacing = (-2).sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Reminder title
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = themeColor.textColor.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                lineHeight = 24.sp
            )

            Spacer(modifier = Modifier.weight(1f))

            // Snooze button
            Button(
                onClick = onSnooze,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = themeColor.textColor.copy(alpha = 0.15f)
                )
            ) {
                Text(
                    text = "スヌーズ（${snoozeDuration}分後）",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = themeColor.textColor
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Slide to stop
            SlideToStopButton(
                onComplete = onDismiss,
                textColor = themeColor.textColor
            )

            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
private fun SlideToStopButton(
    onComplete: () -> Unit,
    textColor: Color
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    val maxOffset = 200f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        contentAlignment = Alignment.Center
    ) {
        // Track background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(textColor.copy(alpha = 0.1f))
        )

        // Slider thumb
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .padding(start = 4.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(textColor.copy(alpha = 0.3f))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX > maxOffset) {
                                onComplete()
                            } else {
                                offsetX = 0f
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            offsetX = (offsetX + dragAmount).coerceIn(0f, maxOffset + 50f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(textColor)
            )
        }

        // Text
        Text(
            text = "スライドで停止",
            fontSize = 14.sp,
            color = textColor.copy(alpha = 0.6f),
            fontWeight = FontWeight.Medium
        )
    }
}
