package com.personallife.app.feature.journal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.designsystem.LargeTitleScaffold
import com.personallife.app.core.designsystem.Spacing
import com.personallife.app.core.ui.Destination
import com.personallife.app.core.ui.TestTags
import kotlinx.coroutines.launch

private val tagNames = listOf("Pribadi", "Ide", "Kerja", "Mood")

@Composable
fun EditorScreen(
    id: Long,
    back: () -> Unit,
    model: EditorViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var showTags by remember { mutableStateOf(false) }
    val leave: () -> Unit = {
        scope.launch {
            model.flush()
            back()
        }
    }
    BackHandler(onBack = leave)

    LaunchedEffect(state.deleted) {
        if (state.deleted) back()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) model.onEvent(EditorEvent.Flush)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LargeTitleScaffold(
        title = Destination.NOTE.title,
        testTag = TestTags.link(Destination.NOTE) + "_screen",
        action = {
            TextButton(leave, Modifier.testTag(TestTags.EDITOR_BACK)) { Text("Jurnal") }
        },
    ) {
        Column(
            Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        ) {
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.unit),
            ) {
                FilterChip(
                    selected = state.note.pinned,
                    onClick = { model.onEvent(EditorEvent.Pin(!state.note.pinned)) },
                    label = { Text(if (state.note.pinned) "Disematkan" else "Sematkan") },
                    modifier = Modifier.testTag(TestTags.EDITOR_PIN),
                )
                OutlinedButton(
                    onClick = { showTags = true },
                    modifier = Modifier.testTag(TestTags.EDITOR_TAG),
                ) {
                    Text(state.tags.firstOrNull { it.id == state.note.tagId }?.name ?: "Tanpa tag")
                }
            }
            OutlinedTextField(
                value = state.note.title,
                onValueChange = { model.onEvent(EditorEvent.Change(state.note.copy(title = it))) },
                modifier = Modifier.fillMaxWidth().testTag(TestTags.EDITOR_TITLE),
                placeholder = { Text("Judul") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            OutlinedTextField(
                value = state.note.body,
                onValueChange = { model.onEvent(EditorEvent.Change(state.note.copy(body = it))) },
                modifier = Modifier.fillMaxWidth().weight(1f).testTag(TestTags.EDITOR_BODY),
                placeholder = { Text("Tulis catatan") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            if (state.note.id != 0L) {
                TextButton(
                    { model.onEvent(EditorEvent.Delete) },
                    Modifier.fillMaxWidth().testTag(TestTags.EDITOR_DELETE),
                ) {
                    Text("Hapus catatan", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showTags) {
        AlertDialog(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { showTags = false },
            title = { Text("Pilih tag") },
            text = {
                Column {
                    tagNames.forEach { name ->
                        val selected = state.note.tagId != null && state.tags.firstOrNull {
                            it.name.equals(name, ignoreCase = true)
                        }?.id == state.note.tagId
                        TextButton(
                            {
                                showTags = false
                                model.onEvent(EditorEvent.Tag(name))
                            },
                            Modifier.fillMaxWidth().testTag(TestTags.editorTag(name)),
                        ) {
                            Text(name + if (selected) " ✓" else "")
                        }
                    }
                }
            },
            confirmButton = {},
        )
    }

    if (state.confirmDelete) {
        AlertDialog(
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            onDismissRequest = { model.onEvent(EditorEvent.CancelDelete) },
            title = { Text("Hapus catatan?") },
            text = { Text("Catatan yang dihapus tidak bisa dikembalikan.") },
            confirmButton = {
                TextButton(
                    { model.onEvent(EditorEvent.ConfirmDelete) },
                    Modifier.testTag(TestTags.EDITOR_CONFIRM),
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    { model.onEvent(EditorEvent.CancelDelete) },
                    Modifier.testTag(TestTags.EDITOR_CANCEL),
                ) { Text("Batal") }
            },
        )
    }
}
