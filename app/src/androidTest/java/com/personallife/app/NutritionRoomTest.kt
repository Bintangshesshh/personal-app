package com.personallife.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.personallife.app.core.data.BackupJson
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.fitness.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NutritionRoomTest {
    @Test fun foodTimesFavoritesSkipWaterAndBackup() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, LifeDatabase::class.java).build()
        try {
            val repo = db.meals()
            val day = 20000L
            val food = Food(mealId = 0, description = "Ayam", calories = 250, minute = 480, tags = 1, portion = "Normal")
            val first = repo.record(day, MealSlot.MORNING, food, true)
            repo.record(day, MealSlot.MORNING, food.copy(description = "Bayam", tags = 2), false)
            val morning = repo.observe(day).first().single()
            assertEquals(2, morning.foods.size)
            assertEquals(480, morning.foods.first { it.id == first }.minute)
            assertEquals("Normal", repo.favorites().first().single().portion)
            assertEquals(first, repo.record(day, MealSlot.MORNING, morning.foods.first { it.id == first }.copy(minute = 500), true))
            assertEquals(2, repo.observe(day).first().single().foods.size)
            repo.setSkipped(day, MealSlot.MORNING, true)
            assertEquals(0L, repo.calories(day).first())
            assertFalse(nutritionSummary(repo.observe(day).first(), 0, 8).status[1])
            repo.setSkipped(day, MealSlot.MORNING, false)
            assertEquals(500L, repo.calories(day).first())
            val snack = repo.record(day, MealSlot.SNACK, food.copy(description = "Biskuit", tags = 4), false)
            repo.setWater(day, 8)
            repo.adjustWater(day, -1)
            assertEquals(7, repo.waterHistory(day, day).first().single().glasses)
            val backup = BackupJson(db)
            val json = backup.export()
            repo.deleteFood(snack)
            backup.restore(json)
            assertEquals(2, repo.observe(day).first().size)
            assertEquals(1, repo.favorites().first().size)
            assertEquals(7, repo.waterHistory(day, day).first().single().glasses)
            assertFalse(nutritionSummary(repo.observe(day).first(), 7, 8).status[3])
        } finally { db.close() }
    }
}
