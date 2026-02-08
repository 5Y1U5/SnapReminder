package com.snapreminder.domain.usecase

import com.snapreminder.domain.model.Reminder
import com.snapreminder.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetRemindersUseCase @Inject constructor(
    private val repository: ReminderRepository
) {
    operator fun invoke(): Flow<List<Reminder>> =
        repository.getActiveReminders()
}
