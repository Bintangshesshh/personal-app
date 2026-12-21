package com.personallife.app.feature.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indonesian = Locale.forLanguageTag("id-ID")
private val noteDate = DateTimeFormatter.ofPattern("d MMM", indonesian)

internal fun dateLabel(updatedAt: Long) =
    Instant.ofEpochMilli(updatedAt).atZone(ZoneId.systemDefault()).toLocalDate().format(noteDate)

@Composable
internal fun RowScope.NoteRow(note: Note, tagName: String?, onClick: () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.weight(1f).heightIn(min = 60.dp).clickable(onClick = onClick)
            .padding(vertical = 6.dp).testTag(TestTags.journalRow(note.id)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                note.title.ifBlank { "Tanpa judul" },
                Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            note.body.ifBlank { "Foto" },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.unit),
        ) {
            Text(dateLabel(note.updatedAt), style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
            tagName?.let {
                Text(
                    it,
                    Modifier.background(colors.secondary.copy(alpha = .12f), MaterialTheme.shapes.small)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondary,
                )
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    Surface(
        Modifier.fillMaxWidth().heightIn(min = Spacing.touch),
        color = colors.surface,
        shape = MaterialTheme.shapes.medium,
        shadowElevation = 1.dp,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.gap, vertical = 12.dp)
                .testTag(TestTags.JOURNAL_SEARCH),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text("Cari catatan", color = colors.onSurfaceVariant)
                    inner()
                }
            },
        )
    }
}

@Composable
private fun TagChips(tags: List<com.personallife.app.core.data.journal.Tag>, selected: Long?, onTag: (Long?) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onTag(null) },
            label = { Text("Semua", style = MaterialTheme.typography.bodySmall) },
            modifier = Modifier.testTag(TestTags.JOURNAL_TAG_ALL),
        )
        tags.forEach { tag ->
            FilterChip(
                selected = selected == tag.id,
                onClick = { onTag(tag.id) },
                label = { Text(tag.name, style = MaterialTheme.typography.bodySmall) },
                modifier = Modifier.testTag(TestTags.journalTag(tag.id, tag.name)),
            )
        }
    }
}

private val moods = listOf(
    "😞" to "Sangat sedih", "🙁" to "Sedih", "😐" to "Biasa",
    "🙂" to "Senang", "😄" to "Sangat senang",
)

@Composable
private fun MoodCard(model: MoodViewModel = hiltViewModel()) {
    val entry by model.state.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    AppCard(padding = PaddingValues(Spacing.gap)) {
        Text("Bagaimana perasaanmu hari ini?", style = MaterialTheme.typography.titleMedium)
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            moods.forEachIndexed { index, (icon, label) ->
                val level = index + 1
                val selected = entry?.level == level
                val highlight = if (selected) Modifier.background(colors.surfaceVariant, CircleShape)
                    .border(2.dp, colors.primary, CircleShape) else Modifier
                Box(
                    Modifier.size(48.dp).then(highlight)
                        .testTag(TestTags.journalMood(level, selected))
                        .semantics { contentDescription = label }
                        .selectable(selected, role = Role.RadioButton) {
                            model.onEvent(JournalEvent.Mood(level))
                        },
                    contentAlignment = Alignment.Center,
                ) { Text(icon, fontSize = 28.sp, lineHeight = 34.sp) }
            }
        }
        error?.let { Text(it, color = colors.error) }
    }
}

@Composable
fun JournalScreen(model: JournalViewModel = hiltViewModel(), openNote: (Long) -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val tab = Tab.JOURNAL
    val names = state.tags.associate { it.id to it.name }
    val (pinned, recent) = state.notes.partition { it.pinned }
    LargeTitleScaffold(tab.label, TestTags.screen(tab)) {
        SearchField(state.query) { model.onEvent(JournalEvent.Search(it)) }
        TagChips(state.tags, state.filter) { model.onEvent(JournalEvent.Filter(it)) }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.unit),
            ) {
                MoodCard()
                if (state.notes.isEmpty()) {
                    AppCard { EmptyState("Tidak ada catatan yang cocok.", TestTags.JOURNAL_EMPTY) }
                } else {
                    if (pinned.isNotEmpty()) {
                        Text(
                            "Disematkan",
                            Modifier.testTag(TestTags.JOURNAL_PINNED),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        InsetGroupedList(
                            pinned, { it.id }, TestTags.JOURNAL_LIST + "_pinned",
                            "Tidak ada catatan yang cocok.",
                        ) { note -> NoteRow(note, names[note.tagId]) { openNote(note.id) } }
                    }
                    if (recent.isNotEmpty()) {
                        Text(
                            "Terbaru",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        InsetGroupedList(
                            recent, { it.id }, TestTags.JOURNAL_LIST, "Tidak ada catatan yang cocok.",
                        ) { note -> NoteRow(note, names[note.tagId]) { openNote(note.id) } }
                    }
                }
            }
            FloatingActionButton(
                { openNote(0L) },
                Modifier.align(Alignment.BottomEnd)
                    .testTag(TestTags.JOURNAL_NEW)
                    .semantics { contentDescription = "Catatan baru" },
            ) { Text("+") }
        }
    }
}
