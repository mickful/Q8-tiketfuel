package com.example.tiketfuel.domain

/** Why an amount typed by the user was rejected. */
enum class AmountError {
    REQUIRED,
    NOT_A_NUMBER,
    TOO_MANY_DECIMALS,
    TOO_LARGE,
    /** The nominal value must be greater than zero. */
    NOT_POSITIVE,
    /** The remaining credit cannot be negative. */
    NEGATIVE,
    /** The remaining credit cannot exceed the nominal value. */
    ABOVE_VALUE,
}

sealed interface AmountCheck {
    data class Ok(val cents: Long) : AmountCheck
    data class Invalid(val error: AmountError) : AmountCheck
}

private fun Money.MoneyError.toAmountError(negative: AmountError) = when (this) {
    Money.MoneyError.REQUIRED -> AmountError.REQUIRED
    Money.MoneyError.NOT_A_NUMBER -> AmountError.NOT_A_NUMBER
    Money.MoneyError.NEGATIVE -> negative
    Money.MoneyError.TOO_MANY_DECIMALS -> AmountError.TOO_MANY_DECIMALS
    Money.MoneyError.TOO_LARGE -> AmountError.TOO_LARGE
}

/** Nominal value: a valid amount greater than zero. */
fun checkValue(input: String): AmountCheck = when (val parsed = Money.parse(input)) {
    is Money.ParseResult.Invalid -> AmountCheck.Invalid(parsed.error.toAmountError(AmountError.NOT_POSITIVE))
    is Money.ParseResult.Valid ->
        if (parsed.cents <= 0) AmountCheck.Invalid(AmountError.NOT_POSITIVE) else AmountCheck.Ok(parsed.cents)
}

/** Remaining credit: a valid amount between zero and [valueCents]. */
fun checkRemaining(input: String, valueCents: Long): AmountCheck = when (val parsed = Money.parse(input)) {
    is Money.ParseResult.Invalid -> AmountCheck.Invalid(parsed.error.toAmountError(AmountError.NEGATIVE))
    is Money.ParseResult.Valid ->
        if (parsed.cents > valueCents) AmountCheck.Invalid(AmountError.ABOVE_VALUE) else AmountCheck.Ok(parsed.cents)
}
