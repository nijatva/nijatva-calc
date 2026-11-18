package com.nijatva.calc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Which unit the trigonometric functions work in. */
enum class AngleUnit { DEG, RAD }

/** A problem the user can see and fix: a domain error, a malformed expression. */
class CalcException(message: String) : RuntimeException(message)

/**
 * The expression engine: a tokeniser and a recursive-descent parser that evaluate what
 * is on screen, with BigDecimal arithmetic so 0.1 + 0.2 is 0.3 and not 0.30000000000000004.
 *
 * <p>Grammar, in binding order:
 *
 * ```
 * expr    := term (('+' | '-') term)*
 * term    := unary (('*' | '/') unary | implicit-multiplication)*
 * unary   := ('-' | '+') unary | power
 * power   := postfix ('^' unary)?          // right-associative: 2^3^2 = 512
 * postfix := primary ('!' | '%')*
 * primary := number | constant | '(' expr ')' | function argument
 * ```
 *
 * <p>Percent follows the calculator convention rather than the mathematical one, because
 * that is what the key means on a calculator: as a right operand of + or -, "10%" is ten
 * percent <em>of the left side</em> (200 + 10% = 220), everywhere else it is a plain
 * hundredth (200 × 10% = 20).
 *
 * <p>No Android classes here on purpose: this file is plain Kotlin, so the JVM unit tests
 * in app/src/test exercise exactly the code that ships.
 */
object Engine {

    /** 34 significant digits, the same precision as IEEE decimal128. */
    val MC: MathContext = MathContext.DECIMAL128

    private val ZERO = BigDecimal.ZERO
    private val ONE = BigDecimal.ONE
    private val TWO = BigDecimal(2)
    private val HUNDRED = BigDecimal(100)

    private val PI = BigDecimal("3.141592653589793238462643383279503")
    private val E = BigDecimal("2.718281828459045235360287471352662")

    /** How many factorials are worth computing: 171! is past decimal128's range. */
    private const val MAX_FACTORIAL = 170

    // ---------------------------------------------------------------- tokens

    private sealed class Tok {
        data class Num(val value: BigDecimal) : Tok()
        data class Op(val symbol: Char) : Tok()
        data class Fn(val name: String) : Tok()
        data object LParen : Tok()
        data object RParen : Tok()
        data object Percent : Tok()
        data object Bang : Tok()
    }

