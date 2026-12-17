package com.personallife.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.BackupJson
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.task.*
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class TaskRoomTest {
    @Test fun repeatAndRestore() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, LifeDatabase::class.java,
        ).build()
        try {
            val tasks = db.tasks()
            val id = tasks.save(Task(title = "Pagi", dueDay = 20000, minute = 480, recurrence = Recurrence.DAILY))
            val now = LocalDateTime.now()
            tasks.transition(id, true, now)
            tasks.transition(id, true, now)
            assertEquals(2, tasks.observeAll().first().size)
            assertEquals(1, tasks.observeUpcoming().first().size)
            val backup = BackupJson(db)
            val text = backup.export()
            tasks.transition(id, false, now)
            assertEquals(id, tasks.observeAll().first().single().id)
            backup.restore(text)
            assertEquals(2, tasks.observeAll().first().size)
            assertTrue(runCatching { backup.restore(text.replace("Pagi", "")) }.isFailure)
            assertEquals(2, tasks.observeAll().first().size)
        } finally {
            db.close()
        }
    }
}
