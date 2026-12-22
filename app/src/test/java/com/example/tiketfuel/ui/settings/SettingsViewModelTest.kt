package com.example.tiketfuel.ui.settings

import com.example.tiketfuel.data.settings.AppSettings
import com.example.tiketfuel.data.settings.SettingsRepository
import com.example.tiketfuel.testing.MainDispatcherRule
import com.example.tiketfuel.ui.theme.AccentColor
import com.example.tiketfuel.ui.theme.DarkModePref
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private class FakeSettingsRepository : SettingsRepository {
        val state = MutableStateFlow(AppSettings())
        override val settings: Flow<AppSettings> = state
        override suspend fun setAccent(accent: AccentColor) = state.update { it.copy(accent = accent) }
        override suspend fun setDarkMode(darkMode: DarkModePref) = state.update { it.copy(darkMode = darkMode) }
    }

    @Test
    fun `starts with the defaults`() = runTest {
        val viewModel = SettingsViewModel(FakeSettingsRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.settings.collect {} }
        assertEquals(AppSettings(AccentColor.GIALLO, DarkModePref.SYSTEM), viewModel.settings.value)
    }

    @Test
    fun `choices are written to the repository and come back in the state`() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.settings.collect {} }

        viewModel.selectAccent(AccentColor.CORALLO)
        viewModel.selectDarkMode(DarkModePref.DARK)

        assertEquals(AppSettings(AccentColor.CORALLO, DarkModePref.DARK), repository.state.value)
        assertEquals(AppSettings(AccentColor.CORALLO, DarkModePref.DARK), viewModel.settings.value)
    }
}
