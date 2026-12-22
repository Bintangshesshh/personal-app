package com.personallife.app

import com.personallife.app.core.data.fitness.*
import org.junit.Assert.*
import org.junit.Test

class NutritionLogicTest {
    private fun meal(slot: MealSlot, skipped: Boolean = false, tags: Int? = null): MealWithFoods = MealWithFoods(
        MealEntry(1, 20000, slot, slot.plannedMinute ?: 900, skipped),
        tags?.let { listOf(Food(1, 1, "Makanan", tags = it)) }.orEmpty(),
    )

    @Test fun nextSlotUsesLatestDueEmptyThenNearestUpcoming() {
        assertEquals(MealSlot.MORNING, nextMealSlot(emptyList(), 360))
        assertEquals(MealSlot.MIDDAY, nextMealSlot(emptyList(), 800))
        assertEquals(MealSlot.EVENING, nextMealSlot(emptyList(), 1150))
        val logged = listOf(meal(MealSlot.MORNING, true), meal(MealSlot.MIDDAY, tags = 1))
        assertEquals(MealSlot.EVENING, nextMealSlot(logged, 800))
        assertEquals(MealSlot.SNACK, nextMealSlot(logged + meal(MealSlot.EVENING, true), 800))
    }

    @Test fun pillarsUseAllFoodIncludingSnackButExcludeSkipped() {
        assertEquals(listOf(false, false, false, false), nutritionSummary(emptyList(), 0, 8).status)
        val meals = listOf(meal(MealSlot.MORNING, tags = 1), meal(MealSlot.SNACK, tags = 2))
        assertEquals(listOf(true, true, true, true), nutritionSummary(meals, 8, 8).status)
        assertEquals(listOf(false, true, true, false), nutritionSummary(meals + meal(MealSlot.EVENING, tags = 4), 7, 8).status)
        assertEquals(listOf(true, true, true, true), nutritionSummary(meals + meal(MealSlot.EVENING, true, 4), 8, 8).status)
        assertEquals(7, suggestFoodTags("Ayam goreng dengan bayam"))
        assertEquals(0, suggestFoodTags("Nasi putih"))
    }
}
