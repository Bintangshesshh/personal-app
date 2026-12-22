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
            val invalid = org.json.JSONObject(json)
            invalid.getJSONArray("foods").getJSONObject(0).put("tags", 12)
            assertTrue(runCatching { backup.restore(invalid.toString()) }.isFailure)
            assertEquals(2, repo.observe(day).first().size)
            val legacy = org.json.JSONObject(json).put("schema", 9).put("schemaVersion", 9)
            val oldFoods = legacy.getJSONArray("foods")
            for (index in 0 until oldFoods.length()) {
                val row = oldFoods.getJSONObject(index)
                row.remove("minute"); row.remove("tags"); row.remove("portion")
            }
            backup.restore(legacy.toString())
            val restoredMorning = repo.observe(day).first().first { it.meal.slot == MealSlot.MORNING }
            assertTrue(restoredMorning.foods.all { it.minute == restoredMorning.meal.minute })
            assertEquals(1, restoredMorning.foods.first { it.description == "Ayam" }.tags)
            assertTrue(repo.waterHistory(day, day).first().isEmpty())
            assertTrue(repo.favorites().first().isEmpty())
        } finally { db.close() }
    }
}
