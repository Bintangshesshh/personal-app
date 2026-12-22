package com.personallife.app

import com.personallife.app.core.data.task.*
import com.personallife.app.feature.task.*
import java.time.*
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class TaskTest {
    private val date = LocalDate.of(2026, 1, 31)
    private val task = Task(1, "Belajar", date.toEpochDay(), 600)

    @Test fun monthEndPreservesAnchor() {
        val feb = task.copy(recurrence = Recurrence.MONTHLY).successor(date.atTime(12, 0))!!
        assertEquals(28, feb.dueAt().dayOfMonth)
        assertEquals(31, feb.successor(feb.dueAt())!!.dueAt().dayOfMonth)
        assertEquals(1L, feb.generatedFrom)
    }

    @Test fun missedDeadlinesKeepOriginalSchedule() {
        val weekly = task.copy(recurrence = Recurrence.WEEKLY)
        val late = date.plusDays(14)
        assertEquals(late.atTime(10, 0), weekly.successor(late.atTime(9, 0))!!.dueAt())
        assertEquals(late.plusWeeks(1).atTime(10, 0), weekly.successor(late.atTime(10, 0))!!.dueAt())
        assertEquals(late.plusDays(1).atTime(10, 0),
            task.copy(recurrence = Recurrence.DAILY).successor(late.atTime(11, 0))!!.dueAt())
        assertNull(task.successor(late.atStartOfDay()))
    }

    @Test fun remindersFollowLocalTimeAndCompletion() {
        val reminder = task.copy(reminderMinutes = 15)
        assertEquals(Instant.parse("2026-01-31T02:45:00Z").toEpochMilli(), reminder.remindAt(ZoneId.of("Asia/Jakarta")))
        assertNull(reminder.copy(completed = true).remindAt())
        assertNull(task.remindAt())
    }

    @Test fun editAndRepeatPreserveMitAndPillar() {
        val source = task.copy(isMit = true, pillar = Pillar.CODING, recurrence = Recurrence.DAILY)
        val edited = Draft(title = "Revisi", day = source.dueDay, minute = source.minute,
            category = source.category, recurrence = source.recurrence, original = source,
            isMit = source.isMit, pillar = source.pillar).toTask()
        assertTrue(edited.isMit)
        assertEquals(Pillar.CODING, edited.pillar)
        val successor = edited.successor(date.atTime(12, 0))!!
        assertTrue(successor.isMit)
        assertEquals(Pillar.CODING, successor.pillar)
    }

    @Test fun filtersAndHome() {
        val tasks = (1L..6L).map { task.copy(id = it, dueDay = it, completed = it == 2L) }
        val state = TaskUiState(tasks, today = 3)
        assertEquals(listOf(1L, 3L, 4L), state.upcoming.map { it.id })
        assertEquals(listOf(1L, 3L), state.visible.map { it.id })
        assertTrue(state.copy(priority = Priority.HIGH).visible.isEmpty())
        assertEquals(3, state.copy(group = TaskGroup.FUTURE).visible.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun quickAddAndCrud() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repo = object : TaskRepository {
                override val tasks = MutableStateFlow(emptyList<Task>())
                override suspend fun save(task: Task): Long {
                    tasks.value = listOf(task.copy(id = 1))
                    return 1
                }
                override suspend fun toggle(id: Long, done: Boolean) {
                    tasks.value = listOf(tasks.value.single().copy(completed = done))
                }
                override suspend fun delete(id: Long) { tasks.value = emptyList() }
            }
            val model = TaskViewModel(repo)
            model.onEvent(TaskEvent.Quick(" "))
            model.onEvent(TaskEvent.QuickAdd)
            assertNotNull(model.state.value.error)
            model.onEvent(TaskEvent.Quick(" Baru "))
            model.onEvent(TaskEvent.QuickAdd)
            val item = model.state.value.upcoming.single()
            assertEquals("Baru", item.title)
            assertEquals(1260, item.minute)
            model.onEvent(TaskEvent.Edit(item))
            model.onEvent(TaskEvent.Change(model.state.value.editor!!.copy(title = "Revisi")))
            model.onEvent(TaskEvent.Save)
            model.onEvent(TaskEvent.Toggle(1, true))
            model.onEvent(TaskEvent.Group(TaskGroup.COMPLETED))
            assertEquals("Revisi", model.state.value.visible.single().title)
            model.onEvent(TaskEvent.Edit(model.state.value.visible.single()))
            model.onEvent(TaskEvent.Delete)
            assertTrue(model.state.value.tasks.isEmpty())
            model.viewModelScope.cancel()
        } finally { Dispatchers.resetMain() }
    }
}
