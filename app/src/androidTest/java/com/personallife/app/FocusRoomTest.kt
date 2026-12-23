package com.personallife.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.focus.*
import com.personallife.app.core.data.task.Pillar
import com.personallife.app.core.data.task.Task
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class FocusRoomTest {
    @Test fun draftFinishesOnceAndTaskDeletionPreservesSession() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, LifeDatabase::class.java,
        ).build()
        try {
            val task = db.tasks().save(Task(title = "Fokus", dueDay = 20000, minute = 600))
            val repository = db.focus()
            val draft = FocusDraft(token = "synthetic", taskId = task, pillar = Pillar.CODING, startedAt = 100)
            repository.saveDraft(draft)
            assertEquals(draft, repository.current())
            val session = FocusSession(draft.token, draft.pillar, task, 100, 20000, 60, FocusSource.MANUAL)
            val target = PillarDayTarget(20000, PillarTargets())
            assertTrue(repository.finish(session, target))
            assertFalse(repository.finish(session, target))
            assertNull(repository.current())
            assertEquals(1, repository.sessions().first().size)
            assertEquals(target, repository.dayTargets().first().single())
            db.tasks().delete(task)
            assertNull(repository.sessions().first().single().taskId)
        } finally { db.close() }
    }

    @Test fun conflictsPreserveDraftAndSnapshotsAreFirstWriteOnly() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, LifeDatabase::class.java).build()
        try {
            val focus = db.focus()
            val draft = FocusDraft(token = "same", taskId = null, pillar = Pillar.BACA, pages = 12, inputMinutes = 17)
            val target = PillarDayTarget(20000, PillarTargets())
            focus.saveDayTarget(target)
            focus.saveDraft(draft)
            assertEquals(draft, focus.current())
            val session = FocusSession(draft.token, draft.pillar, null, 100L, target.day, 60, FocusSource.MANUAL, 12)
            assertTrue(focus.finish(session, target.copy(reading = 30)))
            focus.saveDraft(draft)
            assertFalse(focus.finish(session, target))
            assertEquals(draft, focus.current())
            assertFalse(focus.finish(session.copy(id = "wrong"), target))
            assertEquals(draft, focus.current())
            assertTrue(runCatching { focus.finish(session.copy(durationSec = 0), target) }.isFailure)
            assertTrue(runCatching { focus.finish(session.copy(source = FocusSource.STOPWATCH, durationSec = MAX_FOCUS_SECONDS + 1), target) }.isFailure)
            assertEquals(target, focus.dayTargets().first().single())
        } finally { db.close() }
    }

    @Test fun focusBackupRoundTripAndInvalidRestoreRollsBack() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, LifeDatabase::class.java).build()
        try {
            val focus = db.focus()
            val target = PillarDayTarget(20000, PillarTargets(reading = 20))
            val session = FocusSession("recorded", Pillar.BACA, null, 100, target.day, 60, FocusSource.MANUAL, 12)
            val draft = FocusDraft(token = session.id, taskId = null, pillar = session.pillar)
            focus.saveDraft(draft)
            assertTrue(focus.finish(session, target))
            assertEquals(12, db.growth().reading().first().single().pages)
            assertTrue(db.growth().books().first().single().done)
            val backup = com.personallife.app.core.data.BackupJson(db)
            val json = backup.export()
            focus.saveDraft(draft.copy(token = "unsaved"))
            val invalid = org.json.JSONObject(json)
            invalid.getJSONArray("focus_sessions").getJSONObject(0).put("pillar", "OLAHRAGA")
            assertTrue(runCatching { backup.restore(invalid.toString()) }.isFailure)
            assertNotNull(focus.current())
            assertEquals(listOf(session), focus.sessions().first())
            val legacy = org.json.JSONObject(json).put("schema", 6).put("schemaVersion", 6)
            backup.restore(legacy.toString())
            assertNull(focus.current())
            assertEquals(listOf(session), focus.sessions().first())
            assertEquals(listOf(target), focus.dayTargets().first())
        } finally { db.close() }
    }
}
