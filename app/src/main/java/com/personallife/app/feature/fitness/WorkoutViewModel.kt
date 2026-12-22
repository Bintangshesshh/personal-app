package com.personallife.app.feature.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.fitness.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class WorkoutUiState(
    val day: Long = LocalDate.now().toEpochDay(),
    val history: List<WorkoutWithExercises> = emptyList(),
    val busy: Boolean = false,
    val error: String? = null,
    val savedVersion: Long = 0,
)

@HiltViewModel
class WorkoutViewModel @Inject constructor(private val repository: WorkoutRepository) : ViewModel() {
    private data class WriteState(val busy: Boolean = false, val error: String? = null, val savedVersion: Long = 0)
    private val writes = MutableStateFlow(WriteState())
    private val day = flow { while (true) { emit(LocalDate.now().toEpochDay()); delay(5_000) } }.distinctUntilChanged()
    val state = combine(repository.history(), day, writes) { history, day, writing ->
        WorkoutUiState(day, history, writing.busy, writing.error, writing.savedVersion)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutUiState())

    fun save(session: WorkoutSession, exercises: List<WorkoutExercise>) = write {
        repository.save(session, exercises)
        writes.update { it.copy(savedVersion = it.savedVersion + 1) }
    }
    fun delete(id: Long) = write { repository.delete(id) }

    private fun write(operation: suspend () -> Unit) {
        val before = writes.value
        if (before.busy || !writes.compareAndSet(before, before.copy(busy = true, error = null))) return
        viewModelScope.launch {
            try { operation() } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { writes.update { it.copy(error = "Latihan gagal disimpan. Coba lagi.") } }
            finally { writes.update { it.copy(busy = false) } }
        }
    }
}
