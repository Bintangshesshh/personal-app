package com.personallife.app.feature.fitness

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import com.personallife.app.R
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.fitness.*
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import com.personallife.app.feature.focus.PillarUiState
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

private val weekday = DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag("id-ID"))
private val dayLabel = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))
private fun formatMinute(minute: Int) = String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)
internal fun formatKg(value: Double) = if (value % 1 == 0.0) value.toLong().toString() else String.format(Locale.ROOT, "%.2f", value).trimEnd('0')

@Composable
fun ColumnScope.WorkoutScreen(pillars: PillarUiState, model: WorkoutViewModel = hiltViewModel(),
    live: TrainingViewModel = hiltViewModel(), launchPlan: Boolean = false, consumed: () -> Unit = {}) {
    val session by live.session.collectAsStateWithLifecycle()
    val loaded by live.loaded.collectAsStateWithLifecycle()
    val error by live.error.collectAsStateWithLifecycle()
    var training by rememberSaveable { mutableStateOf(false) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var replace by rememberSaveable { mutableStateOf<Int?>(null) }
    fun begin(i: Int) {
        if (live.session.value != null) replace = i
        else if (i < 0) custom = true
        else {
            val (name, moves) = workoutPlans[i]
            live.start(name, moves)
            training = true
        }
    }
    LaunchedEffect(launchPlan, loaded) {
        if (launchPlan && loaded) { begin(0); consumed() }
    }
    val state by model.state.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WorkoutWithExercises?>(null) }
    var removing by remember { mutableStateOf<WorkoutWithExercises?>(null) }
    LaunchedEffect(state.savedVersion) { if (state.savedVersion > 0) editor = false }
    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.unit), contentPadding = PaddingValues(bottom = Spacing.margin)) {
        item { WorkoutSummary(state, pillars.targets.workout) }
        item {
            TextButton({ editing = null; editor = true }, Modifier.fillMaxWidth().testTag(TestTags.WORKOUT_MANUAL), enabled = !state.busy) {
                SymbolIcon(Symbol.EDIT, size = 18.dp)
                Text(" Catat latihan yang sudah selesai", style = MaterialTheme.typography.titleSmall)
            }
        }
        item { Text("Template latihan", Modifier.padding(vertical = Spacing.half), style = MaterialTheme.typography.titleLarge) }
        items(workoutPlans.size) { i ->
            val (name, moves) = workoutPlans[i]
            AppCard(Modifier.padding(top = Spacing.unit), padding = PaddingValues(horizontal = 10.dp)) {
                Row(Modifier.heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                        V3Glyph(R.drawable.v3_lift, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = Spacing.unit), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                        Text(name.removeSuffix(" 15 Menit"), style = MaterialTheme.typography.titleSmall)
                        Text("Sekitar ${if (i == 0) 15 else 12} menit, ${moves.size} gerakan",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton({ begin(i) }, Modifier.testTag("workout_preset_$i"), enabled = loaded,
                        shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary)) { Text("Mulai", style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
        item { Text("Riwayat sesi", Modifier.padding(top = Spacing.margin), style = MaterialTheme.typography.titleLarge) }
        if (state.history.isEmpty()) item { EmptyState("Belum ada sesi", TestTags.WORKOUT_EMPTY) }
        items(state.history, key = { it.session.id }) { session ->
            WorkoutHistoryCard(session, { editing = session; editor = true }, { removing = session })
        }
        state.error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (session != null) {
        LifeCta(if (session?.finished == true) "Lihat hasil" else "Lanjutkan sesi", "workout_resume") { training = true }
        Spacer(Modifier.height(Spacing.unit))
    } else Button({ begin(-1) }, Modifier.fillMaxWidth().padding(bottom = Spacing.unit).heightIn(min = Spacing.action).testTag("workout_new"), enabled = loaded,
        colors = ButtonDefaults.buttonColors(containerColor = lifePalette.action, contentColor = lifePalette.onAction)) {
        V3Glyph(R.drawable.v3_play)
        Text(" Mulai latihan")
    }
    if (training) session?.let { TrainingSheet(it, live) { training = false } }
    replace?.let { i ->
        FormSheet("Sesi belum selesai", { replace = null }) {
            Text("${session?.title}, ${session?.actual?.size} set")
            LifeCta("Lanjutkan sesi", "resume_previous") { replace = null; training = true }
            TextButton({ live.discard(); replace = null; begin(i) }, Modifier.testTag("replace_previous")) {
                Text("Buang sesi lama dan mulai baru", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (custom) WorkoutEditor(null, state.history.firstOrNull(), false, null, { custom = false }, { _, moves ->
        custom = false
        live.start("Latihan sendiri", moves)
        training = true
    }, custom = true)
    if (editor) WorkoutEditor(editing, state.history.firstOrNull(), state.busy, state.error, { editor = false }, model::save)
    removing?.let { session -> AlertDialog(modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = { removing = null }, title = { Text("Hapus latihan?") }, text = { Text("${session.totalSets} set akan dihapus dari riwayat.") },
        confirmButton = { TextButton({ model.delete(session.session.id); removing = null }, Modifier.testTag(TestTags.WORKOUT_CONFIRM_DELETE)) { Text("Hapus latihan") } },
        dismissButton = { TextButton({ removing = null }) { Text("Batal") } }) }
}

@Composable
private fun WorkoutSummary(state: WorkoutUiState, target: Int) {
    val week = workoutWeek(state.history, state.day)
    val todaySets = state.history.filter { it.session.day == state.day }.sumOf { it.totalSets }
    AppCard(hero = true, tinted = true, padding = PaddingValues(Spacing.margin)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("7 hari terakhir", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text("${com.personallife.app.feature.focus.shortDate(state.day-6)} sampai ${com.personallife.app.feature.focus.shortDate(state.day)}",
                style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(Spacing.unit))
        Text("${week.sessions} sesi, ${week.sets} set, ${week.activeDays.size} hari aktif", Modifier.testTag(TestTags.WORKOUT_WEEK_SUMMARY), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(Spacing.gap))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (index in 0..6) {
                val day = state.day - 6 + index
                val active = day in week.activeDays
                Column(Modifier.weight(1f).background(if (index == 6) MaterialTheme.colorScheme.surface else Color.Transparent, MaterialTheme.shapes.small).padding(vertical = 3.dp).semantics { contentDescription = "${LocalDate.ofEpochDay(day).format(dayLabel)}, ${if (active) "ada latihan" else "belum ada latihan"}" },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                    Box(Modifier.size(9.dp).border(1.dp, LocalContentColor.current, CircleShape)
                        .background(if (active) LocalContentColor.current else Color.Transparent, CircleShape))
                    Text(LocalDate.ofEpochDay(day).format(weekday), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.height(Spacing.gap))
        LinearProgressIndicator({ (todaySets.toFloat() / target).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(5.dp), color = lifeColors.workout,
            trackColor = LocalContentColor.current.copy(alpha = .13f), drawStopIndicator = {})
        Spacer(Modifier.height(Spacing.unit))
        Text("Hari ini: $todaySets / $target set", Modifier.testTag(TestTags.WORKOUT_TODAY_SETS), style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun WorkoutHistoryCard(workout: WorkoutWithExercises, edit: () -> Unit, delete: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val session = workout.session
    val local = Instant.ofEpochMilli(session.startedAt).atZone(ZoneId.systemDefault())
    AppCard(padding = PaddingValues(Spacing.margin)) {
        Row(Modifier.fillMaxWidth().testTag(TestTags.workoutRow(session.id)).clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Latihan", style = MaterialTheme.typography.titleMedium)
                Text("${LocalDate.ofEpochDay(session.day).format(dayLabel)}, ${formatMinute(local.hour * 60 + local.minute)}", style = MaterialTheme.typography.bodySmall)
                Text("${workout.exercises.distinctBy { it.name }.size} gerakan, ${workout.totalSets} set" + (session.durationSec?.let { ", ${it / 60} mnt" } ?: ""), style = MaterialTheme.typography.bodySmall)
            }
            SymbolIcon(if (open) Symbol.EXPAND_LESS else Symbol.EXPAND_MORE, description = "Detail latihan")
        }
        Text("Volume ${formatKg(workout.volumeKg)} kg", style = MaterialTheme.typography.labelMedium)
        if (open) {
            HorizontalDivider(Modifier.padding(vertical = Spacing.unit))
            workout.exercises.forEach { move ->
                Row(Modifier.fillMaxWidth().padding(vertical = Spacing.half), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(move.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("${move.sets} × ${if (move.type == ExerciseType.DURASI) "${move.durationSec} dtk" else move.reps}" + (move.weightKg?.let { ", ${formatKg(it)} kg" } ?: ""), style = MaterialTheme.typography.labelSmall)
                }
            }
            Row {
                TextButton(edit, Modifier.testTag(TestTags.workoutEdit(session.id))) { Text("Ubah") }
                TextButton(delete, Modifier.testTag(TestTags.workoutDelete(session.id))) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

private data class ExerciseDraft(val name: String = "", val type: ExerciseType = ExerciseType.REPETISI, val sets: String = "3", val value: String = "10", val weight: String = "") {
    fun exercise(): WorkoutExercise? {
        val count = sets.toIntOrNull()?.takeIf { it in 1..999 } ?: return null
        val amount = value.toIntOrNull()?.takeIf { it in 1..999 } ?: return null
        val kg = if (weight.isBlank()) null else {
            weight.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..999.0 } ?: return null
        }
        if (name.isBlank()) return null
        return WorkoutExercise(sessionId = 0, name = name.trim(), sets = count,
            reps = if (type == ExerciseType.REPETISI) amount else 0, weightKg = kg,
            type = type, durationSec = if (type == ExerciseType.DURASI) amount else 0)
    }
}
private fun WorkoutExercise.draft() = ExerciseDraft(name, type, sets.toString(), (if (type == ExerciseType.DURASI) durationSec else reps).toString(), weightKg?.let(::formatKg).orEmpty())

@Composable
private fun WorkoutEditor(existing: WorkoutWithExercises?, latest: WorkoutWithExercises?, busy: Boolean, error: String?, close: () -> Unit, save: (WorkoutSession, List<WorkoutExercise>) -> Unit, custom: Boolean = false) {
    val now = LocalDateTime.now()
    val original = existing?.session
    val localStart = original?.let { Instant.ofEpochMilli(it.startedAt).atZone(ZoneId.systemDefault()).toLocalDateTime() } ?: now
    val originalDay = original?.day ?: now.toLocalDate().toEpochDay()
    val originalMinute = localStart.hour * 60 + localStart.minute
    var day by rememberSaveable { mutableLongStateOf(originalDay) }
    var minute by rememberSaveable { mutableIntStateOf(originalMinute) }
    var duration by rememberSaveable { mutableStateOf(original?.durationSec?.div(60)?.toString().orEmpty()) }
    var moves by remember { mutableStateOf(existing?.exercises?.map { it.draft() } ?: listOf(ExerciseDraft())) }
    val context = LocalContext.current
    val today = now.toLocalDate().toEpochDay()
    val converted = moves.mapNotNull { it.exercise() }
    val validDuration = duration.isBlank() || (duration.toLongOrNull() ?: -1L) in 0L..1440L
    val dateTime = LocalDate.ofEpochDay(day).atStartOfDay().plusMinutes(minute.toLong())
    val originalTime = original != null && day == originalDay && minute == originalMinute
    val valid = converted.size == moves.size && moves.isNotEmpty() && validDuration && (originalTime || day <= today && dateTime <= now)
    fun change(index: Int, draft: ExerciseDraft) { moves = moves.mapIndexed { i, item -> if (i == index) draft else item } }
    LifeSheet(close) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.margin).verticalScroll(rememberScrollState()).semantics { testTagsAsResourceId = true },
            verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (custom) "Mulai latihan" else if (existing == null) "Catat latihan" else "Ubah latihan",
                    Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                SheetClose(close)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (!custom) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                LifeChip("Hari ini", day == today, TestTags.workoutDate(0)) { day = today }
                LifeChip("Kemarin", day == today - 1, TestTags.workoutDate(1)) { day = today - 1 }
                LifeChip(if (day < today - 1) LocalDate.ofEpochDay(day).format(dayLabel) else "Pilih tanggal", day < today - 1, TestTags.workoutDate(2)) {
                    val date = LocalDate.ofEpochDay(day)
                    DatePickerDialog(context, { _, y, m, d -> day = LocalDate.of(y, m + 1, d).toEpochDay() }, date.year, date.monthValue - 1, date.dayOfMonth)
                        .apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                }
            }
            OutlinedButton({ TimePickerDialog(context, { _, hour, min -> minute = hour * 60 + min }, minute / 60, minute % 60, true).show() }, Modifier.testTag(TestTags.WORKOUT_SESSION_TIME)) { Text("Jam ${formatMinute(minute)}") }
            OutlinedTextField(duration, { duration = it.filter(Char::isDigit).take(4) }, Modifier.fillMaxWidth().testTag(TestTags.WORKOUT_SESSION_DURATION),
                label = { Text("Durasi (menit), opsional") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            if (existing == null && latest != null) TextButton({ moves = latest.exercises.map { it.draft() } }, Modifier.testTag(TestTags.WORKOUT_COPY)) { Text("Salin dari sesi terakhir") }
            moves.forEachIndexed { index, draft ->
                AppCard(padding = PaddingValues(Spacing.gap)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Gerakan ${index + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if (moves.size > 1) RoundIconButton(Symbol.DELETE, "Hapus gerakan", TestTags.workoutRemoveMove(index)) { moves = moves.filterIndexed { i, _ -> i != index } }
                    }
                    FormInput("Nama gerakan", TestTags.workoutExercise(index), draft.name, "Misalnya Squat") {
                        change(index, draft.copy(name = it.take(55)))
                    }
                    Spacer(Modifier.height(Spacing.unit))
                    SegmentedControl(ExerciseType.entries.map {
                        Segment(it.label, TestTags.workoutMoveType(index, it.ordinal), alias = "moveType_${index}_${it.ordinal}")
                    }, draft.type.ordinal, TestTags.workoutMoveTypeGroup(index)) {
                        change(index, draft.copy(type = ExerciseType.entries[it], value = if (it == 0) "10" else "30"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
                        OutlinedTextField(draft.sets, { change(index, draft.copy(sets = it.filter(Char::isDigit).take(3))) }, Modifier.weight(1f).testTag(TestTags.workoutMoveField(index, 1)), label = { Text("Set") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(draft.value, { change(index, draft.copy(value = it.filter(Char::isDigit).take(3))) }, Modifier.weight(1f).testTag(TestTags.workoutMoveField(index, 2)), label = { Text(if (draft.type == ExerciseType.DURASI) "Detik" else "Repetisi") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(draft.weight, { change(index, draft.copy(weight = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(7))) }, Modifier.weight(1f).testTag(TestTags.workoutMoveField(index, 3)), label = { Text("Beban kg") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                }
            }
            TextButton({ moves = moves + ExerciseDraft() }, Modifier.testTag(TestTags.WORKOUT_ADD_MOVE)) { Text("Tambah gerakan") }
            LifeCta(if (custom) "Mulai latihan" else "Simpan latihan", TestTags.WORKOUT_SAVE, enabled = valid && !busy) {
                val started = if (originalTime) requireNotNull(original).startedAt else dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val savedDuration = if (original != null && duration == original.durationSec?.div(60)?.toString().orEmpty()) original.durationSec else duration.toLongOrNull()?.times(60)
                save(WorkoutSession(original?.id ?: 0, started, day, savedDuration), converted)
            }
            Spacer(Modifier.height(Spacing.margin))
        }
    }
}
