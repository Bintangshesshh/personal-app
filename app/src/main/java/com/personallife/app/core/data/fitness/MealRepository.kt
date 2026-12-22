package com.personallife.app.core.data.fitness

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class MealWithFoods(
    @Embedded val meal: MealEntry,
    @Relation(parentColumn = "id", entityColumn = "mealId") val foods: List<Food>,
)

interface MealRepository {
    fun observe(day: Long): Flow<List<MealWithFoods>>
    fun history(first: Long, last: Long): Flow<List<MealWithFoods>>
    fun waterHistory(first: Long, last: Long): Flow<List<WaterLog>>
    fun favorites(): Flow<List<FoodFavorite>>
    suspend fun save(entry: MealEntry): Long
    suspend fun deleteFood(id: Long)
    fun calories(day: Long): Flow<Long>
    suspend fun saveFood(food: Food): Long
    suspend fun record(day: Long, slot: MealSlot, food: Food, favorite: Boolean): Long
    suspend fun setSkipped(day: Long, slot: MealSlot, skipped: Boolean)
    suspend fun setWater(day: Long, glasses: Int)
    suspend fun adjustWater(day: Long, delta: Int)
}

@Dao
interface MealDao : MealRepository {
    @Transaction
    @Query("SELECT * FROM meals WHERE day=:day ORDER BY minute")
    override fun observe(day: Long): Flow<List<MealWithFoods>>

    @Transaction
    @Query("SELECT * FROM meals WHERE day BETWEEN :first AND :last ORDER BY day, minute")
    override fun history(first: Long, last: Long): Flow<List<MealWithFoods>>

    @Query("SELECT * FROM water_logs WHERE day BETWEEN :first AND :last ORDER BY day")
    override fun waterHistory(first: Long, last: Long): Flow<List<WaterLog>>

    @Query("SELECT * FROM food_favorites ORDER BY updatedAt DESC, description")
    override fun favorites(): Flow<List<FoodFavorite>>

    @Upsert
    override suspend fun save(entry: MealEntry): Long

    @Query("DELETE FROM foods WHERE id=:id")
    override suspend fun deleteFood(id: Long)

    @Query("SELECT COALESCE(SUM(f.calories), 0) FROM foods f JOIN meals m ON f.mealId=m.id WHERE m.day=:day AND m.skipped=0")
    override fun calories(day: Long): Flow<Long>

    @Transaction
    override suspend fun saveFood(food: Food): Long {
        require(food.description.isNotBlank() && food.description.length <= 80 && (food.calories ?: 0) >= 0)
        require(food.minute in 0..1439 && food.tags in 0..7 && (food.portion?.length ?: 0) <= 80)
        resumeMeal(food.mealId)
        val result = writeFood(food)
        return if (food.id != 0L) food.id else result
    }

    @Transaction
    override suspend fun record(day: Long, slot: MealSlot, food: Food, favorite: Boolean): Long {
        val existing = mealFor(day, slot)
        val mealId = existing?.id ?: save(MealEntry(day = day, slot = slot, minute = slot.plannedMinute ?: food.minute))
        if (food.id != 0L) require(findFood(food.id)?.mealId == mealId)
        val id = saveFood(food.copy(mealId = mealId, description = food.description.trim(), portion = food.portion?.trim()?.takeIf { it.isNotEmpty() }))
        if (favorite) saveFavorite(FoodFavorite(favoriteKey(food.description), food.description.trim(), food.tags, food.portion, food.calories, System.currentTimeMillis()))
        return id
    }

    @Transaction
    override suspend fun setSkipped(day: Long, slot: MealSlot, skipped: Boolean) {
        require(slot != MealSlot.SNACK)
        val existing = mealFor(day, slot)
        if (existing != null) save(existing.copy(skipped = skipped))
        else if (skipped) save(MealEntry(day = day, slot = slot, minute = requireNotNull(slot.plannedMinute), skipped = true))
    }

    @Transaction
    override suspend fun setWater(day: Long, glasses: Int) {
        require(glasses >= 0)
        saveWater(WaterLog(day, glasses))
    }

    @Transaction
    override suspend fun adjustWater(day: Long, delta: Int) {
        require(delta in -1..1)
        val current = water(day)?.glasses ?: 0
        setWater(day, (current.toLong() + delta).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
    }

    @Query("SELECT * FROM foods WHERE id=:id")
    suspend fun findFood(id: Long): Food?

    @Query("SELECT * FROM meals WHERE day=:day AND slot=:slot")
    suspend fun mealFor(day: Long, slot: MealSlot): MealEntry?

    @Query("SELECT * FROM water_logs WHERE day=:day")
    suspend fun water(day: Long): WaterLog?

    @Upsert
    suspend fun saveWater(log: WaterLog)

    @Upsert
    suspend fun saveFavorite(favorite: FoodFavorite)

    @Upsert
    suspend fun writeFood(food: Food): Long

    @Query("UPDATE meals SET skipped=0 WHERE id=:id")
    suspend fun resumeMeal(id: Long)
}
