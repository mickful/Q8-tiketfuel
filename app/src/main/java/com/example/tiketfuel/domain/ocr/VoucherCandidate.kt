package com.example.tiketfuel.domain.ocr

import com.example.tiketfuel.domain.VoucherPin
import java.time.LocalDate

/**
 * A voucher proposed by the recognizer, to be confirmed by the user. Every field may be
 * missing: a value not recognized with certainty stays `null`, never guessed.
 * [corrected] lists the fields read with an OCR correction (lookalike letters turned into
 * digits, PIN recomposed from groups, decimal point, `E` read as €): the review asks to check them.
 * [toString] masks the PIN, like [com.example.tiketfuel.data.db.Voucher].
 */
data class VoucherCandidate(
    val pin: VoucherPin?,
    val valueCents: Long? = null,
    val expiresOn: LocalDate? = null,
    val serialNumber: String? = null,
    val purchasedOn: LocalDate? = null,
    val corrected: Set<VoucherField> = emptySet(),
) {
    override fun toString(): String =
        "VoucherCandidate(pin=${pin?.masked}, valueCents=$valueCents, expiresOn=$expiresOn, " +
            "serialNumber=$serialNumber, purchasedOn=$purchasedOn, corrected=$corrected)"
}

/** The fields of a [VoucherCandidate]. */
enum class VoucherField { PIN, VALUE, EXPIRES_ON, SERIAL_NUMBER, PURCHASED_ON }
