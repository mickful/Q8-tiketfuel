package com.tollot.tiketfuel.data

import com.tollot.tiketfuel.data.db.MovementKind
import com.tollot.tiketfuel.data.db.VoucherMovement
import com.tollot.tiketfuel.domain.Correction
import com.tollot.tiketfuel.domain.recalculateRemaining
import com.tollot.tiketfuel.domain.remainingAfterFirst

/** Outcome of editing or deleting a change of the remaining credit. */
sealed interface CorrectionResult {
    data class Saved(val remainingCents: Long) : CorrectionResult
    /** The voucher or the movement no longer exists, or the movement cannot be changed this way. */
    data object NotFound : CorrectionResult
    data object BelowZero : CorrectionResult
    data object AboveValue : CorrectionResult
}

/** Movements whose amount is a change of the remaining credit. */
val RemainingKinds = setOf(MovementKind.RECEIPT, MovementKind.MANUAL, MovementKind.EXHAUSTED)

/** "L'ho esaurito" can only be deleted: editing it would leave an "Esaurito" with credit left. */
fun VoucherMovement.canEditRemaining(): Boolean = kind == MovementKind.RECEIPT || kind == MovementKind.MANUAL

fun VoucherMovement.canDeleteRemaining(): Boolean = kind in RemainingKinds

/**
 * Signed changes of [movementId] and of every later change of the remaining credit, oldest first;
 * null if [movementId] is not a change of the remaining credit. [movements] may be in any order.
 */
fun correctionDeltas(movements: List<VoucherMovement>, movementId: Long): List<Long>? {
    val chain = movements
        .filter { it.kind in RemainingKinds && it.amountCents != null }
        .sortedWith(compareBy<VoucherMovement>({ it.occurredOn }, { it.createdAtMillis }, { it.id }))
    val index = chain.indexOfFirst { it.id == movementId }
    if (index < 0) return null
    return chain.drop(index).map { it.amountCents!! }
}

/** Remaining credit right after [movementId], or null if it is not a change of the remaining credit. */
fun remainingAfterMovement(currentCents: Long, movements: List<VoucherMovement>, movementId: Long): Long? =
    correctionDeltas(movements, movementId)?.let { remainingAfterFirst(currentCents, it) }

/**
 * New remaining credit if [movementId] changes so that the credit right after it is [remainingAfterCents]
 * (null deletes it).
 */
fun correctMovement(
    currentCents: Long,
    valueCents: Long,
    movements: List<VoucherMovement>,
    movementId: Long,
    remainingAfterCents: Long?,
): Correction? {
    val deltas = correctionDeltas(movements, movementId) ?: return null
    val newDelta = if (remainingAfterCents == null) {
        0L
    } else {
        val before = remainingAfterFirst(currentCents, deltas) - deltas.first()
        remainingAfterCents - before
    }
    return recalculateRemaining(currentCents, valueCents, deltas, newDelta)
}
