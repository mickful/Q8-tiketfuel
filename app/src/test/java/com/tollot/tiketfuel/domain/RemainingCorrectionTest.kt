package com.tollot.tiketfuel.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RemainingCorrectionTest {

    // 50,00 face value: -20,00 (30,00) then -10,00 (20,00).
    private val deltas = listOf(-2000L, -1000L)

    @Test
    fun remainingAfterFirst_countsBack() {
        assertEquals(3000L, remainingAfterFirst(2000, deltas))
        assertEquals(2000L, remainingAfterFirst(2000, listOf(-1000L)))
    }

    @Test
    fun editIntermediate_keepsLaterDeltas() {
        assertEquals(Correction.Ok(2500), recalculateRemaining(2000, 5000, deltas, newDelta = -1500))
    }

    @Test
    fun editLast() {
        assertEquals(Correction.Ok(1800), recalculateRemaining(2000, 5000, listOf(-1000L), newDelta = -1200))
    }

    @Test
    fun delete_isZeroDelta() {
        assertEquals(Correction.Ok(4000), recalculateRemaining(2000, 5000, deltas, newDelta = 0))
        assertEquals(Correction.Ok(3000), recalculateRemaining(2000, 5000, listOf(-1000L), newDelta = 0))
    }

    @Test
    fun laterPointBelowZero_isRejected() {
        // -20,00 then -30,00 (0,00): making the first -25,00 takes the second below zero.
        assertEquals(Correction.BelowZero, recalculateRemaining(0, 5000, listOf(-2000L, -3000L), newDelta = -2500))
    }

    @Test
    fun correctedPointAboveValue_isRejected() {
        // From 50,00 a -10,00 left 40,00: turning it into +5,00 would mean 55,00.
        assertEquals(Correction.AboveValue, recalculateRemaining(4000, 5000, listOf(-1000L), newDelta = 500))
    }

    @Test
    fun intermediatePointAboveValue_isRejected_evenIfFinalFits() {
        // before 40,00, -10,00 (30,00) then -20,00 (10,00); deleting the -10,00 would still end at 20,00,
        // but an increase of +15,00 there means 55,00 in between.
        assertEquals(Correction.AboveValue, recalculateRemaining(1000, 5000, listOf(-1000L, -2000L), newDelta = 1500))
    }
}
