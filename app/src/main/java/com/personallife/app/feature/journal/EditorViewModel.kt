package com.personallife.app.feature.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val notes: NoteRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val noteId: Long = savedStateHandle.get<Long>("id") ?: 0L
    private val ui = MutableStateFlow(
        EditorUiState(note = Note(title = "", body = "", updatedAt = System.currentTimeMillis())),
    )
    val state: StateFlow<EditorUiState> = ui.asStateFlow()

    private val writer = Mutex()
    private var pending: Note? = null
    private var pendingRevision = 0L
    private var savedRevision = 0L
    private var debounceJob: Job? = null

    init {
        viewModelScope.launch {
            if (noteId != 0L) {
                val found = notes.find(noteId)
                if (found != null && pending == null) ui.value = EditorUiState(note = found)
            }
        }
    }

    fun onEvent(event: EditorEvent) {
        when (event) {
            is EditorEvent.Change -> {
                pending = event.note
                pendingRevision += 1
                ui.update { it.copy(note = event.note, error = null) }
                debounceJob?.cancel()
                debounceJob = viewModelScope.launch {
                    delay(DEBOUNCE_MS)
                    writePending()
                }
            }
            EditorEvent.Flush -> {
                debounceJob?.cancel()
                debounceJob = null
                viewModelScope.launch { writePending() }
            }
            is EditorEvent.Attach -> Unit
        }
    }

    /** Flushes the current draft and suspends until the write has finished. */
    suspend fun flush() {
        debounceJob?.cancel()
        debounceJob = null
        writePending()
    }

    private suspend fun writePending() = writer.withLock {
        val draft = pending ?: return@withLock
        val revision = pendingRevision
        if (revision <= savedRevision) return@withLock
        if (draft.title.isBlank() && draft.body.isBlank()) {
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
