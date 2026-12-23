package com.personallife.app.feature.fitness

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.designsystem.*
import java.time.LocalDate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.personallife.app.core.data.fitness.LocationPoint
import com.personallife.app.feature.focus.dayName
import com.personallife.app.feature.focus.shortDate
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun RouteCard(model: StepsViewModel, today: Long) {
    val route by model.route.collectAsStateWithLifecycle()
    val (day, points) = route
    var detail by rememberSaveable { mutableStateOf(false) }
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Rute", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButton({ detail = true }, Modifier.testTag("fitness_route_detail")) { Text("Detail") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            for (ago in 6 downTo 0) {
                val d = today-ago
                LifeChip(if (ago == 0) "Hari ini" else "${dayName(d)} ${LocalDate.ofEpochDay(d).dayOfMonth}",
                    d == day, "fitness_route_day_${6-ago}") { model.routeDay(ago) }
            }
        }
        RouteTrace(points, false)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Lacak rute", style = MaterialTheme.typography.titleMedium)
                Text("Perekaman menunggu verifikasi lokasi latar belakang di Xiaomi.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(false, null, Modifier.testTag("fitness_route_toggle"), enabled = false)
        }
    }
    if (detail) FormSheet("Rute · ${shortDate(day)}", { detail = false }) {
        RouteTrace(points, true)
        if (points.isNotEmpty()) {
            val clock = DateTimeFormatter.ofPattern("HH.mm").withZone(ZoneId.systemDefault())
            Text("${points.size} titik · ${clock.format(Instant.ofEpochMilli(points.first().timestamp))} – ${clock.format(Instant.ofEpochMilli(points.last().timestamp))}")
            Text("Jejak GPS tersimpan · tampilan offline")
        }
        LifeCta("Tutup", "fitness_route_close") { detail = false }
    }
}

@Composable
private fun RouteTrace(points: List<LocationPoint>, detail: Boolean) {
    if (points.isEmpty()) {
        Text("Belum ada rute tersimpan untuk tanggal ini.", Modifier.padding(vertical = Spacing.margin))
        return
    }
    val color = lifePalette.action
    val start = lifeColors.academic
    val finish = lifeColors.workout
    val west = remember(points) { points.minOf { it.lng } }
    val north = remember(points) { points.maxOf { it.lat } }
    val aspect = kotlin.math.cos(Math.toRadians(north)).coerceAtLeast(.001)
    val width = remember(points) { (points.maxOf { it.lng }-west)*aspect }
    val height = remember(points) { north-points.minOf { it.lat } }
    Canvas(Modifier.fillMaxWidth().height(if (detail) 300.dp else 140.dp)
        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.large).padding(Spacing.margin)) {
        val scale = minOf(size.width/width.coerceAtLeast(.000001), size.height/height.coerceAtLeast(.000001))
        fun project(p: LocationPoint) = Offset(
            (center.x + ((p.lng-west)*aspect-width/2)*scale).toFloat(),
            (center.y + (north-p.lat-height/2)*scale).toFloat())
        val path = Path()
        points.forEachIndexed { i, p ->
            val point = project(p)
            if (i == 0 || p.timestamp-points[i-1].timestamp > 600_000) path.moveTo(point.x,point.y)
            else path.lineTo(point.x,point.y)
        }
        drawPath(path, color, style = Stroke(3.dp.toPx()))
        drawCircle(start, 6.dp.toPx(), project(points.first()))
        drawCircle(finish, 5.dp.toPx(), project(points.last()))
    }
}
