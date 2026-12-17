package com.personallife.app.core.data.task

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Priority { HIGH, MEDIUM, LOW }
enum class Recurrence { NONE, DAILY, WEEKLY, MONTHLY }
enum class Category { PERSONAL, WORK, STUDY, HEALTH }

@Entity(tableName = "tasks", indices = [Index("completed", "dueDay", "minute")])
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dueDay: Long,
    val minute: Int,
    val category: Category = Category.PERSONAL,
    val priority: Priority = Priority.MEDIUM,
    val notes: String = "",
    val recurrence: Recurrence = Recurrence.NONE,
    val completed: Boolean = false,
    val reminderMinutes: Int? = null,
) {
    init {
        require(title.isNotBlank() && title.length <= 150)
        require(minute in 0..1439)
        require(reminderMinutes == null || reminderMinutes in setOf(0, 15, 60))
    }
}
