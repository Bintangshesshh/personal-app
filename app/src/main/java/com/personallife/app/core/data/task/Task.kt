package com.personallife.app.core.data.task

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Priority { HIGH, MEDIUM, LOW }
enum class Recurrence { NONE, DAILY, WEEKLY, MONTHLY }
enum class Category(val label: String) {
    PERSONAL("Pribadi"), WORK("Kerja"), STUDY("Belajar"), HEALTH("Kesehatan"),
    AKADEMIK("Akademik"), CODING("Coding"), BACA("Baca"), PROYEK("Proyek"), RUMAH("Rumah")
}

enum class Pillar(val label: String) {
    AKADEMIK("Akademik"), CODING("Coding"), BACA("Baca"), OLAHRAGA("Olahraga"), NONE("Tanpa pilar")
}

@Entity(tableName = "tasks", indices = [Index("completed", "dueDay", "minute"), Index("generatedFrom", unique = true)])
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
    val anchorDay: Int? = null,
    val generatedFrom: Long? = null,
    @ColumnInfo(defaultValue = "0") val isMit: Boolean = false,
    @ColumnInfo(defaultValue = "'NONE'") val pillar: Pillar = Pillar.NONE,
    val insightId: Int? = null,
) {
    init {
        require(title.isNotBlank() && title.length <= 150)
        require(minute in 0..1439)
        require(anchorDay == null || anchorDay in 1..31)
        require(reminderMinutes == null || reminderMinutes in setOf(0, 10, 15, 60))
    }
}
