package com.snapreminder.data.repository

import com.snapreminder.data.local.dao.InputHistoryDao
import com.snapreminder.data.local.entities.InputHistoryEntity
import com.snapreminder.domain.repository.InputHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InputHistoryRepositoryImpl @Inject constructor(
    private val dao: InputHistoryDao
) : InputHistoryRepository {

    override fun getSuggestions(query: String): Flow<List<String>> =
        dao.getSuggestions(query).map { entities ->
            entities.map { it.text }
        }

    override suspend fun recordUsage(text: String) {
        val existing = dao.findByText(text)
        if (existing != null) {
            dao.incrementUsage(text)
        } else {
            dao.upsert(InputHistoryEntity(text = text))
        }
    }
}
