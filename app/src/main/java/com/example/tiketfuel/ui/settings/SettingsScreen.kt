package com.example.tiketfuel.ui.settings

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.data.settings.AppSettings
import com.example.tiketfuel.ui.common.BackButton
import com.example.tiketfuel.ui.common.FilterPill
import com.example.tiketfuel.ui.icons.Lucide
import com.example.tiketfuel.ui.theme.AccentColor
import com.example.tiketfuel.ui.theme.BigCardShape
import com.example.tiketfuel.ui.theme.DarkModePref
import com.example.tiketfuel.ui.theme.HeroStyle
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import com.example.tiketfuel.ui.theme.paletteOf

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsContent(settings, onBack, viewModel::selectAccent, viewModel::selectDarkMode)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    settings: AppSettings,
    onBack: () -> Unit,
    onAccent: (AccentColor) -> Unit,
    onDarkMode: (DarkModePref) -> Unit,
) {
    val palette = TiketfuelTheme.palette
    Scaffold(containerColor = palette.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BackButton(onBack, Modifier.padding(top = 8.dp))
            Text(
                stringResource(R.string.settings_title),
                style = HeroStyle,
                color = palette.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Section(stringResource(R.string.settings_color)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccentColor.entries.forEach { accent ->
                        Swatch(accent, selected = accent == settings.accent, onClick = { onAccent(accent) })
                    }
                }
            }
            Section(stringResource(R.string.settings_theme)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DarkModePref.entries.forEach { mode ->
                        FilterPill(
                            label = stringResource(
                                when (mode) {
                                    DarkModePref.SYSTEM -> R.string.theme_system
                                    DarkModePref.LIGHT -> R.string.theme_light
                                    DarkModePref.DARK -> R.string.theme_dark
                                }
                            ),
                            selected = mode == settings.darkMode,
                            onClick = { onDarkMode(mode) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val palette = TiketfuelTheme.palette
    Column(
        Modifier.fillMaxWidth().clip(BigCardShape).background(palette.surface).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.text,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/** Round color sample, 48dp; the selected one has a ring and a check. */
@Composable
private fun Swatch(accent: AccentColor, selected: Boolean, onClick: () -> Unit) {
    val palette = TiketfuelTheme.palette
    val color = paletteOf(accent, palette.isDark).accent
    val name = stringResource(
        when (accent) {
            AccentColor.GIALLO -> R.string.accent_giallo
            AccentColor.SALVIA -> R.string.accent_salvia
            AccentColor.AZZURRO -> R.string.accent_azzurro
            AccentColor.CORALLO -> R.string.accent_corallo
            AccentColor.LILLA -> R.string.accent_lilla
        }
    )
    val description = stringResource(R.string.settings_color_description, name)
    Box(
        Modifier
            .size(56.dp)
            .then(if (selected) Modifier.border(BorderStroke(3.dp, palette.text), CircleShape) else Modifier)
            .padding(5.dp)
            .clip(CircleShape)
            .background(color)
            .border(BorderStroke(1.dp, palette.line), CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Lucide.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(24.dp))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun SettingsLightPreview() = TiketfuelTheme(darkTheme = false) {
    SettingsContent(AppSettings(), {}, {}, {})
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsDarkPreview() = TiketfuelTheme(darkTheme = true, accent = AccentColor.LILLA) {
    SettingsContent(AppSettings(AccentColor.LILLA, DarkModePref.DARK), {}, {}, {})
}
