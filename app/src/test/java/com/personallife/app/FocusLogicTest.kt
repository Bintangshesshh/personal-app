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
    @Test fun timerFaceUsesSecondsAndClampsProgressAtTheDeadline() {
        assertEquals("25:00", focusDisplay(1500))
        assertEquals("00:01", focusDisplay(1))
        assertEquals("00:00", focusDisplay(0))
        assertEquals(0f, timerFraction(0L, 0), 0f)
        assertEquals(.5f, timerFraction(750000L, 1500), 0f)
        assertEquals(1f, timerFraction(1500999L, 1500), 0f)
    }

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

    @Test fun stopwatchRebootPreservesCheckpointAndCapsDuration() {
        val running = draft.copy(source = FocusSource.STOPWATCH).start(now)
        assertEquals(90_000L, running.elapsedMillis(now.copy(elapsedMillis = 100_000, wallMillis = 0)))
        val checkpoint = running.checkpoint(now.copy(elapsedMillis = 35_000))
        val reboot = ClockReading(5_000, 125_000, 3)
        assertTrue(checkpoint.interrupted(reboot))
        assertEquals(25_000L, checkpoint.elapsedMillis(reboot))
        assertEquals(25_000L, checkpoint.pause(reboot.copy(wallMillis = 0)).accumulatedMillis)
        assertEquals(MAX_FOCUS_SECONDS * 1000, checkpoint.elapsedMillis(now.copy(elapsedMillis = 35_000 + MAX_FOCUS_SECONDS * 1000)))
        assertEquals(25_000L, checkpoint.elapsedMillis(now.copy(elapsedMillis = 35_001 + MAX_FOCUS_SECONDS * 1000)))
    }

    @Test fun aggregateSecondsBeforeRoundingAndSeparateReadingPagesAndSets() {
        val day = 20000L
        fun session(id: String, p: Pillar, length: Long, pages: Int = 0) =
            FocusSession(id, p, null, 0, day, length, FocusSource.MANUAL, pages)
        val instant = Instant.ofEpochSecond(day * 86400 + 60).toEpochMilli()
        val values = dailyPillarValues(
            listOf(session("a", Pillar.AKADEMIK, 35), session("b", Pillar.AKADEMIK, 40),
                session("r", Pillar.BACA, 100, 12), session("c", Pillar.CODING, 70)),
            listOf(WorkoutWithExercises(WorkoutSession(1, instant, day), listOf(WorkoutExercise(1, 1, "Squat", 4, 10)))),
        ).getValue(day)
        assertEquals(1L, values.value(Pillar.AKADEMIK))
        assertEquals(1L, values.value(Pillar.CODING))
        assertEquals(12L, values.value(Pillar.BACA))
        assertEquals(4L, values.value(Pillar.OLAHRAGA))
        assertEquals(4L, values.focusMinutes)
    }

    @Test fun midnightAndZoneChangeKeepStartDay() {
        val before = ClockReading(1000, Instant.parse("2026-01-01T23:59:00Z").toEpochMilli(), 2, ZoneId.of("UTC"))
        val after = before.copy(elapsedMillis = 121000, wallMillis = before.wallMillis + 120000)
        val running = draft.copy(source = FocusSource.STOPWATCH).start(before)
        assertEquals(before.day, running.startDay)
        assertTrue(running.old(after))
        assertEquals(120000L, running.elapsedMillis(after))
        val workout = WorkoutSession(1, before.wallMillis, before.day)
        val values = dailyPillarValues(listOf(FocusSession("cross", Pillar.CODING, null, before.wallMillis, running.startDay!!, 120, FocusSource.STOPWATCH)),
            listOf(WorkoutWithExercises(workout, listOf(WorkoutExercise(1, 1, "Squat", 10, 10)))))
        assertEquals(setOf(before.day), values.keys)
        assertEquals(setOf(before.day), earnedDays(values, listOf(PillarDayTarget(before.day, PillarTargets()), PillarDayTarget(after.day, PillarTargets(workout = 20)))))
    }

    @Test fun yesterdayStreakSurvivesUntilEndOfToday() {
        val earned = setOf(1L, 2L, 3L, 5L, 6L)
        assertEquals(Streak(2, 3), streak(earned, 7))
        assertEquals(Streak(0, 3), streak(earned, 8))
        assertEquals(Streak(3, 3), streak(earned + 7L, 7))
        assertEquals(Streak(0, 0), streak(emptySet(), 7))
        val days = mapOf(6L to PillarValues(academicSeconds = 3600), 7L to PillarValues(pages = 15))
        val past = listOf(PillarDayTarget(6, PillarTargets(60, 60, 15, 10)))
        assertEquals(setOf(6L, 7L), earnedDays(days, past))
    }
}
