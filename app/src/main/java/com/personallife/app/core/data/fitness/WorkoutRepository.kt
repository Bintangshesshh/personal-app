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
    suspend fun save(session: WorkoutSession, exercises: List<WorkoutExercise>): Long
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
        require(exercises.isNotEmpty() && exercises.all(::validExercise))
        require(session.durationSec == null || session.durationSec in 0L..86400L)
        val id = if (session.id == 0L) insertSession(session) else {
            require(updateSession(session) == 1) { "Latihan tidak ditemukan." }
            deleteExercises(session.id)
            session.id
        }
        insertExercises(exercises.map { it.copy(id = 0, sessionId = id, name = it.name.trim()) })
        return id
    }

    @Update
    suspend fun updateSession(session: WorkoutSession): Int

    @Query("DELETE FROM exercises WHERE sessionId=:sessionId")
    suspend fun deleteExercises(sessionId: Long)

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

    override suspend fun record(startedAt: Long, exercises: List<WorkoutExercise>): Long = save(WorkoutSession(startedAt = startedAt), exercises)

    override suspend fun save(session: WorkoutSession, exercises: List<WorkoutExercise>): Long {
        val target = if (session.day == LocalDate.now().toEpochDay()) settings.pillarTargets.first() else PillarTargets()
        return database.withTransaction {
            database.focus().saveDayTarget(PillarDayTarget(session.day, target))
            database.workouts().record(session, exercises)
        }
    }
}
