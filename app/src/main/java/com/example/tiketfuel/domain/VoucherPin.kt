package com.example.tiketfuel.domain

/**
 * The 12-digit PIN of a Q8 Ticketfuel voucher. Whoever knows it can spend the voucher,
 * so [toString] always returns the masked form: printing or logging a [VoucherPin]
 * never exposes the digits. Use [formatted] only where the user explicitly asked to see it.
 */
@JvmInline
value class VoucherPin private constructor(val digits: String) {

    /** `1234 5678 9012`: three groups of four digits, for the code screen. */
    val formatted: String get() = formatPin(digits)

    /** `•••• •••• 9012`: only the last four digits visible. */
    val masked: String get() = maskPin(digits)

    override fun toString(): String = masked

    sealed interface ParseResult {
        data class Valid(val pin: VoucherPin) : ParseResult
        data class Invalid(val error: PinError) : ParseResult
    }

    enum class PinError { REQUIRED, NOT_DIGITS, WRONG_LENGTH }

    companion object {
        const val LENGTH = 12

        /** Parses user input: spaces and hyphens are ignored. */
        fun parse(input: String): ParseResult {
            val normalized = normalize(input)
            return when {
                normalized.isEmpty() -> ParseResult.Invalid(PinError.REQUIRED)
                !normalized.all { it in '0'..'9' } -> ParseResult.Invalid(PinError.NOT_DIGITS)
                normalized.length != LENGTH -> ParseResult.Invalid(PinError.WRONG_LENGTH)
                else -> ParseResult.Valid(VoucherPin(normalized))
            }
        }

        /** Wraps digits already validated and stored in the database. */
        fun fromStored(digits: String): VoucherPin {
            require(digits.length == LENGTH && digits.all { it in '0'..'9' }) { "invalid stored PIN" }
            return VoucherPin(digits)
        }

        fun normalize(input: String): String = input.filterNot { it == ' ' || it == '-' }

        fun formatPin(digits: String): String = digits.chunked(4).joinToString(" ")

        fun maskPin(digits: String): String = "•••• •••• " + digits.takeLast(4)
    }
}
