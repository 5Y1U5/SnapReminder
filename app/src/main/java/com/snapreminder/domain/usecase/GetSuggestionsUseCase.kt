package com.snapreminder.domain.usecase

import com.snapreminder.domain.repository.InputHistoryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetSuggestionsUseCase @Inject constructor(
    private val repository: InputHistoryRepository
) {
    operator fun invoke(query: String): Flow<List<String>> =
        repository.getSuggestions(query)
}
