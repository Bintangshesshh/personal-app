package com.personallife.app.core.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.migration.AutoMigrationSpec
import androidx.room.RoomDatabase
import com.personallife.app.core.data.fitness.Food
import com.personallife.app.core.data.fitness.LocationPoint
import com.personallife.app.core.data.fitness.MealEntry
import com.personallife.app.core.data.fitness.StepsDaily
import com.personallife.app.core.data.fitness.WorkoutExercise
import com.personallife.app.core.data.fitness.WorkoutSession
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
        Task::class, Note::class, Tag::class, Attachment::class,
        MealEntry::class, Food::class, WorkoutSession::class, WorkoutExercise::class,
        StepsDaily::class, LocationPoint::class, QuickApp::class, FavoriteContact::class,
        FocusSession::class, FocusDraft::class, PillarDayTarget::class,
    ],
    version = 6,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4, spec = RemoveMoodMigration::class),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
    ],
    exportSchema = true,
)
abstract class LifeDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun focus(): FocusDao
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
