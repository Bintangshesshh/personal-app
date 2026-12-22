package com.personallife.app.feature.fitness

import com.personallife.app.core.data.fitness.*

enum class Section { WORKOUT, NUTRITION, ACTIVITY }

data class ActivityUiState(
    val day: Long, val week: List<StepsDaily> = emptyList(),
    val route: List<LocationPoint> = emptyList(), val tracking: Boolean = false,
    val intervalSeconds: Int = 30, val warning: String? = null,
)
sealed interface ActivityEvent {
    data object Refresh : ActivityEvent
    data class SelectDay(val day: Long) : ActivityEvent
    data class Track(val enabled: Boolean, val intervalSeconds: Int) : ActivityEvent
}

data class WorkoutUiState(
    val startedAt: Long, val draft: List<WorkoutExercise> = emptyList(),
    val history: List<WorkoutWithExercises> = emptyList(), val error: String? = null,
)
sealed interface WorkoutEvent {
    data class Start(val timestamp: Long) : WorkoutEvent
    data class Edit(val index: Int, val exercise: WorkoutExercise) : WorkoutEvent
    data object Add : WorkoutEvent
    data object Finish : WorkoutEvent
}
