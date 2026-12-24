package com.personallife.app.feature.focus

import com.personallife.app.core.data.fitness.WorkoutWithExercises
import com.personallife.app.core.data.focus.FocusDraft
import com.personallife.app.core.data.focus.FocusSession
import com.personallife.app.core.data.focus.FocusSource
import com.personallife.app.core.data.focus.PillarDayTarget
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.data.focus.MAX_FOCUS_SECONDS
import com.personallife.app.core.data.growth.*
import java.time.Instant
import java.time.ZoneId

data class ClockReading(val elapsedMillis: Long, val wallMillis: Long, val boot: Int, val zone: ZoneId = ZoneId.systemDefault()) {
    val day: Long get() = Instant.ofEpochMilli(wallMillis).atZone(zone).toLocalDate().toEpochDay()
}

val FocusDraft.maxMillis: Long get() = (if (source == FocusSource.TIMER) limitSec else MAX_FOCUS_SECONDS) * 1000L

fun FocusDraft.interrupted(now: ClockReading): Boolean = runningSinceElapsed?.let {
    boot != now.boot || now.elapsedMillis < it || now.elapsedMillis - it > MAX_FOCUS_SECONDS * 1000L
} ?: false

fun FocusDraft.old(now: ClockReading): Boolean = startedAt != 0L &&
    (startDay != now.day || now.wallMillis - startedAt > MAX_FOCUS_SECONDS * 1000L)


fun FocusDraft.elapsedMillis(now: ClockReading): Long {
    val extra = runningSinceElapsed?.let {
        if (!interrupted(now)) now.elapsedMillis - it else 0L
    } ?: 0L
    return (accumulatedMillis + extra).coerceIn(0L, maxMillis)
}

fun FocusDraft.pause(now: ClockReading) = copy(
    accumulatedMillis = elapsedMillis(now), runningSinceElapsed = null, runningSinceWall = null,
)

fun FocusDraft.checkpoint(now: ClockReading): FocusDraft = when {
    !running -> this
    interrupted(now) || elapsedMillis(now) >= maxMillis -> pause(now)
    else -> copy(accumulatedMillis = elapsedMillis(now), runningSinceElapsed = now.elapsedMillis, runningSinceWall = now.wallMillis)
}

fun FocusDraft.start(now: ClockReading): FocusDraft =
    if (running || source == FocusSource.MANUAL || elapsedMillis(now) >= maxMillis) this
    else copy(
        startedAt = if (startedAt == 0L) now.wallMillis else startedAt,
        startDay = startDay ?: now.day,
        runningSinceElapsed = now.elapsedMillis, runningSinceWall = now.wallMillis, boot = now.boot,
    )

data class PillarValues(
    val academicSeconds: Long = 0,
    val codingSeconds: Long = 0,
    val readingSeconds: Long = 0,
    val pages: Long = 0,
    val workoutSets: Long = 0,
) {
    val focusMinutes get() = (academicSeconds + codingSeconds + readingSeconds) / 60
    fun value(pillar: Pillar): Long = when (pillar) {
        Pillar.AKADEMIK -> academicSeconds / 60
        Pillar.CODING -> codingSeconds / 60
        Pillar.BACA -> pages
        Pillar.OLAHRAGA -> workoutSets
        Pillar.NONE -> 0
    }
    fun reaches(target: PillarTargets): Boolean =
        Pillar.entries.filter { it != Pillar.NONE }.any { value(it) >= target.forPillar(it) }
}

fun dailyPillarValues(
    sessions: List<FocusSession>,
    workouts: List<WorkoutWithExercises>,
    logs: List<ReadingLog> = emptyList(),
): Map<Long, PillarValues> {
    val days = mutableMapOf<Long, PillarValues>()
    for (session in sessions) {
        val old = days[session.day] ?: PillarValues()
        days[session.day] = when (session.pillar) {
            Pillar.AKADEMIK -> old.copy(academicSeconds = old.academicSeconds + session.durationSec)
            Pillar.CODING -> old.copy(codingSeconds = old.codingSeconds + session.durationSec)
            Pillar.BACA -> old.copy(readingSeconds = old.readingSeconds + session.durationSec, pages = old.pages + session.pages)
            else -> old
        }
    }
    // Linked logs mirror an existing focus session. Only manual entries add to the totals.
    for (entry in logs) {
        if (entry.sessionId != null) continue
        val old = days[entry.day] ?: PillarValues()
        days[entry.day] = old.copy(readingSeconds = old.readingSeconds + entry.seconds, pages = old.pages + entry.pages)
    }
    for (workout in workouts) {
        val day = workout.session.day
        val old = days[day] ?: PillarValues()
        days[day] = old.copy(workoutSets = old.workoutSets + workout.exercises.sumOf { it.sets.toLong() })
    }
    return days
}

fun habitDays(habits: List<Habit>, logs: List<HabitLog>, values: Map<Long, PillarValues>) =
    habits.associate { habit ->
        val frozen = logs.filter { it.habitId == habit.id }.map { it.day }.toSet()
        habit.id to if (habit.pillar == Pillar.NONE) frozen else frozen + run {
            values.filter { (day, totals) -> day >= habit.since && totals.value(habit.pillar) >= habit.target }.keys
        }
    }

internal fun timerFraction(elapsedMillis: Long, limitSec: Long): Float =
    if (limitSec <= 0) 0f else (elapsedMillis / 1000f / limitSec).coerceIn(0f, 1f)

internal fun focusDisplay(seconds: Long): String = java.lang.String.format(
    java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60,
)

fun weeklyMinutes(days: List<PillarValues>) =
    days.sumOf { it.academicSeconds + it.codingSeconds + it.readingSeconds } / 60

data class Streak(val current: Int, val longest: Int)

fun streak(earned: Set<Long>, today: Long): Streak {
    val sorted = earned.filter { it <= today }.sorted()
    var longest = 0
    var run = 0
    var last: Long? = null
    for (day in sorted) {
        run = if (last == day - 1L) run + 1 else 1
        longest = maxOf(longest, run)
        last = day
    }
    return Streak(if (last == today || last == today - 1L) run else 0, longest)
}

fun earnedDays(
    days: Map<Long, PillarValues>,
    pastTargets: List<PillarDayTarget>,
): Set<Long> {
    val targets = pastTargets.associate { it.day to it.targets() }
    return days.filter { (day, value) ->
        value.reaches(targets[day] ?: PillarTargets())
    }.keys
}
