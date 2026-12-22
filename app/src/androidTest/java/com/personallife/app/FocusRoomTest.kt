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
}
