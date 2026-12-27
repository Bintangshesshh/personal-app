package com.personallife.app.core.data.fitness

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

data class StepDay(
    val day: Long,
    val steps: Long = 0,
    val distanceMeters: Double? = null,
    val source: StepSource? = null,
    val syncedAt: Long? = null,
) {
    val recorded: Boolean get() = source != null && syncedAt != null
}

/** Seven calendar days ending at [today], missing cache entries stay explicit zeroes. */
fun stepWeek(records: List<StepsDaily>, today: Long): List<StepDay> {
    val byDay = records.associateBy { it.day }
    return (today - 6..today).map { day ->
        val record = byDay[day]
        if (record == null) StepDay(day) else StepDay(
            record.day, record.steps.coerceAtLeast(0), record.distanceMeters, record.source, record.syncedAt,
        )
    }
}

fun stepBarFraction(steps: Long, peak: Long): Float =
    if (peak <= 0L) 0f else (steps.coerceAtLeast(0).toFloat() / peak.toFloat()).coerceIn(0f, 1f)

fun formatStepKm(distanceMeters: Double): String = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
    minimumFractionDigits = 1
    maximumFractionDigits = 1
}.format(distanceMeters.coerceAtLeast(0.0) / 1000.0)

fun formatStepTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val time = Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
    return String.format(Locale.ROOT, "%02d.%02d", time.hour, time.minute)
}

data class PhoneCounterState(val day: Long, val lastTotal: Long, val accumulated: Long)

/**
 * Derives the day's fallback steps from the raw step counter.
 * The first sample of a day is the baseline; a lower counter means a reboot and keeps the cached total.
 */
fun advancePhoneCounter(previous: PhoneCounterState?, day: Long, total: Long): Pair<PhoneCounterState, Long> {
    val raw = total.coerceAtLeast(0L)
    if (previous == null || previous.day != day) {
        val next = PhoneCounterState(day, raw, 0L)
        return next to 0L
    }
    if (raw < previous.lastTotal) {
        val next = previous.copy(lastTotal = raw)
        return next to next.accumulated
    }
    val next = previous.copy(lastTotal = raw, accumulated = previous.accumulated + (raw - previous.lastTotal))
    return next to next.accumulated
}

enum class StepAction { REQUEST_HEALTH, REQUEST_ACTIVITY, CONFIGURE_WATCH, SYNC }

data class StepSourceDecision(
    val kind: StepSource? = null,
    val syncedAt: Long? = null,
    val title: String = "Sumber data",
    val detail: String = "Memeriksa sumber langkah",
    val warning: String? = null,
    val action: StepAction? = null,
    val actionLabel: String? = null,
    val synced: Boolean = false,
)

data class StepReadiness(
    val health: HealthAvailability = HealthAvailability.UNAVAILABLE,
    val healthSteps: Boolean = false,
    val healthDistance: Boolean = false,
    val sensor: PhoneSensorState = PhoneSensorState.UNAVAILABLE,
)

