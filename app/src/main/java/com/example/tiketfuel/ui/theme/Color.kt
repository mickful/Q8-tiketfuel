package com.example.tiketfuel.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/** The accent colors the user can pick in the settings. */
enum class AccentColor(val light: Color, val dark: Color) {
    GIALLO(Color(0xFFFFD23F), Color(0xFFFFD23F)),
    SALVIA(Color(0xFFB9D3C2), Color(0xFF9CC5AE)),
    AZZURRO(Color(0xFFB8D4F0), Color(0xFF8FBCEB)),
    CORALLO(Color(0xFFFFB4A2), Color(0xFFFF9C85)),
    LILLA(Color(0xFFD3C4F0), Color(0xFFB9A3EB)),
}

/** Light, dark, or follow the phone. */
enum class DarkModePref { SYSTEM, LIGHT, DARK }

/**
 * Every color of the app, in one place (design tokens of "Rifornimento").
 * Screens never hard-code colors: they read them from the theme.
 */
data class TiketfuelPalette(
    val isDark: Boolean,
    /** Page: the accent in light mode, near black in dark mode. */
    val background: Color,
    val onBackground: Color,
    /** Secondary text on the page, in the primary color with controlled opacity. */
    val onBackgroundSecondary: Color,
    /** Panels. */
    val surface: Color,
    val text: Color,
    val textSecondary: Color,
    /** Hairlines and dividers on panels. */
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    /** Main buttons outside the card: black in light, accent in dark. */
    val button: Color,
    val onButton: Color,
    /** Suggested-voucher card: black in light, accent in dark. */
    val card: Color,
    val onCard: Color,
    val onCardSecondary: Color,
    /** Button drawn on the card. */
    val cardButton: Color,
    val onCardButton: Color,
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

private val Ink = Color(0xFF111111)
private val White = Color(0xFFFFFFFF)

/** Opacity of the secondary text drawn in the primary color over the page or the card. */
private const val SECONDARY_ALPHA = 0.7f

fun paletteOf(accent: AccentColor, dark: Boolean): TiketfuelPalette =
    if (dark) darkPaletteOf(accent.dark) else lightPaletteOf(accent.light)

private fun lightPaletteOf(accent: Color): TiketfuelPalette = TiketfuelPalette(
    isDark = false,
    background = accent,
    onBackground = Ink,
    onBackgroundSecondary = blend(Ink, accent, SECONDARY_ALPHA),
    surface = White,
    text = Ink,
    textSecondary = Color(0xFF6B675E),
    line = Color(0xFFEEEBE3),
    accent = accent,
    onAccent = Ink,
    button = Ink,
    onButton = White,
    card = Ink,
    onCard = White,
    onCardSecondary = blend(White, Ink, SECONDARY_ALPHA),
    cardButton = accent,
    onCardButton = Ink,
    matrixActive = accent,
    onMatrixActive = Ink,
    labelActive = Color(0xFF2F6B3A),
    matrixExpiring = Ink,
    onMatrixExpiring = White,
    labelExpiring = Color(0xFFA1460F),
    matrixDim = Color(0xFFE6E2D8),
    onMatrixDim = Ink,
    labelDim = Color(0xFF6B675E),
    pillSelected = Ink,
    onPillSelected = White,
)

private fun darkPaletteOf(accent: Color): TiketfuelPalette {
    val background = Color(0xFF121212)
    val text = Color(0xFFF2F0EA)
    return TiketfuelPalette(
        isDark = true,
        background = background,
        onBackground = text,
        onBackgroundSecondary = blend(text, background, SECONDARY_ALPHA),
        surface = Color(0xFF1E1E1E),
        text = text,
        textSecondary = Color(0xFFA8A398),
        line = Color(0xFF2C2C2C),
        accent = accent,
        onAccent = Ink,
        button = accent,
        onButton = Ink,
        card = accent,
        onCard = Ink,
        onCardSecondary = blend(Ink, accent, SECONDARY_ALPHA),
        cardButton = Ink,
        onCardButton = accent,
        matrixActive = accent,
        onMatrixActive = Ink,
        labelActive = Color(0xFF8FD19E),
        matrixExpiring = text,
        onMatrixExpiring = Ink,
        labelExpiring = Color(0xFFF2B66D),
        matrixDim = Color(0xFF3A3A3A),
        onMatrixDim = text,
        labelDim = Color(0xFFA8A398),
        pillSelected = accent,
        onPillSelected = Ink,
    )
}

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
