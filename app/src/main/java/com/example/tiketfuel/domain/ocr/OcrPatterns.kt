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

    /** Letters OCR reads in place of a digit, when they touch a digit: O/o -> 0, l/I -> 1. */
    private val LOOKALIKE_DIGIT = Regex("""(?<=\d)[OolI]+|[OolI]+(?=\d)""")
    private val SPACE_AFTER_SEPARATOR = Regex("""(?<![\d.,])(\d{1,6})([.,]) (\d{2})(?![\d.,])""")
    private val EURO_AS_E = Regex("""(?<![\d.,])(\d{1,6}[.,]\d{2})\s*E\b""")

    /**
     * Undoes common OCR misreadings before parsing: lookalike letters next to digits
     * (`23,4O`, `2O28`), a space after the decimal separator (`35, 01`) and the euro sign
     * read as `E` after an amount with decimals (`35,01 E`).
     */
    fun normalize(line: String): String {
        var s = LOOKALIKE_DIGIT.replace(line) { m ->
            m.value.map { if (it == 'O' || it == 'o') '0' else '1' }.joinToString("")
        }
        s = SPACE_AFTER_SEPARATOR.replace(s, "$1$2$3")
        s = EURO_AS_E.replace(s, "$1 €")
        return s
    }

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
