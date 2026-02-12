package com.snapreminder.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.snapreminder.data.preferences.UserPreferencesRepository
import com.snapreminder.domain.model.NotificationThemeColor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val selectedColor: NotificationThemeColor = NotificationThemeColor.BLACK,
    val alwaysFullScreen: Boolean = false,
    val alarmSoundUri: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadPreferences()
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            combine(
                userPreferencesRepository.notificationThemeColor,
                userPreferencesRepository.alwaysFullScreen,
                userPreferencesRepository.alarmSoundUri
            ) { color, alwaysFullScreen, alarmSoundUri ->
                SettingsUiState(
                    selectedColor = color,
                    alwaysFullScreen = alwaysFullScreen,
                    alarmSoundUri = alarmSoundUri
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun setNotificationThemeColor(color: NotificationThemeColor) {
        viewModelScope.launch {
            userPreferencesRepository.setNotificationThemeColorWithSync(color)
        }
    }

    fun setAlwaysFullScreen(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setAlwaysFullScreen(enabled)
        }
    }

    fun setAlarmSoundUri(uri: String?) {
        viewModelScope.launch {
            userPreferencesRepository.setAlarmSoundUri(uri)
        }
    }
}
