package com.example.tiketfuel.domain.ocr

import kotlin.math.tan
import org.junit.Assert.assertEquals
import org.junit.Test

// Invented values and coordinates only.
class OcrLayoutTest {

    private fun line(text: String, left: Float, top: Float, right: Float, h: Float = 30f, angle: Float? = null) =
        OcrLine(text, left, top, right, top + h, angle)

    // Left column in one block, right column in another, as ML Kit returns them.
    private val q8Easy = listOf(
        line("TML", 40f, 300f, 110f),
        line("AUTH. CODE", 40f, 345f, 250f),
        line("A.C.", 40f, 390f, 110f),
        line("Residuo conto", 40f, 435f, 330f),
        line("55049999", 700f, 302f, 900f),
        line("700002", 740f, 347f, 900f),
        line("002", 800f, 392f, 900f),
        line("14,99", 780f, 437f, 900f),
    )

    @Test
    fun `labels and values of the same printed row are joined`() {
        assertEquals(
            listOf("TML  55049999", "AUTH. CODE  700002", "A.C.  002", "Residuo conto  14,99"),
            OcrLayout.toRows(q8Easy),
        )
    }

    @Test
    fun `two degrees of tilt are tolerated using the line angle`() {
        val t = tan(Math.toRadians(2.0)).toFloat()
        // Same rows, with the vertical position drifting along x.
        fun tilted(text: String, left: Float, right: Float, y: Float): OcrLine {
            val top = y + t * left
            val bottom = y + 30f + t * right
            return OcrLine(text, left, top, right, bottom, 2f)
        }
        val input = listOf(
            tilted("Residuo conto", 40f, 330f, 435f),
            tilted("TML", 40f, 110f, 300f),
            tilted("14,99", 780f, 900f, 435f),
            tilted("55049999", 700f, 900f, 300f),
        )
        val expected = listOf("TML  55049999", "Residuo conto  14,99")
        assertEquals(expected, OcrLayout.toRows(input))
    }

    @Test
    fun `old pump columns label colon value`() {
        val input = listOf(
            line("RESIDUO", 40f, 200f, 200f),
            line(":", 330f, 200f, 345f),
            line("32,40", 600f, 203f, 760f),
            line("EROGATO", 40f, 250f, 200f),
            line(":", 330f, 250f, 345f),
            line("17,60", 600f, 252f, 760f),
        )
        assertEquals(listOf("RESIDUO  :  32,40", "EROGATO  :  17,60"), OcrLayout.toRows(input))
    }

    @Test
    fun `long left lines are not merged with adjacent rows`() {
        val input = listOf(
            line("Il presente documento non e valido ai fini fiscali", 40f, 100f, 880f),
            line("Utilizzabile presso i distributori aderenti Q8", 40f, 140f, 800f),
            line("Residuo conto", 40f, 180f, 330f),
            line("14,99", 780f, 181f, 900f),
        )
        assertEquals(
            listOf(
                "Il presente documento non e valido ai fini fiscali",
                "Utilizzabile presso i distributori aderenti Q8",
                "Residuo conto  14,99",
            ),
            OcrLayout.toRows(input),
        )
    }

    @Test
    fun `single centred text is unchanged and empty input gives no rows`() {
        assertEquals(listOf("CREDITO RESIDUO 32,40 EUR"), OcrLayout.toRows(listOf(line("CREDITO RESIDUO 32,40 EUR", 300f, 100f, 700f))))
        assertEquals(emptyList<String>(), OcrLayout.toRows(emptyList()))
    }

    @Test
    fun `rebuilt rows feed the receipt parser`() {
        val input = q8Easy + listOf(
            line("Erogato", 40f, 480f, 250f),
            line("35,01", 780f, 482f, 900f),
        )
        val reading = ReceiptTextParser.parse(OcrLayout.toRows(input))
        assertEquals(ReceiptReading(remainingCents = 1499, dispensedCents = 3501), reading)
    }
}
