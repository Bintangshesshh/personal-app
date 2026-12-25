package com.personallife.app.feature.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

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

@HiltViewModel
class JournalViewModel @Inject constructor(private val notes: NoteRepository) : ViewModel() {
    @Inject lateinit var photos: PhotoStore
    private val query = MutableStateFlow("")
    val searchText get() = query.value
    private val filter = MutableStateFlow<Long?>(null)

    val state: StateFlow<JournalUiState> =
        combine(notes.observe(), notes.tags(), query, filter, notes.attachmentPreviews()) { list, tags, text, tagId, previews ->
            JournalUiState(
                notes = visibleNotes(list, tags.associate { it.id to it.name }, text, tagId),
                tags = tags,
                filter = tagId,
                query = text,
                previews = previews.associateBy { it.noteId },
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
