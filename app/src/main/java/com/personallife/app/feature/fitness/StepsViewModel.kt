package com.personallife.app.feature.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.fitness.HealthAvailability
import com.personallife.app.core.data.fitness.HealthStepsClient
import com.personallife.app.core.data.fitness.PhoneSensorState
import com.personallife.app.core.data.fitness.PhoneStepsSource
import com.personallife.app.core.data.fitness.StepDay
import com.personallife.app.core.data.fitness.StepReadiness
import com.personallife.app.core.data.fitness.StepSourceDecision
import com.personallife.app.core.data.fitness.StepSource
import com.personallife.app.core.data.fitness.StepsDaily
import com.personallife.app.core.data.fitness.StepsRepository
import com.personallife.app.core.data.fitness.resolveStepSource
import com.personallife.app.core.data.fitness.stepWeek
import com.personallife.app.core.data.you.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StepsUiState(
    val day: Long = LocalDate.now().toEpochDay(),
    val target: Int = 10_000,
    val week: List<StepDay> = stepWeek(emptyList(), LocalDate.now().toEpochDay()),
    val source: StepSourceDecision = resolveStepSource(null, StepReadiness()),
    val busy: Boolean = false,
    val sensorPermissionRequired: Boolean = false,
    val error: String? = null,
) {
    val today: StepDay get() = week.last()
}

private data class SyncSnapshot(
    val readiness: StepReadiness = StepReadiness(),
    val busy: Boolean = false,
    val error: String? = null,
)

private data class CacheSnapshot(val day: Long, val records: List<StepsDaily>)

@HiltViewModel
class StepsViewModel @Inject constructor(
    private val steps: StepsRepository,
    private val locations: com.personallife.app.core.data.fitness.LocationRepository,
    private val health: HealthStepsClient,
    private val phone: PhoneStepsSource,
    settings: SettingsRepository,
) : ViewModel() {
    val healthPermissions: Set<String> get() = health.permissions

    private var syncJob: Job? = null
    private var sensorJob: Job? = null

    private val days = flow {
        while (true) {
            emit(LocalDate.now().toEpochDay())
            delay(5_000)
        }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, LocalDate.now().toEpochDay())

    private val offset = MutableStateFlow(0)
    val route = combine(days, offset) { today, ago -> today - ago }.flatMapLatest { day ->
        val date = LocalDate.ofEpochDay(day)
        val zone = java.time.ZoneId.systemDefault()
        locations.range(date.atStartOfDay(zone).toInstant().toEpochMilli(),
            date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()).map { points -> day to points }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), days.value to emptyList())

    fun routeDay(daysAgo: Int) { offset.value = daysAgo.coerceIn(0, 6) }

    private val cache = days.flatMapLatest { day ->
        steps.range(day - 6, day).map { CacheSnapshot(day, it) }
    }
    private val snapshot = MutableStateFlow(SyncSnapshot())

    val state = combine(cache, settings.profile, snapshot) { current, profile, sync ->
        val week = stepWeek(current.records, current.day)
        val todayRecord = current.records.firstOrNull { it.day == current.day }
        StepsUiState(
            day = current.day,
            target = profile.steps,
            week = week,
            source = resolveStepSource(todayRecord, sync.readiness),
            busy = sync.busy,
            sensorPermissionRequired = sync.readiness.sensor == PhoneSensorState.PERMISSION_REQUIRED,
            error = sync.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StepsUiState())

    init {
        viewModelScope.launch { days.drop(1).collect { sync() } }
    }

    fun sync() {
        if (syncJob?.isActive == true) return
        syncJob = viewModelScope.launch {
            snapshot.update { it.copy(busy = true, error = null) }
            try {
                val day = LocalDate.now().toEpochDay()
                val healthState = health.readiness()
                if (healthState.availability == HealthAvailability.AVAILABLE && healthState.stepsGranted) {
                    val now = System.currentTimeMillis()
                    for (target in day - 6..day) {
                        val read = health.readDay(target) ?: continue
                        steps.save(StepsDaily(
                            day = target,
                            steps = read.steps.coerceAtLeast(0L),
                            distanceMeters = read.distanceMeters?.takeIf { it.isFinite() && it >= 0.0 },
                            source = StepSource.HEALTH_CONNECT,
                            syncedAt = now,
                        ))
                    }
                }
                val readiness = StepReadiness(
                    health = healthState.availability,
                    healthSteps = healthState.stepsGranted,
                    healthDistance = healthState.distanceGranted,
                    sensor = phone.state(),
                )
                val todayRecord = steps.range(day, day).first().firstOrNull()
                snapshot.value = SyncSnapshot(readiness = readiness, busy = false, error = null)
                updateSensor(readiness, todayRecord)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                snapshot.update { it.copy(busy = false, error = "Gagal menyinkronkan langkah. Coba lagi.") }
            }
        }
    }

    private fun updateSensor(readiness: StepReadiness, todayRecord: StepsDaily?) {
        val shouldRun = readiness.sensor == PhoneSensorState.AVAILABLE && todayRecord?.source != StepSource.HEALTH_CONNECT
        if (!shouldRun) {
            sensorJob?.cancel()
            sensorJob = null
            return
        }
        if (sensorJob?.isActive == true) return
        sensorJob = viewModelScope.launch {
            try {
                phone.readings().collect { reading ->
                    steps.save(StepsDaily(
                        day = reading.day,
                        steps = reading.steps.coerceAtLeast(0L),
                        distanceMeters = null,
                        source = StepSource.PHONE_SENSOR,
                        syncedAt = System.currentTimeMillis(),
                    ))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                snapshot.update { it.copy(error = "Sensor langkah HP gagal dibaca.") }
            }
        }
    }
}
