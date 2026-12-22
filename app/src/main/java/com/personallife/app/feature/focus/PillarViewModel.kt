package com.personallife.app.feature.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.fitness.WorkoutRepository
import com.personallife.app.core.data.focus.FocusRepository
import com.personallife.app.core.data.focus.FocusSession
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.you.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class PillarUiState(
    val values: PillarValues = PillarValues(),
    val targets: PillarTargets = PillarTargets(),
    val streak: Streak = Streak(0, 0),
    val todaySessions: List<FocusSession> = emptyList(),
)

@HiltViewModel
class PillarViewModel @Inject constructor(
    focus: FocusRepository,
    workouts: WorkoutRepository,
    settings: SettingsRepository,
) : ViewModel() {
    private val days = flow {
        while (true) {
            val now = ZonedDateTime.now()
            emit(now.toLocalDate().toEpochDay() to now.zone)
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            delay(java.time.Duration.between(now, midnight).toMillis().coerceIn(1L, 30_000L))
        }
    }.distinctUntilChanged()

    val state = combine(
        focus.sessions(), workouts.history(), focus.dayTargets(), settings.pillarTargets, days,
    ) { sessions, workoutHistory, pastTargets, target, (day, zone) ->
        val values = dailyPillarValues(sessions, workoutHistory, zone)
        PillarUiState(
            values[day] ?: PillarValues(), target,
            streak(earnedDays(values, pastTargets, target, day), day),
            sessions.filter { it.day == day },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PillarUiState())
}
