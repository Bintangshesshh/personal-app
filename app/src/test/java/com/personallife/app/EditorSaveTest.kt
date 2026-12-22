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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditorSaveTest {
    private class FakeNoteRepository(initialNotes: List<Note> = emptyList()) : NoteRepository {
        val notes = MutableStateFlow(initialNotes)
        val saves = mutableListOf<Note>()
        var failNext = false
        private var nextId = (initialNotes.maxOfOrNull { it.id } ?: 0L) + 1

        override fun observe(): Flow<List<Note>> = notes
        override suspend fun find(id: Long): Note? = notes.value.find { it.id == id }
        override suspend fun save(note: Note): Long {
            if (failNext) {
                failNext = false
                throw IllegalStateException("simulasi gagal simpan")
            }
            val id = if (note.id == 0L) nextId++ else note.id
            val saved = note.copy(id = id)
            saves += saved
            notes.value = notes.value.filterNot { it.id == id } + saved
            return id
        }
        override suspend fun delete(id: Long) { notes.value = notes.value.filterNot { it.id == id } }
        override fun tags(): Flow<List<Tag>> = MutableStateFlow(emptyList())
        override suspend fun saveTag(tag: Tag): Long = tag.id
        override suspend fun deleteTag(id: Long) = Unit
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

    @Test fun rapidTypingDebouncesAndKeepsSingleNote() = editorTest {
        val repo = FakeNoteRepository()
        val model = model(repo)
        val base = model.state.value.note
        model.onEvent(EditorEvent.Change(base.copy(title = "P")))
        model.onEvent(EditorEvent.Change(base.copy(title = "Pa")))
        model.onEvent(EditorEvent.Change(base.copy(title = "Pagi", body = "Jalan")))
        runCurrent()
        assertTrue(repo.saves.isEmpty())

        advanceTimeBy(450)
        runCurrent()
        assertEquals(1, repo.saves.size)
        assertEquals("Pagi", repo.saves.single().title)
        assertEquals("Jalan", repo.saves.single().body)
        assertEquals(1L, model.state.value.note.id)
        assertEquals(1, repo.notes.value.size)

        model.onEvent(EditorEvent.Change(model.state.value.note.copy(body = "Jalan pagi")))
        advanceUntilIdle()
        assertEquals(2, repo.saves.size)
        assertEquals(1L, repo.saves.last().id)
        assertEquals("Jalan pagi", repo.saves.last().body)
        assertEquals(1, repo.notes.value.size)
        model.viewModelScope.cancel()
    }

    @Test fun flushOnExitSavesImmediately() = editorTest {
        val repo = FakeNoteRepository()
        val model = model(repo)
        model.onEvent(EditorEvent.Change(model.state.value.note.copy(title = "Cepat", body = "Isi")))
        model.onEvent(EditorEvent.Flush)
        advanceUntilIdle()
        assertEquals(1, repo.saves.size)
        assertEquals("Cepat", repo.saves.single().title)
        advanceUntilIdle()
        assertEquals(1, repo.saves.size)
        model.viewModelScope.cancel()
    }

    @Test fun failedSaveReportsErrorAndRetriesOnce() = editorTest {
        val repo = FakeNoteRepository()
        val model = model(repo)
        model.onEvent(EditorEvent.Change(model.state.value.note.copy(title = "Gagal dulu")))
        repo.failNext = true
        model.onEvent(EditorEvent.Flush)
        advanceUntilIdle()
        assertTrue(repo.saves.isEmpty())
        assertNotNull(model.state.value.error)
        assertNull(repo.notes.value.firstOrNull())

        model.onEvent(EditorEvent.Flush)
        advanceUntilIdle()
        assertNull(model.state.value.error)
        assertEquals(1, repo.saves.size)
        assertEquals(1, repo.notes.value.size)
        assertEquals("Gagal dulu", repo.notes.value.single().title)
        model.viewModelScope.cancel()
    }

    @Test fun reopenExistingNoteUpdatesWithoutDuplication() = editorTest {
        val repo = FakeNoteRepository(listOf(Note(7, "Lama", "Isi", 1, insightId = 5)))
        val first = model(repo, 7)
        runCurrent()
        assertEquals("Lama", first.state.value.note.title)

        first.onEvent(EditorEvent.Change(first.state.value.note.copy(title = "Baru")))
        first.onEvent(EditorEvent.Flush)
        advanceUntilIdle()
        assertEquals(1, repo.notes.value.size)
        assertEquals(7L, repo.notes.value.single().id)
        assertEquals(5, repo.notes.value.single().insightId)
        first.viewModelScope.cancel()

        val second = model(repo, 7)
        runCurrent()
        assertEquals("Baru", second.state.value.note.title)
        second.onEvent(EditorEvent.Change(second.state.value.note.copy(body = "Isi baru")))
        second.onEvent(EditorEvent.Flush)
        advanceUntilIdle()
        assertEquals(1, repo.notes.value.size)
        assertEquals(7L, repo.notes.value.single().id)
        assertEquals("Isi baru", repo.notes.value.single().body)
        second.viewModelScope.cancel()
    }

    @Test fun emptyDraftIsNotSaved() = editorTest {
        val repo = FakeNoteRepository()
        val model = model(repo)
        model.onEvent(EditorEvent.Change(model.state.value.note.copy(title = " ", body = "")))
        model.onEvent(EditorEvent.Flush)
        advanceUntilIdle()
        assertTrue(repo.saves.isEmpty())
        assertTrue(repo.notes.value.isEmpty())

        model.onEvent(EditorEvent.Change(model.state.value.note.copy(title = "Ada isi")))
        model.onEvent(EditorEvent.Flush)
        advanceUntilIdle()
        assertEquals(1, repo.saves.size)
        assertEquals(1, repo.notes.value.size)
        model.viewModelScope.cancel()
    }
}
