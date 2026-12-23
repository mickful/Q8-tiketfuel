package com.example.tiketfuel.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tiketfuel.ui.theme.AccentColor
import com.example.tiketfuel.ui.theme.DarkModePref
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val file get() = File(tmp.root, "settings.preferences_pb")

    private fun store() = PreferenceDataStoreFactory.create(produceFile = { file })

    @Test
    fun `nothing saved gives yellow and system`() = runTest {
        val repo = DataStoreSettingsRepository(store())
        assertEquals(AppSettings(AccentColor.GIALLO, DarkModePref.SYSTEM), repo.settings.first())
    }

    @Test
    fun `saved values come back`() = runTest {
        val store = store()
        val repo = DataStoreSettingsRepository(store)
        repo.setAccent(AccentColor.CORALLO)
        repo.setDarkMode(DarkModePref.DARK)
        assertEquals(AppSettings(AccentColor.CORALLO, DarkModePref.DARK), repo.settings.first())
    }

    @Test
    fun `changing one setting keeps the other`() = runTest {
        val repo = DataStoreSettingsRepository(store())
        repo.setDarkMode(DarkModePref.LIGHT)
        repo.setAccent(AccentColor.LILLA)
        assertEquals(AppSettings(AccentColor.LILLA, DarkModePref.LIGHT), repo.settings.first())
    }

    @Test
    fun `unknown stored values fall back to the defaults`() = runTest {
        val store = store()
        store.edit {
            it[stringPreferencesKey("accent")] = "VIOLA"
            it[stringPreferencesKey("dark_mode")] = "AUTO"
        }
        val repo = DataStoreSettingsRepository(store)
        assertEquals(AppSettings(AccentColor.GIALLO, DarkModePref.SYSTEM), repo.settings.first())
    }

    @Test
    fun `one unknown value does not reset the other`() = runTest {
        val store = store()
        store.edit {
            it[stringPreferencesKey("accent")] = "AZZURRO"
            it[stringPreferencesKey("dark_mode")] = "???"
        }
        assertEquals(AppSettings(AccentColor.AZZURRO, DarkModePref.SYSTEM), DataStoreSettingsRepository(store).settings.first())
    }
}
