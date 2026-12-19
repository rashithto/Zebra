package com.example.services

import kotlin.math.abs

/** Safe recursive-descent math evaluator for the App Drawer live calculator search bar. */
object MathEvaluator {
    fun tryEvaluate(raw: String): String? {
        val expr = raw.replace(" ", "").replace("×", "*").replace("÷", "/")
        if (expr.length < 3 || expr.length > 128 || !expr.any { it in "+-*/" }) return null
        if (!expr.all { it.isDigit() || it in "+-*/.()" }) return null
        return runCatching {
            val parser = Parser(expr)
            val value = parser.parseExpression()
            if (!parser.isAtEnd() || value.isNaN() || value.isInfinite()) return null
            if (abs(value - value.toLong()) < 1e-9 && abs(value) < 1e14) {
                value.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
            }
        }.getOrNull()
    }

    private class Parser(private val s: String) {
        private var pos = 0
        private var depth = 0

        fun isAtEnd(): Boolean = pos >= s.length

        private fun peek(): Char? = if (pos < s.length) s[pos] else null

        fun parseExpression(): Double {
            if (++depth > 48) error("depth")
            return try {
                var x = parseTerm()
                while (true) {
                    when (peek()) {
                        '+' -> { pos++; x += parseTerm() }
                        '-' -> { pos++; x -= parseTerm() }
                        else -> break
                    }
                }
                x
            } finally {
                depth--
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) error("div0")
                        x /= d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (++depth > 48) error("depth")
            return try {
                when (peek()) {
                    '+' -> { pos++; parseFactor() }
                    '-' -> { pos++; -parseFactor() }
                    '(' -> {
                        pos++
                        val v = parseExpression()
                        if (peek() != ')') error("unclosed")
                        pos++
                        v
                    }
                    else -> parseNumber()
                }
            } finally {
                depth--
            }
        }

        private fun parseNumber(): Double {
            val start = pos
            while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
            if (start == pos) error("num")
            return s.substring(start, pos).toDouble()
        }
    }
}
