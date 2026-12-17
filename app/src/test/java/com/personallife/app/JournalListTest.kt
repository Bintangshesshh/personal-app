package com.personallife.app

import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.journal.*
import com.personallife.app.feature.journal.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalListTest {
    private val tags = listOf(Tag(1, "Kerja"), Tag(2, "Ide"))
    private val tagNames = tags.associate { it.id to it.name }

    // Already ordered like the DAO: pinned first, updatedAt then id descending.
    private val notes = listOf(
        Note(3, "Rencana", "bahasa Kotlin", 300, pinned = true, tagId = 1),
        Note(2, "Catatan", "belajar Compose", 200, tagId = 2),
        Note(1, "", "isi lain", 100, tagId = null),
    )

    @Test fun searchMatchesTitleBodyAndTagIgnoringCase() {
        assertEquals(listOf(3L), visibleNotes(notes, tagNames, "KOTLIN", null).map { it.id })
        assertEquals(listOf(3L), visibleNotes(notes, tagNames, "rencana", null).map { it.id })
        assertEquals(listOf(2L), visibleNotes(notes, tagNames, "compose", null).map { it.id })
        assertEquals(listOf(2L), visibleNotes(notes, tagNames, "ide", null).map { it.id })
        assertEquals(listOf(1L), visibleNotes(notes, tagNames, "lain", null).map { it.id })
        assertTrue(visibleNotes(notes, tagNames, "tidak ada", null).isEmpty())
        assertFalse(matches(notes[1], "Ide", "kerja"))
    }

    @Test fun resetQueryRestoresAllNotesAndOrder() {
        assertEquals(notes, visibleNotes(notes, tagNames, "", null))
        assertEquals(listOf(3L, 2L, 1L), visibleNotes(notes, tagNames, "   ", null).map { it.id })
        assertEquals(listOf(3L), visibleNotes(notes, tagNames, "kotlin", null).map { it.id })
    }

    @Test fun pinnedNoteStaysFirst() {
        assertEquals(listOf(3L, 2L, 1L), visibleNotes(notes, tagNames, "a", null).map { it.id })
        assertEquals(3L, visibleNotes(notes, tagNames, "kotlin", null).single().id)
    }

    @Test fun tagFilterUsesIdAndKeepsNameSearch() {
        assertEquals(listOf(3L), visibleNotes(notes, tagNames, "", 1).map { it.id })
        assertEquals(listOf(2L), visibleNotes(notes, tagNames, "", 2).map { it.id })
        assertEquals(listOf(3L), visibleNotes(notes, tagNames, "rencana", 1).map { it.id })
        assertTrue(visibleNotes(notes, tagNames, "compose", 1).isEmpty())
        assertTrue(visibleNotes(notes, tagNames, "", 99).isEmpty())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun eventsUpdateSearchAndFilter() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repository = FakeNoteRepository(notes, tags)
            val model = JournalViewModel(repository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.state.collect {} }
            assertEquals(listOf(3L, 2L, 1L), model.state.value.notes.map { it.id })

            model.onEvent(JournalEvent.Search("kotlin"))
            assertEquals("kotlin", model.state.value.query)
            assertEquals(listOf(3L), model.state.value.notes.map { it.id })

            model.onEvent(JournalEvent.Search(""))
            assertEquals(listOf(3L, 2L, 1L), model.state.value.notes.map { it.id })

            model.onEvent(JournalEvent.Filter(2))
            assertEquals(2L, model.state.value.filter)
            assertEquals(listOf(2L), model.state.value.notes.map { it.id })
            assertEquals(tags, model.state.value.tags)

            model.onEvent(JournalEvent.Filter(null))
            assertEquals(3, model.state.value.notes.size)
            model.viewModelScope.cancel()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeNoteRepository(initialNotes: List<Note>, initialTags: List<Tag>) : NoteRepository {
        private val notes = MutableStateFlow(initialNotes)
        private val tags = MutableStateFlow(initialTags)
        private val attachments = MutableStateFlow(emptyList<Attachment>())

        override fun observe(): Flow<List<Note>> = notes
        override suspend fun find(id: Long): Note? = notes.value.find { it.id == id }
        override suspend fun save(note: Note): Long {
            notes.value = notes.value.filterNot { it.id == note.id } + note
            return note.id
        }
        override suspend fun delete(id: Long) { notes.value = notes.value.filterNot { it.id == id } }
        override fun tags(): Flow<List<Tag>> = tags
        override suspend fun saveTag(tag: Tag): Long = tag.id
        override suspend fun deleteTag(id: Long) { tags.value = tags.value.filterNot { it.id == id } }
        override fun attachments(noteId: Long): Flow<List<Attachment>> = attachments.map { list -> list.filter { it.noteId == noteId } }
        override suspend fun attach(attachment: Attachment): Long = attachment.id
        override suspend fun detach(id: Long) { attachments.value = attachments.value.filterNot { it.id == id } }
    }
}
