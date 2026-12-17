package com.onionmessenger.app.disguise

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** The arithmetic of the disguise calculator: + − × ÷ and %, with the usual precedence. */
object Calculation {
    private val context = MathContext(16, RoundingMode.HALF_EVEN)
    const val PLUS = '+'
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIVIDE = '÷'
    val operators = setOf(PLUS, MINUS, TIMES, DIVIDE)

    /** The result, or null if [expression] is incomplete or divides by zero. */
    fun evaluate(expression: String): BigDecimal? = try {
        val parser = Parser(expression)
        parser.sum().takeIf { parser.done() }
    } catch (_: ArithmeticException) {
        null
    } catch (_: NumberFormatException) {
        null
    }

    /** As a calculator shows it: no exponent for ordinary sizes, no trailing zeros. */
    fun format(value: BigDecimal): String {
        val plain = value.round(context).stripTrailingZeros()
        val text = if (plain.abs() >= BigDecimal("1e15") || (plain.signum() != 0 && plain.abs() < BigDecimal("1e-9"))) {
            plain.toString()
        } else {
            plain.toPlainString()
        }
        return text.replace('-', MINUS)
    }

    private class Parser(private val text: String) {
        private var at = 0

        fun done() = at == text.length

        fun sum(): BigDecimal {
            var value = product()
            while (at < text.length && (text[at] == PLUS || text[at] == MINUS)) {
                val operator = text[at++]
                val next = product()
                value = if (operator == PLUS) value.add(next, context) else value.subtract(next, context)
            }
            return value
        }

        private fun product(): BigDecimal {
            var value = number()
            while (at < text.length && (text[at] == TIMES || text[at] == DIVIDE)) {
                val operator = text[at++]
                val next = number()
                value = if (operator == TIMES) value.multiply(next, context) else value.divide(next, context)
            }
            return value
        }

        private fun number(): BigDecimal {
            var negative = false
            if (at < text.length && text[at] == MINUS) {
                negative = true
                at++
            }
            val start = at
            while (at < text.length && (text[at].isDigit() || text[at] == '.')) at++
            if (start == at) throw NumberFormatException()
            var value = BigDecimal(text.substring(start, at))
            if (at < text.length && text[at] == '%') {
                at++
                value = value.divide(BigDecimal(100), context)
            }
            return if (negative) value.negate() else value
        }
    }
}
