package com.example.tiketfuel.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Schema version 2: version 1 plus the `voucher_movements` table (see [MIGRATION_1_2]).
 * Every schema change needs a real, non-destructive migration.
 */
@Database(
    entities = [Voucher::class, VoucherMovement::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(LocalDateConverters::class)
abstract class TiketfuelDatabase : RoomDatabase() {
    abstract fun voucherDao(): VoucherDao
    abstract fun movementDao(): VoucherMovementDao
}
