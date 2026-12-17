package com.personallife.app.feature.journal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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

@Composable
fun EditorScreen(
    id: Long,
    back: () -> Unit,
    model: EditorViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val leave: () -> Unit = {
        scope.launch {
            model.flush()
            back()
        }
    }
    BackHandler(onBack = leave)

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
        }
    }
}
