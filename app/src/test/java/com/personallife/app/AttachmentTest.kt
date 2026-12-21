package com.personallife.app

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.journal.Attachment
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.NoteRepository
import com.personallife.app.core.data.journal.Tag
import com.personallife.app.feature.journal.EditorEvent
import com.personallife.app.feature.journal.EditorViewModel
import com.personallife.app.feature.journal.PhotoStore
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class AttachmentTest {
    @get:Rule val temp = TemporaryFolder()

    private class Repo : NoteRepository {
        var saved: Note? = null
        var failLink = false
        val files = MutableStateFlow(emptyList<Attachment>())
        override fun observe() = flowOf(listOfNotNull(saved))
        override suspend fun find(id: Long) = saved
        override suspend fun save(note: Note): Long {
            saved = note.copy(id = 1)
            return 1
        }
        override suspend fun delete(id: Long) {
            saved = null
            files.value = emptyList()
        }
        override fun tags() = flowOf(emptyList<Tag>())
        override suspend fun saveTag(tag: Tag) = tag.id
        override suspend fun deleteTag(id: Long) = Unit
        override fun attachments(noteId: Long) = files.map { rows -> rows.filter { it.noteId == noteId } }
        override suspend fun attach(attachment: Attachment): Long {
            check(saved?.id == attachment.noteId && !failLink)
            val id = files.value.size + 1L
            files.value += attachment.copy(id = id)
            return id
        }
        override suspend fun detach(id: Long) {
            files.value = files.value.filterNot { it.id == id }
        }
    }

    private val repo = Repo()
    private fun withEditor(test: suspend EditorViewModel.() -> Unit) = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val editor = EditorViewModel(repo, SavedStateHandle())
        editor.photos = PhotoStore(
            temp.root,
            { uri ->
                if (uri == "interrupted") object : InputStream() {
                    override fun read(): Int = throw IOException()
                } else uri.byteInputStream()
            },
            { file -> file.readText() == "image" },
        )
        try {
            editor.test()
        } finally {
            editor.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test fun cancelDoesNotCreateNoteOrFile() = withEditor {
        onEvent(EditorEvent.Attach(""))
        flush()
        assertNull(repo.saved)
        assertNull(state.value.error)
        assertTrue(temp.root.listFiles()!!.isEmpty())
    }

    @Test fun invalidContentInterruptedCopyAndLinkFailureRollBack() = withEditor {
        for (source in listOf("not an image", "interrupted", "image")) {
            repo.failLink = source == "image"
            onEvent(EditorEvent.Attach(source))
            flush()
            assertNotNull(state.value.error)
            assertTrue(temp.root.walk().none { it.isFile })
            assertNull(repo.saved)
            assertTrue(repo.files.value.isEmpty())
        }
    }

    @Test fun photoOnlyDraftUsesPrivatePathsAndDropsLastEmptyNote() = withEditor {
        repeat(2) {
            onEvent(EditorEvent.Attach("image"))
            flush()
        }
        val items = withTimeout(5_000) {
            state.first { it.attachments.size == 2 }.attachments
        }
        assertEquals(2, items.map { it.relativePath }.distinct().size)
        for (item in items) {
            assertEquals(1L, item.noteId)
            val file = File(temp.root, item.relativePath)
            assertTrue(file.exists())
            assertFalse(File(item.relativePath).isAbsolute)
            detach(item).join()
            assertFalse(file.exists())
        }
        assertNull(repo.saved)
        assertEquals(0L, state.value.note.id)
    }

    @Test fun deleteCleansFilesAndFailedAttachKeepsText() = withEditor {
        onEvent(EditorEvent.Change(state.value.note.copy(title = "Judul")))
        onEvent(EditorEvent.Attach("interrupted"))
        flush()
        assertEquals("Judul", repo.saved?.title)
        onEvent(EditorEvent.Attach("image"))
        flush()
        assertTrue(temp.root.walk().any { it.isFile })
        onEvent(EditorEvent.Delete)
        onEvent(EditorEvent.ConfirmDelete)
        flush()
        assertTrue(state.value.deleted)
        assertNull(repo.saved)
        assertTrue(temp.root.walk().none { it.isFile })
    }
}
