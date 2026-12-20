package com.example.tiketfuel.domain

/** Euro amounts as cents, parsed and formatted the Italian way (`32,40`). */
object Money {

    /** Upper bound for a single amount: 9 integer digits, far above any voucher. */
    private const val MAX_CENTS = 99_999_999_999L

    sealed interface ParseResult {
        data class Valid(val cents: Long) : ParseResult
        data class Invalid(val error: MoneyError) : ParseResult
    }

    enum class MoneyError { REQUIRED, NOT_A_NUMBER, NEGATIVE, TOO_MANY_DECIMALS, TOO_LARGE }

    /** Accepts `32,40`, `32,4`, `32`, `32.40`; spaces and the euro sign are ignored. */
    fun parse(input: String): ParseResult {
        val text = input.filterNot { it.isWhitespace() || it == '€' }
        if (text.isEmpty()) return ParseResult.Invalid(MoneyError.REQUIRED)
        if (text.startsWith("-")) return ParseResult.Invalid(MoneyError.NEGATIVE)

        val separators = text.count { it == ',' || it == '.' }
        if (separators > 1) return ParseResult.Invalid(MoneyError.NOT_A_NUMBER)
        val parts = text.split(',', '.')
        val integerPart = parts[0]
        val decimalPart = parts.getOrElse(1) { "" }

        if (integerPart.isEmpty() || !integerPart.all { it in '0'..'9' }) {
            return ParseResult.Invalid(MoneyError.NOT_A_NUMBER)
        }
        if (!decimalPart.all { it in '0'..'9' }) return ParseResult.Invalid(MoneyError.NOT_A_NUMBER)
        if (decimalPart.length > 2) return ParseResult.Invalid(MoneyError.TOO_MANY_DECIMALS)
        if (integerPart.trimStart('0').length > 9) return ParseResult.Invalid(MoneyError.TOO_LARGE)

        val cents = integerPart.toLong() * 100 + decimalPart.padEnd(2, '0').toLong()
        if (cents > MAX_CENTS) return ParseResult.Invalid(MoneyError.TOO_LARGE)
        return ParseResult.Valid(cents)
    }

    /** `123456` -> `1234,56`: no thousands separator, so [parse] reads it back (for input fields). */
    fun formatPlain(cents: Long): String {
        require(cents >= 0) { "negative amount" }
        return "${cents / 100},${(cents % 100).toString().padStart(2, '0')}"
    }

    /** `3240` -> `32,40`; `123456` -> `1.234,56`. */
    fun format(cents: Long): String {
        require(cents >= 0) { "negative amount" }
        val integer = (cents / 100).toString()
        val grouped = integer.reversed().chunked(3).joinToString(".").reversed()
        val decimals = (cents % 100).toString().padStart(2, '0')
        return "$grouped,$decimals"
    }
}