/** Picks one source and explains it. Health Connect and the phone sensor are never summed. */
fun resolveStepSource(
    today: StepsDaily?,
    readiness: StepReadiness,
    zone: ZoneId = ZoneId.systemDefault(),
    watchConfigured: Boolean = false,
): StepSourceDecision {
    val healthAvailable = readiness.health == HealthAvailability.AVAILABLE
    val healthGranted = healthAvailable && readiness.healthSteps
    val sensorReady = readiness.sensor == PhoneSensorState.AVAILABLE
    val healthCache = today?.takeIf { it.source == StepSource.HEALTH_CONNECT }
    val sensorCache = today?.takeIf { it.source == StepSource.PHONE_SENSOR }
    val watchCache = today?.takeIf { it.source == StepSource.REDMI_WATCH_DIRECT }
    if (watchCache != null) return StepSourceDecision(
        kind = StepSource.REDMI_WATCH_DIRECT, syncedAt = watchCache.syncedAt,
        title = "Redmi Watch 5 Lite langsung",
        detail = "Tersinkron ${formatStepTime(watchCache.syncedAt, zone)}",
        action = StepAction.SYNC, actionLabel = "Sinkronkan sekarang", synced = true,
    )
    if (watchConfigured && today == null && !sensorReady) return StepSourceDecision(
        title = "Redmi Watch 5 Lite langsung", detail = "Belum sinkron hari ini",
        action = StepAction.SYNC, actionLabel = "Sinkronkan sekarang",
    )
    val unavailable = if (readiness.health == HealthAvailability.UPDATE_REQUIRED) {
        "Health Connect perlu diperbarui"
    } else {
        "Health Connect belum tersedia"
    }
    if (healthCache != null) {
        return when {
            healthGranted -> StepSourceDecision(
                kind = StepSource.HEALTH_CONNECT, syncedAt = healthCache.syncedAt,
                title = "Mi Fitness via Health Connect",
                detail = "Tersinkron ${formatStepTime(healthCache.syncedAt, zone)}",
                synced = true,
            )
            healthAvailable -> StepSourceDecision(
                kind = StepSource.HEALTH_CONNECT, syncedAt = healthCache.syncedAt,
                title = "Mi Fitness via Health Connect",
                detail = "Izin belum diberikan",
                warning = "Data tersimpan terakhir masih ditampilkan.",
                action = StepAction.REQUEST_HEALTH, actionLabel = "Atur izin",
            )
            else -> StepSourceDecision(
                kind = StepSource.HEALTH_CONNECT, syncedAt = healthCache.syncedAt,
                title = "Mi Fitness via Health Connect",
                detail = unavailable,
                warning = "Data tersimpan terakhir masih ditampilkan.",
                action = StepAction.SYNC, actionLabel = "Coba lagi",
            )
        }
    }
    if (sensorCache != null || sensorReady) {
        val detail = if (sensorCache != null) {
            "Tersinkron ${formatStepTime(sensorCache.syncedAt, zone)} · cadangan"
        } else {
            "Menunggu sensor langkah HP"
        }
        return when {
            !healthAvailable -> StepSourceDecision(
                kind = StepSource.PHONE_SENSOR, syncedAt = sensorCache?.syncedAt,
                title = "Sensor langkah HP", detail = detail,
                warning = "$unavailable; memakai sensor langkah HP.",
                action = StepAction.SYNC, actionLabel = "Sinkronkan sekarang",
            )
            !healthGranted -> StepSourceDecision(
                kind = StepSource.PHONE_SENSOR, syncedAt = sensorCache?.syncedAt,
                title = "Sensor langkah HP", detail = detail,
                warning = "Izin Health Connect belum diberikan; memakai sensor langkah HP.",
                action = StepAction.REQUEST_HEALTH, actionLabel = "Atur izin",
            )
            else -> StepSourceDecision(
                kind = StepSource.PHONE_SENSOR, syncedAt = sensorCache?.syncedAt,
                title = "Sensor langkah HP", detail = detail,
                warning = "Mi Fitness via Health Connect belum mengirim langkah hari ini.",
                action = StepAction.SYNC, actionLabel = "Sinkronkan sekarang",
            )
        }
    }
    return when {
        healthGranted -> if (readiness.sensor == PhoneSensorState.PERMISSION_REQUIRED) {
            StepSourceDecision(
                title = "Sensor langkah HP", detail = "Izin aktivitas fisik diperlukan",
                warning = "Mi Fitness via Health Connect belum mengirim langkah hari ini.",
                action = StepAction.REQUEST_ACTIVITY, actionLabel = "Atur izin",
            )
        } else {
            StepSourceDecision(
                title = "Mi Fitness via Health Connect", detail = "Belum sinkron",
                warning = "Belum ada langkah dari Mi Fitness hari ini.",
                action = StepAction.SYNC, actionLabel = "Sinkronkan sekarang",
            )
        }
        healthAvailable -> StepSourceDecision(
            title = "Mi Fitness via Health Connect", detail = "Izin belum diberikan",
            action = StepAction.REQUEST_HEALTH, actionLabel = "Atur izin",
        )
        readiness.sensor == PhoneSensorState.PERMISSION_REQUIRED -> StepSourceDecision(
            title = "Sensor langkah HP", detail = "Izin aktivitas fisik diperlukan",
            warning = "$unavailable.",
            action = StepAction.REQUEST_ACTIVITY, actionLabel = "Atur izin",
        )
        else -> StepSourceDecision(
            title = "Health Connect",
            detail = if (readiness.health == HealthAvailability.UPDATE_REQUIRED) "Perlu diperbarui" else "Belum tersedia",
            warning = "Sensor langkah HP juga tidak tersedia di perangkat ini.",
            action = StepAction.SYNC, actionLabel = "Coba lagi",
        )
    }
}
