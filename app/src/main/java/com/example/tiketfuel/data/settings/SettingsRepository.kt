package com.example.tiketfuel.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.tiketfuel.ui.theme.AccentColor
import com.example.tiketfuel.ui.theme.DarkModePref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** What the user can choose in the settings. Missing or unknown stored values mean the defaults. */
data class AppSettings(
    val accent: AccentColor = AccentColor.GIALLO,
    val darkMode: DarkModePref = DarkModePref.SYSTEM,
)

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setAccent(accent: AccentColor)
    suspend fun setDarkMode(darkMode: DarkModePref)
}

private val ACCENT_KEY = stringPreferencesKey("accent")
private val DARK_MODE_KEY = stringPreferencesKey("dark_mode")

/** Reads the settings out of preferences; anything not recognized falls back to the default. */
internal fun Preferences.toAppSettings(): AppSettings = AppSettings(
    accent = AccentColor.entries.firstOrNull { it.name == this[ACCENT_KEY] } ?: AccentColor.GIALLO,
    darkMode = DarkModePref.entries.firstOrNull { it.name == this[DARK_MODE_KEY] } ?: DarkModePref.SYSTEM,
)

class DataStoreSettingsRepository(private val store: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<AppSettings> = store.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { it.toAppSettings() }

    override suspend fun setAccent(accent: AccentColor) {
        store.edit { it[ACCENT_KEY] = accent.name }
    }

    override suspend fun setDarkMode(darkMode: DarkModePref) {
        store.edit { it[DARK_MODE_KEY] = darkMode.name }
    }
}

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

fun createSettingsRepository(context: Context): SettingsRepository =
    DataStoreSettingsRepository(context.applicationContext.settingsDataStore)
