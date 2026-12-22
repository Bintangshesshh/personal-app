package com.personallife.app.core.data.task

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    val tasks: Flow<List<Task>>
    suspend fun save(task: Task): Long
    suspend fun toggle(id: Long, done: Boolean)
    suspend fun delete(id: Long)
}

interface ReminderScheduler {
    fun update(id: Long, task: Task?)
}

fun Task.dueAt() = LocalDate.ofEpochDay(dueDay).atStartOfDay().plusMinutes(minute.toLong())

fun Task.remindAt(zone: ZoneId = ZoneId.systemDefault()): Long? {
    val offset = reminderMinutes ?: return null
    if (completed) return null
    return dueAt().atZone(zone).minusMinutes(offset.toLong()).toInstant().toEpochMilli()
}

/** Retain the original day of month after a short month, and skip missed occurrences. */
fun Task.successor(now: LocalDateTime): Task? {
    val due = dueAt()
    val days = ChronoUnit.DAYS.between(due.toLocalDate(), now.toLocalDate())
    val anchor = anchorDay ?: due.dayOfMonth
    fun monthly(n: Long): LocalDateTime {
        val month = due.plusMonths(n)
        return month.withDayOfMonth(minOf(anchor, month.toLocalDate().lengthOfMonth()))
    }
    val next = when (recurrence) {
        Recurrence.NONE -> return null
        Recurrence.DAILY -> due.plusDays(maxOf(1L, days)).let { if (it > now) it else it.plusDays(1) }
        Recurrence.WEEKLY -> due.plusWeeks(maxOf(1L, days / 7)).let { if (it > now) it else it.plusWeeks(1) }
        Recurrence.MONTHLY -> {
            val n = maxOf(1L, ChronoUnit.MONTHS.between(due.withDayOfMonth(1), now.withDayOfMonth(1)))
            monthly(n).let { if (it > now) it else monthly(n + 1) }
        }
    }
    return copy(
        id = 0, dueDay = next.toLocalDate().toEpochDay(), completed = false,
        anchorDay = if (recurrence == Recurrence.MONTHLY) anchor else null, generatedFrom = id, insightId = null,
    )
}

class RoomTasks @Inject constructor(
    private val dao: TaskDao,
    private val reminders: ReminderScheduler,
) : TaskRepository {
    override val tasks = dao.observeAll()

    override suspend fun save(task: Task): Long {
        val row = task.copy(title = task.title.trim())
        val inserted = dao.save(row)
        val id = if (row.id == 0L) inserted else row.id
        reminders.update(id, row.copy(id = id))
        return id
    }

    override suspend fun toggle(id: Long, done: Boolean) {
        val changed = dao.transition(id, done, LocalDateTime.now())
        for (key in changed) reminders.update(key, dao.find(key))
    }

    override suspend fun delete(id: Long) {
        dao.delete(id)
        reminders.update(id, null)
    }
}
