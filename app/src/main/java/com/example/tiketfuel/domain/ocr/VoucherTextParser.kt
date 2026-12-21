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
 *
 * When the page contains "RICEVUTA SERVIZIO VIRTUALE" delimiters (supermarket receipts that
 * print one block per voucher), the page is split into blocks and each block is read on its
 * own; text outside the blocks with a PIN (header, payment receipts) is ignored.
 */
object VoucherTextParser {

    const val MAX_DISTANCE = 6

    private val EXPIRY_LABEL = Regex("""scad|valid""", RegexOption.IGNORE_CASE)
    private val SERIAL = Regex("""\b(?:S\s*/\s*N|SN|Serial[e]?)[^A-Z0-9\n]{0,4}([A-Z0-9][A-Z0-9-]{3,})""", RegexOption.IGNORE_CASE)

    private val BLOCK_DELIMITER = Regex("""RICEVUTA\s+SERVIZIO\s+VIRTUALE""", RegexOption.IGNORE_CASE)
    private val PIN_LABEL = Regex("""\bP[I1l]N\b\s*[:.]?""", RegexOption.IGNORE_CASE)

    /** Face value printed as "Q8 100E" / "100E" on the gift card line. */
    private val NOMINAL = Regex("""(?<![\d.,])(\d{1,4})\s?E\b""", RegexOption.IGNORE_CASE)
    private val CARD_LINE = Regex("""GIFT\s*CARD|\bQ8\b""", RegexOption.IGNORE_CASE)

    private data class Hit<T>(val line: Int, val value: T)

    /** [pages]: the lines of each page, in reading order. */
    fun parse(pages: List<List<String>>): List<VoucherCandidate> {
        val byPin = LinkedHashMap<String, VoucherCandidate>()
        for (lines in pages) {
            for (candidate in parsePage(lines.map(OcrPatterns::normalize))) {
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
        if (lines.none { BLOCK_DELIMITER.containsMatchIn(it) }) return parseByProximity(lines)
        val blocks = mutableListOf<MutableList<String>>()
        var current: MutableList<String>? = null
        for (line in lines) {
            if (BLOCK_DELIMITER.containsMatchIn(line)) {
                current = mutableListOf<String>().also { blocks += it }
            } else {
                current?.add(line)
            }
        }
        return blocks.mapNotNull { parseBlock(it) }
    }

    /** One voucher block: the PIN after the "PIN" label (same or next line), or the only PIN. */
    private fun parseBlock(lines: List<String>): VoucherCandidate? {
        val pin = labelledPin(lines)
            ?: lines.flatMap { line -> OcrPatterns.PIN.findAll(line).map { pinDigits(it) }.toList() }
                .distinct().singleOrNull()
            ?: return null
        val values = mutableListOf<Long>()
        val expiries = mutableListOf<LocalDate>()
        val purchases = mutableListOf<LocalDate>()
        val serials = mutableListOf<String>()
        for (raw in lines) {
            var line = OcrPatterns.PIN.replace(raw, " ")
            SERIAL.findAll(line).forEach { serials += it.groupValues[1].uppercase() }
            line = SERIAL.replace(line, " ")
            val dates = OcrPatterns.dates(line)
            if (EXPIRY_LABEL.containsMatchIn(line)) expiries += dates else purchases += dates
            line = OcrPatterns.DATE.replace(line, " ")
            values += lineValues(line)
        }
        return VoucherCandidate(
            pin = VoucherPin.fromStored(pin),
            valueCents = values.distinct().singleOrNull(),
            expiresOn = expiries.distinct().singleOrNull(),
            serialNumber = serials.distinct().singleOrNull(),
            // The block's own date/time closes it: the last one wins over a leftover from
            // the previous block that OCR may place at the top.
            purchasedOn = purchases.lastOrNull(),
        )
    }

    private fun labelledPin(lines: List<String>): String? {
        lines.forEachIndexed { i, line ->
            val label = PIN_LABEL.find(line) ?: return@forEachIndexed
            val after = line.substring(label.range.last + 1)
            val match = OcrPatterns.PIN.find(after) ?: lines.getOrNull(i + 1)?.let { OcrPatterns.PIN.find(it) }
            if (match != null) return pinDigits(match)
        }
        return null
    }

    private fun pinDigits(m: MatchResult) = m.groupValues.drop(1).joinToString("")

    /** Amounts with currency, plus the "100E" face value on a gift card line. */
    private fun lineValues(line: String): List<Long> {
        val nominal = if (CARD_LINE.containsMatchIn(line)) {
            NOMINAL.findAll(line).map { it.groupValues[1].toLong() * 100 }.toList()
        } else {
            emptyList()
        }
        return OcrPatterns.amountsWithCurrency(line) + nominal
    }

    private fun parseByProximity(lines: List<String>): List<VoucherCandidate> {
        val pins = mutableListOf<Hit<String>>()
        val values = mutableListOf<Hit<Long>>()
        val expiries = mutableListOf<Hit<LocalDate>>()
        val purchases = mutableListOf<Hit<LocalDate>>()
        val serials = mutableListOf<Hit<String>>()

        lines.forEachIndexed { index, raw ->
            var line = raw
            OcrPatterns.PIN.findAll(line).forEach { m ->
                pins += Hit(index, pinDigits(m))
            }
            line = OcrPatterns.PIN.replace(line, " ")
            SERIAL.findAll(line).forEach { serials += Hit(index, it.groupValues[1].uppercase()) }
            line = SERIAL.replace(line, " ")
            val dates = OcrPatterns.dates(line)
            val target = if (EXPIRY_LABEL.containsMatchIn(line)) expiries else purchases
            dates.forEach { target += Hit(index, it) }
            line = OcrPatterns.DATE.replace(line, " ")
            lineValues(line).forEach { values += Hit(index, it) }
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
