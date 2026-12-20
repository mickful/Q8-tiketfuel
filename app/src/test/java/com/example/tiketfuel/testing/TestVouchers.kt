package com.example.tiketfuel.testing

import com.example.tiketfuel.data.db.Voucher
import java.time.LocalDate

/**
 * Invented test data only. Never put real voucher PINs, serial numbers or receipts in tests:
 * the repository is public and a PIN is spendable money.
 */
object TestVouchers {
    const val PIN_A = "111122223333"
    const val PIN_B = "444455556666"
    const val PIN_C = "777788889999"

    fun voucher(
        code: String = PIN_A,
        valueCents: Long = 5000,
        remainingCents: Long = valueCents,
        expiresOn: LocalDate = LocalDate.of(2028, 12, 18),
        serialNumber: String? = null,
        purchasedOn: LocalDate? = null,
        id: Long = 0,
    ) = Voucher(
        id = id,
        code = code,
        initialValueCents = valueCents,
        remainingCents = remainingCents,
        expiresOn = expiresOn,
        serialNumber = serialNumber,
        purchasedOn = purchasedOn,
        createdAtMillis = 0,
    )
}
