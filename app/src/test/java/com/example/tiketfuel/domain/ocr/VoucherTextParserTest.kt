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

    private fun block(pin: String, face: Int, serial: String, withDate: Boolean = true) = buildString {
        appendLine("**** RICEVUTA SERVIZIO VIRTUALE ****")
        appendLine("EGIFT CARD Q8 ${face}E")
        appendLine("PIN:")
        appendLine(pin)
        appendLine("S/N $serial")
        appendLine("Scadenza: 18/12/2028")
        appendLine("Utilizza il codice Q8 Ticket Fuel presso le stazioni aderenti")
        appendLine("Per assistenza 800 010808")
        appendLine("Cod.Aut.: 12400000001")
        appendLine("R. 1280000000003")
        appendLine("Term.: 1.68.35")
        if (withDate) appendLine("19/12/2026 18:17:27")
    }

    private val pins = listOf("111122223333", "222233334444", "333344445555", "444455556666", "555566667777", "666677778888")
    private val faces = listOf(100, 100, 100, 50, 50, 50)

    private val header = """
        SUPERMERCATO ESEMPIO
        NP EGIFT CARD Q8 100E *NS 85,00
        R 1280000000003
        NP EGIFT CARD Q8 50E *NS 42,50
        TOTALE EURO 382,50 *
        PAGAMENTO CARTA PREPAGATA 100,00
        19-12-2026 18:17
    """.trimIndent()

    private val payment = """
        **** RICEVUTA DI PAGAMENTO ****
        C 728581******8222 typed
        COD.AUT. 551510
        RESIDUO: 0,00
        EURO 100,00
        OPER: 31819 STAN 011525
    """.trimIndent()

    private fun assertSixVouchers(text: String) {
        val list = VoucherTextParser.parse(text)
        assertEquals(pins, list.map { it.pin?.digits })
        assertEquals(faces.map { it * 100L }, list.map { it.valueCents })
        list.forEachIndexed { i, c ->
            assertEquals(LocalDate.of(2028, 12, 18), c.expiresOn)
            assertEquals("0000000100000$i", c.serialNumber)
            assertEquals(LocalDate.of(2026, 12, 19), c.purchasedOn)
        }
    }

    @Test
    fun `supermarket receipt with virtual service blocks`() {
        val blocks = pins.indices.joinToString("") { i ->
            block(pins[i], faces[i], "0000000100000$i") + "**** RICEVUTA SERVIZIO VIRTUALE ****\n"
        }
        assertSixVouchers(header + "\n" + blocks + payment + "\n" + payment)
    }

    @Test
    fun `photographed receipt with previous block date above the delimiter`() {
        // OCR variant: a single delimiter per block; each block's date line ends up just
        // above the next delimiter, i.e. still inside its own block.
        val blocks = pins.indices.joinToString("") { i -> block(pins[i], faces[i], "0000000100000$i") }
        // A date of another receipt read at the very top of the first block: the block's own
        // closing date still wins.
        val ocr = blocks.replaceFirst("****\n", "****\n18/12/2026 09:00:00\n")
        assertSixVouchers(header + "\n" + ocr + payment)
    }

    @Test
    fun `pin label rejects numbers that are not 12 digits`() {
        val text = "**** RICEVUTA SERVIZIO VIRTUALE ****\nPIN:\n1111222233334\nEGIFT CARD Q8 50E\n"
        assertTrue(VoucherTextParser.parse(text).isEmpty())
    }
}
