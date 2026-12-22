package com.personallife.app.core.data.focus

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.data.task.Task

enum class FocusSource { TIMER, STOPWATCH, MANUAL }

@Entity(
    tableName = "focus_sessions",
    indices = [Index("day"), Index("taskId")],
    foreignKeys = [ForeignKey(Task::class, ["id"], ["taskId"], onDelete = ForeignKey.SET_NULL)],
)
data class FocusSession(
    @PrimaryKey val id: String,
    val pillar: Pillar,
    val taskId: Long?,
    val startedAt: Long,
    val day: Long,
    val durationSec: Long,
    val source: FocusSource,
    val pages: Int = 0,
)

/** Only the completed sessions are used for totals and streaks. One draft can be resumed. */
@Entity(
    tableName = "active_focus",
    indices = [Index("taskId")],
    foreignKeys = [ForeignKey(Task::class, ["id"], ["taskId"], onDelete = ForeignKey.SET_NULL)],
)
data class FocusDraft(
    @PrimaryKey val slot: Int = 0,
    val token: String,
    val taskId: Long?,
    val pillar: Pillar,
    val source: FocusSource = FocusSource.TIMER,
    val startedAt: Long = 0L,
    val limitSec: Long = 25 * 60L,
    val accumulatedMillis: Long = 0L,
    val runningSinceElapsed: Long? = null,
    val runningSinceWall: Long? = null,
    val boot: Int = 0,
    val pages: Int = 0,
    val completeTask: Boolean = false,
) {
    val running: Boolean get() = runningSinceElapsed != null
}

data class PillarTargets(
    val academic: Int = 60,
    val coding: Int = 60,
    val reading: Int = 15,
    val workout: Int = 10,
) {
    init { require(listOf(academic, coding, reading, workout).all { it in 1..9999 }) }

    fun forPillar(pillar: Pillar): Int = when (pillar) {
        Pillar.AKADEMIK -> academic
        Pillar.CODING -> coding
        Pillar.BACA -> reading
        Pillar.OLAHRAGA -> workout
        Pillar.NONE -> 0
    }
}

/** Keep past target values even if the owner later changes today's goals. */
@Entity(tableName = "pillar_day_targets")
data class PillarDayTarget(
    @PrimaryKey val day: Long,
    val academic: Int,
    val coding: Int,
    val reading: Int,
    val workout: Int,
) {
    constructor(day: Long, target: PillarTargets) :
        this(day, target.academic, target.coding, target.reading, target.workout)

    fun targets() = PillarTargets(academic, coding, reading, workout)
}
