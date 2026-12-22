package com.personallife.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.insight.*
import com.personallife.app.core.data.task.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

fun dailyInsightIndex(day: Long, size: Int): Int = Math.floorMod(day, size.toLong()).toInt()

data class HomeInsightState(
    val library: List<Insight> = emptyList(),
    val selected: Int = 0,
    val states: Map<Int, InsightState> = emptyMap(),
    val assigned: Set<Int> = emptySet(),
    val busy: Boolean = false,
    val message: String? = null,
) {
    val insight get() = library.getOrNull(selected)
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val insights: InsightRepository,
    tasks: TaskRepository,
) : ViewModel() {
    private data class Selection(val day: Long, val index: Int)
    private fun selection(day: Long) = Selection(day, dailyInsightIndex(day, insights.library.size))
    private val selected = MutableStateFlow(selection(LocalDate.now().toEpochDay()))
    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)
    val state = combine(selected, insights.states(), tasks.tasks, busy, message) { selection, states, allTasks, writing, notice ->
        val assigned = allTasks.filter { it.dueDay == selection.day }.mapNotNull { it.insightId }.toSet()
        HomeInsightState(insights.library, selection.index, states.associateBy(InsightState::insightId), assigned, writing, notice)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeInsightState(insights.library, selected.value.index))

    init {
        viewModelScope.launch {
            while (true) {
                val day = LocalDate.now().toEpochDay()
                selected.update { if (it.day == day) it else selection(day) }
                delay(5_000)
            }
        }
        viewModelScope.launch {
            selected.collect { selection ->
                try { insights.markShown(selection.index, selection.day) } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { message.value = "Insight gagal diperbarui." }
            }
        }
    }

    fun turn(step: Int) {
        val day = LocalDate.now().toEpochDay()
        selected.update {
            val current = if (it.day == day) it else selection(day)
            current.copy(index = Math.floorMod(current.index + step, insights.library.size))
        }
    }
    fun toggleFavorite(id: Int) = write { insights.toggleFavorite(id); null }
    fun saveNote(id: Int) = write { insights.saveNote(id); "Insight tersimpan di Jurnal." }
    fun makeTask(id: Int) = write { insights.makeTask(id, LocalDateTime.now()); "Ditambahkan ke Task hari ini." }
    fun clearMessage() { message.value = null }

    private fun write(operation: suspend () -> String?) {
        if (!busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try { message.value = operation() } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message.value = "Insight gagal disimpan. Coba lagi." }
            finally { busy.value = false }
        }
    }
}
