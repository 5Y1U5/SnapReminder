package com.snapreminder.domain.repository

import kotlinx.coroutines.flow.Flow

interface InputHistoryRepository {
    fun getSuggestions(query: String): Flow<List<String>>
    suspend fun recordUsage(text: String)
}
