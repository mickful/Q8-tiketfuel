package com.example.tiketfuel.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The facts the domain rules need about a voucher, independent of how it is stored. */
interface VoucherFacts {
    val remainingCents: Long
    val expiresOn: LocalDate
}

/** A voucher that also has a stable identity, used to break ties deterministically. */
interface VoucherWithId : VoucherFacts {
    val id: Long
}

enum class VoucherStatus {
    ACTIVE,
    EXPIRING,
    EXPIRED,
    EXHAUSTED;

    /** Active and expiring vouchers can still be spent. */
    val isUsable: Boolean get() = this == ACTIVE || this == EXPIRING
}

/** A voucher is "expiring" when this many days or fewer are left before its expiry date. */
const val EXPIRING_WITHIN_DAYS = 30L

/**
 * Status in this order: exhausted (no credit left), expired (expiry date in the past),
 * expiring (30 days or fewer left), active. A voucher stays valid for its whole expiry day.
 * [today] is a parameter so callers and tests decide what "today" is.
 */
fun statusOf(voucher: VoucherFacts, today: LocalDate): VoucherStatus {
    if (voucher.remainingCents <= 0) return VoucherStatus.EXHAUSTED
    if (voucher.expiresOn.isBefore(today)) return VoucherStatus.EXPIRED
    val daysLeft = ChronoUnit.DAYS.between(today, voucher.expiresOn)
    return if (daysLeft <= EXPIRING_WITHIN_DAYS) VoucherStatus.EXPIRING else VoucherStatus.ACTIVE
}

/**
 * List order: usable vouchers first (active and expiring) by expiry date, then expired,
 * then exhausted, each group by expiry date.
 */
fun <T : VoucherFacts> sortedForList(vouchers: List<T>, today: LocalDate): List<T> {
    fun group(v: T) = when (statusOf(v, today)) {
        VoucherStatus.ACTIVE, VoucherStatus.EXPIRING -> 0
        VoucherStatus.EXPIRED -> 1
        VoucherStatus.EXHAUSTED -> 2
    }
    return vouchers.sortedWith(compareBy<T> { group(it) }.thenBy { it.expiresOn })
}

/** Sum of the remaining credit of usable vouchers only. */
fun usableTotalCents(vouchers: List<VoucherFacts>, today: LocalDate): Long =
    vouchers.filter { statusOf(it, today).isUsable }.sumOf { it.remainingCents }
