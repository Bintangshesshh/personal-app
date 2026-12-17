package com.personallife.app.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.personallife.app.core.data.task.TaskDao
import com.personallife.app.core.data.you.LocalSettings
import com.personallife.app.core.data.you.SettingsRepository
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
            .build()
}
