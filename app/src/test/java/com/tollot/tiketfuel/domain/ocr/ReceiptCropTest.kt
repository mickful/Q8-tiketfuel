package com.tollot.tiketfuel.domain.ocr

import kotlin.math.cos
import kotlin.math.tan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptCropTest {

    private fun line(text: String, left: Float = 500f, top: Float = 1950f, right: Float = 980f, bottom: Float = 2000f, angle: Float? = 0f) =
        OcrLine(text, left, top, right, bottom, angle)

    private fun band(vararg lines: OcrLine, width: Int = 2160, height: Int = 3840) =
        ReceiptCrop.labelBand(lines.toList(), width, height)

    @Test
    fun `band goes from the label to the right edge, 2,5 times its height`() {
        val band = band(line("Residuo codice:"))!!
        assertEquals(1330f, band.centerX, 0.01f)
        assertEquals(1975f, band.centerY, 0.01f)
        assertEquals(1660f, band.width, 0.01f)
        assertEquals(125f, band.height, 0.01f)
        assertEquals(0f, band.angleDegrees, 0f)
    }

    @Test
    fun `missing angle means horizontal`() {
        assertEquals(0f, band(line("Residuo codice:", angle = null))!!.angleDegrees, 0f)
    }

    @Test
    fun `band follows the tilt of the label`() {
        val slope = tan(Math.toRadians(3.0)).toFloat()
        // The box of a tilted line is taller by the drift across its width.
        val band = band(line("Residuo codice:", top = 1950f, bottom = 2000f + slope * 480f, angle = 3f))!!
        assertEquals(3f, band.angleDegrees, 0f)
        assertEquals(125f, band.height, 0.01f)
        assertEquals(1975f + slope * 240f + slope * (1330f - 740f), band.centerY, 0.01f)
        assertEquals(1660f / cos(Math.toRadians(3.0)).toFloat(), band.width, 0.01f)
    }

    @Test
    fun `band stays inside the image`() {
        val atTop = band(line("Residuo codice:", left = -5f, top = 0f, bottom = 40f))!!
        assertEquals(1080f, atTop.centerX, 0.01f)
        assertEquals(2160f, atTop.width, 0.01f)
        assertEquals(0f, atTop.centerY - atTop.height / 2, 0.01f)
        val atBottom = band(line("Residuo codice:", top = 3800f, bottom = 3840f))!!
        assertEquals(3840f, atBottom.centerY + atBottom.height / 2, 0.01f)
    }

    @Test
    fun `label with an amount needs no band`() {
        assertNull(band(line("Residuo codice: 23,40")))
    }

    @Test
    fun `without a label there is no band`() {
        assertNull(band(line("Totale Eur 30,00"), line("Utilizzi disponibili: 29")))
        assertNull(band())
        assertNull(band(line("Il residuo e' spendibile solo su")))
    }

    @Test
    fun `the shortest label line is chosen`() {
        val band = band(line("Saldo carta residuo", top = 100f, bottom = 150f), line("Residuo codice:"))!!
        assertEquals(1975f, band.centerY, 0.01f)
    }
}
