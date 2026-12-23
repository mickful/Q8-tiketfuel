package com.example.tiketfuel.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiketfuel.data.settings.AppSettings
import com.example.tiketfuel.data.settings.SettingsRepository
import com.example.tiketfuel.ui.theme.AccentColor
import com.example.tiketfuel.ui.theme.DarkModePref
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Reads and writes the settings; the theme in `MainActivity` follows the same flow, so changes apply at once. */
class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    val settings: StateFlow<AppSettings> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun selectAccent(accent: AccentColor) {
        viewModelScope.launch { repository.setAccent(accent) }
    }

    fun selectDarkMode(darkMode: DarkModePref) {
        viewModelScope.launch { repository.setDarkMode(darkMode) }
    }
}
