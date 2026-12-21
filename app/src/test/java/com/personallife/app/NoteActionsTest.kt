package com.personallife.app

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.journal.Attachment
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.NoteRepository
import com.personallife.app.core.data.journal.Tag
import com.personallife.app.feature.journal.EditorEvent
import com.personallife.app.feature.journal.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoteActionsTest {
    private class FakeNoteRepository(
        initialNotes: List<Note> = emptyList(),
        initialTags: List<Tag> = emptyList(),
    ) : NoteRepository {
        val notes = MutableStateFlow(initialNotes)
        val tags = MutableStateFlow(initialTags)
        val saves = mutableListOf<Note>()
        val tagSaves = mutableListOf<Tag>()
        private var nextNoteId = (initialNotes.maxOfOrNull { it.id } ?: 0L) + 1
        private var nextTagId = (initialTags.maxOfOrNull { it.id } ?: 0L) + 1

        override fun observe(): Flow<List<Note>> = notes.map { list ->
            list.sortedWith(
                compareByDescending<Note> { it.pinned }
                    .thenByDescending { it.updatedAt }
                    .thenByDescending { it.id },
            )
        }

        override suspend fun find(id: Long): Note? = notes.value.find { it.id == id }
        override suspend fun save(note: Note): Long {
            val id = if (note.id == 0L) nextNoteId++ else note.id
            val saved = note.copy(id = id)
            saves += saved
            notes.value = notes.value.filterNot { it.id == id } + saved
            return id
        }
        override suspend fun delete(id: Long) { notes.value = notes.value.filterNot { it.id == id } }
        override fun tags(): Flow<List<Tag>> = tags
        override suspend fun saveTag(tag: Tag): Long {
            val id = if (tag.id == 0L) nextTagId++ else tag.id
            val saved = tag.copy(id = id)
            tagSaves += saved
            tags.value = tags.value.filterNot { it.id == id || it.name.equals(tag.name, true) } + saved
            return id
        }
        override suspend fun deleteTag(id: Long) { tags.value = tags.value.filterNot { it.id == id } }
        override fun attachments(noteId: Long): Flow<List<Attachment>> =
            MutableStateFlow(emptyList<Attachment>()).map { list -> list.filter { it.noteId == noteId } }
        override suspend fun attach(attachment: Attachment): Long = attachment.id
        override suspend fun detach(id: Long) = Unit
    }

    private fun model(repo: NoteRepository, id: Long = 0L) =
        EditorViewModel(repo, SavedStateHandle(mapOf("id" to id)))

    private fun editorTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun pinAndTagPersistAcrossReopen() = editorTest {
        val repo = FakeNoteRepository()
        val editor = model(repo)
        editor.onEvent(EditorEvent.Change(editor.state.value.note.copy(title = "Ide")))
        editor.onEvent(EditorEvent.Pin(true))
        editor.onEvent(EditorEvent.Tag("Ide"))
        advanceUntilIdle()

        val saved = repo.notes.value.single()
        val tag = repo.tags.value.single()
        assertTrue(saved.pinned)
        assertEquals("Ide", tag.name)
        assertEquals(tag.id, saved.tagId)
        assertEquals(1, repo.tagSaves.size)
        editor.viewModelScope.cancel()

        val reopened = model(repo, saved.id)
        runCurrent()
        assertTrue(reopened.state.value.note.pinned)
        assertEquals(tag.id, reopened.state.value.note.tagId)
        reopened.viewModelScope.cancel()
    }

    @Test fun leavingImmediatelyWaitsForTagAndSavesOnce() = editorTest {
        val repo = FakeNoteRepository()
        val editor = model(repo)
        editor.onEvent(EditorEvent.Change(editor.state.value.note.copy(title = "Ide")))
        editor.onEvent(EditorEvent.Tag("Ide"))
        editor.flush()
        assertEquals(repo.tags.value.single().id, repo.saves.single().tagId)
        editor.viewModelScope.cancel()
    }

    @Test fun existingTagIsReusedWithoutDuplication() = editorTest {
        val repo = FakeNoteRepository(initialTags = listOf(Tag(5, "Ide")))
        val editor = model(repo)
        editor.onEvent(EditorEvent.Change(editor.state.value.note.copy(title = "Catatan")))
        editor.onEvent(EditorEvent.Tag("Ide"))
        advanceUntilIdle()
        assertEquals(5L, repo.notes.value.single().tagId)
        assertTrue(repo.tagSaves.isEmpty())

        editor.onEvent(EditorEvent.Tag("Ide"))
        advanceUntilIdle()
        assertTrue(repo.tagSaves.isEmpty())
        assertEquals(1, repo.tags.value.size)
        assertEquals(1, repo.notes.value.size)
        editor.viewModelScope.cancel()
    }

    @Test fun cancelDeleteKeepsNoteAndConfirmDeletesIt() = editorTest {
        val repo = FakeNoteRepository(listOf(Note(7, "Lama", "Isi", 1)))
        val editor = model(repo, 7)
        runCurrent()
        editor.onEvent(EditorEvent.Change(editor.state.value.note.copy(title = "Baru")))
        editor.onEvent(EditorEvent.Delete)
        assertTrue(editor.state.value.confirmDelete)
        advanceTimeBy(100)
        editor.onEvent(EditorEvent.CancelDelete)
        assertFalse(editor.state.value.confirmDelete)
        advanceUntilIdle()
        assertEquals("Baru", repo.notes.value.single().title)

        editor.onEvent(EditorEvent.Delete)
        editor.onEvent(EditorEvent.ConfirmDelete)
        advanceUntilIdle()
        assertTrue(editor.state.value.deleted)
        assertTrue(repo.notes.value.isEmpty())
        editor.viewModelScope.cancel()
    }

    @Test fun deleteStopsPendingAutosave() = editorTest {
        val repo = FakeNoteRepository(listOf(Note(7, "Lama", "Isi", 1)))
        val editor = model(repo, 7)
        runCurrent()
        editor.onEvent(EditorEvent.Change(editor.state.value.note.copy(title = "Belum tersimpan")))
        editor.onEvent(EditorEvent.Delete)
        editor.onEvent(EditorEvent.ConfirmDelete)
        advanceUntilIdle()
        assertTrue(repo.saves.isEmpty())
        assertTrue(repo.notes.value.isEmpty())
        advanceTimeBy(1_000)
        assertTrue(repo.notes.value.isEmpty())
        editor.viewModelScope.cancel()
    }

    @Test fun pinnedNoteAppearsFirstInJournal() = editorTest {
        val repo = FakeNoteRepository(
            listOf(
                Note(1, "Satu", "Isi", 100),
                Note(2, "Dua", "Isi", 200),
            ),
        )
        val editor = model(repo, 1)
        runCurrent()
        editor.onEvent(EditorEvent.Pin(true))
        editor.onEvent(EditorEvent.Flush)
        advanceUntilIdle()

        val ordered = repo.observe().first()
        assertEquals(listOf(1L, 2L), ordered.map { it.id })
        assertTrue(ordered.first().pinned)
        editor.viewModelScope.cancel()
    }
}
