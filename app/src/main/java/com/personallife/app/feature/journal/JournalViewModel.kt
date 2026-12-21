package com.personallife.app.feature.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.journal.MoodEntry
import com.personallife.app.core.data.journal.MoodRepository
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps the DAO order: pinned first, then updatedAt and id descending. */
internal fun visibleNotes(
    notes: List<Note>,
    tagNames: Map<Long, String>,
    query: String,
    tagId: Long?,
): List<Note> = notes.filter { note ->
    (tagId == null || note.tagId == tagId) && matches(note, tagNames[note.tagId].orEmpty(), query)
}

internal fun notePreview(note: Note): String =
    RichText.plainText(note.body).ifBlank { if (note.title.isBlank()) "Foto" else "" }

internal fun matches(note: Note, tagName: String, query: String): Boolean {
    val text = query.trim()
    if (text.isEmpty()) return true
    return note.title.contains(text, ignoreCase = true) ||
        RichText.plainText(note.body).contains(text, ignoreCase = true) ||
        tagName.contains(text, ignoreCase = true)
}

internal fun localDays(now: () -> ZonedDateTime = { ZonedDateTime.now() }) = flow {
    while (true) {
        val time = now()
        val date = time.toLocalDate()
        emit(date.toEpochDay())
        val midnight = date.plusDays(1).atStartOfDay(time.zone)
        // Recheck the zone while the journal stays open.
        delay(Duration.between(time, midnight).toMillis().coerceIn(1L, 60_000L))
    }
}.distinctUntilChanged()

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MoodViewModel @Inject constructor(private val moods: MoodRepository) : ViewModel() {
    private val writer = Mutex()
    private val writeError = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = writeError
    val state = localDays().flatMapLatest(moods::observe)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onEvent(event: JournalEvent.Mood) {
        if (event.level !in 1..5) return
        val day = ZonedDateTime.now().toLocalDate().toEpochDay()
        val entry = MoodEntry(day, event.level)
        val clear = state.value == entry
        viewModelScope.launch {
            writer.withLock {
                try {
                    if (clear) moods.clear(day) else moods.save(entry)
                    writeError.value = null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    writeError.value = "Mood gagal disimpan. Coba lagi."
                }
            }
        }
    }
}

@HiltViewModel
class JournalViewModel @Inject constructor(private val notes: NoteRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow<Long?>(null)

    val state: StateFlow<JournalUiState> =
        combine(notes.observe(), notes.tags(), query, filter) { list, tags, text, tagId ->
            JournalUiState(
                notes = visibleNotes(list, tags.associate { it.id to it.name }, text, tagId),
                tags = tags,
                filter = tagId,
                query = text,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JournalUiState())

    fun onEvent(event: JournalEvent) {
        when (event) {
            is JournalEvent.Search -> query.value = event.query.take(100)
            is JournalEvent.Filter -> filter.value = event.tagId
            else -> Unit
        }
    }
}
