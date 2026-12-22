package com.personallife.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.BackupJson
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.fitness.StepSource
import com.personallife.app.core.data.fitness.StepsDaily
import com.personallife.app.core.data.fitness.stepWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class StepsRoomTest {
    @Test fun stepsRangeAndBackupKeepSourceDistanceAndDay() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, LifeDatabase::class.java,
        ).build()
        try {
            val steps = db.steps()
            val today = LocalDate.now().toEpochDay()
            steps.save(StepsDaily(today - 7, 9999, null, StepSource.PHONE_SENSOR, 50))
            steps.save(StepsDaily(today - 6, 4180, 3200.0, StepSource.HEALTH_CONNECT, 100))
            steps.save(StepsDaily(today, 6820, 5120.0, StepSource.HEALTH_CONNECT, 200))
            assertEquals(2, steps.range(today - 6, today).first().size)
            val week = stepWeek(steps.range(today - 6, today).first(), today)
            assertEquals(7, week.size)
            assertEquals(4180L, week.first().steps)
            assertEquals(6820L, week.last().steps)
            assertEquals(5120.0, week.last().distanceMeters!!, 0.0)
            assertEquals(StepSource.HEALTH_CONNECT, week.last().source)
            assertFalse(week[2].recorded)

            val backup = BackupJson(db)
            val json = backup.export()
            steps.save(StepsDaily(today, 1, null, StepSource.PHONE_SENSOR, 300))
            assertEquals(1L, steps.range(today, today).first().single().steps)
            backup.restore(json)
            val restored = steps.range(today - 6, today).first()
            assertEquals(2, restored.size)
            val last = restored.last()
            assertEquals(6820L, last.steps)
            assertEquals(5120.0, last.distanceMeters!!, 0.0)
            assertEquals(StepSource.HEALTH_CONNECT, last.source)
            assertEquals(200L, last.syncedAt)
        } finally {
            db.close()
        }
    }
}
