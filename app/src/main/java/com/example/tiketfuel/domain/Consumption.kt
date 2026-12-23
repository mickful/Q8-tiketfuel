package com.example.tiketfuel.domain

import com.example.tiketfuel.data.db.MovementKind
import com.example.tiketfuel.data.db.VoucherMovement
import java.time.LocalDate
import java.time.YearMonth

/** Credit used in one month, in euro cents. */
data class MonthConsumption(val month: YearMonth, val cents: Long)

/** Number of months shown by the consumption chart. */
const val CONSUMPTION_MONTHS = 6

private val DECREASE_KINDS = setOf(MovementKind.RECEIPT, MovementKind.MANUAL, MovementKind.EXHAUSTED)

/** True for the movements that count as consumption: a decrease of the remaining credit. */
fun VoucherMovement.isDecrease(): Boolean =
    kind in DECREASE_KINDS && (amountCents ?: 0) < 0

/**
 * Consumption of the last [months] months up to the month of [today], oldest first, zero for months
 * without movements. Only decreases of the remaining credit count (receipt, by hand, exhausted):
 * additions, increases and edits do not.
 */
fun monthlyConsumption(
    movements: List<VoucherMovement>,
    today: LocalDate,
    months: Int = CONSUMPTION_MONTHS,
): List<MonthConsumption> {
    val current = YearMonth.from(today)
    val totals = movements
        .filter { it.isDecrease() }
        .groupBy { YearMonth.from(it.occurredOn) }
        .mapValues { (_, list) -> list.sumOf { -(it.amountCents ?: 0) } }
    return (months - 1 downTo 0).map { back ->
        val month = current.minusMonths(back.toLong())
        MonthConsumption(month, totals[month] ?: 0L)
    }
}

/** Change from the month before [index] as a rounded percent, or null if that month is zero or missing. */
fun percentChange(list: List<MonthConsumption>, index: Int): Int? {
    val previous = list.getOrNull(index - 1)?.cents ?: return null
    if (previous <= 0L) return null
    val now = list[index].cents
    return Math.round((now - previous) * 100.0 / previous).toInt()
}

/** Average over the months with some consumption, or null if there are none. */
fun averageConsumption(list: List<MonthConsumption>): Long? {
    val used = list.filter { it.cents > 0 }
    if (used.isEmpty()) return null
    return Math.round(used.sumOf { it.cents }.toDouble() / used.size)
}
