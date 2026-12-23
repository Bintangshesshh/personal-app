package com.personallife.app.feature.journal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.data.journal.Attachment
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.Tag
import com.personallife.app.core.data.journal.initialJournalTags
import com.personallife.app.core.designsystem.*
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.ui.TestTags
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val noteDate = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID"))

internal fun dateLabel(updatedAt: Long) =
    Instant.ofEpochMilli(updatedAt).atZone(ZoneId.systemDefault()).toLocalDate().format(noteDate)

@Composable
private fun NoteCard(note: Note, tagName: String?, attachment: Attachment?, store: PhotoStore, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AppCard(testTag = TestTags.journalRow(note.id), onClick = open, padding = PaddingValues(Spacing.margin)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (note.pinned) {
                        SymbolIcon(Symbol.PUSH_PIN, description = "Disematkan", filled = true, size = Spacing.iconSmall)
                        Spacer(Modifier.width(Spacing.half))
                    }
                    Text(note.title.ifBlank { "Tanpa judul" }, Modifier.weight(1f), maxLines = 2,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                }
                Text(notePreview(note).ifBlank { "Catatan kosong" }, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
                    tagName?.let { name ->
                        Text(name, Modifier.background(colors.primaryContainer, MaterialTheme.shapes.small)
                            .padding(horizontal = Spacing.unit, vertical = Spacing.half), style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(dateLabel(note.updatedAt), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                if (note.insightId != null) Text("Sumber: Insight", style = MaterialTheme.typography.labelSmall, color = colors.secondary)
            }
            attachment?.let {
                val bitmap by produceState<android.graphics.Bitmap?>(null, it.relativePath) { value = store.preview(it.relativePath) }
                bitmap?.let { photo -> Image(photo.asImageBitmap(), "Foto catatan", Modifier.size(Spacing.action).clip(MaterialTheme.shapes.medium), contentScale = ContentScale.Crop) }
                    ?: SymbolIcon(Symbol.IMAGE, description = "Lampiran foto")
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, onFilter: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
        Surface(Modifier.weight(1f).heightIn(min = Spacing.touch), color = colors.surface, shape = MaterialTheme.shapes.medium, shadowElevation = 1.dp) {
            Row(Modifier.padding(horizontal = Spacing.unit), verticalAlignment = Alignment.CenterVertically) {
                SymbolIcon(Symbol.SEARCH, tint = colors.onSurfaceVariant)
                BasicTextField(query, onQuery, Modifier.weight(1f).padding(Spacing.gap).testTag(TestTags.JOURNAL_SEARCH), singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface), cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                    decorationBox = { inner -> Box(contentAlignment = Alignment.CenterStart) { if (query.isEmpty()) Text("Cari catatan", color = colors.onSurfaceVariant); inner() } })
                if (query.isNotEmpty()) IconButton({ onQuery("") }, Modifier.testTag(TestTags.JOURNAL_SEARCH_CLEAR)) { SymbolIcon(Symbol.CANCEL, description = "Bersihkan pencarian") }
            }
        }
        RoundIconButton(Symbol.TUNE, "Filter tag", TestTags.JOURNAL_FILTER, onClick = onFilter)
    }
}

private fun orderedTags(tags: List<Tag>): List<Tag> = tags.sortedWith(compareBy<Tag> {
    initialJournalTags.indexOfFirst { name -> name.equals(it.name, true) }.let { index -> if (index < 0) Int.MAX_VALUE else index }
}.thenBy { it.name.lowercase() })

@Composable
private fun TagChips(tags: List<Tag>, selected: Long?, onTag: (Long?) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.half)) {
        LifeChip("Semua", selected == null, TestTags.JOURNAL_TAG_ALL) { onTag(null) }
        orderedTags(tags).forEach { tag -> LifeChip(tag.name, selected == tag.id, TestTags.journalTag(tag.id, tag.name)) { onTag(tag.id) } }
    }
}

@Composable
fun JournalScreen(pillars: com.personallife.app.feature.focus.PillarViewModel, timer: () -> Unit, model: JournalViewModel = hiltViewModel(), openNote: (Long) -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    var templates by remember { mutableStateOf(false) }
    if (templates) FormSheet("Template Cepat", { templates = false }) {
        templateTitles.forEachIndexed { index, name ->
            AppCard(testTag = "journal_template_$index", onClick = { templates = false; openNote(-index.toLong()) },
                padding = PaddingValues(Spacing.margin)) {
                Text(if (index == 1) "TIL · Today I Learned" else name, style = MaterialTheme.typography.titleMedium)
                Text(listOf("Tulis dengan caramu sendiri", "Topik, solusi, dan tindak lanjut",
                    "Ilmu baru, distraksi, dan prioritas", "Bab, ide utama, dan penerapan")[index])
            }
        }
    }
    val names = state.tags.associate { it.id to it.name }
    var showFilter by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Long?>(null) }
    val (pinned, recent) = state.notes.partition { it.pinned }
    LargeTitleScaffold(Tab.JOURNAL.label, TestTags.screen(Tab.JOURNAL)) {
        SearchField(state.query, { model.onEvent(JournalEvent.Search(it)) }) { selected = state.filter; showFilter = true }
        TagChips(state.tags, state.filter) { model.onEvent(JournalEvent.Filter(it)) }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxSize().testTag(TestTags.JOURNAL_LIST), verticalArrangement = Arrangement.spacedBy(Spacing.gap),
                contentPadding = PaddingValues(bottom = Spacing.action + Spacing.margin)) {
                if (state.query.isBlank() && state.filter == null) item { ReadingTracker(pillars, timer) }
                if (state.notes.isEmpty()) item {
                    AppCard { EmptyState(if (state.query.isBlank() && state.filter == null) "Belum ada catatan" else "Catatan tidak ditemukan", TestTags.JOURNAL_EMPTY) }
                }
                if (pinned.isNotEmpty()) {
                    item { Text("Disematkan", Modifier.testTag(TestTags.JOURNAL_PINNED), style = MaterialTheme.typography.titleSmall) }
                    items(pinned, key = { it.id }) { note -> NoteCard(note, names[note.tagId], state.previews[note.id], model.photos) { openNote(note.id) } }
                }
                if (recent.isNotEmpty()) {
                    item { Text("Terbaru", style = MaterialTheme.typography.titleSmall) }
                    items(recent, key = { it.id }) { note -> NoteCard(note, names[note.tagId], state.previews[note.id], model.photos) { openNote(note.id) } }
                }
            }
            FloatingActionButton({ templates = true }, Modifier.align(Alignment.BottomEnd).testTag(TestTags.JOURNAL_NEW)
                .semantics { contentDescription = "Catatan baru" }) { SymbolIcon(Symbol.EDIT_SQUARE) }
        }
    }
    if (showFilter) AlertDialog(modifier = Modifier.semantics { testTagsAsResourceId = true }, onDismissRequest = { showFilter = false },
        title = { Text("Filter tag") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val options = listOf(null to "Semua") + orderedTags(state.tags).map { it.id to it.name }
                options.forEachIndexed { index, (id, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected == id, { selected = id }, Modifier.testTag("journal_filter_tag_$index"))
                        Text(label)
                    }
                }
            }
        }, confirmButton = { TextButton({ model.onEvent(JournalEvent.Filter(selected)); showFilter = false }, Modifier.testTag(TestTags.JOURNAL_FILTER_APPLY)) { Text("Terapkan") } },
        dismissButton = { TextButton({ showFilter = false }) { Text("Batal") } })
}
