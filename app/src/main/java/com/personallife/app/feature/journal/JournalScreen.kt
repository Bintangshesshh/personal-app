@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.personallife.app.feature.journal

import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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

private fun highlighted(value: String, query: String, color: androidx.compose.ui.graphics.Color) =
    androidx.compose.ui.text.buildAnnotatedString {
        append(value)
        if (query.isNotBlank()) Regex(Regex.escape(query.trim()), RegexOption.IGNORE_CASE).findAll(value).forEach {
            addStyle(androidx.compose.ui.text.SpanStyle(background = color), it.range.first, it.range.last + 1)
        }
    }

@Composable
private fun NoteCard(query: String, note: Note, tagName: String?, attachment: Attachment?, store: PhotoStore, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AppCard(testTag = TestTags.journalRow(note.id), onClick = open, padding = PaddingValues(Spacing.margin)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.half)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (note.pinned) {
                        SymbolIcon(Symbol.PUSH_PIN, description = "Disematkan", filled = true, size = Spacing.iconSmall)
                        Spacer(Modifier.width(Spacing.half))
                    }
                    Text(highlighted(note.title.ifBlank { "Tanpa judul" }, query, colors.primaryContainer), Modifier.weight(1f), maxLines = 2,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                }
                Text(highlighted(notePreview(note).ifBlank { "Catatan kosong" }, query, colors.primaryContainer), maxLines = 2, overflow = TextOverflow.Ellipsis,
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
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.unit)) {
        SearchPill(query, "Cari catatan", TestTags.JOURNAL_SEARCH, TestTags.JOURNAL_SEARCH_CLEAR, Modifier.weight(1f), onQuery)
        RoundIconButton(Symbol.TUNE, "Filter tag", TestTags.JOURNAL_FILTER, onClick = onFilter)
    }
}

private fun orderedTags(tags: List<Tag>): List<Tag> = tags.sortedWith(compareBy<Tag> {
    initialJournalTags.indexOfFirst { name -> name.equals(it.name, true) }.let { index -> if (index < 0) Int.MAX_VALUE else index }
}.thenBy { it.name.lowercase() })

@Composable
private fun TagChips(tags: List<Tag>, selected: Long?, onTag: (Long?) -> Unit) {
    ChipGroup {
        LifeChip("Semua", selected == null, TestTags.JOURNAL_TAG_ALL) { onTag(null) }
        orderedTags(tags).forEach { tag -> LifeChip(tag.name, selected == tag.id, TestTags.journalTag(tag.id, tag.name)) { onTag(tag.id) } }
    }
}

@Composable
fun JournalScreen(pillars: com.personallife.app.feature.focus.PillarViewModel, timer: () -> Unit, model: JournalViewModel = hiltViewModel(), openNote: (Long) -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    var templates by remember { mutableStateOf(false) }
    val view = androidx.compose.ui.platform.LocalView.current
    if (templates) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        var opening by remember { mutableStateOf(false) }
        FormSheet("Template Cepat", { templates = false }, sheet) {
            templateTitles.forEachIndexed { index, name ->
                AppCard(testTag = "journal_template_$index", onClick = {
                    if (!opening) {
                        opening = true
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                        scope.launch {
                            try {
                                sheet.hide()
                                templates = false
                                openNote(-index.toLong())
                            } finally { opening = false }
                        }
                    }
                },
                    padding = PaddingValues(Spacing.margin)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                        Box(Modifier.size(38.dp).background(lifePalette.action, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
                            SymbolIcon(listOf(Symbol.EDIT_SQUARE, Symbol.SUNNY, Symbol.CALENDAR_MONTH, Symbol.AUTO_STORIES)[index],
                                tint = lifePalette.onAction, size = Spacing.iconSmall)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(if (index == 1) "TIL, Today I Learned" else name, style = MaterialTheme.typography.titleMedium)
                            Text(listOf("Tulis dengan caramu sendiri", "Topik, solusi, dan tindak lanjut",
                                "Ilmu baru, distraksi, dan prioritas", "Bab, ide utama, dan penerapan")[index],
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SymbolIcon(Symbol.CHEVRON_RIGHT)
                    }
                }
            }
        }
    }
    val names = state.tags.associate { it.id to it.name }
    var showFilter by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Long?>(null) }
    val (pinned, recent) = state.notes.partition { it.pinned }
    LargeTitleScaffold(Tab.JOURNAL.label, TestTags.screen(Tab.JOURNAL), action = {
        if (state.notes.isNotEmpty() || state.filter != null || state.query.isNotBlank()) RoundIconButton(Symbol.EDIT_SQUARE, "Catatan baru", TestTags.JOURNAL_NEW, primary = true) { templates = true }
    }) {
        var text by remember(model) { mutableStateOf(model.searchText) }
        if (state.notes.isNotEmpty() || text.isNotEmpty() || state.query.isNotEmpty() || state.filter != null) {
            SearchField(text, { text = it.take(100); model.onEvent(JournalEvent.Search(text)) }) { selected = state.filter; showFilter = true }
            TagChips(state.tags, state.filter) { model.onEvent(JournalEvent.Filter(it)) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxSize().testTag(TestTags.JOURNAL_LIST), verticalArrangement = Arrangement.spacedBy(Spacing.gap),
                contentPadding = PaddingValues(bottom = Spacing.action + Spacing.margin)) {
                if (state.query.isBlank() && state.filter == null) item { ReadingTracker(pillars, timer) }
                if (state.notes.isEmpty()) item {
                    AppCard(padding = PaddingValues(Spacing.margin)) {
                        val empty = state.query.isBlank() && state.filter == null
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            EmptyState(if (empty) "Belum ada catatan" else "Catatan tidak ditemukan", TestTags.JOURNAL_EMPTY)
                            if (empty) {
                                TextButton({ templates = true }, Modifier.testTag(TestTags.JOURNAL_NEW)) { Text("Tulis catatan", Modifier.testTag("journal_create_empty")) }
                            }
                        }
                    }
                }
                if (state.query.isNotBlank() && state.notes.isNotEmpty()) item { Text("Hasil pencarian", style = MaterialTheme.typography.titleLarge) }
                if (pinned.isNotEmpty()) {
                    if (state.query.isBlank()) item { Text("Disematkan", Modifier.testTag(TestTags.JOURNAL_PINNED), style = MaterialTheme.typography.titleLarge) }
                    items(pinned, key = { it.id }) { note -> NoteCard(state.query, note, names[note.tagId], state.previews[note.id], model.photos) { openNote(note.id) } }
                }
                if (recent.isNotEmpty()) {
                    if (state.query.isBlank()) item { Text("Terbaru", style = MaterialTheme.typography.titleLarge) }
                    items(recent, key = { it.id }) { note -> NoteCard(state.query, note, names[note.tagId], state.previews[note.id], model.photos) { openNote(note.id) } }
                }
            }
        }
    }
    if (showFilter) FormSheet("Filter tag", { showFilter = false }) {
        AppCard {
            val options = listOf(null to "Semua") + orderedTags(state.tags).map { it.id to it.name }
            options.forEachIndexed { index, (id, label) ->
                Row(Modifier.fillMaxWidth().heightIn(min = Spacing.action).testTag("journal_filter_tag_$index")
                    .clickable { selected = id }, verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(Spacing.unit))
                    RadioButton(selected == id, null)
                }
                if (index < options.lastIndex) HorizontalDivider()
            }
        }
        LifeCta("Terapkan", TestTags.JOURNAL_FILTER_APPLY) {
            model.onEvent(JournalEvent.Filter(selected))
            showFilter = false
        }
    }
}
