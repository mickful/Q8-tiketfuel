package com.example.tiketfuel.data

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.example.tiketfuel.data.db.MovementField
import com.example.tiketfuel.data.db.MovementKind
import com.example.tiketfuel.data.db.TiketfuelDatabase
import com.example.tiketfuel.data.db.Voucher
import com.example.tiketfuel.data.db.VoucherMovement
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

sealed interface SaveResult {
    data class Saved(val id: Long) : SaveResult
    /** Another voucher already has the same PIN. */
    data object Duplicate : SaveResult
    /** The voucher to update no longer exists. */
    data object NotFound : SaveResult
}

/** Where a new remaining credit comes from; it labels the history entry. */
enum class RemainingSource { RECEIPT, MANUAL, EXHAUSTED }

/**
 * Every change to a voucher goes through here, and so does its history: a voucher change and
 * its movements are written in one transaction.
 */
interface VoucherRepository {
    fun observeAll(): Flow<List<Voucher>>
    fun observe(id: Long): Flow<Voucher?>
    suspend fun get(id: Long): Voucher?
    /** The history of a voucher, most recent first. */
    fun observeMovements(voucherId: Long): Flow<List<VoucherMovement>>
    /** Decreases of the remaining credit of all vouchers between two days (both included), most recent first. */
    fun observeDecreases(from: LocalDate, to: LocalDate): Flow<List<VoucherMovement>>
    suspend fun insert(voucher: Voucher): SaveResult
    suspend fun update(voucher: Voucher): SaveResult
    /** Returns false if the voucher no longer exists. */
    suspend fun updateRemaining(id: Long, remainingCents: Long, source: RemainingSource): Boolean
    /** Also deletes the history of the voucher (foreign key cascade). */
    suspend fun delete(id: Long)
}

class RoomVoucherRepository(
    private val database: TiketfuelDatabase,
    private val today: () -> LocalDate,
    private val clockMillis: () -> Long,
) : VoucherRepository {

    private val dao = database.voucherDao()
    private val movements = database.movementDao()

    override fun observeAll(): Flow<List<Voucher>> = dao.observeAll()

    override fun observe(id: Long): Flow<Voucher?> = dao.observeById(id)

    override suspend fun get(id: Long): Voucher? = dao.getById(id)

    override fun observeMovements(voucherId: Long): Flow<List<VoucherMovement>> =
        movements.observeForVoucher(voucherId)

    override fun observeDecreases(from: LocalDate, to: LocalDate): Flow<List<VoucherMovement>> =
        movements.observeDecreasesBetween(from.toEpochDay(), to.toEpochDay())

    override suspend fun insert(voucher: Voucher): SaveResult = database.withTransaction {
        if (dao.findByCode(voucher.code) != null) return@withTransaction SaveResult.Duplicate
        try {
            val id = dao.insert(voucher.copy(id = 0))
            record(id, MovementKind.ADDED, occurredOn = voucher.purchasedOn ?: today(), amountCents = voucher.initialValueCents)
            SaveResult.Saved(id)
        } catch (e: SQLiteConstraintException) {
            // Inserted concurrently between the check and the insert.
            SaveResult.Duplicate
        }
    }

    override suspend fun update(voucher: Voucher): SaveResult = database.withTransaction {
        val previous = dao.getById(voucher.id) ?: return@withTransaction SaveResult.NotFound
        val sameCode = dao.findByCode(voucher.code)
        if (sameCode != null && sameCode.id != voucher.id) return@withTransaction SaveResult.Duplicate
        try {
            if (dao.update(voucher) == 0) return@withTransaction SaveResult.NotFound
        } catch (e: SQLiteConstraintException) {
            return@withTransaction SaveResult.Duplicate
        }
        val day = today()
        if (voucher.initialValueCents != previous.initialValueCents) {
            record(
                voucher.id, MovementKind.EDITED, day,
                field = MovementField.VALUE,
                oldValue = previous.initialValueCents,
                newValue = voucher.initialValueCents,
            )
        }
        if (voucher.expiresOn != previous.expiresOn) {
            record(
                voucher.id, MovementKind.EDITED, day,
                field = MovementField.EXPIRY,
                oldValue = previous.expiresOn.toEpochDay(),
                newValue = voucher.expiresOn.toEpochDay(),
            )
        }
        if (voucher.remainingCents != previous.remainingCents) {
            record(voucher.id, MovementKind.MANUAL, day, amountCents = voucher.remainingCents - previous.remainingCents)
        }
        SaveResult.Saved(voucher.id)
    }

    override suspend fun updateRemaining(id: Long, remainingCents: Long, source: RemainingSource): Boolean =
        database.withTransaction {
            val previous = dao.getById(id) ?: return@withTransaction false
            if (previous.remainingCents != remainingCents) {
                dao.updateRemaining(id, remainingCents)
                val kind = when (source) {
                    RemainingSource.RECEIPT -> MovementKind.RECEIPT
                    RemainingSource.MANUAL -> MovementKind.MANUAL
                    RemainingSource.EXHAUSTED -> MovementKind.EXHAUSTED
                }
                record(id, kind, today(), amountCents = remainingCents - previous.remainingCents)
            }
            true
        }

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    private suspend fun record(
        voucherId: Long,
        kind: MovementKind,
        occurredOn: LocalDate,
        amountCents: Long? = null,
        field: MovementField? = null,
        oldValue: Long? = null,
        newValue: Long? = null,
    ) {
        movements.insert(
            VoucherMovement(
                voucherId = voucherId,
                kind = kind,
                occurredOn = occurredOn,
                createdAtMillis = clockMillis(),
                amountCents = amountCents,
                field = field,
                oldValue = oldValue,
                newValue = newValue,
            )
        )
    }
}
