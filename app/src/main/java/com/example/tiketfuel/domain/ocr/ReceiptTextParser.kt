package com.example.tiketfuel.domain.ocr

/** What the pump receipt says: remaining credit and/or dispensed amount, both optional. */
data class ReceiptReading(val remainingCents: Long?, val dispensedCents: Long?)

/**
 * Reads the pump receipt. An amount belongs to a label when it is on the label's line or on
 * the next one. The format depends on the pump, so the labels are deliberately broad; when a
 * label carries different amounts the value stays `null`.
 */
object ReceiptTextParser {

    private val REMAINING = Regex("""residu|rimanen|saldo|disponibil""", RegexOption.IGNORE_CASE)
    private val DISPENSED = Regex("""erogat|erogaz|importo|totale|rifornit""", RegexOption.IGNORE_CASE)

    fun parse(lines: List<String>): ReceiptReading =
        ReceiptReading(remainingCents = valueFor(lines, REMAINING), dispensedCents = valueFor(lines, DISPENSED))

    fun parse(text: String): ReceiptReading = parse(text.lines())

    private fun valueFor(lines: List<String>, label: Regex): Long? {
        val found = mutableListOf<Long>()
        lines.forEachIndexed { i, line ->
            if (!label.containsMatchIn(line)) return@forEachIndexed
            // A line with both labels (e.g. "importo residuo") counts only for the remaining credit.
            if (label === DISPENSED && REMAINING.containsMatchIn(line)) return@forEachIndexed
            val here = OcrPatterns.amounts(OcrPatterns.DATE.replace(line, " "))
            found += here.ifEmpty {
                lines.getOrNull(i + 1)
                    ?.takeIf { !REMAINING.containsMatchIn(it) && !DISPENSED.containsMatchIn(it) }
                    ?.let { OcrPatterns.amounts(OcrPatterns.DATE.replace(it, " ")) }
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
