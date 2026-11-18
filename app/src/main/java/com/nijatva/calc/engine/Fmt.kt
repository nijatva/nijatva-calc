package com.nijatva.calc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

/** How the integer part of a number is broken up. */
enum class Grouping {
    /** 1234567.89 */
    NONE,

    /** 1,234,567.89 — the international grouping. */
    PLAIN,

    /** 12,34,567.89 — lakh and crore, the way numbers are read in India. */
    INDIAN
}

/**
 * Turns a BigDecimal into the shortest string that still reads true.
 *
 * <p>Trailing zeros are dropped, a value that no longer fits the display goes to
 * engineering-free scientific notation (1.5E12), and the integer part is grouped the way
 * the user asked for. Formatting only: no rounding happens to the stored value, so a
 * chain of calculations keeps its precision and only the last step is rounded for the eye.
 */
object Fmt {

    /** Beyond this the plain form is unreadable and the display would scroll. */
    private val SCI_HIGH = BigDecimal("1000000000000")
    private val SCI_LOW = BigDecimal("0.000000001")

    fun format(value: BigDecimal, grouping: Grouping, decimals: Int): String {
        var number = value.stripTrailingZeros()
        if (number.signum() == 0) return "0"

        val magnitude = number.abs()
        if (magnitude >= SCI_HIGH || magnitude < SCI_LOW) return scientific(number)

        val places = decimals.coerceIn(0, 12)
        number = number.setScale(places, RoundingMode.HALF_UP).stripTrailingZeros()
        if (number.signum() == 0) return "0"

        val text = number.toPlainString()
        val negative = text.startsWith("-")
        val body = if (negative) text.substring(1) else text
        val dot = body.indexOf('.')
        val whole = if (dot < 0) body else body.substring(0, dot)
        val fraction = if (dot < 0) "" else body.substring(dot + 1)

        val out = StringBuilder()
        if (negative) out.append('-')
        out.append(group(whole, grouping))
        if (fraction.isNotEmpty()) out.append('.').append(fraction)
        return out.toString()
    }

    /** The same value with no grouping, for re-using a result inside an expression. */
    fun plain(value: BigDecimal, decimals: Int): String {
        var number = value.stripTrailingZeros()
        if (number.signum() == 0) return "0"
        number = number.setScale(decimals.coerceIn(0, 12), RoundingMode.HALF_UP).stripTrailingZeros()
        return number.toPlainString()
    }

    fun scientific(value: BigDecimal): String {
        val rounded = value.round(MathContext(10))
        val text = String.format(Locale.US, "%.9E", rounded.toDouble())
        val parts = text.split("E")
        val mantissa = parts[0].trimEnd('0').trimEnd('.')
        val exponent = parts[1].toInt()
        return mantissa + "E" + exponent
    }

    private fun group(digits: String, grouping: Grouping): String {
        if (grouping == Grouping.NONE || digits.length <= 3) return digits
        val out = StringBuilder()
        if (grouping == Grouping.PLAIN) {
            var count = 0
            for (i in digits.indices.reversed()) {
                out.append(digits[i])
                count++
                if (count % 3 == 0 && i != 0) out.append(',')
            }
            return out.reverse().toString()
        }
        // Indian grouping: the last three digits, then twos: 12,34,56,789
        val tail = digits.substring(digits.length - 3)
        val head = digits.substring(0, digits.length - 3)
        val headGrouped = StringBuilder()
        var count = 0
        for (i in head.indices.reversed()) {
            headGrouped.append(head[i])
            count++
            if (count % 2 == 0 && i != 0) headGrouped.append(',')
        }
        return headGrouped.reverse().toString() + "," + tail
    }
}
