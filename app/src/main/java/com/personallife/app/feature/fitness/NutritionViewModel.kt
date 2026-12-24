package com.personallife.app.feature.fitness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.fitness.*
import com.personallife.app.core.data.you.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel

data class NutritionUiState(
    val day: Long = LocalDateTime.now().toLocalDate().toEpochDay(),
    val minute: Int = LocalDateTime.now().let { it.hour * 60 + it.minute },
    val meals: List<MealWithFoods> = emptyList(),
    val water: Map<Long, Int> = emptyMap(),
    val favorites: List<FoodFavorite> = emptyList(),
    val target: Int = 8,
    val busy: Boolean = false,
    val undoId: Long? = null,
) {
    fun mealsOn(date: Long) = meals.filter { it.meal.day == date }
    fun summary(date: Long) = nutritionSummary(mealsOn(date), water[date] ?: 0, target)
    val currentMeals get() = mealsOn(day)
    val yesterdayFoods get() = mealsOn(day - 1).filterNot { it.meal.skipped }.flatMap { it.foods }
    val recordedMeals get() = currentMeals.count { it.meal.slot != MealSlot.SNACK && it.recorded }
    val nextSlot get() = nextMealSlot(currentMeals, minute)
}

sealed interface NutritionEvent {
    data class Record(val slot: MealSlot, val food: Food, val favorite: Boolean = false, val quick: Boolean = false) : NutritionEvent
    data class Skip(val slot: MealSlot, val skipped: Boolean) : NutritionEvent
    data class Remove(val id: Long) : NutritionEvent
    data class WaterSet(val glasses: Int) : NutritionEvent
    data class WaterDelta(val delta: Int) : NutritionEvent
    data class Target(val glasses: Int) : NutritionEvent
    data object Undo : NutritionEvent
    data object DismissUndo : NutritionEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NutritionViewModel @Inject constructor(
    private val meals: MealRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    private val time = flow {
        while (true) { emit(LocalDateTime.now()); delay(5_000) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LocalDateTime.now())
    private val days = time.map { it.toLocalDate().toEpochDay() }.distinctUntilChanged()
    private val data = days.flatMapLatest { day ->
        combine(meals.history(day - 6, day), meals.waterHistory(day - 6, day), meals.favorites(), settings.waterTarget) { history, water, favorites, target ->
            NutritionUiState(day = day, meals = history, water = water.associate { it.day to it.glasses }, favorites = favorites, target = target)
        }
    }
    data class Feedback(val message: String, val closeEditor: Boolean = false)
    private val notices = Channel<Feedback>(Channel.BUFFERED)
    val feedback = notices.receiveAsFlow()

    private data class WriteState(val busy: Boolean = false, val undoId: Long? = null)
    private val writes = MutableStateFlow(WriteState())
    val state = combine(data, time, writes) { daily, time, write ->
        daily.copy(minute = time.hour * 60 + time.minute, busy = write.busy, undoId = write.undoId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NutritionUiState())

    fun onEvent(event: NutritionEvent) {
        val day = state.value.day
        when (event) {
            is NutritionEvent.Record -> write {
                val id = meals.record(day, event.slot, event.food, event.favorite)
                writes.update { it.copy(undoId = id.takeIf { event.quick }) }
                notices.send(Feedback(if (event.quick) "Makanan tercatat" else "Makanan tersimpan", true))
            }
            is NutritionEvent.Skip -> write {
                meals.setSkipped(day, event.slot, event.skipped)
                writes.update { it.copy(undoId = null) }
                notices.send(Feedback(if (event.skipped) "Ditandai tidak makan" else "Slot makan dipulihkan", true))
            }
            is NutritionEvent.Remove -> write {
                meals.deleteFood(event.id)
                writes.update { it.copy(undoId = null) }
                notices.send(Feedback("Makanan dihapus"))
            }
            is NutritionEvent.WaterSet -> write { meals.setWater(day, event.glasses) }
            is NutritionEvent.WaterDelta -> write { meals.adjustWater(day, event.delta) }
            is NutritionEvent.Target -> write {
                settings.setWaterTarget(event.glasses)
                notices.send(Feedback("Target air tersimpan"))
            }
            NutritionEvent.Undo -> writes.value.undoId?.let { id -> write {
                meals.deleteFood(id)
                writes.update { it.copy(undoId = null) }
                notices.send(Feedback("Pencatatan dibatalkan"))
            } }
            NutritionEvent.DismissUndo -> writes.update { it.copy(undoId = null) }
        }
    }

    private fun write(operation: suspend () -> Unit) {
        val before = writes.value
        if (before.busy || !writes.compareAndSet(before, before.copy(busy = true))) return
        viewModelScope.launch {
            try { operation() } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { notices.send(Feedback("Catatan nutrisi gagal disimpan. Coba lagi.")) }
            finally { writes.update { it.copy(busy = false) } }
        }
    }
}
