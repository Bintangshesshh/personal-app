package com.personallife.app.core.data.journal

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface NoteRepository {
    fun observe(): Flow<List<Note>>
    suspend fun find(id: Long): Note?
    suspend fun save(note: Note): Long
    suspend fun delete(id: Long)
    fun tags(): Flow<List<Tag>>
    suspend fun saveTag(tag: Tag): Long
    suspend fun deleteTag(id: Long)
    fun attachmentPreviews(): Flow<List<Attachment>> = flowOf(emptyList())
    fun attachments(noteId: Long): Flow<List<Attachment>>
    suspend fun attach(attachment: Attachment): Long
    suspend fun detach(id: Long)
}

@Dao
interface NoteDao : NoteRepository {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC, id DESC")
    override fun observe(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id=:id")
    override suspend fun find(id: Long): Note?

    @Query("SELECT * FROM notes WHERE insightId=:insightId")
    suspend fun byInsight(insightId: Int): Note?

    @Query("SELECT * FROM tags WHERE name=:name")
    suspend fun tagByName(name: String): Tag?

    @Upsert
    override suspend fun save(note: Note): Long

    @Query("DELETE FROM notes WHERE id=:id")
    override suspend fun delete(id: Long)

    @Query("SELECT * FROM tags ORDER BY name")
    override fun tags(): Flow<List<Tag>>

    @Upsert
    override suspend fun saveTag(tag: Tag): Long

    @Query("DELETE FROM tags WHERE id=:id")
    override suspend fun deleteTag(id: Long)

    @Query("SELECT * FROM attachments WHERE id IN (SELECT MIN(id) FROM attachments GROUP BY noteId)")
    override fun attachmentPreviews(): Flow<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE noteId=:noteId ORDER BY id")
    override fun attachments(noteId: Long): Flow<List<Attachment>>

    @Upsert
    override suspend fun attach(attachment: Attachment): Long

    @Query("DELETE FROM attachments WHERE id=:id")
    override suspend fun detach(id: Long)
}
