package com.example.tiketfuel.domain.ocr

import java.time.DateTimeException
import java.time.LocalDate

/** Shared text patterns for the voucher and receipt parsers. */
internal object OcrPatterns {

    /** Exactly 12 digits, optionally grouped 4-4-4 by spaces or hyphens. */
    val PIN = Regex("""(?<![\d])(\d{4})[ -]?(\d{4})[ -]?(\d{4})(?![\d])""")

    /** An amount with two decimals, next to `EUR` or `€` (either side). */
    val AMOUNT_WITH_CURRENCY = Regex(
        """(?:(?:€|EUR)\s*(\d{1,6})[.,](\d{2})(?![\d]))|(?:(?<![\d.,])(\d{1,6})[.,](\d{2})\s*(?:€|EUR))""",
        RegexOption.IGNORE_CASE,
    )

    /** An amount with two decimals, with or without currency. */
    val AMOUNT = Regex("""(?<![\d.,])(\d{1,6})[.,](\d{2})(?![\d.,])""")

    /** `dd/mm/yyyy`, also with `-` or `.`, and two-digit years (20yy). */
    val DATE = Regex("""(?<![\d])(\d{1,2})[/.-](\d{1,2})[/.-](\d{4}|\d{2})(?![\d])""")

    fun amountsWithCurrency(line: String): List<Long> =
        AMOUNT_WITH_CURRENCY.findAll(line).map { m ->
            val euros = m.groupValues[1].ifEmpty { m.groupValues[3] }
            val cents = m.groupValues[2].ifEmpty { m.groupValues[4] }
            euros.toLong() * 100 + cents.toLong()
        }.toList()

    fun amounts(line: String): List<Long> =
        AMOUNT.findAll(line).map { it.groupValues[1].toLong() * 100 + it.groupValues[2].toLong() }.toList()

    fun dates(line: String): List<LocalDate> = DATE.findAll(line).mapNotNull { m ->
        val (d, mo, y) = m.destructured
        val year = if (y.length == 2) 2000 + y.toInt() else y.toInt()
        try {
            LocalDate.of(year, mo.toInt(), d.toInt())
        } catch (_: DateTimeException) {
            null
        }
    }.toList()
}
