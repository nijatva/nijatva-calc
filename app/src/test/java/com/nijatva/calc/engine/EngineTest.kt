package com.nijatva.calc.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.math.BigDecimal

/**
 * The engine, checked against the arithmetic a calculator is expected to get right.
 *
 * <p>These run on the JVM (./gradlew testDebugUnitTest) against the same source that
 * ships, because Engine.kt and Fmt.kt hold no Android classes.
 */
class EngineTest {

    private fun value(expression: String, angle: AngleUnit = AngleUnit.DEG): BigDecimal =
        Engine.evaluate(expression, angle)

    private fun assertValue(expected: String, expression: String, angle: AngleUnit = AngleUnit.DEG) {
        val actual = value(expression, angle)
        assertEquals(
            "wrong answer for $expression",
            0,
            actual.compareTo(BigDecimal(expected))
        )
    }

    private fun assertClose(expected: Double, expression: String, angle: AngleUnit = AngleUnit.DEG) {
        val actual = value(expression, angle).toDouble()
        assertTrue(
            "expected about $expected for $expression, got $actual",
            Math.abs(actual - expected) < 1e-9
        )
    }

    private fun assertFails(expression: String, angle: AngleUnit = AngleUnit.DEG) {
        try {
            val result = value(expression, angle)
            fail("expected $expression to be refused, got $result")
        } catch (e: CalcException) {
            // The message is for the user; the test only cares that it was refused.
            assertTrue(e.message!!.isNotEmpty())
        }
    }

    // ---------------------------------------------------------------- arithmetic

    @Test
    fun `decimal arithmetic does not drift`() {
        assertValue("0.3", "0.1+0.2")
        assertValue("0.3", "0.1*3")
        assertValue("1.1", "2.2/2")
        assertValue("2.5", "10/4")
        assertValue("0.5", "1/2")
    }

    @Test
    fun `precedence and brackets`() {
        assertValue("8", "2+2*3")
        assertValue("12", "(2+2)*3")
        assertValue("20", "2+3*4-2/1*3+12")
        assertValue("14", "2*(3+4)")
    }

    @Test
    fun `powers are right associative`() {
        assertValue("512", "2^3^2")
        assertValue("8", "2^3")
        assertValue("1000", "10^3")
        assertValue("0.125", "2^-3")
        assertValue("1", "5^0")
    }

    @Test
    fun `unary minus binds looser than power`() {
        assertValue("-4", "-2^2")
        assertValue("4", "(-2)^2")
        assertValue("-6", "-2*3")
    }

    @Test
    fun `implicit multiplication`() {
        assertValue("27", "3(4+5)")
        assertValue("6", "(1+2)(3-1)")
        assertValue("0.5", "2(0.25)")
    }

    // ---------------------------------------------------------------- percent

    @Test
    fun `percent of the left side after plus or minus`() {
        assertValue("220", "200+10%")
        assertValue("180", "200-10%")
        assertValue("1100", "1000+10%")
        assertValue("1075", "1000+7.5%")
    }

    @Test
    fun `percent is a plain hundredth everywhere else`() {
        assertValue("20", "200*10%")
        assertValue("0.5", "50%")
        assertValue("0.1", "10%")
        assertValue("2000", "200/10%")
    }

    // ---------------------------------------------------------------- functions

    @Test
    fun `trigonometry follows the angle unit`() {
        assertClose(0.5, "sin(30)")
        assertClose(0.5, "sin(0.5235987755982988)", AngleUnit.RAD)
        assertClose(0.0, "cos(90)")
        assertClose(1.0, "tan(45)")
        assertClose(30.0, "asin(0.5)")
        assertClose(45.0, "atan(1)")
        assertClose(60.0, "acos(0.5)")
    }

    @Test
    fun `logs roots and constants`() {
        assertClose(2.0, "log(100)")
        assertClose(1.0, "ln(e)")
        assertValue("4", "√16")
        assertClose(3.0, "cbrt(27)")
        assertClose(Math.PI, "π")
        assertClose(Math.E, "e")
        assertClose(6.283185307179586, "2π")
        assertValue("3", "abs(-3)")
    }

    @Test
    fun `factorial`() {
        assertValue("120", "5!")
        assertValue("1", "0!")
        assertValue("720", "3!!")
        assertFails("2.5!")
        assertFails("(-1)!")
        assertFails("171!")
    }

    @Test
    fun `square root keeps its precision`() {
        val root = value("√2")
        assertEquals(0, root.multiply(root).setScale(20, java.math.RoundingMode.HALF_UP)
            .compareTo(BigDecimal("2.00000000000000000000")))
    }

    // ---------------------------------------------------------------- refusals

    @Test
    fun `what a calculator must refuse`() {
        assertFails("1/0")
        assertFails("ln(0)")
        assertFails("log(-5)")
        assertFails("√(-4)")
        assertFails("asin(2)")
        assertFails("tan(90)")
        assertFails("2+")
        assertFails("(2+3")
        assertFails("2+3)")
        assertFails("")
        assertFails("1.2.3")
        assertFails("hello")
    }

    @Test
    fun `spaces and the multiplication sign from the keypad`() {
        assertValue("7", " 3 + 4 ")
        assertValue("12", "3×4")
        assertValue("3", "12÷4")
        assertValue("5", "8−3")
    }

    @Test
    fun `live preview stays quiet on a half-typed sum`() {
        assertTrue(Engine.isComplete("2+2"))
        assertTrue(!Engine.isComplete("2+"))
        assertTrue(!Engine.isComplete("sin("))
        assertTrue(Engine.isComplete("sin(30)"))
    }
}
