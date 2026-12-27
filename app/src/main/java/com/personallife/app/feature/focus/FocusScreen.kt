package com.personallife.app.feature.focus

import android.widget.Toast
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.focus.FocusSource
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.TestTags
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personallife.app.core.ui.Tab

@Composable
fun FocusScreen(back: () -> Unit, pillars: PillarViewModel, model: FocusViewModel = hiltViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var resetDialog by rememberSaveable { mutableStateOf(false) }
    val draft = state.draft
    LaunchedEffect(state.saved) {
        if (state.saved) {
            state.error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
            back()
        }
    }
    // The modal calculates its expanded anchor from its initial content height.
    // Wait for the Room draft before showing the full timer form.
    if (draft == null && state.busy) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val reading = draft?.pillar == Pillar.BACA
    FocusSheet(reading, back) {
        Column(
            Modifier.fillMaxWidth().semantics { testTagsAsResourceId = true }
                .padding(horizontal = Spacing.margin).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (reading) "Fokus Baca" else "Timer fokus", Modifier.weight(1f).testTag(TestTags.FOCUS_SCREEN),
                    style = MaterialTheme.typography.titleLarge)
                SheetClose(back, TestTags.FOCUS_CLOSE)
            }
            state.taskTitle?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.notice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (draft == null) {
                if (state.busy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            } else {
                val elapsedSeconds = state.elapsedMillis / 1000
                val changed = draft.startedAt != 0L
                val preview = !changed && (draft.custom || draft.source == FocusSource.MANUAL)
                val configured = state.minutes.toIntOrNull()?.takeIf { it in 1..240 }
                val face = when {
                    preview -> configured?.let { focusDisplay(it * 60L) } ?: "Isi durasi"
                    draft.source == FocusSource.TIMER -> focusDisplay((draft.limitSec - elapsedSeconds).coerceAtLeast(0))
                    else -> focusDisplay(elapsedSeconds)
                }
                val pulse = remember(draft.token) { Animatable(1f) }
                val feedback = completionFeedback()
                var wasRunning by remember(draft.token) { mutableStateOf(false) }
                LaunchedEffect(draft.token, draft.running, state.timerComplete) {
                    val ended = wasRunning && state.timerComplete
                    wasRunning = draft.running && !state.timerComplete
                    if (ended && draft.source == FocusSource.TIMER) {
                        feedback(true)
                        pulse.animateTo(1.07f, tween(110))
                        pulse.animateTo(1f, tween(220))
                    }
                }
                val running = draft.running && !state.timerComplete
                if (reading) {
                    val progress by pillars.state.collectAsStateWithLifecycle()
                    progress.books.find { it.active }?.let { book ->
                        val pages = state.pages.toIntOrNull() ?: 0
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                            Text("${book.title}, hal. ${book.page} / ${book.total}", style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary)
                        }
                        if (pages > 0) Text(if (book.page+pages <= book.total) "Sampai hal. ${book.page+pages}" else "Sisa ${book.total-book.page} halaman")
                    }
                }
                AppCard(tinted = true, padding = PaddingValues(Spacing.margin)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(face, Modifier.testTag(TestTags.FOCUS_TIME).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value },
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 48.sp, lineHeight = 56.sp))
                        if (draft.source == FocusSource.TIMER) {
                            Spacer(Modifier.height(Spacing.unit))
                            LinearProgressIndicator({ timerFraction(state.elapsedMillis, draft.limitSec) },
                                Modifier.fillMaxWidth().height(6.dp), color = LocalContentColor.current,
                                trackColor = LocalContentColor.current.copy(alpha = .14f), drawStopIndicator = {})
                        }
                        if (changed || draft.source == FocusSource.MANUAL) Text(when {
                            state.timerComplete -> "Waktu selesai"
                            running -> "Waktu berjalan"
                            changed -> "Dijeda"
                            else -> "Input manual"
                        }, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Durasi", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    LifeChip("Manual", draft.source == FocusSource.MANUAL, TestTags.FOCUS_MANUAL,
                        enabled = !changed && !state.busy) { model.preset(FocusSource.MANUAL, 900) }
                }
                val presetIndex = when {
                    draft.source == FocusSource.STOPWATCH -> 3
                    draft.source == FocusSource.MANUAL -> -1
                    !draft.custom && draft.limitSec == 1500L -> 0
                    !draft.custom && draft.limitSec == 3000L -> 1
                    else -> 2
                }
                SegmentedControl(
                    listOf(
                        Segment("25 mnt", "timer_25", !changed && !state.busy),
                        Segment("50 mnt", "timer_50", !changed && !state.busy),
                        Segment("Custom", "timer_manual", !changed && !state.busy),
                        Segment("Stopwatch", "timer_free", !changed && !state.busy),
                    ), presetIndex, TestTags.FOCUS_PRESETS,
                ) { index ->
                    when (index) {
                        0 -> model.preset(FocusSource.TIMER, 1500)
                        1 -> model.preset(FocusSource.TIMER, 3000)
                        2 -> model.preset(FocusSource.TIMER, 900, custom = true)
                        3 -> model.preset(FocusSource.STOPWATCH, 0)
                    }
                }
                if (draft.source == FocusSource.MANUAL || (presetIndex == 2 && !changed)) {
                    OutlinedTextField(
                        state.minutes, model::minutes,
                        isError = configured == null,
                        supportingText = if (configured == null) ({ Text("Isi 1 sampai 240 menit.") }) else null,
                        modifier = Modifier.fillMaxWidth().testTag(TestTags.FOCUS_MINUTES),
                        label = { Text("Durasi dalam menit") }, singleLine = true, enabled = !state.busy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                Text("Pilar tujuan", style = MaterialTheme.typography.titleMedium)
                SegmentedControl(
                    FocusViewModel.focusPillars.map { pillar ->
                        Segment(pillar.label, TestTags.focusPillar(pillar), !changed && !state.busy)
                    },
                    FocusViewModel.focusPillars.indexOf(draft.pillar).coerceAtLeast(0), TestTags.FOCUS_PILLARS,
                ) { model.pillar(FocusViewModel.focusPillars[it]) }
                if (reading) {
                    OutlinedTextField(
                        state.pages, model::pages,
                        Modifier.fillMaxWidth().testTag(TestTags.FOCUS_PAGES),
                        label = { Text("Halaman dibaca") }, singleLine = true, enabled = !state.busy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                if (draft.taskId != null) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Tandai tugas selesai saat dicatat", Modifier.weight(1f))
                        Checkbox(draft.completeTask, model::completeTask,
                            Modifier.testTag(TestTags.FOCUS_COMPLETE_TASK), enabled = !state.busy)
                    }
                }
                if (draft.source != FocusSource.MANUAL) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                        LifeCta(
                            if (running) "Jeda" else if (changed) "Lanjutkan" else "Mulai",
                            TestTags.FOCUS_START, modifier = Modifier.weight(1f),
                            enabled = !state.busy && !state.timerComplete && (!preview || configured != null),
                        ) {
                            model.toggle()
                        }
                        RoundIconButton(Symbol.RESTART_ALT, "Reset timer", TestTags.FOCUS_RESET,
                            enabled = !state.busy) {
                            if (changed) resetDialog = true else model.reset()
                        }
                    }
                }
                val canFinish = if (draft.source == FocusSource.MANUAL) (state.minutes.toIntOrNull() ?: 0) in 1..240 else elapsedSeconds > 0
                LifeCta("Selesai & Catat", TestTags.FOCUS_FINISH, enabled = canFinish && !state.busy) {
                    model.finish()
                }
                Spacer(Modifier.height(Spacing.margin))
            }
        }
    }
    state.pendingChoice?.let { message ->
        AlertDialog(
            onDismissRequest = back,
            title = { Text("Sesi belum dicatat") },
            text = { Text(message) },
            confirmButton = { TextButton(model::continueOld) { Text("Lanjutkan sesi lama") } },
            dismissButton = { TextButton(model::newSession, enabled = !state.busy) { Text("Buang & mulai baru") } },
        )
    }
    if (resetDialog) AlertDialog(
        onDismissRequest = { resetDialog = false },
        title = { Text("Reset timer?") },
        text = { Text("Waktu pada sesi yang belum dicatat akan kembali ke nol.") },
        confirmButton = { TextButton({ resetDialog = false; model.reset() }) { Text("Reset") } },
        dismissButton = { TextButton({ resetDialog = false }) { Text("Batal") } },
    )
}

@Composable
private fun FocusSheet(reading: Boolean, back: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    LifeTheme(lifeDarkMode, if (reading) Tab.JOURNAL else Tab.HOME, lifeMaterialMode) {
        LifeSheet(onDismissRequest = back, content = content)
    }
}
