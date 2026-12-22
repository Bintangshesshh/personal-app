package com.personallife.app.core.data.fitness

import java.util.Locale

enum class FoodTag(val bit: Int, val label: String, val testKey: Int, private val words: Regex) {
    PROTEIN(1, "Protein", 1, Regex("\\b(ayam|telur|tempe|tahu|ikan|tuna|tongkol|lele|udang|daging|sapi|susu|yogurt|yoghurt|kacang|salmon|keju|tofu|chicken|beef|egg)\\b", RegexOption.IGNORE_CASE)),
    PRODUCE(2, "Sayur/Buah", 4, Regex("\\b(sayur|buah|bayam|brokoli|kangkung|wortel|pisang|apel|jeruk|pepaya|mangga|salad|lalap|selada|tomat|capcay|gado[- ]gado|mentimun|buncis|alpukat|semangka|jambu|melon|nanas)\\b", RegexOption.IGNORE_CASE)),
    SWEET(4, "Manis/Gorengan", 3, Regex("\\b(goreng|gorengan|donat|donut|martabak manis|manis|es krim|boba|permen|sirup|soda|cokelat|coklat|kue|brownies|cookies)\\b", RegexOption.IGNORE_CASE));

    fun matches(name: String) = words.containsMatchIn(name)
}

fun suggestFoodTags(name: String): Int = FoodTag.entries.filter { it.matches(name) }.sumOf { it.bit }
fun Food.hasTag(tag: FoodTag) = tags and tag.bit != 0
fun favoriteKey(name: String) = name.trim().lowercase(Locale.ROOT)

val mainMealSlots = MealSlot.entries.filter { it != MealSlot.SNACK }
val MealWithFoods.recorded: Boolean get() = meal.skipped || foods.isNotEmpty()

fun nextMealSlot(meals: List<MealWithFoods>, minute: Int): MealSlot {
    val empty = mainMealSlots.filter { slot -> meals.none { it.meal.slot == slot && it.recorded } }
    return empty.lastOrNull { requireNotNull(it.plannedMinute) <= minute } ?: empty.firstOrNull() ?: MealSlot.SNACK
}

data class NutritionSummary(val water: Int, val target: Int, val foods: List<Food>) {
    val protein get() = foods.filter { it.hasTag(FoodTag.PROTEIN) }
    val produce get() = foods.filter { it.hasTag(FoodTag.PRODUCE) }
    val sweet get() = foods.filter { it.hasTag(FoodTag.SWEET) }
    val status get() = listOf(water >= target, protein.isNotEmpty(), produce.isNotEmpty(), foods.isNotEmpty() && sweet.isEmpty())
}

fun nutritionSummary(meals: List<MealWithFoods>, water: Int, target: Int) =
    NutritionSummary(water, target, meals.filterNot { it.meal.skipped }.flatMap { it.foods })
