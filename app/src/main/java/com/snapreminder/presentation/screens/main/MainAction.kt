package com.snapreminder.presentation.screens.main

import com.snapreminder.domain.model.CustomRepeatConfig
import com.snapreminder.domain.model.QuickDate
import com.snapreminder.domain.model.Reminder
import com.snapreminder.domain.model.RepeatType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

sealed interface MainAction {
    data class UpdateText(val text: String) : MainAction
    data class SelectDate(val date: QuickDate) : MainAction
    data class SelectCustomDate(val date: LocalDate) : MainAction
    data class SelectTime(val time: LocalTime) : MainAction
    data class SelectRepeatType(val repeatType: RepeatType) : MainAction
    data class SetCustomRepeatConfig(val config: CustomRepeatConfig) : MainAction
    data object ShowCustomRepeatDialog : MainAction
    data object HideCustomRepeatDialog : MainAction
    data class SelectSuggestion(val text: String) : MainAction
    data object CreateReminder : MainAction
    data class DeleteReminder(val id: Long) : MainAction
    data object DismissError : MainAction
    data object ShowDatePicker : MainAction
    data object HideDatePicker : MainAction
    data class OpenEditDialog(val reminder: Reminder) : MainAction
    data class SaveEditReminder(
        val title: String,
        val scheduledAt: LocalDateTime,
        val repeatType: RepeatType,
        val customRepeatConfig: CustomRepeatConfig?
    ) : MainAction
    data object CloseEditDialog : MainAction
}
