package com.example.tiketfuel.domain

import com.example.tiketfuel.domain.Money.MoneyError
import com.example.tiketfuel.domain.Money.ParseResult
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {

    private fun cents(input: String) = (Money.parse(input) as ParseResult.Valid).cents
    private fun error(input: String) = (Money.parse(input) as ParseResult.Invalid).error

    @Test
    fun `parses comma decimals`() {
        assertEquals(3240L, cents("32,40"))
        assertEquals(3240L, cents("32,4"))
        assertEquals(3200L, cents("32"))
    }

    @Test
    fun `parses dot decimals, spaces and euro sign`() {
        assertEquals(3240L, cents("32.40"))
        assertEquals(5000L, cents(" 50,00 € "))
    }

    @Test
    fun `zero is a valid amount (the value rule is checked elsewhere)`() {
        assertEquals(0L, cents("0,00"))
    }

    @Test
    fun `rejects invalid input`() {
        assertEquals(MoneyError.REQUIRED, error(""))
        assertEquals(MoneyError.NEGATIVE, error("-5"))
        assertEquals(MoneyError.NOT_A_NUMBER, error("abc"))
        assertEquals(MoneyError.NOT_A_NUMBER, error("1,2,3"))
        assertEquals(MoneyError.NOT_A_NUMBER, error(",50"))
        assertEquals(MoneyError.TOO_MANY_DECIMALS, error("32,405"))
        assertEquals(MoneyError.TOO_LARGE, error("1234567890"))
    }

    @Test
    fun `formats with two decimals and comma`() {
        assertEquals("32,40", Money.format(3240))
        assertEquals("50,00", Money.format(5000))
        assertEquals("0,05", Money.format(5))
        assertEquals("1.234,56", Money.format(123456))
    }
}
