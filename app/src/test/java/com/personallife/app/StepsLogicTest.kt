package com.personallife.app

import com.personallife.app.core.data.fitness.*
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class StepsLogicTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val syncedAt = Instant.parse("2026-01-01T01:05:00Z").toEpochMilli()
    private val healthRecord = StepsDaily(
        day = 20000, steps = 6820, distanceMeters = 5120.0,
        source = StepSource.HEALTH_CONNECT, syncedAt = syncedAt,
    )
    private val sensorRecord = StepsDaily(
        day = 20000, steps = 5120, distanceMeters = null,
        source = StepSource.PHONE_SENSOR, syncedAt = syncedAt,
    )
    private val watchRecord = StepsDaily(
        day = 20000, steps = 7040, distanceMeters = 5380.0,
        source = StepSource.REDMI_WATCH_DIRECT, syncedAt = syncedAt,
    )

    @Test fun weekFillsMissingDaysAndClampsNegatives() {
        val today = 20000L
        val week = stepWeek(listOf(
            StepsDaily(today - 8, 100, null, StepSource.PHONE_SENSOR, 5),
            StepsDaily(today - 6, 4180, 3200.0, StepSource.HEALTH_CONNECT, 10),
            StepsDaily(today - 2, -5, null, StepSource.PHONE_SENSOR, 15),
            StepsDaily(today, 6820, 5120.0, StepSource.HEALTH_CONNECT, 20),
        ), today)
        assertEquals(7, week.size)
        assertEquals((today - 6..today).toList(), week.map { it.day })
        assertEquals(StepDay(today - 6, 4180, 3200.0, StepSource.HEALTH_CONNECT, 10), week.first())
        assertTrue(week.first().recorded)
        assertEquals(StepDay(today - 5), week[1])
        assertFalse(week[1].recorded)
        assertEquals(0L, week[4].steps)
        assertEquals(StepDay(today - 1), week[5])
        assertEquals(6820L, week.last().steps)
        assertEquals(5120.0, week.last().distanceMeters!!, 0.0)
    }

    @Test fun barFractionAndUnitFormatting() {
        assertEquals(0f, stepBarFraction(100, 0), 0f)
        assertEquals(0f, stepBarFraction(0, 100), 0f)
        assertEquals(.5f, stepBarFraction(50, 100), 0f)
        assertEquals(1f, stepBarFraction(120, 100), 0f)
        assertEquals(0f, stepBarFraction(-10, 100), 0f)
        assertEquals("5,1", formatStepKm(5120.0))
        assertEquals("0,0", formatStepKm(-50.0))
        assertEquals("08.05", formatStepTime(syncedAt, zone))
        assertEquals("00.00", formatStepTime(Instant.parse("2026-01-01T17:00:00Z").toEpochMilli(), zone))
    }

    @Test fun phoneCounterAccumulatesAcrossRebootAndResetsOnNewDay() {
        val (first, firstSteps) = advancePhoneCounter(null, 200, 1000)
        assertEquals(PhoneCounterState(200, 1000, 0), first)
        assertEquals(0L, firstSteps)
        val (second, secondSteps) = advancePhoneCounter(first, 200, 1350)
        assertEquals(PhoneCounterState(200, 1350, 350), second)
        assertEquals(350L, secondSteps)
        val (rebooted, rebootSteps) = advancePhoneCounter(second, 200, 10)
        assertEquals(PhoneCounterState(200, 10, 350), rebooted)
        assertEquals(350L, rebootSteps)
        val (third, thirdSteps) = advancePhoneCounter(rebooted, 200, 310)
        assertEquals(PhoneCounterState(200, 310, 650), third)
        assertEquals(650L, thirdSteps)
        val (nextDay, nextSteps) = advancePhoneCounter(third, 201, 400)
        assertEquals(PhoneCounterState(201, 400, 0), nextDay)
        assertEquals(0L, nextSteps)
    }

    @Test fun healthCacheIsPrimaryWhenGranted() {
        val decision = resolveStepSource(
            healthRecord,
            StepReadiness(HealthAvailability.AVAILABLE, healthSteps = true, healthDistance = true),
            zone,
        )
        assertEquals(StepSource.HEALTH_CONNECT, decision.kind)
        assertEquals("Mi Fitness via Health Connect", decision.title)
        assertEquals("Tersinkron 08.05", decision.detail)
        assertEquals(syncedAt, decision.syncedAt)
        assertTrue(decision.synced)
        assertNull(decision.warning)
        assertNull(decision.action)
    }

    @Test fun revokedHealthPermissionKeepsCacheAndRequestsPermission() {
        val decision = resolveStepSource(
            healthRecord,
            StepReadiness(HealthAvailability.AVAILABLE),
            zone,
        )
        assertEquals(StepSource.HEALTH_CONNECT, decision.kind)
        assertEquals("Izin belum diberikan", decision.detail)
        assertEquals("Data tersimpan terakhir masih ditampilkan.", decision.warning)
        assertEquals(StepAction.REQUEST_HEALTH, decision.action)
        assertEquals("Atur izin", decision.actionLabel)
        assertFalse(decision.synced)
    }

    @Test fun healthUpdateRequiredKeepsCache() {
        val decision = resolveStepSource(
            healthRecord,
            StepReadiness(HealthAvailability.UPDATE_REQUIRED),
            zone,
        )
        assertEquals(StepSource.HEALTH_CONNECT, decision.kind)
        assertEquals("Health Connect perlu diperbarui", decision.detail)
        assertEquals(StepAction.SYNC, decision.action)
        assertEquals("Coba lagi", decision.actionLabel)
    }

    @Test fun sensorFallbackIsUsedWithoutHealthConnect() {
        val decision = resolveStepSource(
            sensorRecord,
            StepReadiness(HealthAvailability.UNAVAILABLE, sensor = PhoneSensorState.AVAILABLE),
            zone,
        )
        assertEquals(StepSource.PHONE_SENSOR, decision.kind)
        assertEquals("Sensor langkah HP", decision.title)
        assertEquals("Tersinkron 08.05 · cadangan", decision.detail)
        assertEquals("Health Connect belum tersedia; memakai sensor langkah HP.", decision.warning)
        assertEquals(StepAction.SYNC, decision.action)
        assertEquals("Sinkronkan sekarang", decision.actionLabel)
        assertFalse(decision.synced)
    }

    @Test fun sensorFallbackWhenHealthPermissionDeniedAsksHealthPermission() {
        val decision = resolveStepSource(
            sensorRecord,
            StepReadiness(HealthAvailability.AVAILABLE, sensor = PhoneSensorState.AVAILABLE),
            zone,
        )
        assertEquals(StepSource.PHONE_SENSOR, decision.kind)
        assertEquals("Izin Health Connect belum diberikan; memakai sensor langkah HP.", decision.warning)
        assertEquals(StepAction.REQUEST_HEALTH, decision.action)
        assertEquals("Atur izin", decision.actionLabel)
    }

    @Test fun sensorSourceWithHealthGrantedWaitsForHealthData() {
        val decision = resolveStepSource(
            sensorRecord,
            StepReadiness(HealthAvailability.AVAILABLE, healthSteps = true, sensor = PhoneSensorState.AVAILABLE),
            zone,
        )
        assertEquals(StepSource.PHONE_SENSOR, decision.kind)
        assertEquals("Mi Fitness via Health Connect belum mengirim langkah hari ini.", decision.warning)
        assertEquals(StepAction.SYNC, decision.action)
    }

    @Test fun missingSourcesExplainNextAction() {
        val needSensor = resolveStepSource(
            null,
            StepReadiness(HealthAvailability.AVAILABLE, healthSteps = true, sensor = PhoneSensorState.PERMISSION_REQUIRED),
            zone,
        )
        assertEquals("Sensor langkah HP", needSensor.title)
        assertEquals("Izin aktivitas fisik diperlukan", needSensor.detail)
        assertEquals(StepAction.REQUEST_ACTIVITY, needSensor.action)

        val denied = resolveStepSource(null, StepReadiness(HealthAvailability.AVAILABLE), zone)
        assertEquals("Mi Fitness via Health Connect", denied.title)
        assertEquals("Izin belum diberikan", denied.detail)
        assertEquals(StepAction.REQUEST_HEALTH, denied.action)

        val unavailable = resolveStepSource(null, StepReadiness(), zone)
        assertEquals("Health Connect", unavailable.title)
        assertEquals("Belum tersedia", unavailable.detail)
        assertEquals("Sensor langkah HP juga tidak tersedia di perangkat ini.", unavailable.warning)
        assertEquals(StepAction.SYNC, unavailable.action)
        assertEquals("Coba lagi", unavailable.actionLabel)
    }

    @Test fun directWatchDataIsPrimaryAndReportsItsSource() {
        val cached = resolveStepSource(watchRecord, StepReadiness(), zone)
        assertEquals(StepSource.REDMI_WATCH_DIRECT, cached.kind)
        assertEquals("Redmi Watch 5 Lite langsung", cached.title)
        assertEquals("Tersinkron 08.05", cached.detail)
        assertTrue(cached.synced)

        val configured = resolveStepSource(null, StepReadiness(), zone, watchConfigured = true)
        assertEquals("Redmi Watch 5 Lite langsung", configured.title)
        assertEquals("Belum sinkron hari ini", configured.detail)
        assertEquals(StepAction.SYNC, configured.action)
    }
    @Test fun configuredWatchStillShowsActualSensorFallback() {
        val decision = resolveStepSource(
            sensorRecord,
            StepReadiness(sensor = PhoneSensorState.AVAILABLE),
            zone, watchConfigured = true,
        )
        assertEquals(StepSource.PHONE_SENSOR, decision.kind)
    }
}
