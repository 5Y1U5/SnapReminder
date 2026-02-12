package com.snapreminder.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.snapreminder.domain.model.NotificationThemeColor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val NOTIFICATION_THEME_COLOR = stringPreferencesKey("notification_theme_color")
        val ALWAYS_FULL_SCREEN = booleanPreferencesKey("always_full_screen")
        val ALARM_SOUND_URI = stringPreferencesKey("alarm_sound_uri")
    }

    val notificationThemeColor: Flow<NotificationThemeColor> = context.dataStore.data.map { preferences ->
        val colorName = preferences[PreferencesKeys.NOTIFICATION_THEME_COLOR] ?: NotificationThemeColor.BLACK.name
        NotificationThemeColor.fromName(colorName)
    }

    val alwaysFullScreen: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.ALWAYS_FULL_SCREEN] ?: false
    }

    val alarmSoundUri: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.ALARM_SOUND_URI]
    }

    suspend fun setNotificationThemeColor(color: NotificationThemeColor) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIFICATION_THEME_COLOR] = color.name
        }
    }

    fun getNotificationThemeColorSync(): NotificationThemeColor {
        val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
        val colorName = prefs.getString("notification_theme_color", NotificationThemeColor.BLACK.name)
        return NotificationThemeColor.fromName(colorName ?: NotificationThemeColor.BLACK.name)
    }

    suspend fun setNotificationThemeColorWithSync(color: NotificationThemeColor) {
        setNotificationThemeColor(color)
        // Also save to SharedPreferences for sync access from notification
        context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("notification_theme_color", color.name)
            .apply()
    }

    suspend fun setAlwaysFullScreen(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ALWAYS_FULL_SCREEN] = enabled
        }
        // Also save to SharedPreferences for sync access from notification
        context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("always_full_screen", enabled)
            .apply()
    }

    fun getAlwaysFullScreenSync(): Boolean {
        val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("always_full_screen", false)
    }

    suspend fun setAlarmSoundUri(uri: String?) {
        context.dataStore.edit { preferences ->
            if (uri != null) {
                preferences[PreferencesKeys.ALARM_SOUND_URI] = uri
            } else {
                preferences.remove(PreferencesKeys.ALARM_SOUND_URI)
            }
        }
        // Also save to SharedPreferences for sync access from notification
        context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("alarm_sound_uri", uri)
            .apply()
    }

    fun getAlarmSoundUriSync(): String? {
        val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
        return prefs.getString("alarm_sound_uri", null)
    }
}
