package com.personallife.app.feature.task

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.personallife.app.R
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personallife.app.core.data.task.*
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indonesian = Locale.forLanguageTag("id-ID")
internal fun dayLabel(day: Long, today: Long): String = when (day - today) {
    0L -> "Hari ini"
    1L -> "Besok"
    -1L -> "Kemarin"
    else -> LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("d MMM", indonesian))
}

internal fun clock(minute: Int) = "%02d:%02d".format(Locale.ROOT, minute / 60, minute % 60)
internal fun pickDate(context: Context, day: Long, futureOnly: Boolean, selected: (Long) -> Unit) {
    val date = LocalDate.ofEpochDay(day)
    DatePickerDialog(context, { _, y, m, d -> selected(LocalDate.of(y, m + 1, d).toEpochDay()) },
        date.year, date.monthValue - 1, date.dayOfMonth).apply {
        if (futureOnly) datePicker.minDate = System.currentTimeMillis()
    }.show()
}

internal val priorityOptions = listOf(Priority.LOW, Priority.MEDIUM, Priority.HIGH)
internal fun Priority.label() = when (this) {
    Priority.LOW -> "Rendah"
    Priority.MEDIUM -> "Sedang"
    Priority.HIGH -> "Tinggi"
}

internal fun categoryOptions(tasks: List<Task>, selected: Category? = null): List<Category> {
    val standard = listOf(Category.AKADEMIK, Category.CODING, Category.BACA, Category.PROYEK, Category.RUMAH)
    val existing = tasks.map { it.category } + listOfNotNull(selected)
    return standard + Category.entries.filter { it !in standard && it in existing }
}

@Composable
internal fun Choice(
    label: String, tag: String, options: List<String>, selected: Int, filter: Boolean = false,
    onSelect: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        if (filter) {
            LifeChip(
                label = (if (selected > 0) options[selected] else label) + " ⌄",
                selected = selected > 0,
                testTag = tag,
            ) { open = true }
        } else {
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(onClick = { open = true }, modifier = Modifier.fillMaxWidth().testTag(tag).heightIn(min = Spacing.action),
                    shape = MaterialTheme.shapes.medium, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.padding(horizontal = Spacing.gap), verticalAlignment = Alignment.CenterVertically) {
                        Text(options[selected], Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        SymbolIcon(Symbol.EXPAND_MORE, size = Spacing.iconSmall)
                    }
                }
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.semantics { testTagsAsResourceId = true }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(text = { Text(if (index == selected) "✓  $option" else option) },
                    modifier = Modifier.testTag(TestTags.option(tag, index)),
                    onClick = { open = false; onSelect(index) })
            }
        }
    }
}

@Composable
internal fun RowScope.TaskRow(
    task: Task,
    today: Long,
    compact: Boolean,
    send: (TaskEvent) -> Unit,
    onFocus: (Task) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val late = !task.completed && task.dueDay < today
    val deadline = if (late) "Terlambat, " + dayLabel(task.dueDay, today) else dayLabel(task.dueDay, today)
    val deadlineColor = if (late) colors.error else colors.onSurfaceVariant
    val feedback = com.personallife.app.core.designsystem.completionFeedback()
    RoundCheckbox(task.completed, task.title, if (compact) TestTags.homeTaskCheck(task.id) else TestTags.taskCheck(task.id)) {
        if (it) feedback(false)
        send(TaskEvent.Toggle(task.id, it))
    }
    Column(
        Modifier.weight(1f).testTag(TestTags.taskRow(compact, task.id))
            .clickable { send(TaskEvent.Edit(task)) }.heightIn(min = Spacing.touch)
            .padding(vertical = Spacing.unit),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            task.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall,
            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
            color = if (task.completed) colors.onSurfaceVariant else colors.onSurface,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.half),
        ) {
            val text = if (task.dueDay == today && !late) clock(task.minute) else "$deadline, ${clock(task.minute)}"
            Text(text, style = MaterialTheme.typography.labelSmall, color = deadlineColor, maxLines = 1)
            if (!compact) {
                val ink = when (task.priority) {
                    Priority.HIGH -> colors.primary
                    Priority.MEDIUM -> lifeColors.warning
                    Priority.LOW -> colors.onSurfaceVariant
                }
                Surface(shape = androidx.compose.foundation.shape.CircleShape, color = ink.copy(alpha = .11f)) {
                    Text(task.priority.label(), Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        color = ink, style = MaterialTheme.typography.labelSmall)
                }
            } else Text(task.category.label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            if (task.recurrence != Recurrence.NONE) SymbolIcon(Symbol.REPEAT, tint = colors.onSurfaceVariant, size = Spacing.iconSmall)
        }
    }
    if (!compact) {
        IconToggleButton(
            checked = task.isMit,
            onCheckedChange = { send(TaskEvent.Mit(task.id, it)) },
            modifier = Modifier.testTag(TestTags.taskMit(task.id)),
        ) {
            SymbolIcon(Symbol.STAR, description = "Pin MIT", filled = task.isMit,
                tint = if (task.isMit) lifeColors.reading else colors.onSurfaceVariant)
        }
    } else if (task.isMit) {
        SymbolIcon(Symbol.STAR, description = "Prioritas utama", filled = true, tint = lifeColors.reading)
    }
    if (!task.completed) {
        FilledTonalIconButton(
            onClick = { onFocus(task) },
            modifier = Modifier.testTag(TestTags.taskFocus(compact, task.id)),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer,
            ),
        ) {
            Icon(painterResource(R.drawable.ic_focus_play), "Mulai fokus")
        }
    }
}

