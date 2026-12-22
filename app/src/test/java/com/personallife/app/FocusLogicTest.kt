package com.personallife.app

import com.personallife.app.core.data.fitness.WorkoutExercise
import com.personallife.app.core.data.fitness.WorkoutSession
import com.personallife.app.core.data.fitness.WorkoutWithExercises
import com.personallife.app.core.data.focus.*
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.feature.focus.*
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class FocusLogicTest {
    private val now = ClockReading(10_000, 100_000, 2)
    private val draft = FocusDraft(token = "test", taskId = null, pillar = Pillar.AKADEMIK, limitSec = 60)

    @Test fun timerSurvivesBackgroundAndPauseDoesNotLogIdleTime() {
        val running = draft.start(now)
        val paused = running.pause(now.copy(elapsedMillis = 30_000, wallMillis = 120_000))
        assertEquals(20_000L, paused.elapsedMillis(now.copy(elapsedMillis = 80_000)))
        val resumed = paused.start(now.copy(elapsedMillis = 80_000, wallMillis = 170_000))
        assertEquals(30_000L, resumed.elapsedMillis(now.copy(elapsedMillis = 90_000)))
        assertEquals(60_000L, resumed.elapsedMillis(now.copy(elapsedMillis = 300_000)))
    }

    @Test fun stopwatchAndRebootUseElapsedTimeAndWallFallback() {
        val running = draft.copy(source = FocusSource.STOPWATCH).start(now)
        assertEquals(90_000L, running.elapsedMillis(now.copy(elapsedMillis = 100_000, wallMillis = 0)))
        assertEquals(25_000L, running.elapsedMillis(ClockReading(5_000, 125_000, 3)))
    }

    @Test fun aggregateSecondsBeforeRoundingAndSeparateReadingPagesAndSets() {
        val day = 20000L
        fun session(id: String, p: Pillar, length: Long, pages: Int = 0) =
            FocusSession(id, p, null, 0, day, length, FocusSource.MANUAL, pages)
        val instant = Instant.ofEpochSecond(day * 86400 + 60).toEpochMilli()
        val values = dailyPillarValues(
            listOf(session("a", Pillar.AKADEMIK, 35), session("b", Pillar.AKADEMIK, 40),
                session("r", Pillar.BACA, 100, 12), session("c", Pillar.CODING, 70)),
            listOf(WorkoutWithExercises(WorkoutSession(1, instant), listOf(WorkoutExercise(1, 1, "Squat", 4, 10)))),
            ZoneId.of("UTC"),
        ).getValue(day)
        assertEquals(1L, values.value(Pillar.AKADEMIK))
        assertEquals(1L, values.value(Pillar.CODING))
        assertEquals(12L, values.value(Pillar.BACA))
        assertEquals(4L, values.value(Pillar.OLAHRAGA))
        assertEquals(4L, values.focusMinutes)
    }

    @Test fun yesterdayStreakSurvivesUntilEndOfToday() {
        val earned = setOf(1L, 2L, 3L, 5L, 6L)
        assertEquals(Streak(2, 3), streak(earned, 7))
        assertEquals(Streak(0, 3), streak(earned, 8))
        assertEquals(Streak(3, 3), streak(earned + 7L, 7))
        assertEquals(Streak(0, 0), streak(emptySet(), 7))
        val days = mapOf(6L to PillarValues(academicSeconds = 3600), 7L to PillarValues(pages = 15))
        val past = listOf(PillarDayTarget(6, PillarTargets(60, 60, 15, 10)))
        assertEquals(setOf(6L, 7L), earnedDays(days, past, PillarTargets(90, 60, 15, 10), 7))
    }
}
