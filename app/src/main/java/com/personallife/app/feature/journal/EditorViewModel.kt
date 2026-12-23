package com.personallife.app.feature.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.journal.Attachment
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.NoteRepository
import com.personallife.app.core.data.journal.Tag
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val notes: NoteRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val noteId: Long = (savedStateHandle.get<Long>("id") ?: 0L).coerceAtLeast(0)
    private val ui = MutableStateFlow(
        EditorUiState(note = Note(title = "", body = "", updatedAt = System.currentTimeMillis()), loading = noteId != 0L),
    )
    val state: StateFlow<EditorUiState> = ui.asStateFlow()
    @Inject lateinit var photos: PhotoStore

    private val writer = Mutex()
    private var tagJob: Job? = null
    private var pending: Note? = null
    private var pendingRevision = 0L
    private var savedRevision = 0L
    private var debounceJob: Job? = null

    init {
        viewModelScope.launch {
            var observer: Job? = null
            state.map { it.note.id }.distinctUntilChanged().collect { id ->
                observer?.cancel()
                if (id != 0L) observer = viewModelScope.launch {
                    notes.attachments(id).collect { items ->
                        ui.update { it.copy(attachments = items) }
                    }
                }
            }
        }
        viewModelScope.launch {
            notes.tags().collect { tags -> ui.update { it.copy(tags = tags) } }
        }
        viewModelScope.launch {
            if (noteId != 0L) {
                val found = notes.find(noteId)
                if (found != null && pending == null) ui.update { it.copy(note = found, loading = false) }
                else if (found == null) ui.update { it.copy(error = "Catatan tidak ditemukan.") }
            }
        }
    }

    fun onEvent(event: EditorEvent) {
        if (ui.value.loading) return
        when (event) {
            is EditorEvent.Change -> stage(event.note)
            is EditorEvent.Pin -> stage(ui.value.note.copy(pinned = event.pinned))
            is EditorEvent.Tag -> chooseTag(event.name)
            EditorEvent.Delete -> ui.update { it.copy(confirmDelete = true, error = null) }
            EditorEvent.CancelDelete -> ui.update { it.copy(confirmDelete = false) }
            EditorEvent.ConfirmDelete -> {
                ui.update { it.copy(confirmDelete = false) }
                deleteNote()
            }
            EditorEvent.Flush -> { viewModelScope.launch { flush() } }
            is EditorEvent.Attach -> if (event.uri.isNotBlank()) attach(event.uri)
        }
    }

    /** Flushes the current draft and suspends until the write has finished. */
    suspend fun flush() {
        tagJob?.join()
        debounceJob?.cancel()
        debounceJob = null
        writePending()
    }

    private fun stage(note: Note) {
        if (ui.value.deleted) return
        pending = note
        pendingRevision += 1
        ui.update { it.copy(note = note, error = null) }
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            // A new edit may cancel the timer, never an insert already sent to Room.
            debounceJob = null
            writePending()
        }
    }

    private fun chooseTag(raw: String) {
        val name = raw.trim()
        if (name.isEmpty()) return
        tagJob = viewModelScope.launch {
            writer.withLock {
                if (ui.value.deleted) return@withLock
                try {
                    val existing = ui.value.tags.firstOrNull { it.name.equals(name, ignoreCase = true) }
                        ?: notes.tags().first().firstOrNull { it.name.equals(name, ignoreCase = true) }
                    val id = existing?.id ?: notes.saveTag(Tag(name = name))
                    if (ui.value.note.tagId != id) stage(ui.value.note.copy(tagId = id))
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    ui.update { it.copy(error = "Tag gagal disimpan. Coba lagi.") }
                }
            }
        }
    }

    private fun attach(uri: String) = viewModelScope.launch {
        flush()
        writer.withLock {
            if (ui.value.deleted || pending != null) return@withLock
            val draft = ui.value.note
            ui.update { it.copy(saving = true, error = null) }
            // Finish linking the file or undo the insert even when the editor closes.
            withContext(NonCancellable) {
                try {
                    val id = if (draft.id == 0L) notes.save(draft) else draft.id
                    var path: String? = null
                    try {
                        path = photos.copy(uri)
                        notes.attach(Attachment(noteId = id, relativePath = path))
                    } catch (failure: Exception) {
                        try {
                            if (path != null) photos.remove(path)
                        } finally {
                            if (draft.id == 0L) notes.delete(id)
                        }
                        throw failure
                    }
                    pending = pending?.copy(id = id)
                    ui.update { it.copy(note = it.note.copy(id = id), saving = false) }
                } catch (_: Exception) {
                    ui.update { it.copy(saving = false, error = "Foto tidak dapat disimpan. Coba gambar lain.") }
                }
            }
        }
    }

    fun detach(item: Attachment) = viewModelScope.launch {
        flush()
        writer.withLock {
            val note = ui.value.note
            if (ui.value.deleted || item.noteId != note.id || item !in ui.value.attachments) return@withLock
            withContext(NonCancellable) {
                try {
                    if (note.title.isBlank() && note.body.isBlank() && notes.attachments(note.id).first().size == 1) {
                        notes.delete(note.id)
                        pending = pending?.copy(id = 0)
                        ui.update { it.copy(note = it.note.copy(id = 0), attachments = emptyList()) }
                    } else {
                        notes.detach(item.id)
                    }
                    photos.remove(item.relativePath)
                } catch (_: Exception) {
                    ui.update { it.copy(error = "Foto gagal dihapus. Coba lagi.") }
                }
            }
        }
    }

    private fun deleteNote() {
        viewModelScope.launch {
            debounceJob?.cancel()
            debounceJob = null
            writer.withLock {
                val id = ui.value.note.id
                ui.update { it.copy(saving = true, error = null) }
                try {
                    if (id != 0L) withContext(NonCancellable) {
                        val files = notes.attachments(id).first()
                        notes.delete(id)
                        files.forEach { item ->
                            runCatching { photos.remove(item.relativePath) }
                                .onFailure { android.util.Log.w("Journal", "Gagal membersihkan foto") }
                        }
                    }
                    pending = null
                    savedRevision = pendingRevision
                    ui.update { it.copy(saving = false, deleted = true) }
                } catch (error: CancellationException) {
                    ui.update { it.copy(saving = false) }
                    throw error
                } catch (error: Exception) {
                    ui.update { it.copy(saving = false, error = "Catatan gagal dihapus. Coba lagi.") }
                }
            }
        }
    }

    private suspend fun writePending() = writer.withLock {
        if (ui.value.deleted) return@withLock
        val draft = pending ?: return@withLock
        val revision = pendingRevision
        if (revision <= savedRevision) return@withLock
        if (ui.value.attachments.isEmpty() && draft.title.isBlank() && RichText.plainText(draft.body).isBlank() &&
            RichText.decode(draft.body).blocks.none { it.checklist }
        ) {
            savedRevision = revision
            if (pendingRevision == revision) pending = null
            return@withLock
        }
        ui.update { it.copy(saving = true, error = null) }
        try {
            val stamped = draft.copy(updatedAt = System.currentTimeMillis())
            val savedId = notes.save(stamped)
            val id = if (stamped.id == 0L) savedId else stamped.id
            savedRevision = revision
            if (pendingRevision == revision) {
                pending = null
            } else {
                pending = pending?.let { if (it.id == 0L) it.copy(id = id) else it }
            }
            ui.update { current ->
                current.copy(
                    saving = false,
                    error = null,
                    note = if (current.note.id == 0L) current.note.copy(id = id) else current.note,
                )
            }
        } catch (error: CancellationException) {
            ui.update { it.copy(saving = false) }
            throw error
        } catch (error: Exception) {
            ui.update { it.copy(saving = false, error = "Perubahan gagal disimpan. Coba lagi.") }
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 400L
    }
}
