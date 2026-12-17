package com.personallife.app.feature.task

import android.Manifest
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
import androidx.compose.ui.unit.dp
import com.personallife.app.core.data.task.*
import com.personallife.app.core.designsystem.AppCard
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
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().semantics { testTagsAsResourceId = true }.padding(horizontal = Spacing.margin)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(close, Modifier.testTag(task("cancel"))) { Text("Batal") }
                Text(if (draft.original == null) "Tugas baru" else "Detail tugas",
                    Modifier.testTag(task("heading")).pointerInput(focus) { detectTapGestures { focus.clearFocus() } },
                    style = MaterialTheme.typography.titleMedium)
                TextButton(save, Modifier.testTag(task("save")), enabled = !state.busy) { Text("Simpan") }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                OutlinedTextField(current.title, { change(current.copy(title = it.take(150))) },
                    Modifier.fillMaxWidth().testTag(task("title")), label = { Text("Judul tugas") }, singleLine = true)
                AppCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton({
                            pickDate(context, draft.day, false) { change(draft.copy(day = it)) }
                        }, Modifier.testTag(task("date"))) { Text(dayLabel(draft.day, state.today)) }
                        TextButton({
                            TimePickerDialog(context, { _, hour, minute -> change(draft.copy(minute = hour * 60 + minute)) },
                                draft.minute / 60, draft.minute % 60, true).show()
                        }, Modifier.testTag(task("time"))) { Text(clock(draft.minute)) }
                    }
                    HorizontalDivider()
                    Choice("Prioritas", task("priority"), priorities, draft.priority.ordinal) {
                        change(draft.copy(priority = Priority.entries[it]))
                    }
                    Choice("Kategori", task("category"), categories, draft.category.ordinal) {
                        change(draft.copy(category = Category.entries[it]))
                    }
                    Choice("Ulangi", task("repeat"), listOf("Tidak", "Harian", "Mingguan", "Bulanan"), draft.recurrence.ordinal) {
                        change(draft.copy(recurrence = Recurrence.entries[it]))
                    }
                    val offsets = listOf(null, 0, 15, 60)
                    Choice("Pengingat", task("reminder"), listOf("Tidak", "Saat tenggat", "15 menit sebelum", "1 jam sebelum"),
                        offsets.indexOf(draft.reminder)) { change(draft.copy(reminder = offsets[it])) }
                }
                OutlinedTextField(current.notes, { change(current.copy(notes = it)) }, Modifier.fillMaxWidth().testTag(task("notes")),
                    label = { Text("Catatan") }, minLines = 2)
                if (draft.original != null) {
                    TextButton({ confirm = true }, Modifier.fillMaxWidth().testTag(task("delete"))) {
                        Text("Hapus tugas", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(16.dp))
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
