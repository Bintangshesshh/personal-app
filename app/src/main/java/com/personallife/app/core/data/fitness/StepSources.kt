package com.personallife.app.core.data.fitness

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val MI_FITNESS_PACKAGE = "com.xiaomi.wearable"

enum class HealthAvailability { AVAILABLE, UPDATE_REQUIRED, UNAVAILABLE }
enum class PhoneSensorState { AVAILABLE, PERMISSION_REQUIRED, UNAVAILABLE }

data class HealthReadiness(
    val availability: HealthAvailability = HealthAvailability.UNAVAILABLE,
    val stepsGranted: Boolean = false,
    val distanceGranted: Boolean = false,
)

data class HealthDayRead(val steps: Long, val distanceMeters: Double?)
data class PhoneStepReading(val day: Long, val steps: Long)

interface HealthStepsClient {
    val permissions: Set<String>
    suspend fun readiness(): HealthReadiness
    suspend fun readDay(day: Long, zone: ZoneId = ZoneId.systemDefault()): HealthDayRead?
}

interface PhoneStepsSource {
    fun state(): PhoneSensorState
    fun readings(): Flow<PhoneStepReading>
    fun resetBaseline() = Unit
}

enum class StepSimulationScenario { HEALTH_CONNECT, PHONE_SENSOR, DENIED }

/** Debug builds only. Release ignores any stored simulation value. */
@Singleton
class StepSimulation @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("step_simulation", Context.MODE_PRIVATE)
    private val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    fun scenario(): StepSimulationScenario? {
        if (!debuggable) return null
        return prefs.getString(KEY, null)?.let { name ->
            StepSimulationScenario.entries.find { it.name == name }
        }
    }

    fun set(scenario: StepSimulationScenario?) {
        if (!debuggable) return
        prefs.edit().apply {
            if (scenario == null) remove(KEY) else putString(KEY, scenario.name)
        }.apply()
    }

    private companion object { const val KEY = "scenario" }
}

@Singleton
class AndroidHealthStepsClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val simulation: StepSimulation,
) : HealthStepsClient {
    private val stepsPermission = HealthPermission.getReadPermission(StepsRecord::class)
    private val distancePermission = HealthPermission.getReadPermission(DistanceRecord::class)
    override val permissions: Set<String> = setOf(stepsPermission, distancePermission)

    override suspend fun readiness(): HealthReadiness {
        when (simulation.scenario()) {
            StepSimulationScenario.HEALTH_CONNECT -> return HealthReadiness(HealthAvailability.AVAILABLE, true, true)
            StepSimulationScenario.DENIED -> return HealthReadiness(HealthAvailability.AVAILABLE, false, false)
            StepSimulationScenario.PHONE_SENSOR -> return HealthReadiness(HealthAvailability.UNAVAILABLE, false, false)
            null -> Unit
        }
        return try {
            when (HealthConnectClient.getSdkStatus(context)) {
                HealthConnectClient.SDK_AVAILABLE -> {
                    val granted = HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions()
                    HealthReadiness(HealthAvailability.AVAILABLE, stepsPermission in granted, distancePermission in granted)
                }
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthReadiness(HealthAvailability.UPDATE_REQUIRED, false, false)
                else -> HealthReadiness(HealthAvailability.UNAVAILABLE, false, false)
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            HealthReadiness(HealthAvailability.UNAVAILABLE, false, false)
        }
    }

    override suspend fun readDay(day: Long, zone: ZoneId): HealthDayRead? {
        if (simulation.scenario() != null) return null
        return try {
            if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            if (stepsPermission !in granted) return null
            val date = LocalDate.ofEpochDay(day)
            val start = date.atStartOfDay(zone).toInstant()
            val end = if (day >= LocalDate.now(zone).toEpochDay()) {
                Instant.now()
            } else {
                date.plusDays(1).atStartOfDay(zone).toInstant()
            }
            if (!start.isBefore(end)) return null
            val range = TimeRangeFilter.between(start, end)
            val origins = setOf(DataOrigin(MI_FITNESS_PACKAGE))
            val steps = client.aggregate(AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL), timeRangeFilter = range, dataOriginFilter = origins,
            ))[StepsRecord.COUNT_TOTAL] ?: return null
            val distance = if (distancePermission in granted) try {
                client.aggregate(AggregateRequest(
                    metrics = setOf(DistanceRecord.DISTANCE_TOTAL), timeRangeFilter = range, dataOriginFilter = origins,
                ))[DistanceRecord.DISTANCE_TOTAL]?.inMeters
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            } else null
            HealthDayRead(steps.coerceAtLeast(0L), distance?.takeIf { it.isFinite() && it >= 0.0 })
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
}

@Singleton
class AndroidPhoneStepsSource @Inject constructor(@ApplicationContext private val context: Context) : PhoneStepsSource {
    private val prefs = context.getSharedPreferences("steps_phone_counter", Context.MODE_PRIVATE)
    private val sensors = context.getSystemService(SensorManager::class.java)

    override fun state(): PhoneSensorState {
        val sensor = sensors?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return PhoneSensorState.UNAVAILABLE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            return PhoneSensorState.PERMISSION_REQUIRED
        }
        return if (sensor.type == Sensor.TYPE_STEP_COUNTER) PhoneSensorState.AVAILABLE else PhoneSensorState.UNAVAILABLE
    }

    override fun resetBaseline() {
        prefs.edit().clear().apply()
    }

    @SuppressLint("MissingPermission")
    override fun readings(): Flow<PhoneStepReading> = callbackFlow {
        if (state() != PhoneSensorState.AVAILABLE) {
            close()
            return@callbackFlow
        }
        val sensor = sensors?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensor == null) {
            close()
            return@callbackFlow
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val value = event.values.firstOrNull()?.takeIf { it.isFinite() }?.toLong() ?: return
                val day = LocalDate.now().toEpochDay()
                val previous = if (prefs.contains(KEY_TOTAL)) PhoneCounterState(
                    prefs.getLong(KEY_DAY, 0L), prefs.getLong(KEY_TOTAL, 0L), prefs.getLong(KEY_ACCUMULATED, 0L),
                ) else null
                val (next, steps) = advancePhoneCounter(previous, day, value)
                prefs.edit()
                    .putLong(KEY_DAY, next.day)
                    .putLong(KEY_TOTAL, next.lastTotal)
                    .putLong(KEY_ACCUMULATED, next.accumulated)
                    .apply()
                trySend(PhoneStepReading(day, steps))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val registered = sensors?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL) == true
        if (!registered) close() else awaitClose { sensors?.unregisterListener(listener) }
    }

    private companion object {
        const val KEY_DAY = "day"
        const val KEY_TOTAL = "last_total"
        const val KEY_ACCUMULATED = "accumulated"
    }
}
