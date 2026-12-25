package com.personallife.app.feature.task

import android.Manifest
import com.personallife.app.core.designsystem.*
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.personallife.app.core.data.task.*
import com.personallife.app.core.designsystem.AppCard
import com.personallife.app.core.designsystem.LifeCta
import com.personallife.app.core.designsystem.StickyActionLayout
import com.personallife.app.core.designsystem.LifeSheet
import com.personallife.app.core.designsystem.Spacing
import com.personallife.app.core.ui.TestTags.task

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditor(draft: Draft, state: TaskUiState, send: (TaskEvent) -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val close = { send(TaskEvent.Close) }
    var current by remember { mutableStateOf(draft) }
    val change = { next: Draft -> current = next; send(TaskEvent.Change(next)) }
    var confirm by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, "Notifikasi nonaktif. Aktifkan di pengaturan untuk menerima pengingat.", Toast.LENGTH_LONG).show()
        send(TaskEvent.Save)
    }
    val save = {
        if (draft.title.isNotBlank() && draft.reminder != null && Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else send(TaskEvent.Save)
    }
    LifeSheet(onDismissRequest = close) {
        StickyActionLayout(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(.88f)
                .semantics { testTagsAsResourceId = true }.padding(horizontal = Spacing.margin),
            action = {
                LifeCta(
                    if (current.original == null) "Tambah tugas" else "Simpan perubahan",
                    task("save"), enabled = !state.busy, onClick = save,
                )
            },
        ) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(Spacing.gap),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (current.original == null) "Tambah tugas" else "Detail tugas",
                        Modifier.weight(1f).testTag(task("heading")).pointerInput(focus) { detectTapGestures { focus.clearFocus() } },
                        style = MaterialTheme.typography.titleLarge)
                    SheetClose(close, task("cancel"))
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                    FormInput("Judul", task("title"), current.title, "Nama tugas") { change(current.copy(title = it.take(150))) }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                        Column(Modifier.weight(1f)) {
                            Text("Tenggat", style = MaterialTheme.typography.labelMedium)
                            OutlinedButton({ pickDate(context, current.day, false) { change(current.copy(day = it)) } },
                                Modifier.fillMaxWidth().testTag(task("date")), shape = MaterialTheme.shapes.medium) {
                                Text(java.time.LocalDate.ofEpochDay(current.day).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Jam", style = MaterialTheme.typography.labelMedium)
                            OutlinedButton({ TimePickerDialog(context, { _, hour, min -> change(current.copy(minute = hour*60+min)) },
                                current.minute/60, current.minute%60, true).show() },
                                Modifier.fillMaxWidth().testTag(task("time")), shape = MaterialTheme.shapes.medium) {
                                Text(clock(current.minute), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                        Box(Modifier.weight(1f)) {
                        Choice("Prioritas", task("priority_field"), priorityOptions.map { it.label() }, priorityOptions.indexOf(current.priority)) {
                            change(current.copy(priority = priorityOptions[it]))
                        }
                        }
                        Box(Modifier.weight(1f)) {
                        val categories = categoryOptions(state.tasks, current.category)
                        Choice("Kategori", task("category_field"), categories.map { it.label }, categories.indexOf(current.category)) {
                            val next = categories[it]
                            val pillar = if (current.pillar == defaultPillar(current.category) || current.pillar == Pillar.NONE)
                                defaultPillar(next) else current.pillar
                            change(current.copy(category = next, pillar = pillar))
                        }
                        }
                    }
                    FormInput("Catatan", task("note"), current.notes, "Tambahkan catatan", multiline = true) {
                        change(current.copy(notes = it))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                        Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touch),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Pin MIT", Modifier.weight(1f))
                            Switch(current.isMit, { change(current.copy(isMit = it)) }, Modifier.testTag(task("mit")))
                        }
                        HorizontalDivider()
                        Choice("Ulang", task("repeat"), listOf("Tidak pernah", "Harian", "Mingguan", "Bulanan"), current.recurrence.ordinal) {
                            change(current.copy(recurrence = Recurrence.entries[it]))
                        }
                        val offsets = if (current.reminder == 15 || current.original?.reminderMinutes == 15)
                            listOf(null, 0, 10, 60, 15) else listOf(null, 0, 10, 60)
                        val labels = offsets.map { offset ->
                            when (offset) {
                                null -> "Tidak ada"
                                0 -> "Saat tenggat"
                                60 -> "1 jam sebelumnya"
                                else -> "$offset menit sebelumnya"
                            }
                        }
                        Choice("Pengingat", task("reminder"), labels, offsets.indexOf(current.reminder)) {
                            change(current.copy(reminder = offsets[it]))
                        }
                    }
                    Choice("Pilar", task("pillar"), Pillar.entries.map { it.label }, current.pillar.ordinal) {
                        change(current.copy(pillar = Pillar.entries[it]))
                    }
                    if (current.original != null) {
                        TextButton({ confirm = true }, Modifier.fillMaxWidth().testTag(task("delete"))) {
                            Text("Hapus tugas", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.height(Spacing.margin))
                }
            }
        }
    }
    if (confirm) AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = { confirm = false }, title = { Text("Hapus tugas ini?") },
        confirmButton = {
            TextButton({ confirm = false; send(TaskEvent.Delete) }, Modifier.testTag(task("confirm"))) {
                Text("Hapus", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton({ confirm = false }, Modifier.testTag(task("keep"))) { Text("Batal") } },
    )
}
private fun defaultPillar(category: Category): Pillar = when (category) {
    Category.AKADEMIK, Category.STUDY -> Pillar.AKADEMIK
    Category.CODING -> Pillar.CODING
    Category.BACA -> Pillar.BACA
    Category.HEALTH -> Pillar.OLAHRAGA
    else -> Pillar.NONE
}
