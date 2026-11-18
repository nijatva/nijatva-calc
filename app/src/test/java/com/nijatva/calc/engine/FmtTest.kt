package com.nijatva.calc.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

/** The display rules: grouping, trailing zeros, and when a number goes to 1.5E13. */
class FmtTest {

    private fun format(value: String, grouping: Grouping = Grouping.PLAIN, decimals: Int = 10): String =
        Fmt.format(BigDecimal(value), grouping, decimals)

    @Test
    fun `plain grouping`() {
        assertEquals("1,234,567.89", format("1234567.89"))
        assertEquals("999", format("999"))
        assertEquals("1,000", format("1000"))
        assertEquals("-1,234.5", format("-1234.5"))
    }

    @Test
    fun `indian grouping is lakh and crore`() {
        assertEquals("12,34,567.89", format("1234567.89", Grouping.INDIAN))
        assertEquals("1,23,45,678", format("12345678", Grouping.INDIAN))
        assertEquals("1,00,000", format("100000", Grouping.INDIAN))
        assertEquals("999", format("999", Grouping.INDIAN))
    }

    @Test
    fun `no grouping when it is off`() {
        assertEquals("1234567.89", format("1234567.89", Grouping.NONE))
    }

    @Test
    fun `trailing zeros are dropped`() {
        assertEquals("2.5", format("2.500"))
        assertEquals("3", format("3.000"))
        assertEquals("0", format("0.000"))
        assertEquals("0", format("-0.0"))
    }

    @Test
    fun `decimal places are honoured`() {
        assertEquals("3.14", format("3.14159", decimals = 2))
        assertEquals("3.1416", format("3.14159", decimals = 4))
        assertEquals("3", format("3.14159", decimals = 0))
    }

    @Test
    fun `very large and very small numbers go scientific`() {
        assertEquals("1.5E13", format("15000000000000"))
        assertEquals("1E-10", format("0.0000000001"))
        assertEquals("2.5E-12", format("0.0000000000025"))
    }

    @Test
    fun `one third prints as far as the setting allows`() {
        val third = BigDecimal.ONE.divide(BigDecimal(3), Engine.MC)
        assertEquals("0.3333333333", Fmt.format(third, Grouping.PLAIN, 10))
        assertEquals("0.333333333333", Fmt.format(third, Grouping.PLAIN, 12))
        assertEquals("0.33", Fmt.format(third, Grouping.PLAIN, 2))
    }

    @Test
    fun `plain output is safe to put back in an expression`() {
        assertEquals("1234567.89", Fmt.plain(BigDecimal("1234567.89"), 10))
        assertEquals("0", Fmt.plain(BigDecimal.ZERO, 10))
    }
}
