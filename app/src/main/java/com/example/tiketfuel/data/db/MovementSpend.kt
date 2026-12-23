package com.example.tiketfuel.data.db

import com.example.tiketfuel.domain.Spend

private val DECREASE_KINDS = setOf(MovementKind.RECEIPT, MovementKind.MANUAL, MovementKind.EXHAUSTED)

/**
 * The movement as consumption, or null when it is not a decrease of the remaining credit
 * (additions, increases and edits do not count).
 */
fun VoucherMovement.toSpendOrNull(): Spend? {
    val cents = amountCents ?: return null
    if (kind !in DECREASE_KINDS || cents >= 0) return null
    return Spend(occurredOn, -cents)
}
