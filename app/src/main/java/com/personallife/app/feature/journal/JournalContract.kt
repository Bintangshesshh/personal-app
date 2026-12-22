package com.personallife.app.feature.journal

import com.personallife.app.core.data.journal.*

data class JournalUiState(
    val notes: List<Note> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val filter: Long? = null,
    val query: String = "",
    val error: String? = null,
    val previews: Map<Long, Attachment> = emptyMap(),
)

sealed interface JournalEvent {
    data class Search(val query: String) : JournalEvent
    data class Filter(val tagId: Long?) : JournalEvent
    data class Open(val id: Long?) : JournalEvent
}

data class EditorUiState(
    val note: Note,
    val loading: Boolean = false,
    val attachments: List<Attachment> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val saving: Boolean = false,
    val confirmDelete: Boolean = false,
    val deleted: Boolean = false,
    val error: String? = null,
)

sealed interface EditorEvent {
    data class Change(val note: Note) : EditorEvent
    data class Attach(val uri: String) : EditorEvent
    data class Pin(val pinned: Boolean) : EditorEvent
    data class Tag(val name: String) : EditorEvent
    data object Delete : EditorEvent
    data object ConfirmDelete : EditorEvent
    data object CancelDelete : EditorEvent
    data object Flush : EditorEvent
}
