package com.example.tiketfuel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.tiketfuel.domain.VoucherStatus

/** Colors of one ticket status. */
@Immutable
data class StatusStyle(val matrix: Color, val onMatrix: Color, val label: Color)

/** Colors that a Material [ColorScheme] cannot express: ticket matrices, status labels, pills. */
@Immutable
data class StatusColors(
    val palette: TiketfuelPalette,
    val active: StatusStyle,
    val expiring: StatusStyle,
    val dim: StatusStyle,
    val pillSelected: Color,
    val onPillSelected: Color,
    /** Notches and perforation: same color as the page, so they look like cuts. */
    val punch: Color,
) {
    fun of(status: VoucherStatus): StatusStyle = when (status) {
        VoucherStatus.ACTIVE -> active
        VoucherStatus.EXPIRING -> expiring
        VoucherStatus.EXPIRED, VoucherStatus.EXHAUSTED -> dim
    }
}

fun statusColorsOf(p: TiketfuelPalette) = StatusColors(
    palette = p,
    active = StatusStyle(p.matrixActive, p.onMatrixActive, p.labelActive),
    expiring = StatusStyle(p.matrixExpiring, p.onMatrixExpiring, p.labelExpiring),
    dim = StatusStyle(p.matrixDim, p.onMatrixDim, p.labelDim),
    pillSelected = p.pillSelected,
    onPillSelected = p.onPillSelected,
    punch = p.background,
)

val LocalStatusColors = staticCompositionLocalOf { statusColorsOf(paletteOf(AccentColor.GIALLO, dark = false)) }

object TiketfuelTheme {
    val statusColors: StatusColors
        @Composable @ReadOnlyComposable get() = LocalStatusColors.current

    /** Every color of the app: screens read them from here instead of hard-coding them. */
    val palette: TiketfuelPalette
        @Composable @ReadOnlyComposable get() = LocalStatusColors.current.palette
}

private fun TiketfuelPalette.toColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = button, onPrimary = onButton,
            primaryContainer = accent, onPrimaryContainer = onAccent,
            secondary = button, onSecondary = onButton,
            secondaryContainer = accent, onSecondaryContainer = onAccent,
            background = background, onBackground = onBackground,
            surface = surface, onSurface = text,
            surfaceVariant = surface, onSurfaceVariant = textSecondary,
            surfaceContainerLowest = surface, surfaceContainerLow = surface, surfaceContainer = surface,
            surfaceContainerHigh = surface, surfaceContainerHighest = surface,
            outline = textSecondary, outlineVariant = matrixDim,
        )
    } else {
        lightColorScheme(
            primary = button, onPrimary = onButton,
            primaryContainer = accent, onPrimaryContainer = onAccent,
            secondary = button, onSecondary = onButton,
            secondaryContainer = accent, onSecondaryContainer = onAccent,
            background = background, onBackground = onBackground,
            surface = surface, onSurface = text,
            surfaceVariant = surface, onSurfaceVariant = textSecondary,
            surfaceContainerLowest = surface, surfaceContainerLow = surface, surfaceContainer = surface,
            surfaceContainerHigh = surface, surfaceContainerHighest = surface,
            outline = textSecondary, outlineVariant = matrixDim,
        )
    }
}

/** Accent and light/dark choice come from the settings; [DarkModePref.SYSTEM] follows the phone. */
@Composable
fun TiketfuelTheme(
    accent: AccentColor = AccentColor.GIALLO,
    darkMode: DarkModePref = DarkModePref.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (darkMode) {
        DarkModePref.SYSTEM -> isSystemInDarkTheme()
        DarkModePref.LIGHT -> false
        DarkModePref.DARK -> true
    }
    TiketfuelTheme(darkTheme = dark, accent = accent, content = content)
}

/** Explicit light/dark, for the code screen and previews. */
@Composable
fun TiketfuelTheme(
    darkTheme: Boolean,
    accent: AccentColor = AccentColor.GIALLO,
    content: @Composable () -> Unit,
) {
    val palette = paletteOf(accent, darkTheme)
    CompositionLocalProvider(LocalStatusColors provides statusColorsOf(palette)) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = TiketfuelTypography,
            shapes = TiketfuelShapes,
            content = content,
        )
    }
}

/** Top bar of the form and scan screens, which sit on a panel-colored page: it blends with it. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun tiketfuelTopBarColors() = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.surface,
)
