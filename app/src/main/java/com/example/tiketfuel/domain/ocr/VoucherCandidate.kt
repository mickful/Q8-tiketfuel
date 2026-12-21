package com.example.tiketfuel.domain.ocr

import com.example.tiketfuel.domain.VoucherPin
import java.time.LocalDate

/**
 * A voucher proposed by the recognizer, to be confirmed by the user. Every field may be
 * missing: a value not recognized with certainty stays `null`, never guessed.
 * [toString] masks the PIN, like [com.example.tiketfuel.data.db.Voucher].
 */
data class VoucherCandidate(
    val pin: VoucherPin?,
    val valueCents: Long? = null,
    val expiresOn: LocalDate? = null,
    val serialNumber: String? = null,
    val purchasedOn: LocalDate? = null,
) {
    override fun toString(): String =
        "VoucherCandidate(pin=${pin?.masked}, valueCents=$valueCents, expiresOn=$expiresOn, " +
            "serialNumber=$serialNumber, purchasedOn=$purchasedOn)"
}
