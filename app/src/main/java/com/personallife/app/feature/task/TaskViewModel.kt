package com.personallife.app.feature.task

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.task.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class TaskGroup(val label: String) { TODAY("Hari ini"), FUTURE("Mendatang"), COMPLETED("Selesai") }

data class TaskProgress(val total: Int, val completed: Int) {
    val fraction get() = if (total == 0) 0f else completed.toFloat() / total
    val percent get() = (100 * fraction).roundToInt()
}

/** Every Task has a required dueDay in the V3 form. Filters only affect the displayed list. */
fun taskProgress(tasks: List<Task>, today: Long, group: TaskGroup): TaskProgress {
    val period = tasks.filter { task ->
        when (group) {
            TaskGroup.TODAY -> task.dueDay == today
            TaskGroup.FUTURE -> task.dueDay in (today + 1)..(today + 7)
            TaskGroup.COMPLETED -> true
        }
    }
    return TaskProgress(period.size, period.count { it.completed })
}

data class Draft(
    val title: String = "",
    val day: Long = LocalDate.now().toEpochDay(),
    val minute: Int = 18 * 60,
    val category: Category = Category.AKADEMIK,
    val priority: Priority = Priority.MEDIUM,
    val notes: String = "",
    val recurrence: Recurrence = Recurrence.NONE,
    val reminder: Int? = null,
    val original: Task? = null,
    val isMit: Boolean = false,
    val pillar: Pillar = Pillar.AKADEMIK,
) {
    fun toTask(): Task = Task(
        original?.id ?: 0L, title.trim(), day, minute, category, priority, notes, recurrence,
        original?.completed ?: false, reminder,
        anchorDay = original?.takeIf { it.dueDay == day && it.recurrence == recurrence }?.anchorDay,
        generatedFrom = original?.generatedFrom,
        isMit = isMit,
        pillar = pillar,
        insightId = original?.insightId,
    )
}

data class TaskUiState(
    val tasks: List<Task> = emptyList(),
    val today: Long = LocalDate.now().toEpochDay(),
    val group: TaskGroup = TaskGroup.TODAY,
    val category: Category? = null,
    val priority: Priority? = null,
    val editor: Draft? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val quick: String = "",
    val quickDay: Long? = null,
    val expanded: Boolean = false,
    val search: String = "",
    val mitOnly: Boolean = false,
) {
    val upcoming get() = tasks.filterNot { it.completed }.take(3)
    fun groupFor(t: Task) = when {
        t.completed -> TaskGroup.COMPLETED
        t.dueDay > today -> TaskGroup.FUTURE
        else -> TaskGroup.TODAY
    }
    val progress get() = taskProgress(tasks, today, group)
    val visible get() = tasks.filter { task ->
        val inGroup = when (group) {
            TaskGroup.TODAY -> task.dueDay <= today && (!task.completed || task.dueDay == today)
            TaskGroup.FUTURE -> task.dueDay > today && (!task.completed || task.dueDay <= today + 7)
            TaskGroup.COMPLETED -> task.completed
        }
        inGroup && (category == null || category == task.category) &&
            (priority == null || priority == task.priority) && (!mitOnly || task.isMit) &&
            (task.title.contains(search.trim(), ignoreCase = true) || task.notes.contains(search.trim(), ignoreCase = true))
    }.let { if (group == TaskGroup.COMPLETED) it.asReversed() else it }
}

sealed interface TaskEvent {
    data class Toggle(val id: Long, val done: Boolean) : TaskEvent
    data class Mit(val id: Long, val pinned: Boolean) : TaskEvent
    data class Group(val group: TaskGroup) : TaskEvent
    data class Filter(val category: Category?, val priority: Priority?, val mitOnly: Boolean = false) : TaskEvent
    data class Search(val query: String) : TaskEvent
    data class Edit(val task: Task?) : TaskEvent
    data class Change(val draft: Draft) : TaskEvent
    data class Quick(val text: String) : TaskEvent
    data class Date(val day: Long) : TaskEvent
    data object CancelQuick : TaskEvent
    data object QuickAdd : TaskEvent
    data object Save : TaskEvent
    data object Delete : TaskEvent
    data object Close : TaskEvent
    data object ClearError : TaskEvent
}

