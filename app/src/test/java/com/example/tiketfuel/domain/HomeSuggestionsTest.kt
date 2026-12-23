package com.example.tiketfuel.domain

import com.example.tiketfuel.testing.TestVouchers
import com.example.tiketfuel.testing.TestVouchers.voucher
import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSuggestionsTest {

    private val today = LocalDate.of(2026, 12, 22)

    @Test
    fun `nearest expiry wins`() {
        val far = voucher(code = TestVouchers.PIN_A, id = 1, expiresOn = LocalDate.of(2027, 5, 10))
        val soon = voucher(code = TestVouchers.PIN_B, id = 2, expiresOn = today.plusDays(23))
        assertEquals(2L, suggestedVoucher(listOf(far, soon), today)?.id)
    }

    @Test
    fun `same expiry picks the lower remaining`() {
        val day = LocalDate.of(2027, 6, 1)
        val a = voucher(code = TestVouchers.PIN_A, id = 1, remainingCents = 4000, expiresOn = day)
        val b = voucher(code = TestVouchers.PIN_B, id = 2, remainingCents = 1240, expiresOn = day)
        assertEquals(2L, suggestedVoucher(listOf(a, b), today)?.id)
    }

    @Test
    fun `same expiry and remaining picks the lower id`() {
        val day = LocalDate.of(2027, 6, 1)
        val a = voucher(code = TestVouchers.PIN_A, id = 7, remainingCents = 1000, expiresOn = day)
        val b = voucher(code = TestVouchers.PIN_B, id = 3, remainingCents = 1000, expiresOn = day)
        assertEquals(3L, suggestedVoucher(listOf(a, b), today)?.id)
    }

    @Test
    fun `exhausted and expired are never suggested`() {
        val exhausted = voucher(code = TestVouchers.PIN_A, id = 1, remainingCents = 0, expiresOn = today.plusDays(2))
        val expired = voucher(code = TestVouchers.PIN_B, id = 2, expiresOn = today.minusDays(1))
        val ok = voucher(code = TestVouchers.PIN_C, id = 3, expiresOn = LocalDate.of(2028, 1, 1))
        assertEquals(3L, suggestedVoucher(listOf(exhausted, expired, ok), today)?.id)
    }

    @Test
    fun `nothing usable gives null`() {
        val exhausted = voucher(id = 1, remainingCents = 0)
        val expired = voucher(code = TestVouchers.PIN_B, id = 2, expiresOn = today.minusDays(1))
        assertNull(suggestedVoucher(listOf(exhausted, expired), today))
        assertNull(suggestedVoucher(emptyList<com.example.tiketfuel.data.db.Voucher>(), today))
    }

    private fun phrases() = (0 until PHRASE_COUNT).map { HomeMessage.Phrase(it) }

    @Test
    fun `expiring voucher gives the days message`() {
        val v = voucher(id = 1, expiresOn = today.plusDays(23))
        val m = homeMessages(listOf(v), today)
        assertTrue(HomeMessage.ExpiringSoon(23) in m)
    }

    @Test
    fun `no days message when nothing expires within 30 days`() {
        val v = voucher(id = 1, expiresOn = today.plusDays(31))
        assertTrue(homeMessages(listOf(v), today).none { it is HomeMessage.ExpiringSoon })
    }

    @Test
    fun `no total message, the total is already in the header`() {
        val a = voucher(code = TestVouchers.PIN_A, id = 1, remainingCents = 5000, expiresOn = LocalDate.of(2028, 1, 1))
        val b = voucher(code = TestVouchers.PIN_B, id = 2, remainingCents = 3240, expiresOn = LocalDate.of(2028, 2, 1))
        val gone = voucher(code = TestVouchers.PIN_C, id = 3, remainingCents = 0)
        val m = homeMessages(listOf(a, b, gone), today)
        assertEquals(phrases(), m)
        assertFalse(HomeMessage.NoUsable in m)
    }

    @Test
    fun `no usable vouchers gives the invite and the phrases`() {
        val m = homeMessages(listOf(voucher(id = 1, remainingCents = 0)), today)
        assertEquals(listOf<HomeMessage>(HomeMessage.NoUsable) + phrases(), m)
    }

    @Test
    fun `phrases are always available`() {
        assertEquals(phrases(), homeMessages(emptyList(), today).filterIsInstance<HomeMessage.Phrase>())
    }

    @Test
    fun `messages never contain a pin or a run of 4 digits`() {
        val v = voucher(code = TestVouchers.PIN_A, id = 1, expiresOn = today.plusDays(5))
        for (m in homeMessages(listOf(v), today)) {
            val text = m.toString()
            assertFalse(text, text.contains(TestVouchers.PIN_A))
            assertFalse(text, text.contains("1111"))
            // Money and counts are the only numbers, and they are not PIN digits.
            assertFalse(text, Regex("\\d{4,}").containsMatchIn(text.replace(Regex("cents=\\d+"), "")))
        }
    }

    @Test
    fun `pick avoids the last message`() {
        val m = phrases()
        repeat(200) { seed ->
            val last = m[seed % m.size]
            assertNotEquals(last, pickMessage(m, last, Random(seed)))
        }
    }

    @Test
    fun `pick with a single message returns it`() {
        val only = HomeMessage.NoUsable
        assertEquals(only, pickMessage(listOf(only), only, Random(1)))
    }

    @Test
    fun `pick with no last shown and no messages`() {
        assertNotNull(pickMessage(phrases(), null, Random(1)))
        assertNull(pickMessage(emptyList(), null, Random(1)))
    }

    private fun assertNotEquals(a: Any?, b: Any?) = org.junit.Assert.assertNotEquals(a, b)
}
