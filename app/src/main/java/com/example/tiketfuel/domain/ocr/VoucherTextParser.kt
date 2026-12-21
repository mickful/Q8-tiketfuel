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
 *
 * A field taken from a line changed by [OcrPatterns.normalize] and an amount with a decimal
 * point are reported in [VoucherCandidate.corrected]; a PIN grouped by spaces or hyphens is not.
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

    /** A value found on [line]; [corrected] when it was read with an OCR correction. */
    private data class Hit<T>(val line: Int, val value: T, val corrected: Boolean = false)

    /** A line after normalization, with whether normalization changed it. */
    private class Line(val text: String, val changed: Boolean)

    /** [pages]: the lines of each page, in reading order. */
    fun parse(pages: List<List<String>>): List<VoucherCandidate> {
        val byPin = LinkedHashMap<String, VoucherCandidate>()
        for (raw in pages) {
            val lines = raw.map { val n = OcrPatterns.normalize(it); Line(n, n != it) }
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

    private fun parsePage(lines: List<Line>): List<VoucherCandidate> {
        if (lines.none { BLOCK_DELIMITER.containsMatchIn(it.text) }) return parseByProximity(lines)
        val blocks = mutableListOf<MutableList<Line>>()
        var current: MutableList<Line>? = null
        for (line in lines) {
            if (BLOCK_DELIMITER.containsMatchIn(line.text)) {
                current = mutableListOf<Line>().also { blocks += it }
            } else {
                current?.add(line)
            }
        }
        return blocks.mapNotNull { parseBlock(it) }
    }

    /**
     * The PIN of a match, corrected only when its line was normalized (O→0, l/I→1...): a PIN
     * grouped by spaces or hyphens is the normal printed format, not a correction.
     */
    private fun pinHit(index: Int, line: Line, m: MatchResult) = Hit(index, pinDigits(m), line.changed)

    /** One voucher block: the PIN after the "PIN" label (same or next line), or the only PIN. */
    private fun parseBlock(lines: List<Line>): VoucherCandidate? {
        val pin = labelledPin(lines)
            ?: lines.flatMapIndexed { i, line -> OcrPatterns.PIN.findAll(line.text).map { pinHit(i, line, it) }.toList() }
                .let { hits -> hits.takeIf { it.map { h -> h.value }.distinct().size == 1 } }
                ?.let { hits -> Hit(0, hits[0].value, hits.all { it.corrected }) }
            ?: return null
        val hits = collect(lines)
        val purchase = hits.purchases.lastOrNull()
        return candidate(
            pin = pin,
            value = single(hits.values),
            expiry = single(hits.expiries),
            serial = single(hits.serials),
            // The block's own date/time closes it: the last one wins over a leftover from
            // the previous block that OCR may place at the top.
            purchase = purchase?.let { p -> Hit(p.line, p.value, p.corrected) },
        )
    }

    private class Hits(
        val pins: MutableList<Hit<String>> = mutableListOf(),
        val values: MutableList<Hit<Long>> = mutableListOf(),
        val expiries: MutableList<Hit<LocalDate>> = mutableListOf(),
        val purchases: MutableList<Hit<LocalDate>> = mutableListOf(),
        val serials: MutableList<Hit<String>> = mutableListOf(),
    )

    private fun collect(lines: List<Line>): Hits {
        val hits = Hits()
        lines.forEachIndexed { index, raw ->
            var line = raw.text
            OcrPatterns.PIN.findAll(line).forEach { hits.pins += pinHit(index, raw, it) }
            line = OcrPatterns.PIN.replace(line, " ")
            SERIAL.findAll(line).forEach { hits.serials += Hit(index, it.groupValues[1].uppercase(), raw.changed) }
            line = SERIAL.replace(line, " ")
            val dates = OcrPatterns.dates(line)
            val target = if (EXPIRY_LABEL.containsMatchIn(line)) hits.expiries else hits.purchases
            dates.forEach { target += Hit(index, it, raw.changed) }
            line = OcrPatterns.DATE.replace(line, " ")
            lineValues(line).forEach { (cents, dot) -> hits.values += Hit(index, cents, raw.changed || dot) }
        }
        return hits
    }

    /** The only distinct value of [hits]; corrected only if every reading of it was. */
    private fun <T> single(hits: List<Hit<T>>): Hit<T>? {
        val value = hits.map { it.value }.distinct().singleOrNull() ?: return null
        return Hit(hits[0].line, value, hits.all { it.corrected })
    }

    private fun candidate(
        pin: Hit<String>,
        value: Hit<Long>?,
        expiry: Hit<LocalDate>?,
        serial: Hit<String>?,
        purchase: Hit<LocalDate>?,
    ): VoucherCandidate {
        val corrected = buildSet {
            if (pin.corrected) add(VoucherField.PIN)
            if (value?.corrected == true) add(VoucherField.VALUE)
            if (expiry?.corrected == true) add(VoucherField.EXPIRES_ON)
            if (serial?.corrected == true) add(VoucherField.SERIAL_NUMBER)
            if (purchase?.corrected == true) add(VoucherField.PURCHASED_ON)
        }
        return VoucherCandidate(
            pin = VoucherPin.fromStored(pin.value),
            valueCents = value?.value,
            expiresOn = expiry?.value,
            serialNumber = serial?.value,
            purchasedOn = purchase?.value,
            corrected = corrected,
        )
    }

    private fun labelledPin(lines: List<Line>): Hit<String>? {
        lines.forEachIndexed { i, line ->
            val label = PIN_LABEL.find(line.text) ?: return@forEachIndexed
            val after = line.text.substring(label.range.last + 1)
            OcrPatterns.PIN.find(after)?.let { return pinHit(i, line, it) }
            val next = lines.getOrNull(i + 1) ?: return@forEachIndexed
            OcrPatterns.PIN.find(next.text)?.let { return pinHit(i + 1, next, it) }
        }
        return null
    }

    private fun pinDigits(m: MatchResult) = m.groupValues.drop(1).joinToString("")

    /**
     * Amounts with currency, plus the "100E" face value on a gift card line. The flag tells
     * an amount written with a decimal point, a likely OCR misreading of the comma.
     */
    private fun lineValues(line: String): List<Pair<Long, Boolean>> {
        val nominal = if (CARD_LINE.containsMatchIn(line)) {
            NOMINAL.findAll(line).map { it.groupValues[1].toLong() * 100 to false }.toList()
        } else {
            emptyList()
        }
        return OcrPatterns.AMOUNT_WITH_CURRENCY.findAll(line).map { m ->
            val euros = m.groupValues[1].ifEmpty { m.groupValues[3] }
            val cents = m.groupValues[2].ifEmpty { m.groupValues[4] }
            euros.toLong() * 100 + cents.toLong() to m.value.contains('.')
        }.toList() + nominal
    }

    private fun parseByProximity(lines: List<Line>): List<VoucherCandidate> {
        val hits = collect(lines)
        if (hits.pins.isEmpty()) return emptyList()

        val pinLines = hits.pins.map { it.line }
        // A single purchase date on the page is the receipt date for every voucher on it.
        val singlePurchase = single(hits.purchases)

        return hits.pins.mapIndexed { i, pin ->
            candidate(
                pin = pin,
                value = nearest(hits.values, i, pinLines),
                expiry = nearest(hits.expiries, i, pinLines),
                serial = nearest(hits.serials, i, pinLines),
                purchase = singlePurchase ?: nearest(hits.purchases, i, pinLines),
            )
        }
    }

    /** The value of [hits] assigned to PIN [pinIndex]: closest, unambiguous, within range. */
    private fun <T> nearest(hits: List<Hit<T>>, pinIndex: Int, pinLines: List<Int>): Hit<T>? {
        val mine = hits.filter { hit ->
            val distances = pinLines.map { abs(it - hit.line) }
            val best = distances.min()
            best <= MAX_DISTANCE && distances[pinIndex] == best &&
                distances.count { it == best } == 1
        }
        if (mine.isEmpty()) return null
        val myLine = pinLines[pinIndex]
        val best = mine.minOf { abs(it.line - myLine) }
        return single(mine.filter { abs(it.line - myLine) == best })
    }

    private fun merge(a: VoucherCandidate, b: VoucherCandidate): VoucherCandidate {
        fun pick(field: VoucherField, mine: Any?): Set<VoucherField> {
            val fromA = mine != null && field in a.corrected
            val fromB = mine == null && field in b.corrected
            return if (fromA || fromB) setOf(field) else emptySet()
        }
        return a.copy(
            valueCents = a.valueCents ?: b.valueCents,
            expiresOn = a.expiresOn ?: b.expiresOn,
            serialNumber = a.serialNumber ?: b.serialNumber,
            purchasedOn = a.purchasedOn ?: b.purchasedOn,
            corrected = a.corrected.filter { it == VoucherField.PIN }.toSet() +
                pick(VoucherField.VALUE, a.valueCents) +
                pick(VoucherField.EXPIRES_ON, a.expiresOn) +
                pick(VoucherField.SERIAL_NUMBER, a.serialNumber) +
                pick(VoucherField.PURCHASED_ON, a.purchasedOn),
        )
    }
}
