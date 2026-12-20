package com.example.tiketfuel.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VoucherRulesTest {

    @Test
    fun `value must be greater than zero`() {
        assertEquals(AmountCheck.Invalid(AmountError.NOT_POSITIVE), checkValue("0,00"))
        assertEquals(AmountCheck.Invalid(AmountError.NOT_POSITIVE), checkValue("-5"))
        assertEquals(AmountCheck.Invalid(AmountError.REQUIRED), checkValue(""))
        assertEquals(AmountCheck.Ok(5000), checkValue("50"))
    }

    @Test
    fun `remaining goes from zero to the value`() {
        assertEquals(AmountCheck.Ok(0), checkRemaining("0", 5000))
        assertEquals(AmountCheck.Ok(5000), checkRemaining("50,00", 5000))
        assertEquals(AmountCheck.Invalid(AmountError.ABOVE_VALUE), checkRemaining("60,00", 5000))
        assertEquals(AmountCheck.Invalid(AmountError.NEGATIVE), checkRemaining("-1", 5000))
    }

    @Test
    fun `formatPlain is read back by parse`() {
        assertEquals("1234,56", Money.formatPlain(123456))
        assertEquals(Money.ParseResult.Valid(123456), Money.parse(Money.formatPlain(123456)))
    }
}
