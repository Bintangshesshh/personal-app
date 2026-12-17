package com.personallife.app.probe

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.ZonedDateTime

internal object HealthProbe {
    private val steps = HealthPermission.getReadPermission(StepsRecord::class)
    private val distance = HealthPermission.getReadPermission(DistanceRecord::class)
    val permissions = setOf(steps, distance)

    suspend fun read(context: Context): String {
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        if (steps !in granted) return "Izin baca langkah belum diberikan."
        val now = ZonedDateTime.now()
        val start = now.toLocalDate().atStartOfDay(now.zone).toInstant()
        val range = TimeRangeFilter.between(start, now.toInstant())
        val sources = setOf(DataOrigin("com.xiaomi.wearable"))
        val count = client.aggregate(AggregateRequest(
            metrics = setOf(StepsRecord.COUNT_TOTAL), timeRangeFilter = range, dataOriginFilter = sources,
        ))[StepsRecord.COUNT_TOTAL]
        val meters = if (distance in granted) {
            client.aggregate(AggregateRequest(
                metrics = setOf(DistanceRecord.DISTANCE_TOTAL), timeRangeFilter = range, dataOriginFilter = sources,
            ))[DistanceRecord.DISTANCE_TOTAL]?.inMeters?.toLong()
        } else null
        // EXECUTOR: setelah T-001 disetujui, di integrasi Fase 5 saja, kirim hasil non-null
        // ke StepsRepository.save dengan hari lokal dan StepSource.HEALTH_CONNECT.
        val status = count?.let { "$it langkah" } ?: "Belum ada data langkah Mi Fitness"
        val length = when {
            distance !in granted -> "izin jarak belum diberikan"
            meters == null -> "jarak belum tersedia"
            else -> "$meters m"
        }
        return "Mi Fitness · ${now.toLocalTime().withNano(0)}\n$status · $length"
    }
}
