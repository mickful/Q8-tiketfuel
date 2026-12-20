package com.example.tiketfuel.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VoucherDao {

    @Query("SELECT * FROM vouchers ORDER BY expiresAtMillis ASC")
    fun observeAll(): Flow<List<Voucher>>

    @Query("SELECT * FROM vouchers WHERE expiresAtMillis BETWEEN :fromMillis AND :toMillis")
    suspend fun expiringBetween(fromMillis: Long, toMillis: Long): List<Voucher>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(voucher: Voucher): Long

    @Update
    suspend fun update(voucher: Voucher)

    @Delete
    suspend fun delete(voucher: Voucher)
}
