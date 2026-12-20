package com.example.tiketfuel.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class VoucherStatusTest {

    private data class V(
        val name: String,
        override val remainingCents: Long,
        override val expiresOn: LocalDate,
    ) : VoucherFacts

    private val expiry = LocalDate.of(2028, 12, 18)

    @Test
    fun `last day of validity is expiring, not expired`() {
        assertEquals(VoucherStatus.EXPIRING, statusOf(V("a", 2000, expiry), today = expiry))
    }

    @Test
    fun `the day after expiry is expired`() {
        assertEquals(VoucherStatus.EXPIRED, statusOf(V("a", 2000, expiry), today = expiry.plusDays(1)))
    }

    @Test
    fun `exhausted wins over expired`() {
        assertEquals(VoucherStatus.EXHAUSTED, statusOf(V("a", 0, expiry), today = expiry.plusDays(10)))
    }

    @Test
    fun `31 days left is active, 30 is expiring`() {
        val today = LocalDate.of(2028, 1, 1)
        assertEquals(VoucherStatus.ACTIVE, statusOf(V("a", 100, today.plusDays(31)), today))
        assertEquals(VoucherStatus.EXPIRING, statusOf(V("a", 100, today.plusDays(30)), today))
    }

    @Test
    fun `list order puts usable vouchers first by expiry, then expired, then exhausted`() {
        val today = LocalDate.of(2027, 6, 1)
        val exhausted2027 = V("exhausted", 0, LocalDate.of(2027, 9, 1))
        val active2028 = V("active", 5000, LocalDate.of(2028, 3, 1))
        val expiringIn10 = V("expiring", 3000, today.plusDays(10))
        val expired = V("expired", 1500, today.minusDays(1))

        val sorted = sortedForList(listOf(exhausted2027, active2028, expired, expiringIn10), today)

        assertEquals(listOf("expiring", "active", "expired", "exhausted"), sorted.map { it.name })
    }

    @Test
    fun `total counts only active and expiring vouchers`() {
        val today = LocalDate.of(2027, 6, 1)
        val vouchers = listOf(
            V("active", 5000, today.plusDays(200)),
            V("expiring", 3240, today.plusDays(5)),
            V("expired", 1500, today.minusDays(1)),
            V("exhausted", 0, today.plusDays(100)),
        )
        assertEquals(8240L, usableTotalCents(vouchers, today))
    }
}
