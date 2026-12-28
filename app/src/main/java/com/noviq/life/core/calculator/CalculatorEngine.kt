package com.noviq.life.core.calculator

/**
 * Small offline arithmetic parser. Supports +, -, *, /, parentheses and decimal numbers.
 * It intentionally does not use eval or execute user-provided code.
 */
class CalculatorEngine {
    fun calculate(raw: String): Result<Double> = runCatching {
        val expression = raw.trim()
            .removePrefix("calculate").removePrefix("calc").trim()
            .replace("×", "*").replace("÷", "/")
        require(expression.isNotBlank()) { "Enter an arithmetic expression." }
        val parser = Parser(expression)
        val value = parser.parseExpression()
        require(parser.atEnd()) { "Unsupported character or incomplete expression." }
        require(value.isFinite()) { "Result is not a finite number." }
        value
    }

    private class Parser(private val input: String) {
        private var position = 0
        fun atEnd(): Boolean { skipSpaces(); return position == input.length }

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                skipSpaces()
                value = when {
                    take('+') -> value + parseTerm()
                    take('-') -> value - parseTerm()
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                skipSpaces()
                value = when {
                    take('*') -> value * parseFactor()
                    take('/') -> {
                        val divisor = parseFactor()
                        require(divisor != 0.0) { "Cannot divide by zero." }
                        value / divisor
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            skipSpaces()
            if (take('+')) return parseFactor()
            if (take('-')) return -parseFactor()
            if (take('(')) {
                val value = parseExpression()
                skipSpaces()
                require(take(')')) { "Missing closing parenthesis." }
                return value
            }
            val start = position
            var dots = 0
            while (position < input.length && (input[position].isDigit() || input[position] == '.')) {
                if (input[position] == '.') dots++
                position++
            }
            require(position > start && dots <= 1) { "Expected a number." }
            return input.substring(start, position).toDouble()
        }

        private fun take(char: Char): Boolean {
            if (position < input.length && input[position] == char) {
                position++
                return true
            }
            return false
        }
        private fun skipSpaces() { while (position < input.length && input[position].isWhitespace()) position++ }
    }
}
