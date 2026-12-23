package com.example.tiketfuel.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.tiketfuel.domain.VoucherWithId
import com.example.tiketfuel.domain.VoucherPin
import java.time.LocalDate

/**
 * A Q8 Ticketfuel voucher. Amounts are euro cents. [code] is the 12-digit PIN: it is unique,
 * and [toString] masks it so that logging a [Voucher] never exposes it.
 */
@Entity(
    tableName = "vouchers",
    indices = [Index(value = ["code"], unique = true)],
)
data class Voucher(
    @PrimaryKey(autoGenerate = true) override val id: Long = 0,
    /** The 12-digit PIN, digits only. */
    val code: String,
    /** Nominal value of the voucher. */
    val initialValueCents: Long,
    override val remainingCents: Long,
    /** Last day on which the voucher can be used. */
    override val expiresOn: LocalDate,
    /** Serial number (S/N) printed on the purchase receipt, optional. */
    val serialNumber: String? = null,
    val purchasedOn: LocalDate? = null,
    val createdAtMillis: Long,
) : VoucherWithId {

    val pin: VoucherPin get() = VoucherPin.fromStored(code)

    override fun toString(): String =
        "Voucher(id=$id, code=${VoucherPin.maskPin(code)}, initialValueCents=$initialValueCents, " +
            "remainingCents=$remainingCents, expiresOn=$expiresOn, serialNumber=$serialNumber, " +
            "purchasedOn=$purchasedOn, createdAtMillis=$createdAtMillis)"
}
