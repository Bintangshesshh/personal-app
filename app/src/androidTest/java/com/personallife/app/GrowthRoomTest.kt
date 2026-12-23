package com.personallife.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.*
import com.personallife.app.core.data.growth.*
import com.personallife.app.core.data.fitness.*
import com.personallife.app.core.data.insight.*
import com.personallife.app.core.data.you.LocalSettings
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.personallife.app.core.data.focus.*
import com.personallife.app.core.data.task.Pillar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GrowthRoomTest {
    @Test fun liveDraftAndPersonalInsight() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, LifeDatabase::class.java).build()
        try {
            val prefs = PreferenceDataStoreFactory.create { java.io.File(context.cacheDir, "growth-${System.nanoTime()}.preferences_pb") }
            val settings = LocalSettings(prefs, db.focus())
            val live = RoomLive(db, settings)
            val move = workoutPlans[0].second.first().copy(sets = 1)
            val rest = Training("Tes", listOf(move), 100).tick(7000).complete(8, 2.5).tick(2000)
            live.checkpoint(rest)
            val backupDraft = BackupJson(db)
            val focus = FocusDraft(token = "draft", taskId = null, pillar = Pillar.BACA)
            db.focus().saveDraft(focus)
            val raw = backupDraft.export()
            val json = JSONObject(raw)
            db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getString(0)
                    if (name !in listOf("android_metadata","sqlite_sequence","room_master_table","room_table_modification_log"))
                        assertTrue(name, json.has(name))
                }
            }
            live.discard()
            db.focus().clearDraft("draft")
            backupDraft.restore(raw)
            assertEquals(focus, db.focus().current())
            assertEquals(raw, backupDraft.export())
            val restored = requireNotNull(RoomLive(db, settings).load())
            assertEquals(58000L, restored.remainingMs)
            assertEquals(rest.pending, restored.pending)
            val done = restored.tick(0, skip = true)
            live.finish(done)
            assertTrue(runCatching { live.finish(done) }.isFailure)
            assertNull(live.load())
            val history = db.workouts().history().first().single()
            assertEquals(7L, history.session.durationSec)
            assertEquals(20.0, history.volumeKg, 0.0)
            val insights = RoomInsights(context, db)
            insights.addPersonal(PersonalInsight(0, InsightCategory.BACA, "Ide", "Isi", "Aksi"))
            val id = insights.personal().first().single().id
            assertTrue(id >= 40)
            val note = insights.saveNote(id)
            val task = com.personallife.app.core.data.task.Task(title = "Aksi", dueDay = 20, minute = 600)
            val taskId = db.growth().follow(note, task)
            assertEquals(taskId, db.growth().follow(note, task))
            db.growth().completeBreak(MovementBreak(100,20,3))
            val snapshot = backupDraft.export()
            backupDraft.restore(snapshot)
            assertEquals(snapshot, backupDraft.export())
            assertEquals(taskId, db.growth().links().first().single().taskId)
            assertEquals(1, db.growth().breaks().first().size)
            assertEquals(note, insights.saveNote(id))
            insights.deletePersonal(id)
            val backup = BackupJson(db)
            backup.restore(backup.export())
            assertEquals("Ide", db.notes().find(note)?.title)
            assertTrue(insights.personal().first().isEmpty())
        } finally { db.close() }
    }

    @Test fun readingAndHabitsSurviveRestore() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, LifeDatabase::class.java).build()
        try {
            val data = db.growth()
            data.saveHabit(Habit(name = "Manual", since = 20))
            val habit = data.habits().first().single()
            data.checkHabit(HabitLog(habit.id, 20), true)
            data.addBook(Book(title = "Buku A", total = 12, page = 0))
            data.addBook(Book(title = "Buku B", total = 5, page = 2))
            val focus = db.focus()
            focus.saveDraft(FocusDraft(token = "read", taskId = null, pillar = Pillar.BACA))
            val entry = FocusSession("read", Pillar.BACA, null, 10, 20, 60, FocusSource.MANUAL, 3)
            val target = PillarDayTarget(20, PillarTargets())
            assertTrue(runCatching { focus.finish(entry.copy(pages = 4), target) }.isFailure)
            assertTrue(focus.sessions().first().isEmpty())
            assertTrue(focus.finish(entry, target))
            assertFalse(focus.finish(entry, target))
            val active = requireNotNull(data.currentBook())
            assertEquals("Buku A", active.title)
            data.log(active, ReadingLog(bookId = active.id, day = 20, time = 15, pages = 2, seconds = 0), "Ide")
            val same = ReadingLog(-5, active.id, 20, 16, 0, 120)
            val updated = requireNotNull(data.currentBook())
            repeat(2) { data.log(updated, same, "") }
            assertEquals(1, data.reading().first().count { it.id == -5L })
            val backup = BackupJson(db)
            val json = backup.export()
            data.removeHabit(habit.id)
            backup.restore(json)
            assertEquals(json, backup.export())
            val old = JSONObject(json).put("schema", 12).put("schemaVersion", 12)
            old.remove("active_focus")
            old.remove("live_workout")
            backup.restore(old.toString())
            old.remove("books")
            assertTrue(runCatching { backup.restore(old.toString()) }.isFailure)
            assertEquals(3, data.reading().first().size)
            assertEquals(2, data.currentBook()?.page)
            assertEquals(HabitLog(habit.id, 20), data.checks().first().single())
            val bad = JSONObject(json)
            bad.getJSONArray("books").getJSONObject(0).put("total", 0)
            assertTrue(runCatching { backup.restore(bad.toString()) }.isFailure)
            assertEquals(2, data.currentBook()?.page)
        } finally { db.close() }
    }
}
