package com.personallife.app.core.data.growth

import androidx.room.*
import com.personallife.app.core.data.task.*
import com.personallife.app.core.data.journal.Note
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "habits")
data class Habit(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String,
    val pillar: Pillar = Pillar.NONE, val target: Int = 1, val since: Long)

@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "day"],
    foreignKeys = [ForeignKey(Habit::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)])
data class HabitLog(val habitId: Long, val day: Long)

@Entity(tableName = "books")
data class Book(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String,
    val total: Int, val page: Int, val active: Boolean = true, val done: Boolean = false)

@Entity(tableName = "reading_logs", indices = [Index("bookId"), Index("sessionId", unique = true)],
    foreignKeys = [ForeignKey(Book::class, ["id"], ["bookId"], onDelete = ForeignKey.CASCADE)])
data class ReadingLog(@PrimaryKey(autoGenerate = true) val id: Long = 0, val bookId: Long,
    val day: Long, val time: Long, val pages: Int, val seconds: Long, val sessionId: String? = null)

@Entity(tableName = "movement_breaks")
data class MovementBreak(@PrimaryKey val startedAt: Long, val day: Long, val minutes: Int)

@Entity(tableName = "follow_ups", indices = [Index("taskId")], foreignKeys = [
    ForeignKey(Note::class, ["id"], ["noteId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(Task::class, ["id"], ["taskId"], onDelete = ForeignKey.CASCADE)])
data class FollowUp(@PrimaryKey val noteId: Long, val taskId: Long)

@Entity(tableName = "live_workout")
data class LiveDraft(@PrimaryKey val slot: Int = 0, val payload: String)

interface GrowthRepository {
    fun habits(): Flow<List<Habit>>
    fun checks(): Flow<List<HabitLog>>
    fun books(): Flow<List<Book>>
    fun reading(): Flow<List<ReadingLog>>
    fun breaks(): Flow<List<MovementBreak>>
    fun links(): Flow<List<FollowUp>>
    suspend fun saveHabit(habit: Habit, freeze: List<HabitLog>? = null)
    suspend fun removeHabit(id: Long)
    suspend fun checkHabit(log: HabitLog, checked: Boolean)
    suspend fun addBook(book: Book)
    suspend fun selectBook(id: Long)
    suspend fun log(book: Book, entry: ReadingLog, note: String)
    suspend fun completeBreak(entry: MovementBreak)
    suspend fun follow(noteId: Long, task: Task): Long
}

interface BookWriter {
    @Query("SELECT * FROM books WHERE active=1 AND done=0 LIMIT 1") suspend fun currentBook(): Book?
    @Query("UPDATE books SET active=(id=:id AND done=0)") suspend fun activate(id: Long)
    @Query("UPDATE books SET active=1 WHERE id=(SELECT MAX(id) FROM books WHERE done=0)") suspend fun activateNext()
    @Insert suspend fun addUnassigned(book: Book): Long
    @Update suspend fun updateBook(book: Book)
    @Insert suspend fun insertLog(log: ReadingLog)
    suspend fun advance(book: Book, log: ReadingLog) {
        require(log.bookId == book.id && log.pages in 0..(book.total-book.page))
        val page = book.page + log.pages
        updateBook(book.copy(page = page, active = page < book.total, done = page == book.total))
        insertLog(log)
        if (page == book.total) activateNext()
    }
}

@Dao
interface GrowthDao : GrowthRepository, BookWriter {
    @Query("SELECT * FROM live_workout WHERE slot=0") suspend fun draft(): LiveDraft?
    @Upsert suspend fun saveDraft(draft: LiveDraft)
    @Query("DELETE FROM live_workout") suspend fun clearDraft()
    @Query("SELECT * FROM habits ORDER BY id") override fun habits(): Flow<List<Habit>>
    @Query("SELECT * FROM habit_logs") override fun checks(): Flow<List<HabitLog>>
    @Query("SELECT * FROM books ORDER BY id DESC") override fun books(): Flow<List<Book>>
    @Query("SELECT * FROM reading_logs ORDER BY time DESC") override fun reading(): Flow<List<ReadingLog>>
    @Query("SELECT * FROM movement_breaks") override fun breaks(): Flow<List<MovementBreak>>
    @Query("SELECT * FROM follow_ups") override fun links(): Flow<List<FollowUp>>
    @Query("SELECT COUNT(*) FROM habits") suspend fun countHabits(): Int
    @Query("DELETE FROM habit_logs WHERE habitId=:id") suspend fun clearChecks(id: Long)
    @Upsert suspend fun upsertHabit(habit: Habit)
    @Transaction override suspend fun saveHabit(habit: Habit, freeze: List<HabitLog>?) {
        require(habit.name.isNotBlank() && habit.target in 1..9999 && (habit.id != 0L || countHabits() < 5))
        if (freeze != null) {
            clearChecks(habit.id)
            freeze.forEach { insertCheck(it) }
        }
        upsertHabit(habit)
    }
    @Query("DELETE FROM habits WHERE id=:id") override suspend fun removeHabit(id: Long)
    @Upsert suspend fun insertCheck(log: HabitLog)
    @Delete suspend fun deleteCheck(log: HabitLog)
    @Transaction override suspend fun checkHabit(log: HabitLog, checked: Boolean) {
        if (checked) insertCheck(log) else deleteCheck(log)
    }
    @Insert suspend fun insertBook(book: Book)
    @Transaction override suspend fun addBook(book: Book) {
        require(book.title.isNotBlank() && book.total in 1..99999 && book.page in 0 until book.total)
        activate(0)
        insertBook(book)
    }
    @Query("SELECT * FROM books WHERE id=:id AND done=0") suspend fun unfinished(id: Long): Book?
    @Transaction override suspend fun selectBook(id: Long) {
        requireNotNull(unfinished(id))
        activate(id)
    }
    @Query("SELECT id FROM tags WHERE name='Baca' COLLATE NOCASE LIMIT 1") suspend fun readingTag(): Long?
    @Query("SELECT EXISTS(SELECT 1 FROM reading_logs WHERE id=:id)") suspend fun alreadyLogged(id: Long): Boolean
    @Insert suspend fun insertNote(note: Note)
    @Transaction override suspend fun log(book: Book, entry: ReadingLog, note: String) {
        if (entry.id != 0L && alreadyLogged(entry.id)) return
        require(book == currentBook() && entry.seconds in 0..86400 && (entry.pages > 0 || entry.seconds > 0))
        advance(book, entry)
        if (note.isNotBlank()) insertNote(Note(title = "${book.title} · hal. ${book.page+entry.pages}",
            body = note, updatedAt = entry.time, tagId = readingTag()))
    }
    @Insert(onConflict = OnConflictStrategy.IGNORE) override suspend fun completeBreak(entry: MovementBreak)
    @Insert suspend fun insertTask(task: Task): Long
    @Insert suspend fun insertLink(link: FollowUp)
    @Query("SELECT taskId FROM follow_ups WHERE noteId=:noteId") suspend fun linked(noteId: Long): Long?
    @Transaction override suspend fun follow(noteId: Long, task: Task): Long {
        return linked(noteId) ?: insertTask(task).also { insertLink(FollowUp(noteId, it)) }
    }
}
