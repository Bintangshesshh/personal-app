package com.personallife.app.feature.fitness

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.designsystem.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.personallife.app.core.data.fitness.*
import kotlinx.coroutines.delay

internal fun clockLabel(sec: Long) = "%02d:%02d".format(sec / 60, sec % 60)

@Composable
internal fun TrainingSheet(w: Training, model: TrainingViewModel, close: () -> Unit) {
    val saved by model.saved.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) model.saveOnStop()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(w.start, w.finished) {
        if (!w.finished) {
            model.resume()
            try { while (true) { delay(200); model.tick() } }
            finally { model.suspendSession() }
        }
    }
    androidx.activity.compose.BackHandler(onBack = close)
    androidx.compose.ui.window.Dialog(onDismissRequest = close,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(Spacing.margin)
                .semantics { testTagsAsResourceId = true }, verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ParityBack(close, "Fitness")
                    Spacer(Modifier.weight(1f))
                    Text("${w.actual.size} / ${w.total} set", style = MaterialTheme.typography.labelMedium)
                }
                Text(if (w.finished) "Latihan selesai" else w.title, style = MaterialTheme.typography.headlineMedium)
                run TrainingBody@ {

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(model::retry) { Text("Coba lagi") }
        }
        if (w.finished) {
            val result = w.exercises()
            AppCard(hero = true, tinted = true, padding = PaddingValues(Spacing.margin)) {
                Text(w.title, style = MaterialTheme.typography.titleMedium)
                Text("${result.size} set selesai · ${clockLabel(w.activeMs/1000)} aktif")
                Text("Total volume ${formatKg(result.sumOf { it.volumeKg() })} kg")
            }
            Text("Hasil per gerakan", style = MaterialTheme.typography.titleMedium)
            result.forEach { m ->
                Text("${m.name} · ${if (m.reps > 0) "${m.reps} repetisi" else "${m.durationSec} dtk"} · ${formatKg(m.weightKg ?: 0.0)} kg")
            }
            LifeCta(if (saved) "Selesai" else "Menyimpan…", "workout_summary_done", enabled = saved) {
                model.acknowledge()
                close()
            }
            return@TrainingBody
        }
        LinearProgressIndicator({ w.actual.size.toFloat()/w.total }, Modifier.fillMaxWidth())
        val pending = w.pending
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            listOf("Waktu aktif" to w.activeMs/1000, "Istirahat" to
                if (pending == null) w.rest.toLong() else (w.remainingMs+999)/1000).forEachIndexed { i, (label, sec) ->
                AppCard(Modifier.weight(1f), tinted = if (i == 0) pending == null && !w.paused else pending != null,
                    padding = PaddingValues(Spacing.gap)) {
                    Text(label)
                    Text(clockLabel(sec), style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
        val m = w.move
        val done = w.count(w.index)
        val timed = m.type == ExerciseType.DURASI
        val amount = if (timed) m.durationSec else m.reps
        fun move(delta: Int) = model.change { it.copy(index = (it.index+delta+it.moves.size)%it.moves.size) }
        AppCard(Modifier.pointerInput(w.index) {
            var distance = 0f
            detectHorizontalDragGestures(onDragStart = { distance = 0f }, onDragEnd = {
                if (kotlin.math.abs(distance) > 45.dp.toPx()) move(if (distance < 0) 1 else -1)
            }) { _, dx -> distance += dx }
        }, hero = true, padding = PaddingValues(Spacing.gap)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton({ move(-1) }, Modifier.testTag("workout_previous"), enabled = w.moves.size > 1) { Text("‹") }
                Text("Gerakan ${w.index+1} / ${w.moves.size}")
                TextButton({ move(1) }, Modifier.testTag("workout_next"), enabled = w.moves.size > 1) { Text("›") }
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            V3Glyph(com.personallife.app.R.drawable.v3_lift, modifier = Modifier.size(32.dp))
            Text(m.name, style = MaterialTheme.typography.headlineSmall)
            Text("$amount ${if (timed) "detik" else "repetisi"} · " +
                if ((m.weightKg ?: 0.0) == 0.0) "Berat badan sendiri" else "${m.weightKg} kg")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                repeat(m.sets) { n ->
                    Text("Set ${n+1}" + if (n < done) " ✓" else "", Modifier.background(
                        if (n == done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.shapes.medium).padding(Spacing.unit), style = MaterialTheme.typography.labelMedium)
                }
            }
            }
        }
        if (pending != null) {
            Text("Istirahat setelah ${w.moves[pending.move].name}", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton({ model.change { it.copy(remainingMs = it.remainingMs+15_000) } }, Modifier.testTag("workout_plus15")) { Text("+15 dtk") }
                LifeCta("Lewati istirahat", "workout_skip", Modifier.weight(1f)) { model.change { it.tick(0, skip = true) } }
            }
        } else {
            SegmentedControl(listOf(30,60,90).map { Segment("$it dtk", "rest_$it") }, w.rest/30-1, "workout_rest") { index ->
                model.change { it.copy(rest = (index+1)*30) }
            }
            if (done < m.sets) key(w.index, done) {
                var value by rememberSaveable { mutableStateOf(amount.toString()) }
                var load by rememberSaveable { mutableStateOf(formatKg(m.weightKg ?: 0.0)) }
                Text("Realisasi set ${done+1}", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                    Box(Modifier.weight(1f)) { NumberInput(if (timed) "Detik" else "Repetisi", "actual_reps", value, 3) { value = it } }
                    OutlinedTextField(load, { load = it.take(7) }, Modifier.weight(1f).testTag("actual_load"),
                        label = { Text("Beban (kg)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                val reps = value.toIntOrNull() ?: 0
                val kg = load.replace(',', '.').toDoubleOrNull() ?: -1.0
                LifeCta("Selesai set & istirahat", "workout_set", enabled = !w.paused && reps in 1..999 && kg in 0.0..999.0) {
                    model.complete(w.index, done, reps, kg)
                    if (android.os.Build.VERSION.SDK_INT >= 33 && w.actual.isEmpty() &&
                        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                        permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            } else LifeCta("Ke set yang belum selesai", "next_open") { model.change { it.copy(index = it.nextOpen()) } }
            TextButton({ model.change { it.copy(paused = !it.paused) } }, Modifier.testTag("workout_pause")) {
                Text(if (w.paused) "Lanjutkan latihan" else "Jeda latihan")
            }
        }
        TextButton(close) { Text("Simpan dan keluar") }
                }
            }
        }
    }
}
