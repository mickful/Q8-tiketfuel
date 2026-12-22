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

val LocalStatusColors = staticCompositionLocalOf { statusColorsOf(LightPalette) }

object TiketfuelTheme {
    val statusColors: StatusColors
        @Composable @ReadOnlyComposable get() = LocalStatusColors.current
}

private fun TiketfuelPalette.toColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accent, onPrimary = onAccent,
            primaryContainer = accent, onPrimaryContainer = onAccent,
            secondary = accent, onSecondary = onAccent,
            secondaryContainer = background, onSecondaryContainer = text,
            background = background, onBackground = text,
            surface = surface, onSurface = text,
            surfaceVariant = surface, onSurfaceVariant = textSecondary,
            surfaceContainerLowest = surface, surfaceContainerLow = surface, surfaceContainer = surface,
            surfaceContainerHigh = surface, surfaceContainerHighest = surface,
            outline = textSecondary, outlineVariant = matrixDim,
        )
    } else {
        lightColorScheme(
            primary = accent, onPrimary = onAccent,
            primaryContainer = accent, onPrimaryContainer = onAccent,
            secondary = accent, onSecondary = onAccent,
            secondaryContainer = background, onSecondaryContainer = text,
            background = background, onBackground = text,
            surface = surface, onSurface = text,
            surfaceVariant = surface, onSurfaceVariant = textSecondary,
            surfaceContainerLowest = surface, surfaceContainerLow = surface, surfaceContainer = surface,
            surfaceContainerHigh = surface, surfaceContainerHighest = surface,
            outline = textSecondary, outlineVariant = matrixDim,
        )
    }
}

/** Follows the system setting; there is no in-app switch. */
@Composable
fun TiketfuelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalStatusColors provides statusColorsOf(palette)) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = TiketfuelTypography,
            shapes = TiketfuelShapes,
            content = content,
        )
    }
}

/** Top bar that blends with the page instead of using the card color. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun tiketfuelTopBarColors() = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.background,
)
