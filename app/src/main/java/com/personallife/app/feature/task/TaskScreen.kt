package com.personallife.app.feature.task

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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

internal val categories = listOf("Pribadi", "Kerja", "Belajar", "Kesehatan")
internal val priorities = listOf("Tinggi", "Sedang", "Rendah")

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
            Row(Modifier.fillMaxWidth().testTag(tag).clickable { open = true }.heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                Text(options[selected] + " ⌄", color = MaterialTheme.colorScheme.secondary)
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
internal fun RowScope.TaskRow(task: Task, today: Long, compact: Boolean, send: (TaskEvent) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val late = !task.completed && task.dueDay < today
    val deadline = if (late) "Terlambat" else dayLabel(task.dueDay, today)
    val time = clock(task.minute)
    val deadlineColor = if (!task.completed && task.dueDay <= today) colors.error else colors.onSurfaceVariant
    RoundCheckbox(task.completed, task.title, if (compact) TestTags.homeTaskCheck(task.id) else TestTags.taskCheck(task.id)) {
        send(TaskEvent.Toggle(task.id, it))
    }
    Row(Modifier.weight(1f).testTag(TestTags.taskRow(compact, task.id))
        .clickable { send(TaskEvent.Edit(task)) }.heightIn(min = if (compact) 48.dp else 64.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f)) {
            Text(task.title, maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis,
                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                color = if (task.completed) colors.onSurfaceVariant else colors.onSurface)
            if (!compact) Text("$deadline · $time" + if (task.recurrence != Recurrence.NONE) " ↻" else "",
                style = MaterialTheme.typography.bodySmall, color = deadlineColor)
        }
        if (compact) {
            Text(if (late || task.dueDay > today + 1) deadline else "$deadline $time",
                color = deadlineColor, style = MaterialTheme.typography.bodySmall)
        } else {
            val tone = when (task.priority) {
                Priority.HIGH -> colors.error
                Priority.MEDIUM -> colors.secondary
                Priority.LOW -> lifeColors.success
            }
            Text(priorities[task.priority.ordinal], color = tone, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.background(tone.copy(alpha = .1f), MaterialTheme.shapes.small)
                    .padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

@Composable
fun TaskScreen(state: TaskUiState, send: (TaskEvent) -> Unit) {
    val add = { send(TaskEvent.Edit(null)) }
    LargeTitleScaffold("Task", TestTags.screen(Tab.TASK), action = {
        TextButton(add, Modifier.testTag(TestTags.TASK_ADD)) { Text("+", style = MaterialTheme.typography.headlineLarge) }
    }) {
        SegmentedControl(
            TaskGroup.entries.map { Segment(it.label, TestTags.taskGroup(it.ordinal)) },
            state.group.ordinal, TestTags.task("tabs"),
        ) { send(TaskEvent.Group(TaskGroup.entries[it])) }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
            Choice("Kategori", TestTags.task("filter_category"), listOf("Semua") + categories,
                (state.category?.ordinal ?: -1) + 1, true) {
                send(TaskEvent.Filter(Category.entries.getOrNull(it - 1), state.priority))
            }
            Choice("Prioritas", TestTags.task("filter_priority"), listOf("Semua") + priorities,
                (state.priority?.ordinal ?: -1) + 1, true) {
                send(TaskEvent.Filter(state.category, Priority.entries.getOrNull(it - 1)))
            }
        }
        if (state.editor == null) state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val groups = state.visible.groupBy { it.dueDay }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            if (groups.isEmpty()) item { AppCard { EmptyState("Tidak ada tugas 🎉", TestTags.task("empty")) } }
            groups.forEach { (day, tasks) ->
                item(day) {
                    Text(dayLabel(day, state.today).uppercase(indonesian),
                        Modifier.padding(start = Spacing.gap, bottom = Spacing.unit),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    InsetGroupedList(tasks, { it.id }, TestTags.task("list_$day"), "Tidak ada tugas 🎉") {
                        TaskRow(it, state.today, false, send)
                    }
                }
            }
            item { TextButton(add, Modifier.testTag(TestTags.task("add_bottom"))) { Text("+  Tambah tugas") } }
        }
    }
}
