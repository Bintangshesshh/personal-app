package com.personallife.app.core.data.fitness

fun validExercise(exercise: WorkoutExercise): Boolean = exercise.name.isNotBlank() && exercise.sets > 0 &&
    (exercise.weightKg?.let { it.isFinite() && it >= 0 } ?: true) && when (exercise.type) {
        ExerciseType.REPETISI -> exercise.reps > 0 && exercise.durationSec == 0
        ExerciseType.DURASI -> exercise.durationSec > 0 && exercise.reps == 0
    }

fun WorkoutExercise.volumeKg(): Double = if (type == ExerciseType.REPETISI) sets.toDouble() * reps * (weightKg ?: 0.0) else 0.0
val WorkoutWithExercises.totalSets: Long get() = exercises.sumOf { it.sets.toLong() }
val WorkoutWithExercises.volumeKg: Double get() = exercises.sumOf { it.volumeKg() }

data class WorkoutWeek(val sessions: Int, val sets: Long, val activeDays: Set<Long>)
fun workoutWeek(history: List<WorkoutWithExercises>, today: Long): WorkoutWeek {
    val week = history.filter { it.session.day in today - 6..today }
    return WorkoutWeek(week.size, week.sumOf { it.totalSets }, week.map { it.session.day }.toSet())
}
