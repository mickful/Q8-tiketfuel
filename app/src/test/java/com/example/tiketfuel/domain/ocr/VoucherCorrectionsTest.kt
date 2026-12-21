package com.example.tiketfuel.domain.ocr

import com.example.tiketfuel.domain.ocr.VoucherField.EXPIRES_ON
import com.example.tiketfuel.domain.ocr.VoucherField.PIN
import com.example.tiketfuel.domain.ocr.VoucherField.PURCHASED_ON
import com.example.tiketfuel.domain.ocr.VoucherField.SERIAL_NUMBER
import com.example.tiketfuel.domain.ocr.VoucherField.VALUE
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

// Invented texts and PINs only.
class VoucherCorrectionsTest {

    @Test
    fun `clean text has no corrections`() {
        val c = VoucherTextParser.parse(
            """
            12/03/2026
            PIN 111122223333
            VALORE 50,00 EUR
            SCADENZA 18/12/2028
            S/N AB12345678
            """.trimIndent()
        ).single()
        assertEquals(emptySet<VoucherField>(), c.corrected)
    }

    @Test
    fun `lookalike letters are reported per field`() {
        val c = VoucherTextParser.parse(
            """
            12/03/2026
            PIN 1111 2222 3333
            VALORE 5O,00 EUR
            SCADENZA 18/12/2O28
            S/N AB12345678
            """.trimIndent()
        ).single()
        assertEquals(5000L, c.valueCents)
        assertEquals(LocalDate.of(2028, 12, 18), c.expiresOn)
        assertEquals(setOf(VALUE, EXPIRES_ON), c.corrected)
    }

    @Test
    fun `PIN grouped by spaces or hyphens is not a correction`() {
        for (pin in listOf("1111 2222 3333", "1111-2222-3333")) {
            val c = VoucherTextParser.parse("PIN $pin\nVALORE 50,00 EUR").single()
            assertEquals("111122223333", c.pin?.digits)
            assertEquals(emptySet<VoucherField>(), c.corrected)
        }
    }

    @Test
    fun `PIN with lookalike letters is a correction`() {
        val c = VoucherTextParser.parse("PIN 1111 2222 333O\nVALORE 50,00 EUR").single()
        assertEquals("111122223330", c.pin?.digits)
        assertEquals(setOf(PIN), c.corrected)
    }

    @Test
    fun `decimal point and E as euro mark the value`() {
        val dot = VoucherTextParser.parse("PIN 111122223333\nVALORE 50.00 EUR").single()
        assertEquals(5000L, dot.valueCents)
        assertEquals(setOf(VALUE), dot.corrected)

        val e = VoucherTextParser.parse("PIN 111122223333\nVALORE 50,00 E").single()
        assertEquals(5000L, e.valueCents)
        assertEquals(setOf(VALUE), e.corrected)
    }

    @Test
    fun `fields in receipt blocks are reported too`() {
        val c = VoucherTextParser.parse(
            """
            RICEVUTA SERVIZIO VIRTUALE
            EGIFT CARD Q8 50E
            PlN:
            111122223333
            S/N: CD9O87654321
            Scadenza: 18/12/2028
            12/O3/2026 10:15
            """.trimIndent()
        ).single()
        assertEquals("111122223333", c.pin?.digits)
        assertEquals(setOf(SERIAL_NUMBER, PURCHASED_ON), c.corrected)
    }

    @Test
    fun `a value read cleanly elsewhere is not reported`() {
        val c = VoucherTextParser.parse(
            listOf(
                listOf("PIN 111122223333", "VALORE 5O,00 EUR"),
                listOf("PIN 111122223333", "SCADENZA 18/12/2028"),
            )
        ).single()
        assertEquals(setOf(VALUE), c.corrected)
        assertFalse(EXPIRES_ON in c.corrected)
    }

    @Test
    fun `toString does not show the PIN`() {
        val c = VoucherTextParser.parse("PIN 1111 2222 3333").single()
        assertFalse(c.toString().contains("111122223333"))
        assertFalse(c.toString().contains("1111 2222"))
    }
}
