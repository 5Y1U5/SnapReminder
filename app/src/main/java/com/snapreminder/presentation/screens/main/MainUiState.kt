package com.snapreminder.presentation.screens.main

import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.QuickDate
import com.snapreminder.domain.model.Reminder
import com.snapreminder.domain.model.RepeatType
import java.time.LocalDate
import java.time.LocalTime

data class MainUiState(
    val reminderText: String = "",
    val selectedDate: QuickDate = QuickDate.TODAY,
    val customDate: LocalDate? = null,
    val selectedTime: LocalTime = LocalTime.now().plusMinutes(30).withSecond(0).withNano(0),
    val repeatType: RepeatType = RepeatType.NONE,
    val customRepeatConfig: CustomRepeatConfig? = null,
    val showCustomRepeatDialog: Boolean = false,
    val reminders: List<Reminder> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val showDatePicker: Boolean = false,
    val editingReminder: Reminder? = null
)
