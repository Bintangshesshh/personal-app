package com.personallife.app.feature.you

import com.personallife.app.core.data.you.*

data class YouUiState(
    val apps: List<QuickApp> = emptyList(),
    val contacts: List<FavoriteContact> = emptyList(),
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val name: String = "", val steps: Int = 10000, val calories: Int = 2000,
    val backupFolder: String? = null, val lastBackup: Long? = null,
    val error: String? = null,
)
sealed interface YouEvent {
    data class SaveApp(val app: QuickApp) : YouEvent
    data class RemoveApp(val id: Long) : YouEvent
    data class Order(val apps: List<QuickApp>) : YouEvent
    data class SaveContact(val contact: FavoriteContact) : YouEvent
    data class RemoveContact(val id: Long) : YouEvent
    data class Profile(val name: String, val steps: Int, val calories: Int) : YouEvent
    data class Theme(val mode: ThemeMode) : YouEvent
    data class Export(val folder: String) : YouEvent
    data class RestoreConfirmed(val uri: String) : YouEvent
}
