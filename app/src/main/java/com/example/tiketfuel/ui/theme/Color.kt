package com.example.tiketfuel.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/**
 * Every color of the app, in one place (design tokens of "Biglietto in Salvia").
 * Screens never hard-code colors: they read them from the theme.
 */
data class TiketfuelPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val text: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    // Ticket matrix and status label, per status family.
    val matrixActive: Color,
    val onMatrixActive: Color,
    val labelActive: Color,
    val matrixExpiring: Color,
    val onMatrixExpiring: Color,
    val labelExpiring: Color,
    /** Exhausted and expired. */
    val matrixDim: Color,
    val onMatrixDim: Color,
    val labelDim: Color,
    val pillSelected: Color,
    val onPillSelected: Color,
)

val LightPalette = TiketfuelPalette(
    isDark = false,
    background = Color(0xFFF2F1EC),
    surface = Color(0xFFFFFFFF),
    text = Color(0xFF22201D),
    textSecondary = Color(0xFF6B645B),
    accent = Color(0xFF2F5D50),
    onAccent = Color(0xFFFFFFFF),
    matrixActive = Color(0xFF2F5D50),
    onMatrixActive = Color(0xFFFFFFFF),
    labelActive = Color(0xFF2F6B3A),
    matrixExpiring = Color(0xFF22201D),
    onMatrixExpiring = Color(0xFFFFFFFF),
    labelExpiring = Color(0xFFA1460F),
    matrixDim = Color(0xFFCFC8BD),
    onMatrixDim = Color(0xFF22201D),
    labelDim = Color(0xFF6B645B),
    pillSelected = Color(0xFF22201D),
    onPillSelected = Color(0xFFFFFFFF),
)

/** "Salvia scura". */
val DarkPalette = TiketfuelPalette(
    isDark = true,
    background = Color(0xFF141614),
    surface = Color(0xFF1E211E),
    text = Color(0xFFECEAE4),
    textSecondary = Color(0xFFA8A398),
    accent = Color(0xFF8FBFAE),
    onAccent = Color(0xFF10201A),
    matrixActive = Color(0xFF8FBFAE),
    onMatrixActive = Color(0xFF10201A),
    labelActive = Color(0xFF8FD19E),
    matrixExpiring = Color(0xFFECEAE4),
    onMatrixExpiring = Color(0xFF141614),
    labelExpiring = Color(0xFFF2B66D),
    matrixDim = Color(0xFF3A3D39),
    onMatrixDim = Color(0xFFECEAE4),
    labelDim = Color(0xFFA8A398),
    pillSelected = Color(0xFFECEAE4),
    onPillSelected = Color(0xFF141614),
)

/** Code screen: always light and high contrast, even with the system in dark mode (barcode scanners need it). */
val CodeScreenBackground = Color(0xFFFFFFFF)
val CodeScreenText = Color(0xFF000000)

/** Opacity of a whole exhausted row; 0.6 would drop the text contrast below 4.5:1. */
const val EXHAUSTED_ROW_ALPHA = 0.65f

private fun channel(c: Float): Double {
    val v = c.toDouble()
    return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
}

private fun relativeLuminance(c: Color): Double =
    0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

/** WCAG 2.x contrast ratio between two opaque colors, from 1.0 to 21.0. */
fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** The opaque color seen when [foreground] with [alpha] is drawn over [background]. */
fun blend(foreground: Color, background: Color, alpha: Float): Color = Color(
    red = foreground.red * alpha + background.red * (1 - alpha),
    green = foreground.green * alpha + background.green * (1 - alpha),
    blue = foreground.blue * alpha + background.blue * (1 - alpha),
)
