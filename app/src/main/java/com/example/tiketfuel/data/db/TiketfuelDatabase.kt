package com.example.tiketfuel.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Voucher::class],
    version = 1,
    exportSchema = true,
)
abstract class TiketfuelDatabase : RoomDatabase() {
    abstract fun voucherDao(): VoucherDao
}
