package com.example.tiketfuel.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {

    /** Every accent in light and dark: (name, palette). */
    private val palettes = AccentColor.entries.flatMap { a ->
        listOf("${a.name} light" to paletteOf(a, dark = false), "${a.name} dark" to paletteOf(a, dark = true))
    }

    private fun assertAtLeast(min: Double, name: String, fg: Color, bg: Color) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$name: contrast $ratio < $min", ratio >= min)
    }

    @Test
    fun `known ratios`() {
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), 0.001)
        assertEquals(1.0, contrastRatio(Color.White, Color.White), 0.001)
        assertEquals(contrastRatio(Color.Black, Color.White), contrastRatio(Color.White, Color.Black), 0.0)
    }

    @Test
    fun `there are 5 accents and 10 palettes`() {
        assertEquals(5, AccentColor.entries.size)
        assertEquals(10, palettes.size)
    }

    @Test
    fun `text pairs reach 4_5 for every accent in light and dark`() {
        for ((n, p) in palettes) {
            // Page
            assertAtLeast(4.5, "$n onBackground/background", p.onBackground, p.background)
            assertAtLeast(4.5, "$n onBackgroundSecondary/background", p.onBackgroundSecondary, p.background)
            // Panels
            assertAtLeast(4.5, "$n text/surface", p.text, p.surface)
            assertAtLeast(4.5, "$n secondary/surface", p.textSecondary, p.surface)
            assertAtLeast(4.5, "$n label active/surface", p.labelActive, p.surface)
            assertAtLeast(4.5, "$n label expiring/surface", p.labelExpiring, p.surface)
            assertAtLeast(4.5, "$n label dim/surface", p.labelDim, p.surface)
            // Accent and buttons
            assertAtLeast(4.5, "$n onAccent/accent", p.onAccent, p.accent)
            assertAtLeast(4.5, "$n onButton/button", p.onButton, p.button)
            // Suggested-voucher card
            assertAtLeast(4.5, "$n onCard/card", p.onCard, p.card)
            assertAtLeast(4.5, "$n onCardSecondary/card", p.onCardSecondary, p.card)
            assertAtLeast(4.5, "$n onCardButton/cardButton", p.onCardButton, p.cardButton)
            // The card must stand out of the page it sits on
            assertAtLeast(1.5, "$n card/background", p.card, p.background)
            assertAtLeast(3.0, "$n cardButton/card", p.cardButton, p.card)
            // Ticket matrices and pills
            assertAtLeast(4.5, "$n onMatrixActive", p.onMatrixActive, p.matrixActive)
            assertAtLeast(4.5, "$n onMatrixExpiring", p.onMatrixExpiring, p.matrixExpiring)
            assertAtLeast(4.5, "$n onMatrixDim", p.onMatrixDim, p.matrixDim)
            assertAtLeast(4.5, "$n pill selected", p.onPillSelected, p.pillSelected)
        }
    }

    @Test
    fun `default palette is yellow on the page and black on the card`() {
        val p = paletteOf(AccentColor.GIALLO, dark = false)
        assertEquals(Color(0xFFFFD23F), p.background)
        assertEquals(Color(0xFF111111), p.card)
        assertEquals(Color(0xFF121212), paletteOf(AccentColor.GIALLO, dark = true).background)
        assertEquals(Color(0xFF1E1E1E), paletteOf(AccentColor.LILLA, dark = true).surface)
    }

    @Test
    fun `exhausted row at opacity 0_65 keeps 4_5 for every accent in light and dark`() {
        for ((n, p) in palettes) {
            val a = EXHAUSTED_ROW_ALPHA
            val text = blend(p.text, p.background, a)
            assertAtLeast(4.5, "$n exhausted text/card", text, blend(p.surface, p.background, a))
        }
    }

    @Test
    fun `exhausted face value on the faded matrix is large text at least 3`() {
        // The face value is 28sp extra bold: WCAG "large text", 3:1 is enough.
        for ((n, p) in palettes) {
            val a = EXHAUSTED_ROW_ALPHA
            assertAtLeast(3.0, "$n exhausted matrix text", blend(p.onMatrixDim, p.background, a), blend(p.matrixDim, p.background, a))
        }
    }
}
