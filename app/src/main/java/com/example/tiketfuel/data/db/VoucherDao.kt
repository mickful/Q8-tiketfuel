package com.example.tiketfuel.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VoucherDao {

    @Query("SELECT * FROM vouchers ORDER BY expiresOn ASC")
    fun observeAll(): Flow<List<Voucher>>

    @Query("SELECT * FROM vouchers WHERE id = :id")
    fun observeById(id: Long): Flow<Voucher?>

    @Query("SELECT * FROM vouchers WHERE id = :id")
    suspend fun getById(id: Long): Voucher?

    @Query("SELECT * FROM vouchers WHERE code = :code LIMIT 1")
    suspend fun findByCode(code: String): Voucher?

    /** Throws SQLiteConstraintException on a duplicate code. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(voucher: Voucher): Long

    /** Throws SQLiteConstraintException on a duplicate code. Returns the rows updated. */
    @Update(onConflict = OnConflictStrategy.ABORT)
    suspend fun update(voucher: Voucher): Int

    @Query("UPDATE vouchers SET remainingCents = :remainingCents WHERE id = :id")
    suspend fun updateRemaining(id: Long, remainingCents: Long): Int

    @Query("DELETE FROM vouchers WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
