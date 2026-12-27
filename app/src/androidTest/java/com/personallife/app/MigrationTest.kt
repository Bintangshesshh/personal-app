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

    @Test fun reopenReleaseV100WithCurrentRoomDatabase() {
        // The published v1.0.0 schema and this release both use version 12.
        val file = "release-v100.db"
        helper.createDatabase(file, 12).use {
            it.execSQL("INSERT INTO tasks (title, dueDay, minute, category, priority, notes, recurrence, completed) VALUES ('Persist', 20000, 870, 'STUDY', 'MEDIUM', '', 'NONE', 0)")
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val room = androidx.room.Room.databaseBuilder(context, LifeDatabase::class.java, file).build()
        try {
            room.openHelper.writableDatabase.query("SELECT title FROM tasks").use {
                assertTrue(it.moveToFirst())
                assertEquals("Persist", it.getString(0))
            }
        } finally {
            room.close()
        }
    }

    @Test fun preservesTaskWithoutEnablingReminder() {
        val file = "migration-test.db"
        helper.createDatabase(file, 1).apply {
            execSQL(
                """INSERT INTO tasks (title, dueDay, minute, category, priority, notes, recurrence, completed)
                   VALUES ('Belajar', 20000, 870, 'STUDY', 'MEDIUM', '', 'NONE', 0)""",
            )
            close()
        }
        helper.runMigrationsAndValidate(file, 7, true).use { db ->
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
        helper.runMigrationsAndValidate(file, 7, true).use { db ->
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
        helper.runMigrationsAndValidate(file, 7, true).use { db ->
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
            execSQL("INSERT INTO tags VALUES (1, 'Tag lama')")
            execSQL("INSERT INTO notes (id,title,body,updatedAt,pinned,tagId) VALUES (1,'Catatan','Isi',100,1,1)")
            execSQL("INSERT INTO attachments VALUES (1,1,'journal/photo.img')")
            execSQL("INSERT INTO meals VALUES (1,20000,'MORNING',450,0)")
            execSQL("INSERT INTO foods VALUES (1,1,'Nasi',100)")
            execSQL("INSERT INTO workouts VALUES (1,1728000000000)")
            execSQL("INSERT INTO exercises VALUES (1,1,'Squat',4,10,5.0)")
            execSQL("INSERT INTO steps_daily VALUES (20000,1000,500,'PHONE_SENSOR',100)")
            execSQL("INSERT INTO location_points VALUES (100,1.0,2.0,3.0)")
            execSQL("INSERT INTO quick_apps VALUES (1,'App','example.app',0,NULL,NULL)")
            execSQL("INSERT INTO favorite_contacts VALUES (1,'Kontak','TELEGRAM','example')")
            close()
        }
        helper.runMigrationsAndValidate(file, 7, true).use { db ->
            db.query("SELECT title, isMit, pillar FROM tasks WHERE id=7").use {
                assertTrue(it.moveToFirst())
                assertEquals("Fokus", it.getString(0))
                assertEquals(1, it.getInt(1))
                assertEquals("CODING", it.getString(2))
            }
            val samples = mapOf("tags" to "name", "notes" to "title", "attachments" to "relativePath", "meals" to "slot", "foods" to "description", "workouts" to "startedAt", "exercises" to "name", "steps_daily" to "source", "location_points" to "timestamp", "quick_apps" to "packageName", "favorite_contacts" to "address")
            val expected = listOf("Tag lama", "Catatan", "journal/photo.img", "MORNING", "Nasi", "1728000000000", "Squat", "PHONE_SENSOR", "100", "example.app", "example")
            for ((index, sample) in samples.entries.withIndex()) {
                db.query("SELECT ${sample.value} FROM ${sample.key}").use {
                    assertTrue(it.moveToFirst())
                    assertEquals(expected[index], it.getString(0))
                    assertFalse(it.moveToNext())
                }
            }
            db.query("SELECT day FROM workouts").use {
                assertTrue(it.moveToFirst())
                val day = java.time.Instant.ofEpochMilli(1728000000000).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
                assertEquals(day, it.getLong(0))
            }
            db.query("SELECT workout FROM pillar_day_targets").use {
                assertTrue(it.moveToFirst())
                assertEquals(10, it.getInt(0))
            }
            for (table in listOf("focus_sessions", "active_focus")) {
                db.query("SELECT count(*) FROM $table").use {
                    assertTrue(it.moveToFirst())
                    assertEquals(0, it.getInt(0))
                }
            }
        }
    }

    @Test fun focusDatesMigrationRetainsExistingSnapshotsAndDraft() {
        val file = "focus-days-migration.db"
        helper.createDatabase(file, 6).apply {
            execSQL("INSERT INTO focus_sessions VALUES ('old','CODING',NULL,1728000000000,20000,3600,'TIMER',0)")
            execSQL("INSERT INTO pillar_day_targets VALUES (20000,90,60,15,10)")
            execSQL("INSERT INTO active_focus (slot,token,taskId,pillar,source,startedAt,limitSec,accumulatedMillis,runningSinceElapsed,runningSinceWall,boot,pages,completeTask) VALUES (0,'draft',NULL,'BACA','TIMER',1728000000000,900,2000,1000,1728000000000,1,12,0)")
            close()
        }
        helper.runMigrationsAndValidate(file, 7, true).use { db ->
            db.query("SELECT academic FROM pillar_day_targets WHERE day=20000").use {
                assertTrue(it.moveToFirst())
                assertEquals(90, it.getInt(0))
            }
            db.query("SELECT startDay, inputMinutes, custom, pages, accumulatedMillis FROM active_focus").use {
                assertTrue(it.moveToFirst())
                val day = java.time.Instant.ofEpochMilli(1728000000000).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
                assertEquals(day, it.getLong(0))
                assertEquals(15, it.getInt(1))
                assertEquals(1, it.getInt(2))
                assertEquals(12, it.getInt(3))
                assertEquals(2000, it.getInt(4))
            }
            db.query("SELECT durationSec FROM focus_sessions WHERE id='old'").use {
                assertTrue(it.moveToFirst())
                assertEquals(3600, it.getInt(0))
            }
        }
    }

    @Test fun insightMigrationRetainsLegacyNotesAndTasks() {
        val file = "insight-migration.db"
        helper.createDatabase(file, 7).apply {
            execSQL("INSERT INTO notes (id,title,body,updatedAt,pinned,tagId) VALUES (1,'Lama','Isi',100,1,NULL)")
            execSQL("INSERT INTO tasks (id,title,dueDay,minute,category,priority,notes,recurrence,completed,isMit,pillar) VALUES (1,'Lama',20000,600,'CODING','MEDIUM','','NONE',0,1,'CODING')")
            close()
        }
        helper.runMigrationsAndValidate(file, 8, true).use { db ->
            for (table in listOf("notes", "tasks")) db.query("SELECT title, insightId FROM $table").use {
                assertTrue(it.moveToFirst())
                assertEquals("Lama", it.getString(0))
                assertTrue(it.isNull(1))
            }
            db.query("SELECT count(*) FROM insight_states").use {
                assertTrue(it.moveToFirst())
                assertEquals(0, it.getInt(0))
            }
        }
    }

    @Test fun shortcutMigrationAssignsCategoryWithoutChangingConfiguration() {
        val file = "shortcut-migration.db"
        helper.createDatabase(file, 8).apply {
            execSQL("INSERT INTO quick_apps (id,name,packageName,position,deepLink,fallbackUrl) VALUES (1,'Aplikasi','example.app',3,'example://open','https://example.com')")
            close()
        }
        helper.runMigrationsAndValidate(file, 9, true).use { db ->
            db.query("SELECT name,packageName,position,deepLink,fallbackUrl,category FROM quick_apps").use {
                assertTrue(it.moveToFirst())
                assertEquals("Aplikasi", it.getString(0))
                assertEquals("example.app", it.getString(1))
                assertEquals(3, it.getInt(2))
                assertEquals("example://open", it.getString(3))
                assertEquals("https://example.com", it.getString(4))
                assertEquals("UTILITAS", it.getString(5))
            }
        }
    }

    @Test fun nutritionMigrationBackfillsOldFoodTimeAndTags() {
        val file = "nutrition-migration.db"
        helper.createDatabase(file, 9).apply {
            execSQL("INSERT INTO meals (id,day,slot,minute,skipped) VALUES (1,20000,'MORNING',470,0)")
            execSQL("INSERT INTO foods (id,mealId,description,calories) VALUES (1,1,'Ayam dan bayam',250)")
            close()
        }
        helper.runMigrationsAndValidate(file, 10, true).use { db ->
            db.query("SELECT description,calories,minute,tags,portion FROM foods").use {
                assertTrue(it.moveToFirst())
                assertEquals("Ayam dan bayam", it.getString(0))
                assertEquals(250, it.getInt(1))
                assertEquals(470, it.getInt(2))
                assertEquals(3, it.getInt(3))
                assertTrue(it.isNull(4))
            }
            db.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        }
    }

    @Test fun preserveDataFromThreeThroughTwelve() {
        val file = "full-chain.db"
        helper.createDatabase(file, 3).apply {
            execSQL("INSERT INTO tags (id,name) VALUES (7,'Kelas')")
            execSQL("INSERT INTO notes (id,title,body,updatedAt,pinned,tagId) VALUES (9,'Catatan','Isi',100,1,7)")
            execSQL("INSERT INTO attachments (id,noteId,relativePath) VALUES (11,9,'journal/photo.img')")
            execSQL("INSERT INTO tasks (title,dueDay,minute,category,priority,notes,recurrence,completed) VALUES ('Belajar',20000,870,'STUDY','MEDIUM','','NONE',0)")
            close()
        }
        helper.runMigrationsAndValidate(file, 12, true).use { db ->
            db.query("SELECT n.body,t.name,a.relativePath FROM notes n JOIN tags t ON t.id=n.tagId JOIN attachments a ON n.id=a.noteId WHERE n.id=9").use {
                assertTrue(it.moveToFirst())
                assertEquals("Isi", it.getString(0))
                assertEquals("Kelas", it.getString(1))
                assertEquals("journal/photo.img", it.getString(2))
            }
            db.query("SELECT pillar FROM tasks WHERE title='Belajar' AND minute=870").use {
                assertTrue(it.moveToFirst())
                assertEquals("NONE", it.getString(0))
            }
            db.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        }
    }

    @Test fun growthPreservesV11WorkoutAndAddsEmptyTables() {
        val file = "growth-v12-migration.db"
        helper.createDatabase(file, 11).apply {
            execSQL("INSERT INTO workouts (id,startedAt,day,durationSec) VALUES (4,1728000000000,20000,123)")
            close()
        }
        helper.runMigrationsAndValidate(file, 12, true).use { db ->
            db.query("SELECT durationSec FROM workouts WHERE id=4").use {
                assertTrue(it.moveToFirst())
                assertEquals(123L, it.getLong(0))
            }
            for (table in listOf("personal_insights","books","reading_logs","habits","habit_logs","movement_breaks","follow_ups","live_workout")) {
                db.query("SELECT * FROM $table").use { assertFalse(it.moveToFirst()) }
            }
            db.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        }
    }

    @Test fun workoutMigrationPreservesRepetitionsAndLoad() {
        val file = "workout-v3-migration.db"
        helper.createDatabase(file, 10).apply {
            execSQL("INSERT INTO workouts (id,startedAt,day) VALUES (1,1728000000000,20000)")
            execSQL("INSERT INTO exercises (id,sessionId,name,sets,reps,weightKg) VALUES (1,1,'Squat',3,10,5.0)")
            close()
        }
        helper.runMigrationsAndValidate(file, 11, true).use { db ->
            db.query("SELECT sets,reps,weightKg,type,durationSec FROM exercises").use {
                assertTrue(it.moveToFirst())
                assertEquals(3, it.getInt(0)); assertEquals(10, it.getInt(1)); assertEquals(5.0, it.getDouble(2), 0.0)
                assertEquals("REPETISI", it.getString(3)); assertEquals(0, it.getInt(4))
            }
            db.query("SELECT day,durationSec FROM workouts").use {
                assertTrue(it.moveToFirst()); assertEquals(20000L, it.getLong(0)); assertTrue(it.isNull(1))
            }
        }
    }
}
