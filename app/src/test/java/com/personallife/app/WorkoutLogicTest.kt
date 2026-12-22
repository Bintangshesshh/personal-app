package com.personallife.app

import com.personallife.app.core.data.fitness.*
import org.junit.Assert.*
import org.junit.Test

class WorkoutLogicTest {
    @Test fun repetitionsVolumeAndDurationSets() {
        val reps = WorkoutExercise(sessionId = 1, name = "Squat", sets = 3, reps = 10, weightKg = 5.0)
        val timed = WorkoutExercise(sessionId = 1, name = "Plank", sets = 2, reps = 0, type = ExerciseType.DURASI, durationSec = 30)
        assertTrue(validExercise(reps)); assertTrue(validExercise(timed))
        assertFalse(validExercise(timed.copy(reps = 2))); assertFalse(validExercise(reps.copy(weightKg = Double.NaN)))
        val today = WorkoutWithExercises(WorkoutSession(1, 100, 20000), listOf(reps, timed))
        assertEquals(150.0, today.volumeKg, 0.0)
        assertEquals(5L, today.totalSets)
        val yesterday = today.copy(session = today.session.copy(id = 2, day = 19999))
        val old = today.copy(session = today.session.copy(id = 3, day = 19993))
        assertEquals(WorkoutWeek(2, 10, setOf(20000L, 19999L)), workoutWeek(listOf(today, yesterday, old), 20000))
    }
}
