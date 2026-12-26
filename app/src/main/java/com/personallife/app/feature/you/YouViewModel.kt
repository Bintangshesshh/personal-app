package com.personallife.app.feature.you

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.you.*
import com.personallife.app.core.data.focus.PillarTargets
import com.personallife.app.core.data.BackupJson
import com.personallife.app.core.data.fitness.PhoneStepsSource
import com.personallife.app.core.data.task.TaskRepository
import com.personallife.app.core.data.task.ReminderScheduler
import org.json.JSONObject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

data class YouAppsState(
    val apps: List<QuickApp> = emptyList(),
    val contacts: List<FavoriteContact> = emptyList(),
    val focusMode: Boolean = false,
    val profile: Profile = Profile(),
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val material: MaterialMode = MaterialMode.TINTED,
    val targets: PillarTargets = PillarTargets(),
    val waterTarget: Int = 8,
    val backup: BackupSettings = BackupSettings(),
    val busy: Boolean = false,
    val message: String? = null,
)

private data class YouPreferences(
    val profile: Profile,
    val theme: ThemeMode,
    val material: MaterialMode,
    val targets: PillarTargets,
    val waterTarget: Int,
    val backup: BackupSettings,
)
private data class YouCoreState(
    val apps: List<QuickApp>, val contacts: List<FavoriteContact>, val focusMode: Boolean, val preferences: YouPreferences,
)

