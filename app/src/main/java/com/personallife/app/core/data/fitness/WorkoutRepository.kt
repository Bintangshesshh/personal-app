package com.personallife.app.core.data.fitness

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class WorkoutWithExercises(
    @Embedded val session: WorkoutSession,
    @Relation(parentColumn = "id", entityColumn = "sessionId") val exercises: List<WorkoutExercise>,
)

interface WorkoutRepository {
    fun history(): Flow<List<WorkoutWithExercises>>
    suspend fun delete(id: Long)
    suspend fun record(startedAt: Long, exercises: List<WorkoutExercise>): Long
}

@Dao
interface WorkoutDao : WorkoutRepository {
    @Transaction
    @Query("SELECT * FROM workouts ORDER BY startedAt DESC, id DESC")
    override fun history(): Flow<List<WorkoutWithExercises>>

    @Query("DELETE FROM workouts WHERE id=:id")
    override suspend fun delete(id: Long)

    @Transaction
    override suspend fun record(startedAt: Long, exercises: List<WorkoutExercise>): Long {
        require(exercises.isNotEmpty())
        require(exercises.all { it.name.isNotBlank() && it.sets > 0 && it.reps > 0 && (it.weightKg ?: 0.0) >= 0 })
        val id = insertSession(WorkoutSession(startedAt = startedAt))
        insertExercises(exercises.map { it.copy(id = 0, sessionId = id) })
        return id
    }

    @Insert
    suspend fun insertSession(session: WorkoutSession): Long

    @Insert
    suspend fun insertExercises(exercises: List<WorkoutExercise>)
}
