package com.personallife.app.core.data.journal

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tags", indices = [Index("name", unique = true)])
data class Tag(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(
    tableName = "notes",
    indices = [Index("tagId"), Index("pinned", "updatedAt"), Index("insightId", unique = true)],
    foreignKeys = [ForeignKey(Tag::class, ["id"], ["tagId"], onDelete = ForeignKey.SET_NULL)],
)
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val updatedAt: Long,
    val pinned: Boolean = false,
    val tagId: Long? = null,
    val insightId: Int? = null,
)

@Entity(
    tableName = "attachments",
    indices = [Index("noteId")],
    foreignKeys = [ForeignKey(Note::class, ["id"], ["noteId"], onDelete = ForeignKey.CASCADE)],
)
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val relativePath: String,
)
