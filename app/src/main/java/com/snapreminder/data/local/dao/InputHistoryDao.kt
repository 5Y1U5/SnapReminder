package com.snapreminder.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import com.snapreminder.data.local.entities.InputHistoryEntity

@Dao
interface InputHistoryDao {
    @Query("""
        SELECT * FROM input_history
        WHERE text LIKE :query || '%'
        ORDER BY use_count DESC, last_used_at DESC
        LIMIT 5
    """)
    fun getSuggestions(query: String): Flow<List<InputHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(history: InputHistoryEntity)

    @Query("UPDATE input_history SET use_count = use_count + 1, last_used_at = :now WHERE text = :text")
    suspend fun incrementUsage(text: String, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM input_history WHERE text = :text LIMIT 1")
    suspend fun findByText(text: String): InputHistoryEntity?
}
