package com.personallife.app.core.data.fitness

import androidx.room.*
import kotlinx.coroutines.flow.Flow

interface LocationRepository {
    fun range(start: Long, end: Long): Flow<List<LocationPoint>>
    suspend fun append(points: List<LocationPoint>)
    suspend fun prune(before: Long)
}

@Dao
interface LocationDao : LocationRepository {
    @Query("SELECT * FROM location_points WHERE timestamp>=:start AND timestamp<:end ORDER BY timestamp")
    override fun range(start: Long, end: Long): Flow<List<LocationPoint>>

    @Upsert
    override suspend fun append(points: List<LocationPoint>)

    @Query("DELETE FROM location_points WHERE timestamp<:before")
    override suspend fun prune(before: Long)
}
