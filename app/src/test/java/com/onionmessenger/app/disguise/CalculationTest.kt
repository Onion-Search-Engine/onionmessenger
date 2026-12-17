package com.onionmessenger.app.disguise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculationTest {
    private fun result(expression: String) = Calculation.evaluate(expression)?.let(Calculation::format)

    @Test
    fun `arithmetic follows the usual precedence`() {
        assertEquals("7", result("1+2×3"))
        assertEquals("2.5", result("10÷4"))
        assertEquals("−3", result("2−5"))
        assertEquals("0.333333333333333", result("1÷3").let { it!!.take(17) })
        assertEquals("50", result("200×25%"))
        assertEquals("−6", result("−2×3"))
        assertEquals("123456", result("123456"))
    }

    @Test
    fun `incomplete input and division by zero give nothing`() {
        assertNull(result("1+"))
        assertNull(result("×2"))
        assertNull(result("1÷0"))
        assertNull(result(""))
        assertNull(result("1..2"))
    }
}
