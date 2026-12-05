package dev.cloudly.launcher.search

object Calculator {

    fun evaluate(raw: String): String? {
        val input = raw.trim().replace(',', '.').replace(" ", "")
        if (input.isEmpty()) return null
        if (!input.any { it.isDigit() }) return null
        if (!input.all { it.isDigit() || it in "+-*/^().%x×÷" || it == '.' }) return null
        return runCatching {
            val parser = Parser(input.replace("x", "*").replace("×", "*").replace("÷", "/"))
            val value = parser.parseExpression()
            if (!parser.atEnd()) return null
            if (value.isNaN() || value.isInfinite()) return null
            format(value)
        }.getOrNull()
    }

    private fun format(value: Double): String {
        if (value == value.toLong().toDouble() && kotlin.math.abs(value) < 1e15) {
            return value.toLong().toString()
        }
        val rounded = String.format(java.util.Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        return rounded
    }

    private class Parser(private val text: String) {
        private var index = 0

        fun atEnd(): Boolean = index >= text.length

        fun parseExpression(): Double {
            var value = parseTerm()
            while (!atEnd() && (text[index] == '+' || text[index] == '-')) {
                val op = text[index++]
                val right = parseTerm()
                value = if (op == '+') value + right else value - right
            }
            return value
        }

        private fun parseTerm(): Double {
            var value = parsePower()
            while (!atEnd() && (text[index] == '*' || text[index] == '/' || text[index] == '%')) {
                val op = text[index++]
                val right = parsePower()
                value = when (op) {
                    '*' -> value * right
                    '/' -> value / right
                    else -> value % right
                }
            }
            return value
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            if (!atEnd() && text[index] == '^') {
                index++
                return Math.pow(base, parsePower())
            }
            return base
        }

        private fun parseUnary(): Double {
            if (!atEnd() && text[index] == '-') {
                index++
                return -parseUnary()
            }
            if (!atEnd() && text[index] == '+') {
                index++
                return parseUnary()
            }
            return parsePrimary()
        }

        private fun parsePrimary(): Double {
            if (!atEnd() && text[index] == '(') {
                index++
                val value = parseExpression()
                if (!atEnd() && text[index] == ')') index++
                return value
            }
            val start = index
            while (!atEnd() && (text[index].isDigit() || text[index] == '.')) index++
            if (start == index) throw IllegalArgumentException("Número esperado")
            return text.substring(start, index).toDouble()
        }
    }
}
