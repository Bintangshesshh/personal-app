package com.personallife.app.feature.journal

import com.personallife.app.core.data.journal.*

data class JournalUiState(
    val notes: List<Note> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val filter: Long? = null,
    val query: String = "",
    val mood: MoodEntry? = null,
    val error: String? = null,
)

sealed interface JournalEvent {
    data class Search(val query: String) : JournalEvent
    data class Filter(val tagId: Long?) : JournalEvent
    data class Mood(val level: Int) : JournalEvent
    data class Open(val id: Long?) : JournalEvent
}

data class EditorUiState(
    val note: Note,
    val attachments: List<Attachment> = emptyList(),
    val saving: Boolean = false,
    val error: String? = null,
)

sealed interface EditorEvent {
    data class Change(val note: Note) : EditorEvent
    data class Attach(val uri: String) : EditorEvent
    data object Flush : EditorEvent
}
