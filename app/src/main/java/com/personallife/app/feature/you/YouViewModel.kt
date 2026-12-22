package com.personallife.app.feature.you

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.you.*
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
    val busy: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class YouViewModel @Inject constructor(
    private val apps: QuickAppRepository,
    private val contacts: FavoriteContactRepository,
    settings: SettingsRepository,
) : ViewModel() {
    private val busy = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val message = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val state = combine(apps.observe(), contacts.observe(), settings.focusMode, busy, message) { appList, contactList, focus, writing, notice ->
        YouAppsState(appList, contactList, focus, writing, notice)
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
}
