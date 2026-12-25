package com.tollot.tiketfuel.domain.ocr

/** What the pump receipt says: remaining credit and/or dispensed amount, both optional. */
data class ReceiptReading(val remainingCents: Long?, val dispensedCents: Long?)

/**
 * Reads the pump receipt. An amount belongs to a label when it is on the label's line or on
 * the next one. The format depends on the pump, so the labels are deliberately broad; when a
 * label carries different amounts the value stays `null`. The amount may lack the currency.
 * Prices per litre (`€/L`, `Eur/L`, three decimals) and volumes (`L`) are never amounts; a
 * label line without an amount (e.g. "il residuo è spendibile...") takes the next line only
 * when that line is just an amount.
 */
object ReceiptTextParser {

    internal val REMAINING = Regex("""res[i1l]du|r[i1l]manen|sa[l1I]do""", RegexOption.IGNORE_CASE)
    private val DISPENSED = Regex("""erogat|erogaz|[i1l]mp[o0]rt[o0]|t[o0]ta[l1I]e|r[i1l]f[o0]rn[i1l]t""", RegexOption.IGNORE_CASE)

    private val PER_LITRE = Regex("""(?<![\d.,])\d{1,6}[.,]\d{2,3}\s*(?:€|EUR)?\s*/\s*L\b|(?:€|EUR)\s*/\s*L\s*\d{1,6}[.,]\d{2,3}""", RegexOption.IGNORE_CASE)
    private val VOLUME = Regex("""(?<![\d.,])\d{1,6}[.,]\d{2}\s*L\b|\bL\s+\d{1,6}[.,]\d{2}(?![\d.,])""", RegexOption.IGNORE_CASE)
    private val AMOUNT_ONLY = Regex("""\s*(?:€|EUR)?\s*\d{1,6}[.,]\d{2}\s*(?:€|EUR)?\s*""", RegexOption.IGNORE_CASE)

    internal fun amountsIn(line: String): List<Long> {
        var clean = OcrPatterns.DATE.replace(line, " ")
        clean = PER_LITRE.replace(clean, " ")
        clean = VOLUME.replace(clean, " ")
        return OcrPatterns.amounts(clean)
    }

    fun parse(lines: List<String>): ReceiptReading {
        val clean = lines.map(OcrPatterns::normalize)
        return ReceiptReading(remainingCents = valueFor(clean, REMAINING), dispensedCents = valueFor(clean, DISPENSED))
    }

    fun parse(text: String): ReceiptReading = parse(text.lines())

    private fun valueFor(lines: List<String>, label: Regex): Long? {
        val found = mutableListOf<Long>()
        lines.forEachIndexed { i, line ->
            if (!label.containsMatchIn(line)) return@forEachIndexed
            // A line with both labels (e.g. "importo residuo") counts only for the remaining credit.
            if (label === DISPENSED && REMAINING.containsMatchIn(line)) return@forEachIndexed
            found += amountsIn(line).ifEmpty {
                lines.getOrNull(i + 1)
                    ?.takeIf { AMOUNT_ONLY.matches(it) }
                    ?.let { amountsIn(it) }
                    .orEmpty()
            }
        }
        return found.distinct().singleOrNull()
    }
}

/** The new remaining credit proposed from a receipt; never negative. */
sealed interface RemainingProposal {
    /** The receipt states the remaining credit. */
    data class Read(val cents: Long) : RemainingProposal

    /** Only the dispensed amount: current remaining minus dispensed. */
    data class Computed(val cents: Long) : RemainingProposal

    /**
     * Both values, but they disagree: [readCents] is proposed, [computedCents] is what the
     * dispensed amount implies (`null` when the amount exceeds the current remaining).
     */
    data class Inconsistent(val readCents: Long, val computedCents: Long?) : RemainingProposal

    /** Nothing usable: the user enters the remaining credit by hand. */
    data object Unavailable : RemainingProposal
}

fun proposeRemaining(currentCents: Long, reading: ReceiptReading): RemainingProposal {
    val read = reading.remainingCents
    val computed = reading.dispensedCents?.let { currentCents - it }?.takeIf { it >= 0 }
    return when {
        read != null && reading.dispensedCents != null && read != computed ->
            RemainingProposal.Inconsistent(read, computed)
        read != null -> RemainingProposal.Read(read)
        computed != null -> RemainingProposal.Computed(computed)
        else -> RemainingProposal.Unavailable
    }
}