    private val FUNCTIONS = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan",
        "ln", "log", "sqrt", "cbrt", "abs", "exp"
    )

    // ---------------------------------------------------------------- public

    /**
     * Evaluates [expression], or throws [CalcException] with a message fit to show.
     *
     * @param angle whether the trig functions read their argument as degrees or radians.
     */
    fun evaluate(expression: String, angle: AngleUnit = AngleUnit.DEG): BigDecimal {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) throw CalcException("Nothing to calculate")
        val tokens = tokenize(trimmed)
        if (tokens.isEmpty()) throw CalcException("Nothing to calculate")
        return Parser(tokens, angle).parse()
    }

    /** True when [expression] can be evaluated, for a live preview that must stay quiet. */
    fun isComplete(expression: String, angle: AngleUnit = AngleUnit.DEG): Boolean =
        try {
            evaluate(expression, angle)
            true
        } catch (e: CalcException) {
            false
        }

    // ---------------------------------------------------------------- tokeniser

    private fun tokenize(src: String): List<Tok> {
        val out = ArrayList<Tok>(src.length)
        var i = 0
        while (i < src.length) {
            val c = src[i]
            when {
                c == ' ' || c == '\u00A0' || c == ',' || c == '\'' -> i++

                c.isDigit() || c == '.' -> {
                    val start = i
                    var dots = 0
                    while (i < src.length && (src[i].isDigit() || src[i] == '.')) {
                        if (src[i] == '.') dots++
                        i++
                    }
                    if (dots > 1) throw CalcException("That number has two decimal points")
                    val text = src.substring(start, i)
                    out.add(Tok.Num(BigDecimal(if (text == ".") "0" else text)))
                }

                c == '×' || c == '*' -> { out.add(Tok.Op('*')); i++ }
                c == '÷' || c == '/' -> { out.add(Tok.Op('/')); i++ }
                c == '−' || c == '-' -> { out.add(Tok.Op('-')); i++ }
                c == '+' -> { out.add(Tok.Op('+')); i++ }
                c == '^' -> { out.add(Tok.Op('^')); i++ }
                c == '(' -> { out.add(Tok.LParen); i++ }
                c == ')' -> { out.add(Tok.RParen); i++ }
                c == '%' -> { out.add(Tok.Percent); i++ }
                c == '!' -> { out.add(Tok.Bang); i++ }

                c == 'π' -> { out.add(Tok.Num(PI)); i++ }
                c == '√' -> { out.add(Tok.Fn("sqrt")); i++ }
                c == '∛' -> { out.add(Tok.Fn("cbrt")); i++ }

                c.isLetter() -> {
                    val start = i
                    while (i < src.length && src[i].isLetter()) i++
                    val word = src.substring(start, i).lowercase()
                    when {
                        word == "pi" -> out.add(Tok.Num(PI))
                        word == "e" -> out.add(Tok.Num(E))
                        word in FUNCTIONS -> out.add(Tok.Fn(word))
                        else -> throw CalcException("I do not know “$word”")
                    }
                }

                else -> throw CalcException("I cannot use “$c” here")
            }
        }
        return out
    }

    // ---------------------------------------------------------------- parser

    private class Parser(private val tokens: List<Tok>, private val angle: AngleUnit) {

        private var pos = 0

        fun parse(): BigDecimal {
            val value = expr()
            if (pos < tokens.size) throw CalcException("There is something left over")
            return value
        }

        private fun peek(): Tok? = if (pos < tokens.size) tokens[pos] else null

        private fun peekOp(vararg symbols: Char): Char? {
            val t = peek()
            return if (t is Tok.Op && t.symbol in symbols) t.symbol else null
        }

        private fun expect(symbol: Char) {
            if (peekOp(symbol) == null) throw CalcException("A “$symbol” is missing")
            pos++
        }

        // expr := term (('+'|'-') term)*
        private fun expr(): BigDecimal {
            var left = term().first
            while (true) {
                val op = peekOp('+', '-') ?: return left
                pos++
                val (right, isPercent) = term()
                left = if (isPercent) {
                    // 200 + 10% -> 200 + 200*0.10
                    val delta = left.multiply(right, MC)
                    if (op == '+') left.add(delta, MC) else left.subtract(delta, MC)
                } else {
                    if (op == '+') left.add(right, MC) else left.subtract(right, MC)
                }
            }
        }

        /** Returns the value and whether it ended in a percent sign. */
        private fun term(): Pair<BigDecimal, Boolean> {
            var current = unary()
            var value = current.first
            var percent = current.second
            while (true) {
                val t = peek()
                when {
                    t is Tok.Op && (t.symbol == '*' || t.symbol == '/') -> {
                        pos++
                        val right = unary().first
                        value = if (t.symbol == '/') {
                            if (right.signum() == 0) throw CalcException("Cannot divide by zero")
                            value.divide(right, MC)
                        } else {
                            value.multiply(right, MC)
                        }
                        percent = false
                    }

                    // 2π, 3(4+5), (1+2)(3+4), 2sin(30) — implicit multiplication.
                    startsPrimary(t) -> {
                        val right = unary().first
                        value = value.multiply(right, MC)
                        percent = false
                    }

                    else -> return value to percent
                }
            }
        }

        private fun startsPrimary(t: Tok?): Boolean =
            t is Tok.Num || t is Tok.Fn || t is Tok.LParen

        private fun unary(): Pair<BigDecimal, Boolean> {
            val op = peekOp('-', '+')
            if (op != null) {
                pos++
                val (value, percent) = unary()
                return (if (op == '-') value.negate() else value) to percent
            }
            return power()
        }

        private fun power(): Pair<BigDecimal, Boolean> {
            val (base, percent) = postfix()
            if (peekOp('^') != null) {
                pos++
                val exponent = unary().first
                return pow(base, exponent) to false
            }
            return base to percent
        }

        private fun postfix(): Pair<BigDecimal, Boolean> {
            var value = primary()
            var percent = false
            while (true) {
                when (peek()) {
                    is Tok.Bang -> { pos++; value = factorial(value); percent = false }
                    is Tok.Percent -> { pos++; value = value.divide(HUNDRED, MC); percent = true }
                    else -> return value to percent
                }
            }
        }

        private fun primary(): BigDecimal {
            val t = peek() ?: throw CalcException("The expression ends too early")
            pos++
            return when (t) {
                is Tok.Num -> t.value
                is Tok.LParen -> {
                    val value = expr()
                    if (peek() !is Tok.RParen) throw CalcException("A “)” is missing")
                    pos++
                    value
                }
                is Tok.Fn -> applyFunction(t.name)
                else -> throw CalcException("That is not a number")
            }
        }

        private fun applyFunction(name: String): BigDecimal {
            val argument = when {
                peek() is Tok.LParen -> {
                    pos++
                    val value = expr()
                    if (peek() !is Tok.RParen) throw CalcException("A “)” is missing")
                    pos++
                    value
                }
                peek() == null -> throw CalcException("$name needs a value")
                else -> unary().first
            }
            val x = argument.toDouble()
            return when (name) {
                "sin" -> number(Math.sin(toRadians(x)))
                "cos" -> number(Math.cos(toRadians(x)))
                "tan" -> {
                    val radians = toRadians(x)
                    if (Math.abs(Math.cos(radians)) < 1e-13) throw CalcException("tan is undefined there")
                    number(Math.tan(radians))
                }
                "asin" -> {
                    if (x < -1.0 || x > 1.0) throw CalcException("asin only takes -1 to 1")
                    number(fromRadians(Math.asin(x)))
                }
                "acos" -> {
                    if (x < -1.0 || x > 1.0) throw CalcException("acos only takes -1 to 1")
                    number(fromRadians(Math.acos(x)))
                }
                "atan" -> number(fromRadians(Math.atan(x)))
                "ln" -> {
                    if (argument.signum() <= 0) throw CalcException("ln only takes positive numbers")
                    number(Math.log(x))
                }
                "log" -> {
                    if (argument.signum() <= 0) throw CalcException("log only takes positive numbers")
                    number(Math.log10(x))
                }
                "sqrt" -> squareRoot(argument)
                "cbrt" -> number(Math.cbrt(x))
                "abs" -> argument.abs()
                "exp" -> number(Math.exp(x))
                else -> throw CalcException("I do not know “$name”")
            }
        }

        private fun toRadians(x: Double): Double =
            if (angle == AngleUnit.DEG) x * Math.PI / 180.0 else x

        private fun fromRadians(x: Double): Double =
            if (angle == AngleUnit.DEG) x * 180.0 / Math.PI else x
    }

    // ---------------------------------------------------------------- arithmetic

    private fun number(d: Double): BigDecimal {
        if (d.isNaN() || d.isInfinite()) throw CalcException("That has no real answer")
        return BigDecimal.valueOf(d)
    }

    private fun pow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
        val whole = exponent.stripTrailingZeros()
        if (whole.scale() <= 0) {
            val n = try {
                whole.intValueExact()
            } catch (e: ArithmeticException) {
                throw CalcException("That power is too large")
            }
            if (Math.abs(n) > 999_999) throw CalcException("That power is too large")
            if (n >= 0) return base.pow(n, MC)
            if (base.signum() == 0) throw CalcException("Cannot divide by zero")
            return ONE.divide(base.pow(-n, MC), MC)
        }
        // Fractional exponent: 9^0.5 = 3. Done in double, which is all the precision a
        // fractional power has anyway, then handed back as a decimal.
        if (base.signum() < 0) throw CalcException("A negative base needs a whole exponent")
        if (base.signum() == 0) return ZERO
        return number(Math.pow(base.toDouble(), exponent.toDouble()))
    }

    /** Newton's method: BigDecimal.sqrt only exists from Android 13, and minSdk is 24. */
    private fun squareRoot(value: BigDecimal): BigDecimal {
        if (value.signum() < 0) throw CalcException("A negative number has no real square root")
        if (value.signum() == 0) return ZERO
        var guess = BigDecimal.valueOf(Math.sqrt(value.toDouble()))
        if (guess.signum() == 0) guess = ONE
        repeat(24) {
            guess = guess.add(value.divide(guess, MC), MC).divide(TWO, MC)
        }
        return guess
    }

    private fun factorial(value: BigDecimal): BigDecimal {
        val whole = value.stripTrailingZeros()
        if (whole.scale() > 0) throw CalcException("Factorial needs a whole number")
        if (whole.signum() < 0) throw CalcException("Factorial needs a whole number")
        if (whole > BigDecimal(MAX_FACTORIAL)) throw CalcException("Factorial stops at $MAX_FACTORIAL")
        val n = whole.intValueExact()
        var result = ONE
        for (k in 2..n) result = result.multiply(BigDecimal(k))
        return result
    }

    /** Rounds to whole units, for the "x!" and exponent checks that need an integer. */
    internal fun asInteger(value: BigDecimal, rounding: RoundingMode = RoundingMode.HALF_UP): Int? =
        try {
            value.setScale(0, rounding).intValueExact()
        } catch (e: ArithmeticException) {
            null
        }
}
