package com.personallife.app.core.data.fitness

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.focus.PillarDayTarget
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.you.SettingsRepository
import java.time.LocalDate
import javax.inject.Inject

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
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workouts ORDER BY startedAt DESC, id DESC")
    fun history(): Flow<List<WorkoutWithExercises>>

    @Query("DELETE FROM workouts WHERE id=:id")
    suspend fun delete(id: Long)

    @Transaction
    suspend fun record(session: WorkoutSession, exercises: List<WorkoutExercise>): Long {
        require(exercises.isNotEmpty())
        require(exercises.all { it.name.isNotBlank() && it.sets > 0 && it.reps > 0 && (it.weightKg ?: 0.0) >= 0 })
        val id = insertSession(session)
        insertExercises(exercises.map { it.copy(id = 0, sessionId = id) })
        return id
    }

    @Insert
    suspend fun insertSession(session: WorkoutSession): Long

    @Insert
    suspend fun insertExercises(exercises: List<WorkoutExercise>)
}

class RoomWorkouts @Inject constructor(
    private val database: LifeDatabase,
    private val settings: SettingsRepository,
) : WorkoutRepository {
    override fun history() = database.workouts().history()
    override suspend fun delete(id: Long) = database.workouts().delete(id)

    override suspend fun record(startedAt: Long, exercises: List<WorkoutExercise>): Long {
        val session = WorkoutSession(startedAt = startedAt)
        val target = if (session.day == LocalDate.now().toEpochDay()) settings.pillarTargets.first() else PillarTargets()
        return database.withTransaction {
            database.focus().saveDayTarget(PillarDayTarget(session.day, target))
            database.workouts().record(session, exercises)
        }
    }
}
