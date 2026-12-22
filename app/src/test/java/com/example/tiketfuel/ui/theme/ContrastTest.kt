package com.example.tiketfuel.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {

    private val palettes = listOf("light" to LightPalette, "dark" to DarkPalette)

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
    fun `text pairs reach 4_5 in both palettes`() {
        for ((n, p) in palettes) {
            assertAtLeast(4.5, "$n text/background", p.text, p.background)
            assertAtLeast(4.5, "$n text/surface", p.text, p.surface)
            assertAtLeast(4.5, "$n secondary/surface", p.textSecondary, p.surface)
            assertAtLeast(4.5, "$n secondary/background", p.textSecondary, p.background)
            assertAtLeast(4.5, "$n onAccent/accent", p.onAccent, p.accent)
            assertAtLeast(4.5, "$n accent/surface", p.accent, p.surface)
            assertAtLeast(4.5, "$n accent/background", p.accent, p.background)
            assertAtLeast(4.5, "$n onMatrixActive", p.onMatrixActive, p.matrixActive)
            assertAtLeast(4.5, "$n onMatrixExpiring", p.onMatrixExpiring, p.matrixExpiring)
            assertAtLeast(4.5, "$n onMatrixDim", p.onMatrixDim, p.matrixDim)
            assertAtLeast(4.5, "$n label active/surface", p.labelActive, p.surface)
            assertAtLeast(4.5, "$n label expiring/surface", p.labelExpiring, p.surface)
            assertAtLeast(4.5, "$n label dim/surface", p.labelDim, p.surface)
            assertAtLeast(4.5, "$n pill selected", p.onPillSelected, p.pillSelected)
        }
    }

    @Test
    fun `light palette matches the design table`() {
        val p = LightPalette
        assertEquals(14.4, contrastRatio(p.text, p.background), 0.1)
        assertEquals(5.8, contrastRatio(p.textSecondary, p.surface), 0.1)
        assertEquals(7.5, contrastRatio(p.onAccent, p.accent), 0.1)
        assertEquals(6.2, contrastRatio(p.labelExpiring, p.surface), 0.1)
        assertEquals(9.8, contrastRatio(p.text, p.matrixDim), 0.1)
    }

    @Test
    fun `exhausted row at opacity 0_65 keeps 4_5 in both palettes`() {
        for ((n, p) in palettes) {
            val a = EXHAUSTED_ROW_ALPHA
            val text = blend(p.text, p.background, a)
            assertAtLeast(4.5, "$n exhausted text/card", text, blend(p.surface, p.background, a))
            assertAtLeast(4.5, "$n exhausted text/page", text, p.background)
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

    @Test
    fun `opacity 0_6 would not be enough in the light palette`() {
        val p = LightPalette
        assertTrue(contrastRatio(blend(p.text, p.background, 0.6f), blend(p.surface, p.background, 0.6f)) < 4.5)
    }
}
