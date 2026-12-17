package com.personallife.app.feature.fitness

import com.personallife.app.core.data.fitness.*

enum class Section { ACTIVITY, NUTRITION, WORKOUT }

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

data class NutritionUiState(
    val day: Long, val meals: List<MealWithFoods> = emptyList(), val total: Long = 0,
    val target: Int = 2000, val error: String? = null,
)
sealed interface NutritionEvent {
    data class SetTime(val slot: MealSlot, val minute: Int) : NutritionEvent
    data class Skip(val slot: MealSlot, val skipped: Boolean) : NutritionEvent
    data class Save(val slot: MealSlot, val food: Food) : NutritionEvent
    data class Remove(val id: Long) : NutritionEvent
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
