package com.example.tiketfuel.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

enum class MovementKind {
    /** The voucher was added: [VoucherMovement.amountCents] is its face value. */
    ADDED,
    /** The remaining credit changed from a pump receipt: signed difference. */
    RECEIPT,
    /** The remaining credit was changed by hand: signed difference. */
    MANUAL,
    /** The voucher was marked as used up ("L'ho esaurito"): signed difference, always negative. */
    EXHAUSTED,
    /** Face value or expiry corrected: see [VoucherMovement.field], old and new values. */
    EDITED,
}

enum class MovementField { VALUE, EXPIRY }

/**
 * One entry of a voucher's history. It has no free-text column on purpose, and it never holds
 * the PIN or anything derived from it. Deleted together with its voucher (cascade).
 */
@Entity(
    tableName = "voucher_movements",
    foreignKeys = [
        ForeignKey(
            entity = Voucher::class,
            parentColumns = ["id"],
            childColumns = ["voucherId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["voucherId"])],
)
data class VoucherMovement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val voucherId: Long,
    val kind: MovementKind,
    val occurredOn: LocalDate,
    /** Orders movements of the same day. */
    val createdAtMillis: Long,
    /** Euro cents: face value for ADDED, signed difference for RECEIPT/MANUAL, null for EDITED. */
    val amountCents: Long? = null,
    /** Only for EDITED. */
    val field: MovementField? = null,
    /** Only for EDITED: euro cents for VALUE, epoch days for EXPIRY. */
    val oldValue: Long? = null,
    val newValue: Long? = null,
)
