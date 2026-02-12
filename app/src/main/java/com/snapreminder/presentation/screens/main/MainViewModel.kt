package com.snapreminder.presentation.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.Reminder
import com.snapreminder.domain.model.RepeatType
import com.snapreminder.domain.usecase.CreateReminderUseCase
import com.snapreminder.domain.usecase.DeleteReminderUseCase
import com.snapreminder.domain.usecase.GetRemindersUseCase
import com.snapreminder.domain.usecase.UpdateReminderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val createReminderUseCase: CreateReminderUseCase,
    private val getRemindersUseCase: GetRemindersUseCase,
    private val deleteReminderUseCase: DeleteReminderUseCase,
    private val updateReminderUseCase: UpdateReminderUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadReminders()
    }

    private fun loadReminders() {
        viewModelScope.launch {
            getRemindersUseCase().collect { reminders ->
                _uiState.update { it.copy(reminders = reminders) }
            }
        }
    }

    fun onAction(action: MainAction) {
        when (action) {
            is MainAction.UpdateText -> updateText(action.text)
            is MainAction.SelectDate -> selectDate(action.date)
            is MainAction.SelectTime -> selectTime(action.time)
            is MainAction.SelectSnoozeDuration -> selectSnoozeDuration(action.minutes)
            is MainAction.SelectRepeatType -> selectRepeatType(action.repeatType)
            is MainAction.SetCustomRepeatConfig -> setCustomRepeatConfig(action.config)
            MainAction.ShowCustomRepeatDialog -> showCustomRepeatDialog()
            MainAction.HideCustomRepeatDialog -> hideCustomRepeatDialog()
            MainAction.CreateReminder -> createReminder()
            is MainAction.DeleteReminder -> deleteReminder(action.id)
            MainAction.DismissError -> dismissError()
            MainAction.ShowDatePicker -> showDatePicker()
            MainAction.HideDatePicker -> hideDatePicker()
            is MainAction.OpenEditDialog -> openEditDialog(action.reminder)
            is MainAction.SaveEditReminder -> saveEditReminder(
                action.title,
                action.scheduledAt,
                action.repeatType,
                action.customRepeatConfig,
                action.snoozeDuration
            )
            MainAction.CloseEditDialog -> closeEditDialog()
        }
    }

    private fun updateText(text: String) {
        _uiState.update { it.copy(reminderText = text) }
    }

    private fun selectDate(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date, showDatePicker = false) }
    }

    private fun selectTime(time: LocalTime) {
        _uiState.update { it.copy(selectedTime = time) }
    }

    private fun selectSnoozeDuration(minutes: Int) {
        _uiState.update { it.copy(snoozeDuration = minutes) }
    }

    private fun selectRepeatType(repeatType: RepeatType) {
        if (repeatType == RepeatType.CUSTOM) {
            _uiState.update { it.copy(repeatType = repeatType, showCustomRepeatDialog = true) }
        } else {
            _uiState.update { it.copy(repeatType = repeatType, customRepeatConfig = null) }
        }
    }

    private fun setCustomRepeatConfig(config: CustomRepeatConfig) {
        _uiState.update {
            it.copy(
                repeatType = RepeatType.CUSTOM,
                customRepeatConfig = config,
                showCustomRepeatDialog = false
            )
        }
    }

    private fun showCustomRepeatDialog() {
        _uiState.update { it.copy(showCustomRepeatDialog = true) }
    }

    private fun hideCustomRepeatDialog() {
        val state = _uiState.value
        if (state.customRepeatConfig == null) {
            _uiState.update { it.copy(repeatType = RepeatType.NONE, showCustomRepeatDialog = false) }
        } else {
            _uiState.update { it.copy(showCustomRepeatDialog = false) }
        }
    }

    private fun showDatePicker() {
        _uiState.update { it.copy(showDatePicker = true) }
    }

    private fun hideDatePicker() {
        _uiState.update { it.copy(showDatePicker = false) }
    }

    private fun openEditDialog(reminder: Reminder) {
        _uiState.update { it.copy(editingReminder = reminder) }
    }

    private fun saveEditReminder(
        title: String,
        scheduledAt: LocalDateTime,
        repeatType: RepeatType,
        customRepeatConfig: CustomRepeatConfig?,
        snoozeDuration: Int
    ) {
        val editingReminder = _uiState.value.editingReminder ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val actualTitle = title.ifBlank { "リマインダー" }
            val updatedReminder = editingReminder.copy(
                title = actualTitle,
                scheduledAt = scheduledAt,
                repeatType = repeatType,
                customRepeatConfig = customRepeatConfig,
                snoozeDuration = snoozeDuration
            )
            updateReminderUseCase(updatedReminder).onSuccess {
                _uiState.update {
                    it.copy(
                        editingReminder = null,
                        isLoading = false
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(error = e.message, isLoading = false)
                }
            }
        }
    }

    private fun closeEditDialog() {
        _uiState.update { it.copy(editingReminder = null) }
    }

    private fun createReminder() {
        val state = _uiState.value

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val actualTitle = state.reminderText.ifBlank { "リマインダー" }

            createReminderUseCase(
                title = actualTitle,
                date = state.selectedDate,
                time = state.selectedTime,
                repeatType = state.repeatType,
                customRepeatConfig = state.customRepeatConfig,
                snoozeDuration = state.snoozeDuration
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        reminderText = "",
                        selectedDate = LocalDate.now(),
                        selectedTime = LocalTime.now().plusMinutes(30).withSecond(0).withNano(0),
                        repeatType = RepeatType.NONE,
                        customRepeatConfig = null,
                        snoozeDuration = 5,
                        isLoading = false
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(error = e.message, isLoading = false)
                }
            }
        }
    }

    private fun deleteReminder(id: Long) {
        viewModelScope.launch {
            deleteReminderUseCase(id)
        }
    }

    private fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }
}
