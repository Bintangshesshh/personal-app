package com.personallife.app.core.data.fitness

import androidx.room.withTransaction
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.focus.PillarDayTarget
import com.personallife.app.core.data.growth.LiveDraft
import com.personallife.app.core.data.you.SettingsRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

data class LiveSet(val move: Int, val amount: Int, val kg: Double)

data class Training(
    val title: String,
    val moves: List<WorkoutExercise>,
    val start: Long,
    val index: Int = 0,
    val rest: Int = 60,
    val activeMs: Long = 0,
    val remainingMs: Long = 0,
    val actual: List<LiveSet> = emptyList(),
    val pending: LiveSet? = null,
    val paused: Boolean = false,
    val stamp: PhaseTime? = null,
) {
    val total get() = moves.sumOf { it.sets }
    val finished get() = actual.size == total
    val move get() = moves[index]
    fun count(i: Int) = actual.count { it.move == i }
    fun nextOpen() = moves.indices.firstOrNull { count(it) < moves[it].sets } ?: index
    fun complete(amount: Int, kg: Double): Training {
        if (paused || pending != null || count(index) >= move.sets) return this
        require(amount in 1..999 && kg in 0.0..999.0)
        return copy(pending = LiveSet(index, amount, kg), remainingMs = rest * 1000L)
    }

    fun tick(delta: Long, skip: Boolean = false): Training {
        require(delta >= 0)
        if (paused || finished) return this
        if (pending == null) return copy(activeMs = (activeMs + delta).coerceAtMost(86_400_000))
        if (!skip && delta < remainingMs) return copy(remainingMs = remainingMs - delta)
        val result = copy(actual = actual + pending, pending = null, remainingMs = 0)
        val selected = if (result.count(index) >= move.sets) result.nextOpen() else index
        return result.copy(index = selected).tick(if (skip) 0 else delta - remainingMs)
    }

    fun exercises() = actual.map { set ->
        val plan = moves[set.move]
        plan.copy(sets = 1, reps = if (plan.type == ExerciseType.REPETISI) set.amount else 0,
            durationSec = if (plan.type == ExerciseType.DURASI) set.amount else 0, weightKg = set.kg)
    }
}

data class PhaseTime(val elapsed: Long, val wall: Long, val boot: Int)

// Explicit exit pauses active work. Rest still expires while the sheet is closed.
fun Training.recover(now: PhaseTime): Training {
    val old = stamp ?: return this
    val sameBoot = old.boot == now.boot && now.elapsed >= old.elapsed
    val delta = if (sameBoot) now.elapsed-old.elapsed else (now.wall-old.wall).coerceAtLeast(0)
    return when {
        pending != null -> tick(minOf(delta, remainingMs))
        sameBoot -> tick(delta.coerceAtMost(86400000))
        else -> copy(paused = true)
    }.copy(stamp = null)
}

private fun plan(name: String, sets: Int, amount: Int, timed: Boolean = false) =
    WorkoutExercise(sessionId = 0, name = name, sets = sets, reps = if (timed) 0 else amount,
        type = if (timed) ExerciseType.DURASI else ExerciseType.REPETISI, durationSec = if (timed) amount else 0)

val workoutPlans = listOf(
    "Full Body 15 Menit" to listOf(plan("Squat",3,10), plan("Push-up",2,8), plan("Lunges",2,8), plan("Plank",3,20,true)),
    "Core & Postur" to listOf(plan("Glute Bridge",3,10), plan("Plank",3,20,true), plan("Superman",2,8)),
    "Upper Body" to listOf(plan("Push-up",3,8), plan("Plank",2,20,true), plan("Superman",2,8)),
)

private fun LiveSet.json() = JSONArray().put(move).put(amount).put(kg)
private fun JSONArray.asSet() = LiveSet(getInt(0), getInt(1), getDouble(2))

private fun Training.encode(): String = JSONObject().apply {
    stamp?.let { put("elapsed", it.elapsed).put("wall", it.wall).put("boot", it.boot) }
    put("title", title).put("start", start).put("index", index).put("rest", rest)
    put("active", activeMs).put("remaining", remainingMs).put("paused", paused)
    put("moves", JSONArray().also { list -> moves.forEach { m ->
        list.put(JSONArray().put(m.name).put(m.sets).put(m.reps).put(m.durationSec).put(m.weightKg ?: 0.0))
    } })
    put("actual", JSONArray().also { list -> actual.forEach { list.put(it.json()) } })
    put("pending", pending?.json())
}.toString()

internal fun decodeTraining(payload: String): Training = with(JSONObject(payload)) {
    val plans = getJSONArray("moves")
    val sets = getJSONArray("actual")
    Training(getString("title"), List(plans.length()) { i ->
        val m = plans.getJSONArray(i)
        val seconds = m.getInt(3)
        plan(m.getString(0), m.getInt(1), if (seconds > 0) seconds else m.getInt(2), seconds > 0)
            .copy(weightKg = m.getDouble(4))
    }, getLong("start"), getInt("index"), getInt("rest"), getLong("active"), getLong("remaining"),
        List(sets.length()) { sets.getJSONArray(it).asSet() }, optJSONArray("pending")?.asSet(), getBoolean("paused"),
        if (has("wall")) PhaseTime(getLong("elapsed"),getLong("wall"),getInt("boot")) else null).also { w ->
        w.stamp?.let { require(it.elapsed >= 0 && it.wall >= 0) }
        require(!w.finished && (w.pending == null || !w.paused))
        require(w.title.isNotBlank() && w.start > 0 && w.index in w.moves.indices)
        require(w.moves.all { validExercise(it) && it.sets <= 999 })
        require(w.activeMs in 0..86400000 && w.rest in listOf(30,60,90))
        require(w.remainingMs >= 0 && (w.remainingMs > 0) == (w.pending != null))
        val sets = w.actual + listOfNotNull(w.pending)
        require(sets.all { it.move in w.moves.indices && it.amount in 1..999 && it.kg in 0.0..999.0 })
        require(sets.groupingBy { it.move }.eachCount().all { (i, count) -> count <= w.moves[i].sets })
    }
}

interface LiveRepository {
    suspend fun load(): Training?
    suspend fun checkpoint(session: Training)
    suspend fun discard()
    suspend fun finish(session: Training)
}

class RoomLive @Inject constructor(private val db: LifeDatabase, private val settings: SettingsRepository) : LiveRepository {
    override suspend fun load() = db.growth().draft()?.let { decodeTraining(it.payload) }
    override suspend fun checkpoint(session: Training) = db.growth().saveDraft(LiveDraft(payload = session.encode()))
    override suspend fun discard() = db.growth().clearDraft()
    override suspend fun finish(session: Training) {
        require(session.finished)
        val workout = WorkoutSession(startedAt = session.start, durationSec = session.activeMs / 1000)
        val targets = settings.pillarTargets.first()
        db.withTransaction {
            require(load()?.start == session.start)
            db.focus().saveDayTarget(PillarDayTarget(workout.day, targets))
            db.workouts().record(workout, session.exercises())
            discard()
        }
    }
}
