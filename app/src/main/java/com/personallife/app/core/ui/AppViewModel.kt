package com.personallife.app.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personallife.app.core.data.you.SettingsRepository
import com.personallife.app.core.data.you.ThemeMode
import com.personallife.app.core.data.you.MaterialMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(val theme: ThemeMode = ThemeMode.SYSTEM, val material: MaterialMode = MaterialMode.TINTED)

sealed interface AppEvent {
    data class SetTheme(val mode: ThemeMode) : AppEvent
    data class SetMaterial(val mode: MaterialMode) : AppEvent
}

@HiltViewModel
class AppViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    val state = kotlinx.coroutines.flow.combine(settings.theme, settings.material, ::AppUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState())

    fun onEvent(event: AppEvent) {
        when (event) {
            is AppEvent.SetTheme -> viewModelScope.launch { settings.setTheme(event.mode) }
            is AppEvent.SetMaterial -> viewModelScope.launch { settings.setMaterial(event.mode) }
        }
    }
}
