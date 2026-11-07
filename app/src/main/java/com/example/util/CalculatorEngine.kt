package com.example.util

import java.text.DecimalFormat

object CalculatorEngine {
    private val decimalFormat = DecimalFormat("#,##0.##")

    /**
     * Evaluates simple arithmetic expressions consisting of numbers and +, -, *, / operators.
     * Returns null if expression is invalid or incomplete.
     */
    fun evaluate(expression: String): Double? {
        var clean = expression.replace(" ", "")
            .replace("×", "*")
            .replace("÷", "/")
            .trim()
        if (clean.isBlank()) return null

        // Trim any trailing operators or lonely decimal points
        while (clean.isNotEmpty() && (clean.last() in "+-*/" || clean.last() == '.')) {
            clean = clean.dropLast(1).trim()
        }
        if (clean.isBlank()) return null

        return try {
            parseExpression(clean)
        } catch (_: Exception) {
            clean.toDoubleOrNull()
        }
    }

    private fun parseExpression(expr: String): Double {
        // Tokenize into numbers and operators
        val tokens = mutableListOf<String>()
        var currentNum = StringBuilder()

        for (i in expr.indices) {
            val c = expr[i]
            if (c in "+-*/") {
                if (currentNum.isNotEmpty()) {
                    tokens.add(currentNum.toString())
                    currentNum = StringBuilder()
                } else if (c == '-' && (tokens.isEmpty() || tokens.last() in "+-*/")) {
                    // Unary minus
                    currentNum.append(c)
                    continue
                }
                tokens.add(c.toString())
            } else if (c.isDigit() || c == '.') {
                currentNum.append(c)
            }
        }
        if (currentNum.isNotEmpty()) {
            tokens.add(currentNum.toString())
        }

        if (tokens.isEmpty()) throw IllegalArgumentException("Empty tokens")

        // First pass: multiplication and division
        val pass1 = mutableListOf<String>()
        var idx = 0
        while (idx < tokens.size) {
            val token = tokens[idx]
            if (token == "*" || token == "/") {
                val prevVal = pass1.removeAt(pass1.size - 1).toDouble()
                val nextVal = tokens[++idx].toDouble()
                val res = if (token == "*") prevVal * nextVal else {
                    if (nextVal == 0.0) throw ArithmeticException("Division by zero")
                    prevVal / nextVal
                }
                pass1.add(res.toString())
            } else {
                pass1.add(token)
            }
            idx++
        }

        // Second pass: addition and subtraction
        var result = pass1[0].toDouble()
        var j = 1
        while (j < pass1.size) {
            val op = pass1[j]
            val nextVal = pass1[j + 1].toDouble()
            if (op == "+") {
                result += nextVal
            } else if (op == "-") {
                result -= nextVal
            }
            j += 2
        }

        return result
    }

    fun formatResult(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value)
        }
    }
}