@HiltViewModel
class YouViewModel @Inject constructor(
    private val apps: QuickAppRepository,
    private val contacts: FavoriteContactRepository,
    private val settings: SettingsRepository,
    private val backup: BackupJson,
    private val tasks: TaskRepository,
    private val reminders: ReminderScheduler,
    private val live: com.personallife.app.core.data.fitness.LiveRepository,
    private val rest: com.personallife.app.core.data.fitness.RestAlarm,
    private val phoneSteps: PhoneStepsSource,
    val health: com.personallife.app.core.data.fitness.HealthStepsClient,
) : ViewModel() {
    private val busy = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val message = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val preferences = combine(
        combine(settings.profile, settings.theme) { profile, theme -> profile to theme },
        combine(settings.material, settings.pillarTargets) { material, targets -> material to targets },
        settings.waterTarget,
        settings.backup,
    ) { profileTheme, materialTargets, water, backupSettings ->
        YouPreferences(profileTheme.first, profileTheme.second, materialTargets.first, materialTargets.second, water, backupSettings)
    }
    private val core = combine(apps.observe(), contacts.observe(), settings.focusMode, preferences, ::YouCoreState)
    val state = combine(core, busy, message) { current, writing, notice ->
        val prefs = current.preferences
        YouAppsState(current.apps, current.contacts, current.focusMode, prefs.profile, prefs.theme, prefs.material, prefs.targets, prefs.waterTarget, prefs.backup, writing, notice)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), YouAppsState())

    private fun write(action: suspend () -> String?) {
        if (!busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try { message.value = action() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message.value = "Perubahan gagal disimpan. Coba lagi." }
            finally { busy.value = false }
        }
    }

    fun addApp(name: String, packageName: String, category: QuickAppCategory) = write {
        val current = state.value.apps
        if (current.none { it.packageName == packageName }) {
            apps.save(QuickApp(name = name, packageName = packageName,
                position = (current.maxOfOrNull { it.position } ?: -1) + 1, category = category))
        }
        "Aplikasi ditambahkan."
    }
    fun removeApp(id: Long) = write { apps.delete(id); "Aplikasi dihapus." }
    fun moveApp(id: Long, direction: Int) = write {
        val list = state.value.apps
        val from = list.indexOfFirst { it.id == id }
        val to = (from + direction).coerceIn(0, list.lastIndex)
        if (from >= 0 && from != to) {
            val reordered = list.toMutableList().apply { add(to, removeAt(from)) }
            apps.reorder(reordered)
        }
        null
    }
    fun saveContact(name: String, messenger: Messenger, address: String, onSaved: () -> Unit) = write {
        val value = requireNotNull(contactAddress(messenger, address))
        require(name.isNotBlank())
        contacts.save(FavoriteContact(name = name.trim(), messenger = messenger, address = value))
        onSaved()
        "Kontak ditambahkan."
    }
    fun removeContact(id: Long) = write { contacts.delete(id); "Kontak dihapus." }
    fun clearMessage() { message.value = null }

    fun setFocusMode(enabled: Boolean) = write { settings.setFocusMode(enabled); null }

    fun saveProfileTargets(name: String, targets: PillarTargets, water: Int) = write {
        require(name.isNotBlank() && name.length <= 40)
        settings.setTargets(targets, water)
        settings.setProfile(state.value.profile.copy(name = name.trim()))
        "Profil dan target disimpan."
    }

    fun saveProfile(name: String) = write {
        require(name.trim().isNotEmpty() && name.trim().length <= 40)
        settings.setProfile(state.value.profile.copy(name = name.trim()))
        "Nama profil disimpan."
    }
    fun saveProfilePhoto(uri: String) = write {
        require(uri.startsWith("content://"))
        settings.setProfile(state.value.profile.copy(photoUri = uri))
        "Foto profil diperbarui."
    }
    fun setTheme(mode: ThemeMode) = write { settings.setTheme(mode); null }
    fun setMaterial(mode: MaterialMode) = write { settings.setMaterial(mode); null }
    fun saveTargets(targets: PillarTargets, waterTarget: Int) = write {
        settings.setTargets(targets, waterTarget)
        "Target disimpan."
    }

    suspend fun exportBackup(): String {
        val prefs = preferences.first()
        val interval = settings.intervalSeconds.first()
        val snapshot = JSONObject()
            .put("profileName", prefs.profile.name)
            .put("profilePhotoUri", prefs.profile.photoUri ?: JSONObject.NULL)
            .put("stepsTarget", prefs.profile.steps)
            .put("caloriesTarget", prefs.profile.calories)
            .put("theme", prefs.theme.name)
            .put("material", prefs.material.name)
            .put("academicTarget", prefs.targets.academic)
            .put("codingTarget", prefs.targets.coding)
            .put("readingTarget", prefs.targets.reading)
            .put("workoutTarget", prefs.targets.workout)
            .put("waterTarget", prefs.waterTarget)
            .put("focusMode", settings.focusMode.first())
            .put("intervalSeconds", interval)
            .put("bookCovers", JSONObject().apply {
                settings.bookCovers.first().forEach { (bookId, uri) -> put(bookId.toString(), uri) }
            })
            // SAF URIs and timestamps describe this device and must not migrate.
        return backup.export(snapshot)
    }

    suspend fun restoreBackup(json: String) {
        val root = JSONObject(json)
        val snapshot = root.optJSONObject("settings")?.let(::parseSettings)
        withContext(NonCancellable) {
            val oldTasks = tasks.tasks.first()
            val previous = live.load()
            backup.restore(json)
            previous?.let { rest.cancel(it.start) }
            rest.restore(live.load())
            phoneSteps.resetBaseline()
            snapshot?.let {
                settings.setProfile(it.profile.copy(photoUri = if (it.hasProfilePhotoUri) it.profile.photoUri else settings.profile.first().photoUri))
                it.bookCovers?.let { covers -> settings.setBookCovers(covers) }
                settings.setTheme(it.theme)
                settings.setMaterial(it.material)
                settings.setTargets(it.targets, it.waterTarget)
                settings.setFocusMode(it.focusMode)
                settings.setInterval(it.intervalSeconds)
                settings.setBackup(it.backup)
            }
            val restored = tasks.tasks.first()
            (oldTasks.map { it.id } - restored.map { it.id }.toSet()).forEach { reminders.update(it, null) }
            restored.forEach { reminders.update(it.id, it) }
        }
    }
    suspend fun recordBackup(uri: String) {
        settings.setBackup(BackupSettings(uri, System.currentTimeMillis()))
    }

    private data class SettingsSnapshot(
        val profile: Profile, val theme: ThemeMode, val material: MaterialMode,
        val targets: PillarTargets, val waterTarget: Int, val focusMode: Boolean,
        val intervalSeconds: Int, val backup: BackupSettings,
        val hasProfilePhotoUri: Boolean, val bookCovers: Map<Long, String>?,
    )

    private fun parseSettings(json: JSONObject): SettingsSnapshot {
        val profilePhoto = json.optString("profilePhotoUri").takeIf { json.has("profilePhotoUri") && !json.isNull("profilePhotoUri") }
        require(profilePhoto == null || profilePhoto.startsWith("content://"))
        val profile = Profile(json.getString("profileName"), json.getInt("stepsTarget"), json.getInt("caloriesTarget"), profilePhoto)
        require(profile.name.isNotBlank() && profile.name.length <= 40 && profile.steps in 1..100_000 && profile.calories in 1..99_999)
        val theme = ThemeMode.valueOf(json.getString("theme"))
        val material = MaterialMode.valueOf(json.getString("material"))
        val targets = PillarTargets(json.getInt("academicTarget"), json.getInt("codingTarget"), json.getInt("readingTarget"), json.getInt("workoutTarget"))
        val water = json.getInt("waterTarget").also { require(it in 1..99) }
        val interval = json.getInt("intervalSeconds").also { require(it in 1..3600) }
        val coversJson = json.optJSONObject("bookCovers")
        val covers = coversJson?.let { source -> buildMap {
            source.keys().forEach { key ->
                val id = key.toLongOrNull() ?: error("ID cover buku tidak valid")
                val uri = source.getString(key)
                require(id > 0 && uri.startsWith("content://"))
                put(id, uri)
            }
        } }
        return SettingsSnapshot(profile, theme, material, targets, water, json.getBoolean("focusMode"), interval, BackupSettings(),
            json.has("profilePhotoUri"), covers)
    }
}

internal fun contactAddress(messenger: Messenger, address: String): String? = when (messenger) {
    Messenger.WHATSAPP -> address.trim().removePrefix("+").filterNot { it in " -()" }
        .takeIf { it.matches(Regex("[0-9]{6,15}")) }
    Messenger.TELEGRAM -> address.trim().removePrefix("@")
        .takeIf { it.matches(Regex("[A-Za-z0-9_]{5,32}")) }
}
