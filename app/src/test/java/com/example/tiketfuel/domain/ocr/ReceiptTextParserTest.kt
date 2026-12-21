package com.example.tiketfuel.domain.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

// Invented receipts only.
class ReceiptTextParserTest {

    @Test
    fun `remaining credit is read`() {
        val r = ReceiptTextParser.parse("STAZIONE ESEMPIO\n21/12/2026\nCREDITO RESIDUO 32,40 EUR")
        assertEquals(ReceiptReading(remainingCents = 3240, dispensedCents = null), r)
        assertEquals(RemainingProposal.Read(3240), proposeRemaining(5000, r))
    }

    @Test
    fun `only dispensed amount is subtracted`() {
        val r = ReceiptTextParser.parse("IMPORTO EROGATO\n17,60 EUR")
        assertEquals(ReceiptReading(null, 1760), r)
        assertEquals(RemainingProposal.Computed(3240), proposeRemaining(5000, r))
    }

    @Test
    fun `nothing recognized`() {
        val r = ReceiptTextParser.parse("GRAZIE E ARRIVEDERCI")
        assertEquals(ReceiptReading(null, null), r)
        assertEquals(RemainingProposal.Unavailable, proposeRemaining(5000, r))
    }

    @Test
    fun `dispensed above remaining is never negative`() {
        assertEquals(RemainingProposal.Unavailable, proposeRemaining(1000, ReceiptReading(null, 1760)))
    }

    @Test
    fun `consistent values propose the read remaining`() {
        val r = ReceiptTextParser.parse("EROGATO 17,60\nRESIDUO 32,40")
        assertEquals(RemainingProposal.Read(3240), proposeRemaining(5000, r))
    }

    @Test
    fun `inconsistent values are reported`() {
        val r = ReceiptTextParser.parse("EROGATO 17,60 EUR\nRESIDUO 30,00 EUR")
        assertEquals(RemainingProposal.Inconsistent(3000, 3240), proposeRemaining(5000, r))
    }

    @Test
    fun `inconsistent with dispensed above current`() {
        assertEquals(RemainingProposal.Inconsistent(500, null), proposeRemaining(1000, ReceiptReading(500, 1760)))
    }
}
