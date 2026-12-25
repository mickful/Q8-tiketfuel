package com.tollot.tiketfuel.testing

import com.tollot.tiketfuel.data.CorrectionResult
import com.tollot.tiketfuel.data.RemainingSource
import com.tollot.tiketfuel.data.canDeleteRemaining
import com.tollot.tiketfuel.data.canEditRemaining
import com.tollot.tiketfuel.data.correctMovement
import com.tollot.tiketfuel.domain.Correction
import com.tollot.tiketfuel.data.SaveResult
import com.tollot.tiketfuel.data.VoucherRepository
import com.tollot.tiketfuel.data.db.MovementKind
import com.tollot.tiketfuel.data.db.Voucher
import com.tollot.tiketfuel.data.db.VoucherMovement
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory repository with the same duplicate rules as the Room one. */
class FakeVoucherRepository(
    initial: List<Voucher> = emptyList(),
    private val today: () -> LocalDate = { LocalDate.of(2026, 12, 22) },
) : VoucherRepository {

    /** Every movement recorded, in order of recording (simplified: only added and remaining kinds). */
    val movements = MutableStateFlow<List<VoucherMovement>>(emptyList())
    private var nextMovementId = 1L


    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1
    val vouchers = MutableStateFlow(initial)

    override fun observeAll(): Flow<List<Voucher>> = vouchers.map { list -> list.sortedBy { it.expiresOn } }

    override fun observe(id: Long): Flow<Voucher?> = vouchers.map { list -> list.find { it.id == id } }

    override fun observeMovements(voucherId: Long): Flow<List<VoucherMovement>> =
        movements.map { list ->
            list.filter { it.voucherId == voucherId }
                .sortedWith(compareByDescending<VoucherMovement> { it.occurredOn }.thenByDescending { it.id })
        }

    override fun observeDecreases(from: LocalDate, to: LocalDate): Flow<List<VoucherMovement>> =
        movements.map { list ->
            list.filter {
                it.kind in setOf(MovementKind.RECEIPT, MovementKind.MANUAL, MovementKind.EXHAUSTED) &&
                    (it.amountCents ?: 0) < 0 && it.occurredOn >= from && it.occurredOn <= to
            }.sortedWith(compareByDescending<VoucherMovement> { it.occurredOn }.thenByDescending { it.id })
        }

    private fun record(voucherId: Long, kind: MovementKind, on: LocalDate, amountCents: Long) {
        movements.update { it + VoucherMovement(nextMovementId++, voucherId, kind, on, 0, amountCents) }
    }

    override suspend fun get(id: Long): Voucher? = vouchers.value.find { it.id == id }

    override suspend fun insert(voucher: Voucher): SaveResult {
        if (vouchers.value.any { it.code == voucher.code }) return SaveResult.Duplicate
        val id = nextId++
        vouchers.update { it + voucher.copy(id = id) }
        record(id, MovementKind.ADDED, voucher.purchasedOn ?: today(), voucher.initialValueCents)
        return SaveResult.Saved(id)
    }

    override suspend fun update(voucher: Voucher): SaveResult {
        if (vouchers.value.any { it.code == voucher.code && it.id != voucher.id }) return SaveResult.Duplicate
        if (vouchers.value.none { it.id == voucher.id }) return SaveResult.NotFound
        vouchers.update { list -> list.map { if (it.id == voucher.id) voucher else it } }
        return SaveResult.Saved(voucher.id)
    }

    override suspend fun updateRemaining(id: Long, remainingCents: Long, source: RemainingSource): Boolean {
        val previous = vouchers.value.find { it.id == id } ?: return false
        if (previous.remainingCents != remainingCents) {
            val kind = when (source) {
                RemainingSource.RECEIPT -> MovementKind.RECEIPT
                RemainingSource.MANUAL -> MovementKind.MANUAL
                RemainingSource.EXHAUSTED -> MovementKind.EXHAUSTED
            }
            record(id, kind, today(), remainingCents - previous.remainingCents)
        }
        vouchers.update { list -> list.map { if (it.id == id) it.copy(remainingCents = remainingCents) else it } }
        return true
    }

    override suspend fun delete(id: Long) {
        vouchers.update { list -> list.filterNot { it.id == id } }
        movements.update { list -> list.filterNot { it.voucherId == id } }
    }

    override suspend fun editRemainingMovement(movementId: Long, remainingAfterCents: Long): CorrectionResult =
        correct(movementId, remainingAfterCents)

    override suspend fun deleteRemainingMovement(movementId: Long): CorrectionResult = correct(movementId, null)

    private fun correct(movementId: Long, remainingAfterCents: Long?): CorrectionResult {
        val movement = movements.value.find { it.id == movementId } ?: return CorrectionResult.NotFound
        val allowed = if (remainingAfterCents == null) movement.canDeleteRemaining() else movement.canEditRemaining()
        if (!allowed) return CorrectionResult.NotFound
        val voucher = vouchers.value.find { it.id == movement.voucherId } ?: return CorrectionResult.NotFound
        val history = movements.value.filter { it.voucherId == voucher.id }
        return when (val c = correctMovement(voucher.remainingCents, voucher.initialValueCents, history, movementId, remainingAfterCents)) {
            null -> CorrectionResult.NotFound
            Correction.BelowZero -> CorrectionResult.BelowZero
            Correction.AboveValue -> CorrectionResult.AboveValue
            is Correction.Ok -> {
                val newDelta = (movement.amountCents ?: 0L) + (c.remainingCents - voucher.remainingCents)
                movements.update { list ->
                    if (remainingAfterCents == null || newDelta == 0L) list.filterNot { it.id == movementId }
                    else list.map { if (it.id == movementId) it.copy(amountCents = newDelta) else it }
                }
                vouchers.update { list -> list.map { if (it.id == voucher.id) it.copy(remainingCents = c.remainingCents) else it } }
                CorrectionResult.Saved(c.remainingCents)
            }
        }
    }
}
