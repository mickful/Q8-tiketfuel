package com.example.tiketfuel.domain.ocr

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Invented texts and PINs only.
class VoucherTextParserTest {

    private val fullVoucher = """
        SUPERMERCATO ESEMPIO
        12/03/2026 10:15
        BUONO CARBURANTE Q8
        PIN 1234 5678 9012
        VALORE 50,00 EUR
        SCADENZA 18/12/2028
        S/N AB12345678
    """.trimIndent()

    @Test
    fun `all fields are recognized`() {
        val c = VoucherTextParser.parse(fullVoucher).single()
        assertEquals("123456789012", c.pin?.digits)
        assertEquals(5000L, c.valueCents)
        assertEquals(LocalDate.of(2028, 12, 18), c.expiresOn)
        assertEquals("AB12345678", c.serialNumber)
        assertEquals(LocalDate.of(2026, 3, 12), c.purchasedOn)
    }

    @Test
    fun `unreadable expiry stays empty`() {
        val c = VoucherTextParser.parse(fullVoucher.replace("18/12/2028", "1B/1?/2O28")).single()
        assertNull(c.expiresOn)
        assertEquals(5000L, c.valueCents)
    }

    @Test
    fun `no pin means no voucher`() {
        assertTrue(VoucherTextParser.parse("TOTALE 50,00 EUR\nCODICE 12345678901\nTEL 1234567890123").isEmpty())
    }

    @Test
    fun `pin must be exactly twelve digits`() {
        assertTrue(VoucherTextParser.parse("PIN 1234567890123").isEmpty())
        assertEquals(1, VoucherTextParser.parse("PIN 1234-5678-9012").size)
    }

    @Test
    fun `two vouchers on one receipt keep their own fields`() {
        val text = """
            12/03/2026
            PIN 1111 2222 3333
            VALORE 50,00 EUR
            SCAD. 18/12/2028
            ----
            ----
            ----
            PIN 4444 5555 6666
            VALORE € 25,00
            SCAD. 31/01/2029
        """.trimIndent()
        val result = VoucherTextParser.parse(text)
        assertEquals(listOf("111122223333", "444455556666"), result.map { it.pin?.digits })
        assertEquals(listOf(5000L, 2500L), result.map { it.valueCents })
        assertEquals(listOf(LocalDate.of(2028, 12, 18), LocalDate.of(2029, 1, 31)), result.map { it.expiresOn })
        assertEquals(listOf(LocalDate.of(2026, 3, 12), LocalDate.of(2026, 3, 12)), result.map { it.purchasedOn })
    }

    @Test
    fun `repeated pin is proposed once`() {
        val text = "PIN 1234 5678 9012\nVALORE 50,00 EUR\n\n\n\n\n\n\n\nRIEPILOGO PIN 123456789012"
        val result = VoucherTextParser.parse(text)
        assertEquals(1, result.size)
        assertEquals(5000L, result.single().valueCents)
    }

    @Test
    fun `voucher on the third page of a document`() {
        val pages = listOf(listOf("PAGINA 1", "TOTALE 10,00 EUR"), listOf("PAGINA 2"), fullVoucher.lines())
        assertEquals("123456789012", VoucherTextParser.parse(pages).single().pin?.digits)
    }

    @Test
    fun `same pin on two pages is merged`() {
        val pages = listOf(listOf("PIN 1234 5678 9012"), listOf("PIN 1234 5678 9012", "VALORE 50,00 EUR"))
        val c = VoucherTextParser.parse(pages).single()
        assertEquals(5000L, c.valueCents)
    }

    @Test
    fun `ambiguous amount stays empty`() {
        val c = VoucherTextParser.parse("50,00 EUR\nPIN 1234 5678 9012\n25,00 EUR").single()
        assertNull(c.valueCents)
    }

    @Test
    fun `toString masks the pin`() {
        val c = VoucherTextParser.parse(fullVoucher).single()
        val s = c.toString()
        assertFalse(s.contains("123456789012"))
        assertFalse(s.contains("1234 5678 9012"))
        assertTrue(s.contains("9012"))
    }
}
