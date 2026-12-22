package com.personallife.app.feature.you

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.you.*
import com.personallife.app.core.data.focus.PillarTargets
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class YouAppsState(
    val apps: List<QuickApp> = emptyList(),
    val contacts: List<FavoriteContact> = emptyList(),
    val focusMode: Boolean = false,
    val profile: Profile = Profile(),
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val material: MaterialMode = MaterialMode.TINTED,
    val targets: PillarTargets = PillarTargets(),
    val waterTarget: Int = 8,
    val busy: Boolean = false,
    val message: String? = null,
)

private data class YouPreferences(
    val profile: Profile,
    val theme: ThemeMode,
    val material: MaterialMode,
    val targets: PillarTargets,
    val waterTarget: Int,
)
private data class YouCoreState(
    val apps: List<QuickApp>, val contacts: List<FavoriteContact>, val focusMode: Boolean, val preferences: YouPreferences,
)

@HiltViewModel
class YouViewModel @Inject constructor(
    private val apps: QuickAppRepository,
    private val contacts: FavoriteContactRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    private val busy = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val message = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val preferences = combine(
        combine(settings.profile, settings.theme) { profile, theme -> profile to theme },
        combine(settings.material, settings.pillarTargets) { material, targets -> material to targets },
        settings.waterTarget,
    ) { profileTheme, materialTargets, water ->
        YouPreferences(profileTheme.first, profileTheme.second, materialTargets.first, materialTargets.second, water)
    }
    private val core = combine(apps.observe(), contacts.observe(), settings.focusMode, preferences, ::YouCoreState)
    val state = combine(core, busy, message) { current, writing, notice ->
        val prefs = current.preferences
        YouAppsState(current.apps, current.contacts, current.focusMode, prefs.profile, prefs.theme, prefs.material, prefs.targets, prefs.waterTarget, writing, notice)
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
    fun saveContact(name: String, messenger: Messenger, address: String) = write {
        val value = address.trim().removePrefix("@").removePrefix("+")
        val valid = when (messenger) {
            Messenger.WHATSAPP -> value.matches(Regex("[0-9]{6,15}"))
            Messenger.TELEGRAM -> value.matches(Regex("[A-Za-z0-9_]{5,32}"))
        }
        require(name.isNotBlank() && valid)
        contacts.save(FavoriteContact(name = name.trim(), messenger = messenger, address = value))
        "Kontak ditambahkan."
    }
    fun removeContact(id: Long) = write { contacts.delete(id); "Kontak dihapus." }
    fun clearMessage() { message.value = null }

    fun saveProfile(name: String) = write {
        require(name.trim().isNotEmpty() && name.trim().length <= 40)
        settings.setProfile(state.value.profile.copy(name = name.trim()))
        "Nama profil disimpan."
    }
    fun setTheme(mode: ThemeMode) = write { settings.setTheme(mode); null }
    fun setMaterial(mode: MaterialMode) = write { settings.setMaterial(mode); null }
    fun saveTargets(targets: PillarTargets, waterTarget: Int) = write {
        settings.setPillarTargets(targets)
        settings.setWaterTarget(waterTarget)
        "Target disimpan."
    }
}
