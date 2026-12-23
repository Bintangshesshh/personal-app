package com.personallife.app.feature.fitness

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.fitness.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class TrainingViewModel @Inject constructor(private val repository: LiveRepository) : ViewModel() {
    val session = MutableStateFlow<Training?>(null)
    val loaded = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val saved = MutableStateFlow(false)
    private val lock = Mutex()
    private var since = 0L
    private var checkpointAt = 0L
    private var saving = false

    init {
        write {
            session.value = repository.load()
            loaded.value = true
        }
    }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            lock.withLock {
                try { block() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { error.value = "Sesi belum tersimpan. Coba lagi." }
            }
        }
    }

    fun start(title: String, moves: List<WorkoutExercise>) {
        if (!loaded.value || session.value != null) return
        session.value = Training(title, moves, System.currentTimeMillis())
        checkpoint()
    }

    fun acknowledge() {
        if (saved.value) {
            session.value = null
            saved.value = false
        }
    }

    fun discard() {
        if (saving) return
        session.value = null
        saved.value = false
        error.value = null
        write { repository.discard() }
    }

    private fun checkpoint() {
        val snapshot = session.value ?: return
        checkpointAt = SystemClock.elapsedRealtime()
        if (!snapshot.finished) write { repository.checkpoint(snapshot) }
        else if (!saving && !saved.value && error.value == null) {
            saving = true
            write {
                try {
                    repository.finish(snapshot)
                    saved.value = true
                } finally { saving = false }
            }
        }
    }

    fun resume() {
        since = SystemClock.elapsedRealtime()
        checkpointAt = since
    }

    fun suspendSession() {
        tick()
        since = 0
        checkpoint()
    }

    fun tick() {
        val old = session.value ?: return
        if (since == 0L || old.finished) return
        val now = SystemClock.elapsedRealtime()
        val next = old.tick(now - since)
        since = now
        session.value = next
        if (old.pending != next.pending || now-checkpointAt >= 5000) checkpoint()
    }

    fun change(action: (Training) -> Training) {
        val old = session.value ?: return
        tick()
        val current = session.value ?: return
        if (current.finished || current.pending != old.pending) return
        session.value = action(current)
        checkpoint()
    }

    fun retry() {
        error.value = null
        checkpoint()
    }
}
