package com.example.tiketfuel.domain

import com.example.tiketfuel.data.db.MovementKind
import com.example.tiketfuel.data.db.VoucherMovement
import com.example.tiketfuel.data.db.toSpendOrNull
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConsumptionTest {

    private val today = LocalDate.of(2026, 12, 23)

    private fun move(kind: MovementKind, on: LocalDate, cents: Long?) =
        VoucherMovement(voucherId = 1, kind = kind, occurredOn = on, createdAtMillis = 0, amountCents = cents)

    private fun consumption(moves: List<VoucherMovement>, today: LocalDate) =
        monthlyConsumption(moves.mapNotNull { it.toSpendOrNull() }, today)

    @Test
    fun `only decreases count`() {
        val dec = LocalDate.of(2026, 12, 10)
        val list = consumption(
            listOf(
                move(MovementKind.ADDED, dec, 5000),
                move(MovementKind.RECEIPT, dec, -3501),
                move(MovementKind.MANUAL, dec, 760),
                move(MovementKind.EXHAUSTED, dec, -1240),
                move(MovementKind.EDITED, dec, null),
            ),
            today,
        )
        assertEquals(4741L, list.last().cents)
    }

    @Test
    fun `month boundaries`() {
        val list = consumption(
            listOf(
                move(MovementKind.MANUAL, LocalDate.of(2026, 11, 30), -1000),
                move(MovementKind.MANUAL, LocalDate.of(2026, 12, 1), -500),
            ),
            today,
        )
        assertEquals(1000L, list[4].cents)
        assertEquals(500L, list[5].cents)
    }

    @Test
    fun `always six months, oldest first, empty months are zero`() {
        val list = monthlyConsumption(emptyList(), today)
        assertEquals(6, list.size)
        assertEquals(YearMonth.of(2026, 7), list.first().month)
        assertEquals(YearMonth.of(2026, 12), list.last().month)
        assertEquals(0L, list.sumOf { it.cents })
    }

    @Test
    fun `months wrap over the year`() {
        val list = monthlyConsumption(emptyList(), LocalDate.of(2027, 2, 3))
        assertEquals(YearMonth.of(2026, 9), list.first().month)
    }

    @Test
    fun `percent change and its absence`() {
        fun months(vararg cents: Long) = cents.mapIndexed { i, c -> MonthConsumption(YearMonth.of(2026, 7 + i), c) }
        assertEquals(20, percentChange(months(0, 0, 0, 0, 5000, 6000), 5))
        assertEquals(-50, percentChange(months(0, 0, 0, 0, 6000, 3000), 5))
        assertNull(percentChange(months(0, 0, 0, 0, 0, 3000), 5))
        assertNull(percentChange(months(3000, 0, 0, 0, 0, 0), 0))
    }

    @Test
    fun `average counts only months with consumption`() {
        val list = listOf(0L, 5000L, 0L, 6000L, 0L, 7000L).mapIndexed { i, c -> MonthConsumption(YearMonth.of(2026, 7 + i), c) }
        assertEquals(6000L, averageConsumption(list))
        assertNull(averageConsumption(list.map { it.copy(cents = 0) }))
    }
}
