package com.cashcounter.ledger.domain.calculator.math

import com.cashcounter.ledger.core.common.CurrencyFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure, high-precision, zero-regex Recursive Descent Calculator Engine using BigDecimal.
 * Supports +, -, ×, ÷, unary minus, parentheses, and smart business percentage semantics:
 *   - "1000 + 18%"  -> 1180
 *   - "1000 - 10%"  -> 900
 *   - "1000 × 18%"  -> 180
 *   - "50%"         -> 0.5
 */
object CalculatorEngine {

    private val MC = MathContext(15, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal(100)

    sealed interface EvalResult {
        data class Value(val number: BigDecimal) : EvalResult
        data object Error : EvalResult
        data object Empty : EvalResult
    }

    fun evaluate(rawExpression: String): EvalResult {
        val cleaned = rawExpression.trim()
        if (cleaned.isEmpty()) return EvalResult.Empty
        return try {
            val parser = Parser(cleaned)
            val value = parser.parseExpression()
            if (parser.hasRemaining()) {
                EvalResult.Error
            } else {
                EvalResult.Value(value.stripTrailingZeros())
            }
        } catch (_: Exception) {
            EvalResult.Error
        }
    }

    /**
     * Formats a BigDecimal cleanly without scientific notation for practical financial numbers,
     * applying Indian or International digit grouping to the integer part.
     */
    fun formatResult(value: BigDecimal, useIndianGrouping: Boolean): String {
        val normalized = if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.setScale(8, RoundingMode.HALF_UP).stripTrailingZeros()
        }
        val plain = normalized.toPlainString()
        val isNegative = plain.startsWith('-')
        val unsigned = if (isNegative) plain.substring(1) else plain
        val dotIdx = unsigned.indexOf('.')
        val intPart = if (dotIdx >= 0) unsigned.substring(0, dotIdx) else unsigned
        val fracPart = if (dotIdx >= 0) unsigned.substring(dotIdx) else ""

        val groupedInt = intPart.toLongOrNull()?.let {
            CurrencyFormatter.formatDigits(it, useIndianGrouping)
        } ?: intPart

        return (if (isNegative) "-" else "") + groupedInt + fracPart
    }

    fun formatPlainForReuse(value: BigDecimal): String {
        val normalized = if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.setScale(8, RoundingMode.HALF_UP).stripTrailingZeros()
        }
        return normalized.toPlainString()
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun hasRemaining(): Boolean {
            skipWhitespace()
            return pos < src.length
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos] == ' ') pos++
        }

        private fun peek(): Char? {
            skipWhitespace()
            return if (pos < src.length) src[pos] else null
        }

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                val op = peek()
                if (op == '+' || op == '-' || op == '−') {
                    pos++
                    val right = parseTermWithOptionalPercent(base = left, isAdditive = true)
                    left = if (op == '+') left.add(right, MC) else left.subtract(right, MC)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                val op = peek()
                if (op == '×' || op == '*' || op == '÷' || op == '/') {
                    pos++
                    val right = parseUnary()
                    left = if (op == '×' || op == '*') {
                        left.multiply(right, MC)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Divide by zero")
                        left.divide(right, MC)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTermWithOptionalPercent(base: BigDecimal, isAdditive: Boolean): BigDecimal {
            var left = parseUnary(baseForPercent = if (isAdditive) base else null)
            while (true) {
                val op = peek()
                if (op == '×' || op == '*' || op == '÷' || op == '/') {
                    pos++
                    val right = parseUnary()
                    left = if (op == '×' || op == '*') {
                        left.multiply(right, MC)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Divide by zero")
                        left.divide(right, MC)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(baseForPercent: BigDecimal? = null): BigDecimal {
            val ch = peek()
            if (ch == '+' || ch == '-' || ch == '−') {
                pos++
                val inner = parseUnary(baseForPercent)
                return if (ch == '+') inner else inner.negate()
            }
            var value = parsePrimary()
            while (peek() == '%') {
                pos++
                value = if (baseForPercent != null) {
                    baseForPercent.multiply(value, MC).divide(HUNDRED, MC)
                } else {
                    value.divide(HUNDRED, MC)
                }
            }
            return value
        }

        private fun parsePrimary(): BigDecimal {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end")
            val ch = src[pos]
            if (ch == '(') {
                pos++
                val value = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Missing closing parenthesis")
                pos++
                return value
            }
            val start = pos
            var dotSeen = false
            while (pos < src.length) {
                val c = src[pos]
                if (c in '0'..'9') {
                    pos++
                } else if (c == '.' && !dotSeen) {
                    dotSeen = true
                    pos++
                } else if (c == ',') {
                    pos++
                } else {
                    break
                }
            }
            if (pos == start) throw IllegalArgumentException("Expected number at $pos")
            val token = src.substring(start, pos).replace(",", "")
            return BigDecimal(token, MC)
        }
    }
}
