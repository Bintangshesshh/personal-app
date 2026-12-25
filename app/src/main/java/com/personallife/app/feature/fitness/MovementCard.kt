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
    AppCard(hero = true, tinted = true, padding = PaddingValues(horizontal = Spacing.margin, vertical = Spacing.margin + Spacing.half)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Istirahat gerak", style = MaterialTheme.typography.titleLarge)
            SymbolIcon(Symbol.TIMER)
        }
        Spacer(Modifier.height(Spacing.gap))
        Text("${state.breaks} sesi hari ini")
        Spacer(Modifier.height(Spacing.unit))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            listOf(3,5).forEach { n ->
                Button({ reset(n, true) }, Modifier.weight(1f).testTag("rest_break_$n"), contentPadding = PaddingValues(Spacing.unit), colors = ButtonDefaults.buttonColors(containerColor = lifePalette.action, contentColor = lifePalette.onAction)) { SymbolIcon(Symbol.TIMER, size = Spacing.iconSmall); Text(" Mulai $n mnt", style = MaterialTheme.typography.titleSmall) }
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
        AppCard(tinted = true, padding = PaddingValues(Spacing.margin)) {
            Text(clockLabel((limit-elapsed+999)/1000), Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally), style = MaterialTheme.typography.displaySmall)
            LinearProgressIndicator({ elapsed.toFloat()/limit }, Modifier.fillMaxWidth())
        }
        if (elapsed == limit) Text("4 / 4 selesai · Sesi selesai") else {
            Text("Bagian ${i+1} / 4 · ${((i+1)*limit/4-elapsed+999)/1000} dtk")
            Text(parts[i].first, style = MaterialTheme.typography.titleLarge)
            Text(parts[i].second)
        }
        parts.chunked(2).forEachIndexed { row, group ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                group.forEachIndexed { col, part ->
                    Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.small,
                        color = if (row*2+col == i) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                        Text(part.first, Modifier.padding(Spacing.unit), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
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
