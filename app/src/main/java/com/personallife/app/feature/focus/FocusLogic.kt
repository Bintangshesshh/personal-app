package com.personallife.app.feature.focus

import com.personallife.app.core.data.fitness.WorkoutWithExercises
import com.personallife.app.core.data.focus.FocusDraft
import com.personallife.app.core.data.focus.FocusSession
import com.personallife.app.core.data.focus.FocusSource
import com.personallife.app.core.data.focus.PillarDayTarget
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.task.Pillar
import java.time.Instant
import java.time.ZoneId

data class ClockReading(val elapsedMillis: Long, val wallMillis: Long, val boot: Int)

fun FocusDraft.elapsedMillis(now: ClockReading): Long {
    val extra = runningSinceElapsed?.let {
        if (boot == now.boot && now.elapsedMillis >= it) now.elapsedMillis - it
        else runningSinceWall?.let { wall -> (now.wallMillis - wall).coerceAtLeast(0L) } ?: 0L
    } ?: 0L
    val elapsed = accumulatedMillis + extra
    return if (source == FocusSource.TIMER) elapsed.coerceAtMost(limitSec * 1000L) else elapsed
}

fun FocusDraft.pause(now: ClockReading) = copy(
    accumulatedMillis = elapsedMillis(now), runningSinceElapsed = null, runningSinceWall = null,
)

fun FocusDraft.start(now: ClockReading): FocusDraft =
    if (running || source == FocusSource.MANUAL || (source == FocusSource.TIMER && elapsedMillis(now) >= limitSec * 1000L)) this
    else copy(
        startedAt = if (startedAt == 0L) now.wallMillis else startedAt,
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
    zone: ZoneId,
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
    for (workout in workouts) {
        val day = Instant.ofEpochMilli(workout.session.startedAt).atZone(zone).toLocalDate().toEpochDay()
        val old = days[day] ?: PillarValues()
        days[day] = old.copy(workoutSets = old.workoutSets + workout.exercises.sumOf { it.sets.toLong() })
    }
    return days
}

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
    target: PillarTargets,
    today: Long,
): Set<Long> {
    val targets = pastTargets.associate { it.day to it.targets() }
    return days.filter { (day, value) ->
        value.reaches(if (day == today) target else targets[day] ?: target)
    }.keys
}
