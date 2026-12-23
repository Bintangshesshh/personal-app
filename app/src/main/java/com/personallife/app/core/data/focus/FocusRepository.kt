package com.personallife.app.core.data.focus

import com.personallife.app.core.data.growth.BookWriter
import com.personallife.app.core.data.growth.ReadingLog
import com.personallife.app.core.data.task.Pillar
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

interface FocusRepository {
    fun sessions(): Flow<List<FocusSession>>
    fun active(): Flow<FocusDraft?>
    fun dayTargets(): Flow<List<PillarDayTarget>>
    suspend fun current(): FocusDraft?
    suspend fun dayTarget(day: Long): PillarDayTarget?
    suspend fun saveDayTarget(target: PillarDayTarget)
    suspend fun saveDraft(draft: FocusDraft)
    suspend fun clearDraft(token: String)
    suspend fun finish(session: FocusSession, target: PillarDayTarget): Boolean
}

@Dao
interface FocusDao : FocusRepository, BookWriter {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC, id DESC")
    override fun sessions(): Flow<List<FocusSession>>

    @Query("SELECT * FROM active_focus WHERE slot=0")
    override fun active(): Flow<FocusDraft?>

    @Query("SELECT * FROM pillar_day_targets ORDER BY day")
    override fun dayTargets(): Flow<List<PillarDayTarget>>

    @Query("SELECT * FROM pillar_day_targets WHERE day=:day")
    override suspend fun dayTarget(day: Long): PillarDayTarget?

    @Query("SELECT * FROM active_focus WHERE slot=0")
    override suspend fun current(): FocusDraft?

    @Upsert
    override suspend fun saveDraft(draft: FocusDraft)

    @Query("DELETE FROM active_focus WHERE slot=0 AND token=:token")
    override suspend fun clearDraft(token: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(session: FocusSession): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    override suspend fun saveDayTarget(target: PillarDayTarget)

    @Transaction
    override suspend fun finish(session: FocusSession, target: PillarDayTarget): Boolean {
        if (current()?.token != session.id) return false
        require(session.day == target.day && validFocusSession(session.pillar, session.source, session.durationSec, session.pages))
        val inserted = insert(session) != -1L
        if (inserted) {
            if (session.pillar == Pillar.BACA) {
                val book = currentBook()
                if (book == null && session.pages > 0) {
                    val id = addUnassigned(com.personallife.app.core.data.growth.Book(title = "Bacaan tanpa judul",
                        total = session.pages, page = session.pages, active = false, done = true))
                    insertLog(ReadingLog(bookId = id, day = session.day, time = session.startedAt,
                        pages = session.pages, seconds = session.durationSec, sessionId = session.id))
                } else if (book != null) {
                require(session.pages <= book.total - book.page) { "Sisa buku hanya ${book.total - book.page} halaman." }
                advance(book, ReadingLog(bookId = book.id, day = session.day, time = session.startedAt,
                    pages = session.pages, seconds = session.durationSec, sessionId = session.id))
                }
            }
            saveDayTarget(target)
            clearDraft(session.id)
        }
        return inserted
    }
}
