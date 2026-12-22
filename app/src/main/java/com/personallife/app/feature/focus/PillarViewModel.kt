package com.personallife.app.feature.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.fitness.WorkoutRepository
import com.personallife.app.core.data.focus.FocusRepository
import com.personallife.app.core.data.focus.FocusSession
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.focus.PillarDayTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
            emit(now.toLocalDate().toEpochDay())
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            delay(java.time.Duration.between(now, midnight).toMillis().coerceIn(1L, 30_000L))
        }
    }.distinctUntilChanged().map { day ->
        focus.saveDayTarget(PillarDayTarget(day, settings.pillarTargets.first()))
        day
    }

    val state = combine(
        focus.sessions(), workouts.history(), focus.dayTargets(), days,
    ) { sessions, workoutHistory, pastTargets, day ->
        val values = dailyPillarValues(sessions, workoutHistory)
        val snapshot = pastTargets.find { it.day == day } ?: run {
            focus.saveDayTarget(PillarDayTarget(day, settings.pillarTargets.first()))
            requireNotNull(focus.dayTarget(day))
        }
        PillarUiState(
            values[day] ?: PillarValues(), snapshot.targets(),
            streak(earnedDays(values, pastTargets + snapshot), day),
            sessions.filter { it.day == day },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PillarUiState())
}
