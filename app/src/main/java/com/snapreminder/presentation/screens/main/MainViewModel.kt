package com.snapreminder.presentation.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.QuickDate
import com.snapreminder.domain.model.Reminder
import com.snapreminder.domain.model.RepeatType
import com.snapreminder.domain.usecase.CreateReminderUseCase
import com.snapreminder.domain.usecase.DeleteReminderUseCase
import com.snapreminder.domain.usecase.GetRemindersUseCase
import com.snapreminder.domain.usecase.GetSuggestionsUseCase
import com.snapreminder.domain.usecase.UpdateReminderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
    private val getSuggestionsUseCase: GetSuggestionsUseCase,
    private val updateReminderUseCase: UpdateReminderUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var suggestionsJob: Job? = null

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
            is MainAction.SelectCustomDate -> selectCustomDate(action.date)
            is MainAction.SelectTime -> selectTime(action.time)
            is MainAction.SelectRepeatType -> selectRepeatType(action.repeatType)
            is MainAction.SetCustomRepeatConfig -> setCustomRepeatConfig(action.config)
            MainAction.ShowCustomRepeatDialog -> showCustomRepeatDialog()
            MainAction.HideCustomRepeatDialog -> hideCustomRepeatDialog()
            is MainAction.SelectSuggestion -> selectSuggestion(action.text)
            MainAction.CreateReminder -> createReminder()
            is MainAction.DeleteReminder -> deleteReminder(action.id)
            MainAction.DismissError -> dismissError()
            MainAction.ShowDatePicker -> showDatePicker()
            MainAction.HideDatePicker -> hideDatePicker()
            is MainAction.OpenEditDialog -> openEditDialog(action.reminder)
            is MainAction.SaveEditReminder -> saveEditReminder(action.title, action.scheduledAt, action.repeatType, action.customRepeatConfig)
            MainAction.CloseEditDialog -> closeEditDialog()
        }
    }

    private fun updateText(text: String) {
        _uiState.update { it.copy(reminderText = text) }
        loadSuggestions(text)
    }

    private fun selectDate(date: QuickDate) {
        if (date == QuickDate.CUSTOM) {
            _uiState.update { it.copy(selectedDate = date, showDatePicker = true) }
        } else {
            _uiState.update { it.copy(selectedDate = date, customDate = null) }
        }
    }

    private fun selectCustomDate(date: LocalDate) {
        _uiState.update { it.copy(customDate = date, showDatePicker = false) }
    }

    private fun selectTime(time: LocalTime) {
        _uiState.update { it.copy(selectedTime = time) }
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
        // If no custom config was set, revert to NONE
        if (state.customRepeatConfig == null) {
            _uiState.update { it.copy(repeatType = RepeatType.NONE, showCustomRepeatDialog = false) }
        } else {
            _uiState.update { it.copy(showCustomRepeatDialog = false) }
        }
    }

    private fun selectSuggestion(text: String) {
        _uiState.update { it.copy(reminderText = text, suggestions = emptyList()) }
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
        customRepeatConfig: CustomRepeatConfig?
    ) {
        val editingReminder = _uiState.value.editingReminder ?: return

        if (title.isBlank()) {
            _uiState.update { it.copy(error = "リマインダーを入力してください") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val updatedReminder = editingReminder.copy(
                title = title,
                scheduledAt = scheduledAt,
                repeatType = repeatType,
                customRepeatConfig = customRepeatConfig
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

    private fun loadSuggestions(query: String) {
        suggestionsJob?.cancel()
        if (query.length < 2) {
            _uiState.update { it.copy(suggestions = emptyList()) }
            return
        }
        suggestionsJob = viewModelScope.launch {
            getSuggestionsUseCase(query).collect { suggestions ->
                _uiState.update { it.copy(suggestions = suggestions) }
            }
        }
    }

    private fun createReminder() {
        val state = _uiState.value
        if (state.reminderText.isBlank()) {
            _uiState.update { it.copy(error = "リマインダーを入力してください") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            createReminderUseCase(
                title = state.reminderText,
                date = state.selectedDate,
                time = state.selectedTime,
                customDate = state.customDate,
                repeatType = state.repeatType,
                customRepeatConfig = state.customRepeatConfig
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        reminderText = "",
                        selectedDate = QuickDate.TODAY,
                        customDate = null,
                        repeatType = RepeatType.NONE,
                        customRepeatConfig = null,
                        suggestions = emptyList(),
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
