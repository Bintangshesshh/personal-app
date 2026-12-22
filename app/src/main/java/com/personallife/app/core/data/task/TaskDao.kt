package com.personallife.app.core.data.task

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import androidx.room.Transaction
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE completed=0 AND reminderMinutes IS NOT NULL")
    suspend fun pendingReminders(): List<Task>

    @Query("SELECT * FROM tasks WHERE generatedFrom=:id")
    suspend fun child(id: Long): Task?

    @Transaction
    suspend fun transition(id: Long, done: Boolean, now: LocalDateTime): List<Long> {
        val task = find(id) ?: return emptyList()
        if (task.completed == done) return emptyList()
        val changed = mutableListOf(id)
        if (done) {
            task.successor(now)?.let { changed.add(save(it)) }
        } else {
            child(id)?.let {
                check(!it.completed) { "Buka kembali pengulangan terakhir dahulu" }
                delete(it.id)
                changed.add(it.id)
            }
        }
        setCompleted(id, done)
        return changed
    }

    @Query("SELECT * FROM tasks ORDER BY dueDay, minute, id")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE completed = 0 ORDER BY dueDay, minute, id LIMIT 3")
    fun observeUpcoming(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun find(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE insightId=:insightId AND dueDay=:day LIMIT 1")
    suspend fun byInsight(insightId: Int, day: Long): Task?

    @Upsert
    suspend fun save(task: Task): Long

    @Query("UPDATE tasks SET completed = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)
}
