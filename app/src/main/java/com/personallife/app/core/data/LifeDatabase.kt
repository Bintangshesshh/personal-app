package com.personallife.app.core.data

import androidx.room.AutoMigration
import com.personallife.app.core.data.growth.*
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.migration.AutoMigrationSpec
import androidx.room.RoomDatabase
import com.personallife.app.core.data.fitness.Food
import com.personallife.app.core.data.fitness.FoodFavorite
import com.personallife.app.core.data.fitness.WaterLog
import com.personallife.app.core.data.fitness.suggestFoodTags
import com.personallife.app.core.data.fitness.LocationPoint
import com.personallife.app.core.data.fitness.MealEntry
import com.personallife.app.core.data.fitness.StepsDaily
import com.personallife.app.core.data.fitness.WorkoutExercise
import com.personallife.app.core.data.fitness.WorkoutSession
import com.personallife.app.core.data.insight.InsightDao
import com.personallife.app.core.data.insight.InsightState
import com.personallife.app.core.data.journal.Attachment
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.Tag
import com.personallife.app.core.data.focus.FocusDao
import com.personallife.app.core.data.focus.FocusDraft
import com.personallife.app.core.data.focus.FocusSession
import com.personallife.app.core.data.focus.PillarDayTarget
import com.personallife.app.core.data.task.Task
import com.personallife.app.core.data.task.TaskDao
import com.personallife.app.core.data.you.FavoriteContact
import com.personallife.app.core.data.you.QuickApp

@Database(
    entities = [
        com.personallife.app.core.data.insight.PersonalInsight::class,
        Habit::class, HabitLog::class, Book::class, ReadingLog::class, MovementBreak::class,
        FollowUp::class, LiveDraft::class,
        Task::class, Note::class, Tag::class, Attachment::class,
        MealEntry::class, Food::class, WorkoutSession::class, WorkoutExercise::class,
        WaterLog::class, FoodFavorite::class,
        StepsDaily::class, LocationPoint::class, QuickApp::class, FavoriteContact::class,
        FocusSession::class, FocusDraft::class, PillarDayTarget::class, InsightState::class,
    ],
    version = 12,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4, spec = RemoveMoodMigration::class),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7, spec = FocusDaysMigration::class),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10, spec = NutritionMigration::class),
        AutoMigration(from = 10, to = 11), AutoMigration(from = 11, to = 12),
    ],
    exportSchema = true,
)
abstract class LifeDatabase : RoomDatabase() {
    abstract fun growth(): GrowthDao
    abstract fun tasks(): TaskDao
    abstract fun focus(): FocusDao
    abstract fun insights(): InsightDao
    abstract fun notes(): com.personallife.app.core.data.journal.NoteDao
    abstract fun meals(): com.personallife.app.core.data.fitness.MealDao
    abstract fun workouts(): com.personallife.app.core.data.fitness.WorkoutDao
    abstract fun steps(): com.personallife.app.core.data.fitness.StepsDao
    abstract fun points(): com.personallife.app.core.data.fitness.LocationDao
    abstract fun apps(): com.personallife.app.core.data.you.QuickAppDao
    abstract fun contacts(): com.personallife.app.core.data.you.FavoriteContactDao
}

@DeleteTable(tableName = "moods")
class RemoveMoodMigration : AutoMigrationSpec

/** Legacy timestamps have no recorded zone. Resolve their day once at migration. */
class FocusDaysMigration : AutoMigrationSpec {
    override fun onPostMigrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("UPDATE workouts SET day = CAST(julianday(date(startedAt / 1000, 'unixepoch', 'localtime')) - 2440587.5 AS INTEGER)")
        db.execSQL("UPDATE active_focus SET startDay = CAST(julianday(date(startedAt / 1000, 'unixepoch', 'localtime')) - 2440587.5 AS INTEGER) WHERE startedAt != 0")
        db.execSQL("UPDATE active_focus SET inputMinutes = CASE WHEN limitSec > 0 THEN limitSec / 60 ELSE 25 END, custom = CASE WHEN source = 'TIMER' AND limitSec NOT IN (1500, 3000) THEN 1 ELSE 0 END")
        backfillPillarTargets(db)
    }
}

internal fun backfillPillarTargets(db: androidx.sqlite.db.SupportSQLiteDatabase) {
    db.execSQL("""INSERT OR IGNORE INTO pillar_day_targets (day, academic, coding, reading, workout)
        SELECT day, 60, 60, 15, 10 FROM (SELECT day FROM workouts UNION SELECT day FROM focus_sessions)""")
}

class NutritionMigration : AutoMigrationSpec {
    override fun onPostMigrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("UPDATE foods SET minute = (SELECT minute FROM meals WHERE meals.id=foods.mealId)")
        db.query("SELECT id, description FROM foods").use { cursor ->
            while (cursor.moveToNext()) {
                db.execSQL("UPDATE foods SET tags=? WHERE id=?", arrayOf<Any>(suggestFoodTags(cursor.getString(1)), cursor.getLong(0)))
            }
        }
    }
}
