package com.personallife.app.core.data.fitness

import androidx.room.ColumnInfo
import androidx.room.Entity
import java.time.Instant
import java.time.ZoneId
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MealSlot(val label: String, val plannedMinute: Int?, val testKey: String) {
    MORNING("Pagi", 450, "morning"), MIDDAY("Siang", 735, "noon"), EVENING("Sore", 1110, "evening"), SNACK("Camilan", null, "night"),
}

@Entity(tableName = "meals", indices = [Index("day", "slot", unique = true)])
data class MealEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val slot: MealSlot,
    val minute: Int,
    val skipped: Boolean = false,
)

@Entity(
    tableName = "foods",
    indices = [Index("mealId")],
    foreignKeys = [ForeignKey(MealEntry::class, ["id"], ["mealId"], onDelete = ForeignKey.CASCADE)],
)
data class Food(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mealId: Long,
    val description: String,
    val calories: Int? = null,
    @ColumnInfo(defaultValue = "0") val minute: Int = 0,
    @ColumnInfo(defaultValue = "0") val tags: Int = 0,
    val portion: String? = null,
)

@Entity(tableName = "water_logs")
data class WaterLog(@PrimaryKey val day: Long, val glasses: Int)

@Entity(tableName = "food_favorites")
data class FoodFavorite(
    @PrimaryKey val nameKey: String,
    val description: String,
    val tags: Int,
    val portion: String?,
    val calories: Int?,
    val updatedAt: Long,
)

@Entity(tableName = "workouts", indices = [Index("startedAt")])
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    @ColumnInfo(defaultValue = "0") val day: Long = Instant.ofEpochMilli(startedAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay(),
    val durationSec: Long? = null,
)

enum class ExerciseType(val label: String) { REPETISI("Repetisi"), DURASI("Durasi") }

@Entity(
    tableName = "exercises",
    indices = [Index("sessionId")],
    foreignKeys = [ForeignKey(WorkoutSession::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE)],
)
data class WorkoutExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val name: String,
    val sets: Int,
    val reps: Int,
    val weightKg: Double? = null,
    @ColumnInfo(defaultValue = "'REPETISI'") val type: ExerciseType = ExerciseType.REPETISI,
    @ColumnInfo(defaultValue = "0") val durationSec: Int = 0,
)

enum class StepSource { HEALTH_CONNECT, PHONE_SENSOR, REDMI_WATCH_DIRECT }

@Entity(tableName = "steps_daily")
data class StepsDaily(
    @PrimaryKey val day: Long,
    val steps: Long,
    val distanceMeters: Double?,
    val source: StepSource,
    val syncedAt: Long,
)

@Entity(tableName = "location_points")
data class LocationPoint(
    @PrimaryKey val timestamp: Long,
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float,
)
