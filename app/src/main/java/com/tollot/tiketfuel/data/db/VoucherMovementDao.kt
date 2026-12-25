package com.tollot.tiketfuel.data.db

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

    @Query("SELECT * FROM voucher_movements WHERE id = :id")
    suspend fun getById(id: Long): VoucherMovement?

    /** Oldest first, the reverse of [observeForVoucher]. */
    @Query(
        "SELECT * FROM voucher_movements WHERE voucherId = :voucherId " +
            "ORDER BY occurredOn ASC, createdAtMillis ASC, id ASC"
    )
    suspend fun getForVoucherOldestFirst(voucherId: Long): List<VoucherMovement>

    @Query("UPDATE voucher_movements SET amountCents = :amountCents WHERE id = :id")
    suspend fun updateAmount(id: Long, amountCents: Long): Int

    @Query("DELETE FROM voucher_movements WHERE id = :id")
    suspend fun deleteById(id: Long): Int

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
