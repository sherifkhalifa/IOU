package com.example.util

import java.text.DecimalFormat

object CalculatorEngine {
    private val decimalFormat = DecimalFormat("#,##0.##")

    /**
     * Evaluates arithmetic expressions consisting of numbers, parentheses (, ),
     * and +, -, *, / operators (including implicit multiplication such as 2(3+4)).
     * Returns null if expression is invalid or incomplete.
     */
    fun evaluate(expression: String): Double? {
        var clean = expression.replace(" ", "")
            .replace(",", "")
            .replace("×", "*")
            .replace("÷", "/")
            .trim()
        if (clean.isBlank()) return null

        // Trim any trailing binary operators, open parentheses, or lonely decimal points
        while (clean.isNotEmpty() && (clean.last() in "+-*/(" || clean.last() == '.')) {
            clean = clean.dropLast(1).trim()
        }
        if (clean.isBlank()) return null

        // Auto-close unmatched '(' at the end so live evaluation works while typing inside parentheses
        val openCount = clean.count { it == '(' }
        val closeCount = clean.count { it == ')' }
        if (openCount > closeCount) {
            clean += ")".repeat(openCount - closeCount)
        }

        return try {
            val result = Parser(clean).parse()
            if (result.isNaN() || result.isInfinite()) null else result
        } catch (_: Exception) {
            null
        }
    }

    private class Parser(private val expr: String) {
        private var pos = 0

        fun parse(): Double {
            val value = parseAddSub()
            if (pos != expr.length) {
                throw IllegalArgumentException("Unexpected character '${expr[pos]}' at index $pos")
            }
            return value
        }

        private fun parseAddSub(): Double {
            var left = parseMulDiv()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '+' -> {
                        pos++
                        left += parseMulDiv()
                    }
                    '-' -> {
                        pos++
                        left -= parseMulDiv()
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseMulDiv(): Double {
            var left = parseFactor()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '*' -> {
                        pos++
                        left *= parseFactor()
                    }
                    '/' -> {
                        pos++
                        val right = parseFactor()
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    '(' -> {
                        // Implicit multiplication: e.g. 2(3+4) or (1+2)(3+4)
                        left *= parseFactor()
                    }
                    else -> {
                        // Implicit multiplication after closing paren followed by number: e.g. (2+3)4
                        if (pos > 0 && expr[pos - 1] == ')' && (expr[pos].isDigit() || expr[pos] == '.')) {
                            left *= parseFactor()
                        } else {
                            break
                        }
                    }
                }
            }
            return left
        }

        private fun parseFactor(): Double {
            if (pos >= expr.length) {
                throw IllegalArgumentException("Unexpected end of expression")
            }
            return when (val c = expr[pos]) {
                '+' -> {
                    pos++
                    parseFactor()
                }
                '-' -> {
                    pos++
                    -parseFactor()
                }
                '(' -> {
                    pos++
                    val value = parseAddSub()
                    if (pos >= expr.length || expr[pos] != ')') {
                        throw IllegalArgumentException("Missing closing parenthesis")
                    }
                    pos++
                    value
                }
                else -> {
                    if (!c.isDigit() && c != '.') {
                        throw IllegalArgumentException("Unexpected character '$c'")
                    }
                    val start = pos
                    var hasDot = false
                    while (pos < expr.length) {
                        val ch = expr[pos]
                        if (ch.isDigit()) {
                            pos++
                        } else if (ch == '.' && !hasDot) {
                            hasDot = true
                            pos++
                        } else {
                            break
                        }
                    }
                    val numStr = expr.substring(start, pos)
                    numStr.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid number '$numStr'")
                }
            }
        }
    }

    fun formatResult(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value)
        }
    }
}
