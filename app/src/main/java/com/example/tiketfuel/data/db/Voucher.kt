package com.example.tiketfuel.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A Q8 tiketfuel voucher. Amounts are stored in euro cents to avoid floating-point drift.
 * The code is unique, so scanning the same voucher twice fails the insert instead of duplicating it.
 */
@Entity(
    tableName = "vouchers",
    indices = [Index(value = ["code"], unique = true)],
)
data class Voucher(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** The tiketfuel code, used for the numeric display and barcode. */
    val code: String,
    val initialValueCents: Long,
    val remainingCents: Long,
    /** Expiry as epoch milliseconds (UTC). */
    val expiresAtMillis: Long,
    val createdAtMillis: Long,
)
