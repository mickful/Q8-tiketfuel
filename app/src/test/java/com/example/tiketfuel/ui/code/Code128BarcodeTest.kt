package com.example.tiketfuel.ui.code

import com.example.tiketfuel.testing.TestVouchers
import com.google.zxing.DecodeHintType
import com.google.zxing.oned.Code128Reader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class Code128BarcodeTest {

    private fun roundTrip(pin: String, width: Int): String {
        val matrix = Code128Barcode.encode(pin, width = width, height = 80)
        val row = matrix.getRow(matrix.height / 2, null)
        return Code128Reader().decodeRow(matrix.height / 2, row, emptyMap<DecodeHintType, Any>()).text
    }

    @Test
    fun `the barcode decodes back to the PIN`() {
        assertEquals(TestVouchers.PIN_A, roundTrip(TestVouchers.PIN_A, width = 600))
        assertEquals(TestVouchers.PIN_B, roundTrip(TestVouchers.PIN_B, width = 1080))
    }

    @Test
    fun `leading zeros survive`() {
        assertEquals("000012345678", roundTrip("000012345678", width = 600))
    }

    @Test
    fun `there is a white quiet zone on both sides`() {
        val matrix = Code128Barcode.encode(TestVouchers.PIN_A, width = 600, height = 10)
        val y = 5
        val margin = Code128Barcode.QUIET_ZONE_MODULES
        for (x in 0 until margin) {
            assertFalse(matrix.get(x, y))
            assertFalse(matrix.get(matrix.width - 1 - x, y))
        }
    }
}
