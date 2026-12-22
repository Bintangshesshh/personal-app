package com.personallife.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.LifeDatabase
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class MigrationTest {
    @get:Rule val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(), LifeDatabase::class.java,
    )

    @Test fun preservesTaskWithoutEnablingReminder() {
        val file = "migration-test.db"
        helper.createDatabase(file, 1).apply {
            execSQL(
                """INSERT INTO tasks (title, dueDay, minute, category, priority, notes, recurrence, completed)
                   VALUES ('Belajar', 20000, 870, 'STUDY', 'MEDIUM', '', 'NONE', 0)""",
            )
            close()
        }
        helper.runMigrationsAndValidate(file, 5, true).use { db ->
            db.query("SELECT title, reminderMinutes, anchorDay, generatedFrom FROM tasks").use {
                assertTrue(it.moveToFirst())
                assertEquals("Belajar", it.getString(0))
                assertTrue(it.isNull(1))
                assertTrue(it.isNull(2))
                assertTrue(it.isNull(3))
                assertFalse(it.moveToNext())
            }
        }
    }

    @Test fun removeMoodPreservesExistingJournalAndTaskData() {
        val file = "remove-mood-test.db"
        helper.createDatabase(file, 3).apply {
            execSQL("INSERT INTO moods (day, level) VALUES (20000, 4)")
            execSQL("INSERT INTO tags (id, name) VALUES (7, 'Mood')")
            execSQL("INSERT INTO notes (id, title, body, updatedAt, pinned, tagId) VALUES (9, 'Catatan', 'Isi', 100, 1, 7)")
            execSQL("INSERT INTO attachments (id, noteId, relativePath) VALUES (11, 9, 'journal/photo.img')")
            execSQL("INSERT INTO tasks (title, dueDay, minute, category, priority, notes, recurrence, completed) VALUES ('Belajar', 20000, 870, 'STUDY', 'MEDIUM', '', 'NONE', 0)")
            close()
        }
        helper.runMigrationsAndValidate(file, 4, true).use { db ->
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='moods'").use {
                assertFalse(it.moveToFirst())
            }
            db.query("SELECT notes.title, notes.body, notes.pinned, tags.name, attachments.relativePath FROM notes JOIN tags ON tags.id=notes.tagId JOIN attachments ON attachments.noteId=notes.id WHERE notes.id=9").use {
                assertTrue(it.moveToFirst())
                assertEquals("Catatan", it.getString(0))
                assertEquals("Isi", it.getString(1))
                assertEquals(1, it.getInt(2))
                assertEquals("Mood", it.getString(3))
                assertEquals("journal/photo.img", it.getString(4))
            }
            db.query("SELECT title FROM tasks").use {
                assertTrue(it.moveToFirst())
                assertEquals("Belajar", it.getString(0))
            }
            db.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        }
    }

    @Test fun taskV3AddsFieldsWithoutChangingLegacyValues() {
        val file = "task-v3-test.db"
        helper.createDatabase(file, 4).apply {
            execSQL("INSERT INTO tasks (id, title, dueDay, minute, category, priority, notes, recurrence, completed, reminderMinutes) VALUES (7, 'Belajar', 20000, 870, 'STUDY', 'MEDIUM', 'catatan', 'DAILY', 0, 15)")
            close()
        }
        helper.runMigrationsAndValidate(file, 5, true).use { db ->
            db.query("SELECT title, category, notes, recurrence, reminderMinutes, isMit, pillar FROM tasks WHERE id=7").use {
                assertTrue(it.moveToFirst())
                assertEquals("Belajar", it.getString(0))
                assertEquals("STUDY", it.getString(1))
                assertEquals("catatan", it.getString(2))
                assertEquals("DAILY", it.getString(3))
                assertEquals(15, it.getInt(4))
                assertEquals(0, it.getInt(5))
                assertEquals("NONE", it.getString(6))
            }
        }
    }

    @Test fun focusTablesAreAddedWithoutChangingTasks() {
        val file = "focus-migration.db"
        helper.createDatabase(file, 5).apply {
            execSQL("INSERT INTO tasks (id, title, dueDay, minute, category, priority, notes, recurrence, completed, isMit, pillar) VALUES (7, 'Fokus', 20000, 600, 'CODING', 'MEDIUM', '', 'NONE', 0, 1, 'CODING')")
            close()
        }
        helper.runMigrationsAndValidate(file, 6, true).use { db ->
            db.query("SELECT title, isMit, pillar FROM tasks WHERE id=7").use {
                assertTrue(it.moveToFirst())
                assertEquals("Fokus", it.getString(0))
                assertEquals(1, it.getInt(1))
                assertEquals("CODING", it.getString(2))
            }
            for (table in listOf("focus_sessions", "active_focus", "pillar_day_targets")) {
                db.query("SELECT count(*) FROM $table").use {
                    assertTrue(it.moveToFirst())
                    assertEquals(0, it.getInt(0))
                }
            }
        }
    }
}
