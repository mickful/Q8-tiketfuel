package com.example.tiketfuel.domain

import com.example.tiketfuel.domain.VoucherPin.ParseResult
import com.example.tiketfuel.domain.VoucherPin.PinError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

// All PINs here are invented.
class VoucherPinTest {

    private fun valid(input: String) = (VoucherPin.parse(input) as ParseResult.Valid).pin
    private fun error(input: String) = (VoucherPin.parse(input) as ParseResult.Invalid).error

    @Test
    fun `spaces are ignored and the PIN is stored as 12 digits`() {
        assertEquals("123456789012", valid("1234 5678 9012").digits)
    }

    @Test
    fun `hyphens are ignored`() {
        assertEquals("123456789012", valid("1234-5678-9012").digits)
    }

    @Test
    fun `11 digits is a length error`() {
        assertEquals(PinError.WRONG_LENGTH, error("12345678901"))
    }

    @Test
    fun `13 digits is a length error`() {
        assertEquals(PinError.WRONG_LENGTH, error("1234567890123"))
    }

    @Test
    fun `a letter is a not-digits error, even with 12 characters`() {
        assertEquals(PinError.NOT_DIGITS, error("12345678901A"))
    }

    @Test
    fun `empty input is required`() {
        assertEquals(PinError.REQUIRED, error("   "))
    }

    @Test
    fun `formatted shows three groups of four`() {
        assertEquals("1234 5678 9012", valid("123456789012").formatted)
    }

    @Test
    fun `masked shows only the last four digits`() {
        assertEquals("•••• •••• 9012", valid("123456789012").masked)
    }

    @Test
    fun `toString never exposes the PIN`() {
        val pin = valid("123456789012")
        assertEquals("•••• •••• 9012", pin.toString())
        assertFalse("$pin".contains("12345678"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromStored rejects a malformed stored value`() {
        VoucherPin.fromStored("12345")
    }
}
