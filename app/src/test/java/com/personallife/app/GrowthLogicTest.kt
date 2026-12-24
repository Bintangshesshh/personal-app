package com.personallife.app

import com.personallife.app.core.data.fitness.*
import com.personallife.app.core.data.focus.*
import com.personallife.app.core.data.growth.*
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.feature.focus.*
import org.junit.Assert.*
import org.junit.Test

class GrowthLogicTest {
    @Test fun remainingUsesTodaysTargetsAndRespectsPillarUnits() {
        val state = PillarUiState(values = PillarValues(119, 1800, 3600, 4, 8),
            targets = PillarTargets(2, 30, 15, 6), today = 10)
        assertEquals(1L, state.remaining(Pillar.AKADEMIK))
        assertEquals(0L, state.remaining(Pillar.CODING))
        assertEquals(11L, state.remaining(Pillar.BACA))
        assertEquals(0L, state.remaining(Pillar.OLAHRAGA))
    }

    @Test fun weeklyComparisonUsesAdjacentWeeksAndRoundsAfterAddingSeconds() {
        val history = mapOf(
            86L to PillarValues(pages = 500),
            87L to PillarValues(pages = 8, workoutSets = 4),
            93L to PillarValues(pages = 4),
            94L to PillarValues(pages = 5, codingSeconds = 35),
            100L to PillarValues(pages = 9, codingSeconds = 30, workoutSets = 4),
            101L to PillarValues(pages = 200),
        )
        assertTrue(weeklyComparison(history, 100, Pillar.BACA).contains("2 hal lebih banyak"))
        assertTrue(weeklyComparison(history, 100, Pillar.CODING).contains("1 mnt"))
        assertTrue(weeklyComparison(history, 100, Pillar.OLAHRAGA).contains("tetap 4 set"))
        assertTrue(weeklyComparison(history, 100, Pillar.AKADEMIK).contains("Belum ada"))
        assertTrue(weeklyComparison(history, 107, Pillar.BACA).contains("186 hal lebih banyak"))
        assertTrue(weeklyComparison(history, 107, Pillar.CODING).contains("1 mnt lebih sedikit"))
    }

    @Test fun journalTemplatesPreserveFormattingAndDelimiters() {
        val original = com.personallife.app.feature.journal.Template(2, listOf("a:b", "a\n🙂", ""), 3)
        assertEquals(original, com.personallife.app.feature.journal.Template.parse(original.encode()))
        assertNull(com.personallife.app.feature.journal.Template.parse(original.encode().dropLast(1)))
    }

    @Test fun readingIsCountedOnceAndHabitCanQualifyIndependently() {
        val logs = listOf(ReadingLog(1, 1, 12, 1, 4, 60, "focus"), ReadingLog(2, 1, 12, 2, 2, 180))
        val focus = FocusSession("focus", Pillar.BACA, null, 1, 12, 60, FocusSource.TIMER, 4)
        val totals = dailyPillarValues(listOf(focus), emptyList(), logs)
        assertEquals(6L, totals[12L]?.pages)
        assertEquals(240L, totals[12L]?.readingSeconds)
        assertEquals(4L, weeklyMinutes(totals.values.toList()))
        val changed = Habit(1, "Baca", Pillar.BACA, 20, 13)
        assertEquals(setOf(12L), habitDays(listOf(changed), listOf(HabitLog(1,12)), totals)[1L])
        assertTrue(earnedDays(totals, emptyList()).isEmpty())
        val habits = listOf(Habit(1, "Baca", Pillar.BACA, 6, 12), Habit(2, "Manual", since = 10))
        val completed = habitDays(habits, listOf(HabitLog(2, 11)), totals)
        assertEquals(Streak(2, 2), streak(completed.values.flatten().toSet(), 13))
        assertTrue(habitDays(habits, emptyList(), emptyMap())[1L]!!.isEmpty())
    }

    @Test fun checkpointRecoveryAndRepeatedSet() {
        val base = Training("X", workoutPlans[0].second, 1, stamp = PhaseTime(100, 1000, 1))
        assertEquals(2300L, base.recover(PhaseTime(2400, 1200, 1)).activeMs)
        assertTrue(base.recover(PhaseTime(10, 5000, 2)).paused)
        val rest = base.complete(5, 2.0)
        assertEquals(rest, rest.complete(5, 2.0))
        assertEquals(59000L, rest.recover(PhaseTime(1100, 2000, 1)).remainingMs)
        val expired = rest.recover(PhaseTime(30, 81000, 2))
        assertEquals(1, expired.actual.size)
        assertEquals(0L, expired.activeMs)
    }

    @Test fun setConfirmedOnlyAfterRestAndActiveClockIgnoresPause() {
        val start = Training("Tes", workoutPlans[0].second, 1).tick(3000)
        assertEquals(start.activeMs, start.copy(paused = true).tick(9000).activeMs)
        val rest = start.complete(8, 2.5).tick(59000)
        assertTrue(rest.actual.isEmpty())
        assertEquals(3000L, rest.activeMs)
        val next = rest.tick(1500)
        assertEquals(3500L, next.activeMs)
        assertEquals(20.0, next.exercises().single().volumeKg(), 0.0)
        assertEquals(1, rest.tick(0, true).actual.size)
    }

    @Test fun lastTimedSetCompletesWithoutCountingRestOrExtraTicks() {
        val move = workoutPlans.first().second.last().copy(sets = 1)
        val result = Training("Tes", listOf(move), 1).tick(25000).complete(19, 0.0).tick(65000)
        assertTrue(result.finished)
        assertEquals(19, result.exercises().single().durationSec)
        assertEquals(25000L, result.activeMs)
        assertEquals(result, result.tick(1000))
    }
}
