package com.personallife.app.core.data.you

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.focus.PillarDayTarget
import com.personallife.app.core.data.focus.FocusRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONObject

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

enum class MaterialMode { TINTED, SOLID, CLEAR;
    companion object { fun fromStored(value: String?) = entries.find { it.name == value } ?: TINTED }
}

data class Profile(val name: String = "Nara", val steps: Int = 10_000, val calories: Int = 2_000, val photoUri: String? = null)
data class BackupSettings(val folder: String? = null, val lastSuccess: Long? = null)

interface SettingsRepository {
    val theme: Flow<ThemeMode>
    val material: Flow<MaterialMode>
    val profile: Flow<Profile>
    val bookCovers: Flow<Map<Long, String>>
    val intervalSeconds: Flow<Int>
    val backup: Flow<BackupSettings>
    val pillarTargets: Flow<PillarTargets>
    val focusMode: Flow<Boolean>
    val waterTarget: Flow<Int>
    suspend fun setWaterTarget(glasses: Int)
    suspend fun setFocusMode(enabled: Boolean)
    suspend fun setProfile(profile: Profile)
    suspend fun setBookCover(bookId: Long, uri: String)
    suspend fun setBookCovers(covers: Map<Long, String>)
    suspend fun setInterval(seconds: Int)
    suspend fun setBackup(settings: BackupSettings)
    suspend fun setTheme(mode: ThemeMode)
    suspend fun setMaterial(mode: MaterialMode)
    suspend fun setPillarTargets(targets: PillarTargets)
    suspend fun setTargets(targets: PillarTargets, waterGlasses: Int)
}

class LocalSettings @Inject constructor(
    private val store: DataStore<Preferences>,
    private val focus: FocusRepository,
) : SettingsRepository {
    private val waterTargetKey = intPreferencesKey("target_water_glasses")
    private val focusModeKey = booleanPreferencesKey("focus_mode")
    private val themeKey = stringPreferencesKey("theme")
    private val materialKey = stringPreferencesKey("material")

    private val name = stringPreferencesKey("profile_name")
    private val steps = intPreferencesKey("target_steps")
    private val calories = intPreferencesKey("target_calories")
    private val profilePhoto = stringPreferencesKey("profile_photo_uri")
    private val bookCoverUris = stringPreferencesKey("book_cover_uris")
    private val interval = intPreferencesKey("interval_seconds")
    private val folder = stringPreferencesKey("backup_folder")
    private val lastBackup = longPreferencesKey("last_backup")
    private val academicTarget = intPreferencesKey("target_academic_minutes")
    private val codingTarget = intPreferencesKey("target_coding_minutes")
    private val readingTarget = intPreferencesKey("target_reading_pages")
    private val workoutTarget = intPreferencesKey("target_workout_sets")
    private val data = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }
    override val theme = data.map { ThemeMode.fromStored(it[themeKey]) }
    override val material = data.map { MaterialMode.fromStored(it[materialKey]) }
    override val profile = data.map { Profile(it[name]?.takeIf(String::isNotBlank) ?: "Nara", it[steps] ?: 10_000, it[calories] ?: 2_000, it[profilePhoto]) }
    override val bookCovers = data.map { prefs ->
        val json = runCatching { JSONObject(prefs[bookCoverUris] ?: "{}") }.getOrElse { JSONObject() }
        buildMap {
            json.keys().forEach { key ->
                val id = key.toLongOrNull()
                val uri = json.optString(key).takeIf { it.startsWith("content://") }
                if (id != null && id > 0 && uri != null) put(id, uri)
            }
        }
    }
    override val intervalSeconds = data.map { it[interval] ?: 30 }
    override val backup = data.map { BackupSettings(it[folder], it[lastBackup]) }
    override val waterTarget = data.map { it[waterTargetKey]?.takeIf { value -> value in 1..99 } ?: 8 }
    override suspend fun setWaterTarget(glasses: Int) {
        require(glasses in 1..99)
        store.edit { it[waterTargetKey] = glasses }
    }
    override val focusMode = data.map { it[focusModeKey] ?: false }
    override suspend fun setFocusMode(enabled: Boolean) { store.edit { it[focusModeKey] = enabled } }
    override val pillarTargets = data.map { prefs ->
        PillarTargets(
            prefs[academicTarget]?.takeIf { it in 1..9999 } ?: 60,
            prefs[codingTarget]?.takeIf { it in 1..9999 } ?: 60,
            prefs[readingTarget]?.takeIf { it in 1..9999 } ?: 15,
            prefs[workoutTarget]?.takeIf { it in 1..9999 } ?: 10,
        )
    }

    override suspend fun setPillarTargets(targets: PillarTargets) {
        focus.saveDayTarget(PillarDayTarget(LocalDate.now().toEpochDay(), pillarTargets.first()))
        store.edit {
            it[academicTarget] = targets.academic
            it[codingTarget] = targets.coding
            it[readingTarget] = targets.reading
            it[workoutTarget] = targets.workout
        }
    }

    override suspend fun setTargets(targets: PillarTargets, waterGlasses: Int) {
        require(waterGlasses in 1..99)
        // Validate both values before touching the daily snapshot or DataStore.
        PillarTargets(targets.academic, targets.coding, targets.reading, targets.workout)
        val previous = pillarTargets.first()
        focus.saveDayTarget(PillarDayTarget(LocalDate.now().toEpochDay(), previous))
        store.edit {
            it[academicTarget] = targets.academic
            it[codingTarget] = targets.coding
            it[readingTarget] = targets.reading
            it[workoutTarget] = targets.workout
            it[waterTargetKey] = waterGlasses
        }
    }

    override suspend fun setProfile(profile: Profile) {
        require(profile.steps > 0 && profile.calories > 0)
        store.edit {
            it[name] = profile.name.trim()
            it[steps] = profile.steps
            it[calories] = profile.calories
            if (profile.photoUri == null) it.remove(profilePhoto) else it[profilePhoto] = profile.photoUri
        }
    }

    override suspend fun setBookCover(bookId: Long, uri: String) {
        require(bookId > 0 && uri.startsWith("content://"))
        setBookCovers(bookCovers.first() + (bookId to uri))
    }

    override suspend fun setBookCovers(covers: Map<Long, String>) {
        require(covers.all { (id, uri) -> id > 0 && uri.startsWith("content://") })
        val json = JSONObject().apply { covers.forEach { (id, uri) -> put(id.toString(), uri) } }
        store.edit { prefs ->
            prefs[bookCoverUris] = json.toString()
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
    override suspend fun setMaterial(mode: MaterialMode) {
        store.edit { it[materialKey] = mode.name }
    }
}
