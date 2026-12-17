package com.personallife.app.core.data

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.personallife.app.core.data.fitness.Food
import com.personallife.app.core.data.fitness.LocationPoint
import com.personallife.app.core.data.fitness.MealEntry
import com.personallife.app.core.data.fitness.StepsDaily
import com.personallife.app.core.data.fitness.WorkoutExercise
import com.personallife.app.core.data.fitness.WorkoutSession
import com.personallife.app.core.data.journal.Attachment
import com.personallife.app.core.data.journal.MoodEntry
import com.personallife.app.core.data.journal.Note
import com.personallife.app.core.data.journal.Tag
import com.personallife.app.core.data.task.Task
import com.personallife.app.core.data.task.TaskDao
import com.personallife.app.core.data.you.FavoriteContact
import com.personallife.app.core.data.you.QuickApp

@Database(
    entities = [
        Task::class, Note::class, Tag::class, Attachment::class, MoodEntry::class,
        MealEntry::class, Food::class, WorkoutSession::class, WorkoutExercise::class,
        StepsDaily::class, LocationPoint::class, QuickApp::class, FavoriteContact::class,
    ],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
abstract class LifeDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
}
