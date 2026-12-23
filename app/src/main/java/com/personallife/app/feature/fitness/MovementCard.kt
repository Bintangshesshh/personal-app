package com.personallife.app.feature.fitness

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.designsystem.*
import android.os.SystemClock
import com.personallife.app.feature.focus.PillarViewModel
import kotlinx.coroutines.delay

private val parts = listOf(
    "Leher" to "Miringkan kepala perlahan ke kiri dan kanan. Rilekskan rahang.",
    "Bahu" to "Putar bahu ke belakang dengan gerakan kecil, lalu ganti arah.",
    "Punggung" to "Duduk tegak. Bulatkan punggung sedikit, lalu kembali tegak.",
    "Pergelangan tangan" to "Buka jari tangan dan putar kedua pergelangan perlahan.",
)

@Composable
internal fun MovementCard(model: PillarViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    var minutes by rememberSaveable { mutableIntStateOf(0) }
    var start by rememberSaveable { mutableLongStateOf(0) }
    var since by rememberSaveable { mutableLongStateOf(0) }
    var spent by rememberSaveable { mutableLongStateOf(0) }
    fun reset(n: Int, auto: Boolean) {
        start = System.currentTimeMillis()
        spent = 0
        since = if (auto) SystemClock.elapsedRealtime() else 0
        minutes = n
    }
    AppCard(hero = true, tinted = true, padding = PaddingValues(Spacing.margin)) {
        Text("Istirahat gerak", style = MaterialTheme.typography.titleLarge)
        Text("${state.breaks} sesi hari ini")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            listOf(3,5).forEach { n ->
                Button({ reset(n, true) }, Modifier.weight(1f).testTag("rest_break_$n")) { Text("Mulai $n mnt") }
            }
        }
    }
    if (minutes == 0) return
    val limit = minutes * 60_000L
    var elapsed by remember(start, spent) { mutableLongStateOf(spent) }
    LaunchedEffect(start, since) {
        if (since > 0) {
            while (true) {
                elapsed = (spent + SystemClock.elapsedRealtime() - since).coerceIn(0, limit)
                if (elapsed >= limit) {
                    model.movement(start, minutes)
                    spent = limit
                    since = 0
                    break
                }
                delay(200)
            }
        }
    }
    FormSheet("Istirahat gerak", { minutes = 0 }) {
        val i = (elapsed * 4 / limit).toInt().coerceIn(0,3)
        Text(clockLabel((limit-elapsed+999)/1000), style = MaterialTheme.typography.displaySmall)
        LinearProgressIndicator({ elapsed.toFloat()/limit }, Modifier.fillMaxWidth())
        if (elapsed == limit) Text("4 / 4 selesai · Sesi selesai") else {
            Text("Bagian ${i+1} / 4 · ${((i+1)*limit/4-elapsed+999)/1000} dtk")
            Text(parts[i].first, style = MaterialTheme.typography.titleLarge)
            Text(parts[i].second)
        }
        Text("Gerakkan tubuh senyamanmu. Berhenti jika terasa sakit.", style = MaterialTheme.typography.bodySmall)
        SegmentedControl(listOf(Segment("3 mnt","stretch_180"), Segment("5 mnt","stretch_300")),
            if (minutes == 3) 0 else 1, "stretch_duration") { reset(if (it == 0) 3 else 5, false) }
        LifeCta(when { elapsed == limit -> "Selesai"; since > 0 -> "Jeda"; spent > 0 -> "Lanjut"; else -> "Mulai" }, "stretch_start") {
            if (elapsed == limit) minutes = 0
            else if (since == 0L) since = SystemClock.elapsedRealtime()
            else { spent = elapsed; since = 0 }
        }
        TextButton({ reset(minutes, false) }, Modifier.testTag("stretch_reset")) { Text("Reset") }
    }
}
