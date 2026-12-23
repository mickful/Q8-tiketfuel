package com.example.tiketfuel.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VoucherMovementDao {

    @Insert
    suspend fun insert(movement: VoucherMovement): Long

    /** Most recent first; on the same day the last one recorded comes first. */
    @Query(
        "SELECT * FROM voucher_movements WHERE voucherId = :voucherId " +
            "ORDER BY occurredOn DESC, createdAtMillis DESC, id DESC"
    )
    fun observeForVoucher(voucherId: Long): Flow<List<VoucherMovement>>

    /**
     * Decreases of the remaining credit (receipt, by hand, exhausted) between two epoch days,
     * both included, most recent first. The PIN never appears here: only the voucher id.
     */
    @Query(
        "SELECT * FROM voucher_movements WHERE kind IN ('RECEIPT', 'MANUAL', 'EXHAUSTED') " +
            "AND amountCents < 0 AND occurredOn BETWEEN :fromEpochDay AND :toEpochDay " +
            "ORDER BY occurredOn DESC, createdAtMillis DESC, id DESC"
    )
    fun observeDecreasesBetween(fromEpochDay: Long, toEpochDay: Long): Flow<List<VoucherMovement>>
}
