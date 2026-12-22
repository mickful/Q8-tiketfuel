package com.example.tiketfuel.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 1 to 2: adds the movements table. The `vouchers` table is not touched and existing vouchers
 * get no reconstructed history. The SQL is the one in `schemas/.../2.json`.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `voucher_movements` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`voucherId` INTEGER NOT NULL, " +
                "`kind` TEXT NOT NULL, " +
                "`occurredOn` INTEGER NOT NULL, " +
                "`createdAtMillis` INTEGER NOT NULL, " +
                "`amountCents` INTEGER, " +
                "`field` TEXT, " +
                "`oldValue` INTEGER, " +
                "`newValue` INTEGER, " +
                "FOREIGN KEY(`voucherId`) REFERENCES `vouchers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_voucher_movements_voucherId` " +
                "ON `voucher_movements` (`voucherId`)"
        )
    }
}
