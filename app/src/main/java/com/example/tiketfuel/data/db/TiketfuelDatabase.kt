package com.example.tiketfuel.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Schema version 1. Version 0.1.0 never created the database, so this schema replaced the
 * skeleton one in place. From the first release that stores real vouchers on, every schema
 * change needs a real, non-destructive migration.
 */
@Database(
    entities = [Voucher::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(LocalDateConverters::class)
abstract class TiketfuelDatabase : RoomDatabase() {
    abstract fun voucherDao(): VoucherDao
}
