package com.personallife.app.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.personallife.app.core.data.task.TaskDao
import com.personallife.app.core.data.task.AndroidReminders
import com.personallife.app.core.data.task.ReminderScheduler
import com.personallife.app.core.data.task.RoomTasks
import com.personallife.app.core.data.task.TaskRepository
import com.personallife.app.core.data.you.LocalSettings
import com.personallife.app.core.data.you.SettingsRepository
import com.personallife.app.core.data.focus.FocusRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.settings by preferencesDataStore("settings")

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    fun reminders(local: AndroidReminders): ReminderScheduler = local

    @Provides
    fun taskRepository(local: RoomTasks): TaskRepository = local

    @Provides
    fun notes(database: LifeDatabase): com.personallife.app.core.data.journal.NoteRepository = database.notes()

    @Provides
    fun focus(database: LifeDatabase): FocusRepository = database.focus()

    @Provides
    fun insights(local: com.personallife.app.core.data.insight.RoomInsights): com.personallife.app.core.data.insight.InsightRepository = local

    @Provides
    fun meals(database: LifeDatabase): com.personallife.app.core.data.fitness.MealRepository = database.meals()

    @Provides
    fun workouts(local: com.personallife.app.core.data.fitness.RoomWorkouts): com.personallife.app.core.data.fitness.WorkoutRepository = local

    @Provides
    fun steps(database: LifeDatabase): com.personallife.app.core.data.fitness.StepsRepository = database.steps()

    @Provides
    fun healthSteps(local: com.personallife.app.core.data.fitness.AndroidHealthStepsClient): com.personallife.app.core.data.fitness.HealthStepsClient = local

    @Provides
    fun phoneSteps(local: com.personallife.app.core.data.fitness.AndroidPhoneStepsSource): com.personallife.app.core.data.fitness.PhoneStepsSource = local

    @Provides
    fun points(database: LifeDatabase): com.personallife.app.core.data.fitness.LocationRepository = database.points()

    @Provides
    fun apps(database: LifeDatabase): com.personallife.app.core.data.you.QuickAppRepository = database.apps()

    @Provides
    fun contacts(database: LifeDatabase): com.personallife.app.core.data.you.FavoriteContactRepository = database.contacts()

    @Provides
    fun live(repository: com.personallife.app.core.data.fitness.RoomLive): com.personallife.app.core.data.fitness.LiveRepository = repository

    @Provides
    fun growth(database: LifeDatabase): com.personallife.app.core.data.growth.GrowthRepository = database.growth()

    @Provides
    fun tasks(database: LifeDatabase): TaskDao = database.tasks()

    @Provides
    @Singleton
    fun settingsRepository(local: LocalSettings): SettingsRepository = local

    @Provides
    @Singleton
    fun settings(@ApplicationContext context: Context): DataStore<Preferences> = context.settings

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): LifeDatabase =
        Room.databaseBuilder(context, LifeDatabase::class.java, "personal-life.db")
            .addCallback(com.personallife.app.core.data.journal.JournalDefaults)
            .build()
}
