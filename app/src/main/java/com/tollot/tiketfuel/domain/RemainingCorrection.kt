package com.tollot.tiketfuel.domain

/** Outcome of correcting one change of the remaining credit in the history. */
sealed interface Correction {
    /** The correction fits: [remainingCents] is the new remaining credit of the voucher. */
    data class Ok(val remainingCents: Long) : Correction
    /** The remaining credit after the corrected change or a later one would go below zero. */
    data object BelowZero : Correction
    /** The remaining credit after the corrected change or a later one would exceed the face value. */
    data object AboveValue : Correction
}

/**
 * Remaining credit right after the first change of [deltas], counted back from [currentCents].
 * [deltas] are the signed changes of the corrected movement and of every later one, oldest first.
 */
fun remainingAfterFirst(currentCents: Long, deltas: List<Long>): Long = currentCents - deltas.drop(1).sum()

/**
 * Replaces the first change of [deltas] with [newDelta] (0 to remove it), keeping the later changes as
 * they are, and checks that every remaining credit from there on stays between 0 and [valueCents].
 */
fun recalculateRemaining(currentCents: Long, valueCents: Long, deltas: List<Long>, newDelta: Long): Correction {
    require(deltas.isNotEmpty()) { "deltas must contain the corrected change" }
    val before = currentCents - deltas.sum()
    var running = before + newDelta
    for (delta in listOf(0L) + deltas.drop(1)) {
        running += delta
        if (running < 0) return Correction.BelowZero
        if (running > valueCents) return Correction.AboveValue
    }
    return Correction.Ok(running)
}
