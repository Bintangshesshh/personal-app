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
        helper.runMigrationsAndValidate(file, 3, true).use { db ->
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
}
