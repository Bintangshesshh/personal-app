package com.personallife.app.core.data.fitness

import androidx.room.*
import kotlinx.coroutines.flow.Flow

interface StepsRepository {
    fun range(first: Long, last: Long): Flow<List<StepsDaily>>
    suspend fun save(summary: StepsDaily)
}

@Dao
interface StepsDao : StepsRepository {
    @Query("SELECT * FROM steps_daily WHERE day BETWEEN :first AND :last ORDER BY day")
    override fun range(first: Long, last: Long): Flow<List<StepsDaily>>

    @Upsert
    override suspend fun save(summary: StepsDaily)
}
