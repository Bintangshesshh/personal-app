package com.personallife.app.feature.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags
import com.personallife.app.feature.task.*
import com.personallife.app.feature.focus.PillarOverview
import com.personallife.app.feature.focus.StreakBadge
import com.personallife.app.feature.focus.StreakDetail
import androidx.compose.runtime.saveable.rememberSaveable
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.personallife.app.feature.focus.PillarViewModel
import com.personallife.app.core.data.task.Pillar
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeScreen(
    state: TaskUiState, send: (TaskEvent) -> Unit,
    onFocus: (com.personallife.app.core.data.task.Task) -> Unit,
    onPillar: (Pillar) -> Unit, read: () -> Unit,
    pillarModel: PillarViewModel = hiltViewModel(),
    homeModel: HomeViewModel,
    openBank: () -> Unit,
    openProfile: () -> Unit,
    quickNote: () -> Unit,
    allTasks: () -> Unit,
) {
    val pillars by pillarModel.state.collectAsStateWithLifecycle()
    val insight by homeModel.state.collectAsStateWithLifecycle()
    val dashboard by homeModel.dashboard.collectAsStateWithLifecycle()
    if (dashboard.loaded && dashboard.profile.name.isBlank()) {
        var name by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {},
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            title = { Text("Siapa namamu?") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it.take(32) }, Modifier.testTag("first_name"),
                        label = { Text("Nama panggilan") }, singleLine = true)
                    insight.message?.let { Text(it) }
                }
            },
            confirmButton = {
                TextButton({ homeModel.saveName(name) }, Modifier.testTag("first_save"),
                    enabled = name.isNotBlank() && !insight.busy) { Text("Simpan") }
            },
        )
    }
    var streakOpen by rememberSaveable { mutableStateOf(false) }
    InsightNotice(homeModel, insight.message)
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var input by remember { mutableStateOf(state.quick) }
    LaunchedEffect(state.expanded) {
        if (!state.expanded) input = ""
    }
    val scroll = rememberScrollState()
    val keyboard = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
    LaunchedEffect(state.expanded, keyboard, scroll.maxValue) {
        if (state.expanded && keyboard > 0) scroll.scrollTo(scroll.maxValue)
    }
    val colors = MaterialTheme.colorScheme
    val large = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.2f
    Column(Modifier.fillMaxSize().padding(horizontal = Spacing.margin).padding(top = Spacing.unit),
        verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(bottom = Spacing.half), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                Text("Halo, ${dashboard.profile.name}", Modifier.testTag(TestTags.screen(Tab.HOME)),
                    style = MaterialTheme.typography.headlineMedium, maxLines = 2)
                Text(LocalDate.ofEpochDay(state.today).format(DateTimeFormatter.ofPattern(if (large) "EEE, d MMM yyyy" else "EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            RoundIconButton(Symbol.EDIT_SQUARE, "Catatan cepat", "home_quick_note", onClick = quickNote)
            StreakBadge(pillars.streak) { streakOpen = true }
            Spacer(Modifier.width(Spacing.half))
            ProfileAvatar(Modifier.testTag(TestTags.HOME_AVATAR).clickable(onClick = openProfile), name = dashboard.profile.name, photoUri = dashboard.profile.photoUri)
        }
        Column(Modifier.imePadding().verticalScroll(scroll)) {
            DailyInsight(insight, homeModel)
            PillarOverview(pillars, onPillar, read)
            Spacer(Modifier.height(Spacing.gap))
            AppCard(padding = PaddingValues(horizontal = Spacing.margin, vertical = Spacing.unit)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Fokus Berikutnya", Modifier.weight(1f).testTag(TestTags.HOME_TASK_HEADING)
                        .pointerInput(focus) { detectTapGestures { focus.clearFocus() } },
                        style = MaterialTheme.typography.titleLarge)
                    if (state.tasks.isNotEmpty()) TextButton(allTasks, Modifier.testTag(TestTags.ALL_TASKS)) { Text("Semua", color = colors.secondary) }
                }
                val next = remember(state.tasks, state.today) { nextFocusTasks(state.tasks, state.today) }
                var visible by remember(state.today) { mutableStateOf(next) }
                val upcoming = visible.mapNotNull { old -> state.tasks.find { it.id == old.id } }
                LaunchedEffect(next) {
                    if (upcoming.any { it.completed }) {
                        // Compose applies the system duration scale, including zero.
                        androidx.compose.animation.core.Animatable(0f).animateTo(
                            1f, androidx.compose.animation.core.tween(240)
                        )
                    }
                    visible = next
                }
                if (upcoming.isEmpty()) Text("Belum ada tugas hari ini.", Modifier.testTag(TestTags.HOME_TASK_EMPTY), style = MaterialTheme.typography.bodySmall)
                upcoming.forEach { task ->
                    key(task.id) {
                        val fraction by androidx.compose.animation.core.animateFloatAsState(
                            if (task.completed) 0f else 1f,
                            androidx.compose.animation.core.tween(150, delayMillis = if (task.completed) 85 else 0),
                            label = "Selesaikan tugas",
                        )
                        Row(Modifier.graphicsLayer { alpha = fraction; translationX = 12.dp.toPx() * (1 - fraction) },
                            verticalAlignment = Alignment.CenterVertically) {
                            TaskRow(task, state.today, compact = true, send, onFocus)
                        }
                    }
                }
                if (upcoming.isNotEmpty()) HorizontalDivider()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it.take(150); send(TaskEvent.Quick(input)) },
                        modifier = Modifier.weight(1f).testTag(TestTags.HOME_TASK_INPUT)
                            .onFocusChanged { if (it.isFocused && !state.expanded) send(TaskEvent.Quick(input)) },
                        enabled = !state.busy, singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { send(TaskEvent.QuickAdd) }),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth().heightIn(min = Spacing.touch), contentAlignment = Alignment.CenterStart) {
                                if (input.isEmpty()) Text("Tambah tugas…", color = colors.onSurfaceVariant)
                                inner()
                            }
                        },
                    )
                    RoundIconButton(Symbol.ADD, "Tambah tugas", TestTags.HOME_TASK_ADD, primary = true) {
                        send(if (state.quick.isBlank()) TaskEvent.Quick("") else TaskEvent.QuickAdd)
                    }
                }
                if (state.expanded) {
                    val day = state.quickDay ?: state.today
                    ChipGroup {
                        listOf("Hari ini", "Besok", if (day > state.today + 1) dayLabel(day, state.today) else "Pilih tanggal")
                            .forEachIndexed { index, label ->
                                LifeChip(
                                    selected = minOf(day - state.today, 2L) == index.toLong(),
                                    onClick = {
                                        if (index < 2) send(TaskEvent.Date(state.today + index))
                                        else pickDate(context, day, true) { send(TaskEvent.Date(it)) }
                                    },
                                    label = label,
                                    testTag = TestTags.quickDate(index),
                                )
                            }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton({ send(TaskEvent.CancelQuick) }, Modifier.testTag(TestTags.QUICK_CANCEL)) { Text("Batal") }
                        Button({ send(TaskEvent.QuickAdd) }, Modifier.testTag(TestTags.HOME_TASK_SEND), enabled = !state.busy) {
                            Text("Tambah tugas")
                        }
                    }
                    Spacer(Modifier.height(Spacing.unit))
                }
                if (state.editor == null) state.error?.let { Text(it, color = colors.error) }
            }
            Spacer(Modifier.height(Spacing.margin))
            HomeShortcuts(dashboard, homeModel, insight.busy, pillars)
        }
    }
    if (streakOpen) StreakDetail(pillars) { streakOpen = false }
}