@Composable
private fun ContextProgress(state: TaskUiState) {
    val progress = state.progress
    val fraction by animateFloatAsState(
        progress.fraction, tween(Motion.controlMillis), label = "Progres tugas",
    )
    val percent by animateFloatAsState(
        progress.percent.toFloat(), tween(Motion.controlMillis), label = "Persentase tugas",
    )
    AppCard(padding = PaddingValues(horizontal = 18.dp, vertical = 15.dp), tinted = true, testTag = TestTags.TASK_PROGRESS) {
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.unit),
        ) {
            if (progress.total == 0) {
                Text("Belum ada tugas", style = MaterialTheme.typography.titleSmall)
            } else {
                Text("${percent.toInt()}%", style = MaterialTheme.typography.titleLarge)
            }
            LinearProgressIndicator(
                progress = { fraction }, modifier = Modifier.weight(1f).height(6.dp), drawStopIndicator = {},
                color = lifePalette.action, trackColor = lifePalette.action.copy(alpha = .18f),
            )
        }
        if (progress.total > 0) {
            val period = when (state.group) {
                TaskGroup.TODAY -> "Hari ini"
                TaskGroup.FUTURE -> "7 hari ke depan"
                TaskGroup.COMPLETED -> "Semua"
            }
            Text("$period, ${progress.completed} dari ${progress.total} selesai",
                style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun TaskScreen(state: TaskUiState, send: (TaskEvent) -> Unit,
    pillars: com.personallife.app.feature.focus.PillarViewModel,
    start: (com.personallife.app.core.data.task.Pillar) -> Unit, onFocus: (Task) -> Unit) {
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var habit by rememberSaveable { mutableStateOf(false) }
    var filters by rememberSaveable { mutableStateOf(false) }
    val add = { send(TaskEvent.Edit(null)) }
    LargeTitleScaffold("Task", TestTags.screen(Tab.TASK), action = {
        if (habit) RoundIconButton(Symbol.ADD, "Tambah habit", "habit_add", primary = true) { editing = 0L }
        else if (state.tasks.isNotEmpty()) RoundIconButton(Symbol.ADD, "Tambah tugas", TestTags.TASK_ADD, primary = true, onClick = add)
    }) {
        SegmentedControl(
            listOf(Segment("Tugas", TestTags.TASK_LIST), Segment("Habit", TestTags.TASK_HABITS)),
            if (habit) 1 else 0, TestTags.task("mode"),
        ) { habit = it == 1 }
        if (habit) {
            HabitList(pillars, start, editing) { editing = it }
        } else {
            if (state.tasks.isEmpty()) {
                AppCard {
                    EmptyState("Belum ada tugas.", TestTags.task("empty"))
                    Box(Modifier.testTag(TestTags.task("empty_action"))) {
                        Button(add, Modifier.testTag(TestTags.TASK_ADD)) { Text("Tambah tugas", Modifier.testTag("newtask")) }
                    }
                }
                return@LargeTitleScaffold
            }
            if (state.progress.total > 0) ContextProgress(state)
            SegmentedControl(
                TaskGroup.entries.map { Segment(it.label, TestTags.taskGroup(it.ordinal)) },
                state.group.ordinal, TestTags.task("tabs"),
            ) { send(TaskEvent.Group(TaskGroup.entries[it])) }
            Row(
                Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.unit),
            ) {
                if (state.tasks.size > 5 || state.search.isNotBlank()) SearchPill(state.search, "Cari tugas", TestTags.TASK_SEARCH, TestTags.TASK_SEARCH_CLEAR, Modifier.weight(1f)) {
                    send(TaskEvent.Search(it))
                }
                RoundIconButton(Symbol.TUNE, "Filter tugas", TestTags.TASK_FILTER,
                    primary = state.category != null || state.priority != null || state.mitOnly) {
                    filters = true
                }
            }
            if (state.editor == null) state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val visible = state.visible
            LazyColumn(Modifier.weight(1f)) {
                if (visible.isEmpty()) {
                    item {
                        AppCard {
                            val filtered = state.search.isNotBlank() || state.category != null || state.priority != null || state.mitOnly
                            EmptyState(
                                if (filtered) "Tidak ada hasil" else when (state.group) {
                                    TaskGroup.TODAY -> "Tidak ada tugas hari ini"
                                    TaskGroup.FUTURE -> "Belum ada jadwal"
                                    TaskGroup.COMPLETED -> "Belum ada tugas selesai"
                                }, TestTags.task("empty"),
                            )
                            TextButton(
                                onClick = {
                                    if (filtered) {
                                        send(TaskEvent.Search(""))
                                        send(TaskEvent.Filter(null, null))
                                    } else if (state.group == TaskGroup.COMPLETED) {
                                        send(TaskEvent.Group(TaskGroup.TODAY))
                                    } else add()
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally).testTag(TestTags.task("empty_action")),
                            ) { Text(if (filtered) "Hapus filter" else if (state.group == TaskGroup.COMPLETED) "Lihat hari ini" else "Tambah tugas", Modifier.testTag("newtask")) }
                        }
                    }
                }
                items(visible, key = { it.id }) { task ->
                    val first = task.id == visible.first().id
                    val last = task.id == visible.last().id
                    Surface(
                        modifier = Modifier.animateItem(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(
                            topStart = if (first) Spacing.card else 0.dp,
                            topEnd = if (first) Spacing.card else 0.dp,
                            bottomStart = if (last) Spacing.card else 0.dp,
                            bottomEnd = if (last) Spacing.card else 0.dp,
                        ),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.unit)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TaskRow(task, state.today, false, send, onFocus)
                            }
                            if (!last) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
    if (filters) TaskFilterSheet(state, send) { filters = false }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskFilterSheet(state: TaskUiState, send: (TaskEvent) -> Unit, close: () -> Unit) {
    var category by remember { mutableStateOf(state.category) }
    var priority by remember { mutableStateOf(state.priority) }
    var mitOnly by remember { mutableStateOf(state.mitOnly) }
    LifeSheet(onDismissRequest = close) {
        Column(
            Modifier.fillMaxWidth().semantics { testTagsAsResourceId = true }
                .padding(horizontal = Spacing.margin).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Filter tugas", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                SheetClose(close, TestTags.task("filter_close"))
            }
            Text("Kategori", style = MaterialTheme.typography.titleMedium)
            ChipGroup {
                LifeChip("Semua", category == null, TestTags.taskCategory(0)) { category = null }
                categoryOptions(state.tasks, state.category).forEachIndexed { index, item ->
                    LifeChip(item.label, category == item, TestTags.taskCategory(index + 1)) { category = item }
                }
            }
            Text("Prioritas", style = MaterialTheme.typography.titleMedium)
            ChipGroup {
                LifeChip("Semua", priority == null, TestTags.taskPriority(0)) { priority = null }
                priorityOptions.forEachIndexed { index, item ->
                    LifeChip(item.label(), priority == item, TestTags.taskPriority(index + 1)) { priority = item }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Hanya tugas MIT", Modifier.weight(1f))
                Switch(mitOnly, { mitOnly = it }, Modifier.testTag(TestTags.TASK_FILTER_MIT))
            }
            LifeCta("Terapkan", TestTags.TASK_FILTER_APPLY) {
                send(TaskEvent.Filter(category, priority, mitOnly))
                close()
            }
            TextButton(
                onClick = {
                    send(TaskEvent.Filter(null, null))
                    send(TaskEvent.Search(""))
                    close()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag(TestTags.TASK_FILTER_RESET),
            ) { Text("Atur ulang") }
        }
    }
}
