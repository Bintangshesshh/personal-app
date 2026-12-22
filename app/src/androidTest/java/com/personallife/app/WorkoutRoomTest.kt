package com.personallife.app

import androidx.room.Room
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.you.LocalSettings
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.BackupJson
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.fitness.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class WorkoutRoomTest {
    @Test fun manualSessionEditBackupAndDelete() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, LifeDatabase::class.java).build()
        try {
            val workouts = db.workouts()
            val move = WorkoutExercise(sessionId = 0, name = "Plank", sets = 3, reps = 0, type = ExerciseType.DURASI, durationSec = 30)
            val id = workouts.record(WorkoutSession(startedAt = 100, day = 20000), listOf(move))
            val original = workouts.history().first().single()
            assertEquals(3L, original.totalSets)
            val modified = original.session.copy(durationSec = 600)
            assertEquals(id, workouts.record(modified, listOf(move.copy(sets = 4))))
            assertEquals(4L, workouts.history().first().single().totalSets)
            assertEquals(20000L, workouts.history().first().single().session.day)
            assertTrue(runCatching { workouts.record(modified, listOf(move.copy(durationSec = 0))) }.isFailure)
            assertEquals(4L, workouts.history().first().single().totalSets)
            val backup = BackupJson(db)
            val json = backup.export()
            workouts.delete(id)
            assertTrue(workouts.history().first().isEmpty())
            backup.restore(json)
            assertEquals(modified, workouts.history().first().single().session)
            assertEquals(30, workouts.history().first().single().exercises.single().durationSec)
        } finally { db.close() }
    }

    @Test fun workoutOnlyDayKeepsFirstTargetAfterSettingsChange() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, LifeDatabase::class.java).build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val path = File(context.cacheDir, "workout-${UUID.randomUUID()}.preferences_pb")
        val store = PreferenceDataStoreFactory.create(scope = scope) { path }
        try {
            store.edit { it[intPreferencesKey("target_workout_sets")] = 12 }
            val settings = LocalSettings(store, db.focus())
            val repo = RoomWorkouts(db, settings)
            val move = WorkoutExercise(sessionId = 0, name = "Squat", sets = 12, reps = 3)
            val day = LocalDate.now().toEpochDay()
            val id = repo.record(System.currentTimeMillis(), listOf(move))
            assertEquals(12, db.focus().dayTarget(day)?.workout)
            settings.setPillarTargets(PillarTargets(workout = 20))
            val session = repo.history().first().single().session
            assertEquals(id, repo.save(session, listOf(move.copy(sets = 11))))
            assertEquals(12, db.focus().dayTarget(day)?.workout)
        } finally {
            db.close()
            scope.cancel()
            path.delete()
        }
    }
}
