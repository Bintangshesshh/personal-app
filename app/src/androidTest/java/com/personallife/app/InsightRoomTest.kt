package com.personallife.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.BackupJson
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.insight.RoomInsights
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class InsightRoomTest {
    @Test fun assetAndIdempotentActionsRestoreAndDelete() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, LifeDatabase::class.java).build()
        try {
            val repo = RoomInsights(context, db)
            assertEquals((0..39).toList(), repo.library.map { it.id })
            assertTrue(repo.library.all { it.action.isNotBlank() && it.body.isNotBlank() })
            repo.toggleFavorite(0)
            repo.markShown(0, 20000)
            val note = repo.saveNote(0)
            assertEquals(note, repo.saveNote(0))
            assertEquals(1, db.notes().observe().first().size)
            val now = LocalDateTime.of(2026, 12, 22, 23, 30)
            val task = repo.makeTask(0, now)
            assertEquals(task, repo.makeTask(0, now))
            assertEquals(repo.library[0].action, db.tasks().find(task)?.title)
            assertEquals(now.toLocalDate().toEpochDay(), db.tasks().find(task)?.dueDay)
            assertNotEquals(task, repo.makeTask(0, now.plusDays(1)))
            val backup = BackupJson(db)
            val exported = backup.export()
            db.notes().delete(note)
            assertNull(repo.states().first().single().savedNoteId)
            assertNotEquals(note, repo.saveNote(0))
            backup.restore(exported)
            val state = repo.states().first().single()
            assertTrue(state.favorite)
            assertEquals(20000L, state.lastShownDate)
            assertEquals(note, state.savedNoteId)
            assertEquals(0, db.notes().find(note)?.insightId)
        } finally { db.close() }
    }
}
