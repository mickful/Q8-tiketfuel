package com.example.tiketfuel.domain.ocr

import com.example.tiketfuel.domain.VoucherPin
import java.time.LocalDate
import kotlin.math.abs

/**
 * Extracts vouchers from recognized text by proximity: every 12-digit PIN opens a voucher;
 * amounts (with `EUR`/`€`), dates and S/N go to the nearest PIN on the same page, within
 * [MAX_DISTANCE] lines. A date near "scad"/"valid" is the expiry, any other date the
 * purchase date. When a field is ambiguous (two different values at the same distance)
 * it stays `null`. The same PIN found more than once is proposed once.
 */
object VoucherTextParser {

    const val MAX_DISTANCE = 6

    private val EXPIRY_LABEL = Regex("""scad|valid""", RegexOption.IGNORE_CASE)
    private val SERIAL = Regex("""\b(?:S\s*/\s*N|SN|Serial[e]?)\s*[:.]?\s*([A-Z0-9][A-Z0-9-]{3,})""", RegexOption.IGNORE_CASE)

    private data class Hit<T>(val line: Int, val value: T)

    /** [pages]: the lines of each page, in reading order. */
    fun parse(pages: List<List<String>>): List<VoucherCandidate> {
        val byPin = LinkedHashMap<String, VoucherCandidate>()
        for (lines in pages) {
            for (candidate in parsePage(lines)) {
                val digits = candidate.pin?.digits ?: continue
                val previous = byPin[digits]
                byPin[digits] = if (previous == null) candidate else merge(previous, candidate)
            }
        }
        return byPin.values.toList()
    }

    /** Convenience for a single page of text separated by newlines. */
    fun parse(text: String): List<VoucherCandidate> = parse(listOf(text.lines()))

    private fun parsePage(lines: List<String>): List<VoucherCandidate> {
        val pins = mutableListOf<Hit<String>>()
        val values = mutableListOf<Hit<Long>>()
        val expiries = mutableListOf<Hit<LocalDate>>()
        val purchases = mutableListOf<Hit<LocalDate>>()
        val serials = mutableListOf<Hit<String>>()

        lines.forEachIndexed { index, raw ->
            var line = raw
            OcrPatterns.PIN.findAll(line).forEach { m ->
                pins += Hit(index, m.groupValues.drop(1).joinToString(""))
            }
            line = OcrPatterns.PIN.replace(line, " ")
            SERIAL.findAll(line).forEach { serials += Hit(index, it.groupValues[1].uppercase()) }
            line = SERIAL.replace(line, " ")
            val dates = OcrPatterns.dates(line)
            val target = if (EXPIRY_LABEL.containsMatchIn(line)) expiries else purchases
            dates.forEach { target += Hit(index, it) }
            line = OcrPatterns.DATE.replace(line, " ")
            OcrPatterns.amountsWithCurrency(line).forEach { values += Hit(index, it) }
        }
        if (pins.isEmpty()) return emptyList()

        val pinLines = pins.map { it.line }
        // A single purchase date on the page is the receipt date for every voucher on it.
        val singlePurchase = purchases.map { it.value }.distinct().singleOrNull()

        return pins.mapIndexed { i, pin ->
            VoucherCandidate(
                pin = VoucherPin.fromStored(pin.value),
                valueCents = nearest(values, i, pinLines),
                expiresOn = nearest(expiries, i, pinLines),
                serialNumber = nearest(serials, i, pinLines),
                purchasedOn = singlePurchase ?: nearest(purchases, i, pinLines),
            )
        }
    }

    /** The value of [hits] assigned to PIN [pinIndex]: closest, unambiguous, within range. */
    private fun <T> nearest(hits: List<Hit<T>>, pinIndex: Int, pinLines: List<Int>): T? {
        val mine = hits.filter { hit ->
            val distances = pinLines.map { abs(it - hit.line) }
            val best = distances.min()
            best <= MAX_DISTANCE && distances[pinIndex] == best &&
                distances.count { it == best } == 1
        }
        if (mine.isEmpty()) return null
        val myLine = pinLines[pinIndex]
        val best = mine.minOf { abs(it.line - myLine) }
        return mine.filter { abs(it.line - myLine) == best }.map { it.value }.distinct().singleOrNull()
    }

    private fun merge(a: VoucherCandidate, b: VoucherCandidate) = a.copy(
        valueCents = a.valueCents ?: b.valueCents,
        expiresOn = a.expiresOn ?: b.expiresOn,
        serialNumber = a.serialNumber ?: b.serialNumber,
        purchasedOn = a.purchasedOn ?: b.purchasedOn,
    )
}
