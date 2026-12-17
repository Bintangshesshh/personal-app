package com.personallife.app.core.data.you

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK;
    companion object {
        fun fromStored(value: String?) = entries.find { it.name == value } ?: SYSTEM
    }

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

data class Profile(val name: String = "", val steps: Int = 10_000, val calories: Int = 2_000)
data class BackupSettings(val folder: String? = null, val lastSuccess: Long? = null)

interface SettingsRepository {
    val theme: Flow<ThemeMode>
    val profile: Flow<Profile>
    val intervalSeconds: Flow<Int>
    val backup: Flow<BackupSettings>
    suspend fun setProfile(profile: Profile)
    suspend fun setInterval(seconds: Int)
    suspend fun setBackup(settings: BackupSettings)
    suspend fun setTheme(mode: ThemeMode)
}

class LocalSettings @Inject constructor(
    private val store: DataStore<Preferences>,
) : SettingsRepository {
    private val themeKey = stringPreferencesKey("theme")

    private val name = stringPreferencesKey("profile_name")
    private val steps = intPreferencesKey("target_steps")
    private val calories = intPreferencesKey("target_calories")
    private val interval = intPreferencesKey("interval_seconds")
    private val folder = stringPreferencesKey("backup_folder")
    private val lastBackup = longPreferencesKey("last_backup")
    private val data = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }
    override val theme = data.map { ThemeMode.fromStored(it[themeKey]) }
    override val profile = data.map { Profile(it[name].orEmpty(), it[steps] ?: 10_000, it[calories] ?: 2_000) }
    override val intervalSeconds = data.map { it[interval] ?: 30 }
    override val backup = data.map { BackupSettings(it[folder], it[lastBackup]) }

    override suspend fun setProfile(profile: Profile) {
        require(profile.steps > 0 && profile.calories > 0)
        store.edit {
            it[name] = profile.name.trim()
            it[steps] = profile.steps
            it[calories] = profile.calories
        }
    }

    override suspend fun setInterval(seconds: Int) {
        require(seconds > 0)
        store.edit { it[interval] = seconds }
    }

    override suspend fun setBackup(settings: BackupSettings) {
        store.edit {
            if (settings.folder == null) it.remove(folder) else it[folder] = settings.folder
            if (settings.lastSuccess == null) it.remove(lastBackup) else it[lastBackup] = settings.lastSuccess
        }
    }

    override suspend fun setTheme(mode: ThemeMode) {
        store.edit { it[themeKey] = mode.name }
    }
}