@HiltViewModel
class TaskViewModel @Inject constructor(private val repository: TaskRepository) : ViewModel() {
    private val ui = MutableStateFlow(TaskUiState())
    val state = ui.asStateFlow()

    init {
        viewModelScope.launch {
            repository.tasks.collect { tasks -> ui.update { it.copy(tasks = tasks) } }
        }
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                ui.update { it.copy(today = LocalDate.now().toEpochDay()) }
            }
        }
    }

    private fun write(block: suspend () -> Unit) {
        ui.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = if (error is IllegalStateException && error.message == "Buka kembali pengulangan terakhir dahulu")
                    error.message else "Perubahan gagal. Periksa kembali tugas."
                ui.update { it.copy(error = message) }
            } finally {
                ui.update { it.copy(busy = false) }
            }
        }
    }

    fun onEvent(event: TaskEvent) {
        val s = ui.value
        if (s.busy) return
        when (event) {
            is TaskEvent.Group -> ui.value = s.copy(group = event.group)
            is TaskEvent.Filter -> ui.value = s.copy(category = event.category, priority = event.priority, mitOnly = event.mitOnly)
            is TaskEvent.Search -> ui.value = s.copy(search = event.query.take(150))
            is TaskEvent.Toggle -> write { repository.toggle(event.id, event.done) }
            is TaskEvent.Mit -> {
                val task = s.tasks.find { it.id == event.id } ?: return
                write { repository.save(task.copy(isMit = event.pinned)) }
            }
            is TaskEvent.Edit -> {
                val draft = event.task?.let {
                    Draft(it.title, it.dueDay, it.minute, it.category, it.priority, it.notes,
                        it.recurrence, it.reminderMinutes, it, it.isMit, it.pillar)
                } ?: Draft(day = if (s.group == TaskGroup.FUTURE) s.today + 1 else s.today)
                ui.value = s.copy(editor = draft, error = null)
            }
            is TaskEvent.Change -> ui.value = s.copy(editor = event.draft, error = null)
            is TaskEvent.Quick -> ui.value = s.copy(quick = event.text.take(150), expanded = true, error = null)
            is TaskEvent.Date -> ui.value = s.copy(quickDay = event.day)
            TaskEvent.CancelQuick -> ui.value = s.copy(expanded = false, quick = "", quickDay = null, error = null)
            TaskEvent.QuickAdd -> {
                val day = s.quickDay ?: s.today
                if (s.quick.isBlank() || day < s.today) {
                    ui.value = s.copy(expanded = true, error = "Isi judul dan pilih tanggal mulai hari ini.")
                    return
                }
                write {
                    repository.save(Task(title = s.quick.trim(), dueDay = day, minute = 21 * 60,
                        category = Category.AKADEMIK, pillar = Pillar.AKADEMIK))
                    ui.update { it.copy(quick = "", quickDay = null, expanded = false) }
                }
            }
            TaskEvent.Save -> {
                val draft = s.editor ?: return
                if (draft.title.isBlank()) {
                    ui.value = s.copy(error = "Isi judul tugas.")
                    return
                }
                write {
                    val saved = draft.toTask()
                    repository.save(saved)
                    ui.update { it.copy(editor = null, group = it.groupFor(saved), priority = null, category = null,
                        search = "", mitOnly = false) }
                }
            }
            TaskEvent.Delete -> {
                val id = s.editor?.original?.id ?: return
                write {
                    repository.delete(id)
                    ui.update { it.copy(editor = null) }
                }
            }
            TaskEvent.Close -> ui.value = s.copy(editor = null, error = null)
            TaskEvent.ClearError -> ui.value = s.copy(error = null)
        }
    }
}
