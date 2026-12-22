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
