package com.personallife.app.core.data.journal

import androidx.room.*
import kotlinx.coroutines.flow.Flow

interface MoodRepository {
    fun observe(day: Long): Flow<MoodEntry?>
    suspend fun save(entry: MoodEntry)
    suspend fun clear(day: Long)
}

@Dao
interface MoodDao : MoodRepository {
    @Query("SELECT * FROM moods WHERE day=:day")
    override fun observe(day: Long): Flow<MoodEntry?>

    @Upsert
    override suspend fun save(entry: MoodEntry)

    @Query("DELETE FROM moods WHERE day=:day")
    override suspend fun clear(day: Long)
}
