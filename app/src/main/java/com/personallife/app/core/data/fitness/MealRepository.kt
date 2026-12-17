package com.personallife.app.core.data.fitness

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class MealWithFoods(
    @Embedded val meal: MealEntry,
    @Relation(parentColumn = "id", entityColumn = "mealId") val foods: List<Food>,
)

interface MealRepository {
    fun observe(day: Long): Flow<List<MealWithFoods>>
    suspend fun save(entry: MealEntry): Long
    suspend fun deleteFood(id: Long)
    fun calories(day: Long): Flow<Long>
    suspend fun saveFood(food: Food): Long
}

@Dao
interface MealDao : MealRepository {
    @Transaction
    @Query("SELECT * FROM meals WHERE day=:day ORDER BY minute")
    override fun observe(day: Long): Flow<List<MealWithFoods>>

    @Upsert
    override suspend fun save(entry: MealEntry): Long

    @Query("DELETE FROM foods WHERE id=:id")
    override suspend fun deleteFood(id: Long)

    @Query("SELECT COALESCE(SUM(f.calories), 0) FROM foods f JOIN meals m ON f.mealId=m.id WHERE m.day=:day AND m.skipped=0")
    override fun calories(day: Long): Flow<Long>

    @Transaction
    override suspend fun saveFood(food: Food): Long {
        require(food.description.isNotBlank() && (food.calories ?: 0) >= 0)
        resumeMeal(food.mealId)
        return writeFood(food)
    }

    @Upsert
    suspend fun writeFood(food: Food): Long

    @Query("UPDATE meals SET skipped=0 WHERE id=:id")
    suspend fun resumeMeal(id: Long)
}
