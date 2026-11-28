package app.glassline.core.data

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object MathEvaluator {

    fun evaluateFormatted(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        // Require at least one operator or function call so plain numbers don't trigger calculator cards
        val hasMathCue = trimmed.any { it in charArrayOf('+', '-', '*', '/', '%', '^', '(', ')') } ||
            trimmed.contains("sqrt", ignoreCase = true) ||
            trimmed.contains("sin", ignoreCase = true) ||
            trimmed.contains("cos", ignoreCase = true) ||
            trimmed.contains("tan", ignoreCase = true) ||
            trimmed.contains("log", ignoreCase = true) ||
            trimmed.contains("ln", ignoreCase = true)
        if (!hasMathCue) return null

        val value = evaluate(trimmed) ?: return null
        if (value.isNaN() || value.isInfinite()) return null

        return formatDouble(value)
    }

    fun evaluate(input: String): Double? = runCatching {
        val tokens = tokenize(input)
        if (tokens.isEmpty()) return null
        val parser = Parser(tokens)
        val result = parser.parseExpression()
        if (!parser.isAtEnd()) return null
        result
    }.getOrNull()

    private fun formatDouble(value: Double): String {
        val roundedLong = value.toLong()
        if (abs(value - roundedLong.toDouble()) < 1e-10 && abs(value) < 1e15) {
            return roundedLong.toString()
        }
        return BigDecimal.valueOf(value)
            .setScale(8, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    private sealed interface Token {
        data class Number(val value: Double) : Token
        data class Ident(val name: String) : Token
        data class Op(val symbol: Char) : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun tokenize(input: String): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        val normalized = input.replace('×', '*').replace('÷', '/').replace('−', '-')
        while (i < normalized.length) {
            val ch = normalized[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var dotCount = 0
                    while (i < normalized.length && (normalized[i].isDigit() || normalized[i] == '.')) {
                        if (normalized[i] == '.') dotCount++
                        require(dotCount <= 1)
                        i++
                    }
                    out += Token.Number(normalized.substring(start, i).toDouble())
                }
                ch.isLetter() -> {
                    val start = i
                    while (i < normalized.length && normalized[i].isLetter()) i++
                    out += Token.Ident(normalized.substring(start, i).lowercase())
                }
                ch == '(' -> {
                    out += Token.LParen
                    i++
                }
                ch == ')' -> {
                    out += Token.RParen
                    i++
                }
                ch in charArrayOf('+', '-', '*', '/', '%', '^') -> {
                    out += Token.Op(ch)
                    i++
                }
                else -> throw IllegalArgumentException("Unexpected character: $ch")
            }
        }
        return out
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        fun parseExpression(): Double {
            var left = parseTerm()
            while (!isAtEnd()) {
                val tok = tokens[pos]
                if (tok is Token.Op && (tok.symbol == '+' || tok.symbol == '-')) {
                    pos++
                    val right = parseTerm()
                    left = if (tok.symbol == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (!isAtEnd()) {
                val tok = tokens[pos]
                if (tok is Token.Op && (tok.symbol == '*' || tok.symbol == '/' || tok.symbol == '%')) {
                    pos++
                    val right = parsePower()
                    left = when (tok.symbol) {
                        '*' -> left * right
                        '/' -> {
                            require(right != 0.0)
                            left / right
                        }
                        else -> {
                            require(right != 0.0)
                            left % right
                        }
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            if (!isAtEnd()) {
                val tok = tokens[pos]
                if (tok is Token.Op && tok.symbol == '^') {
                    pos++
                    val exp = parsePower()
                    return base.pow(exp)
                }
            }
            return base
        }

        private fun parseUnary(): Double {
            if (!isAtEnd()) {
                val tok = tokens[pos]
                if (tok is Token.Op && (tok.symbol == '+' || tok.symbol == '-')) {
                    pos++
                    val inner = parseUnary()
                    return if (tok.symbol == '-') -inner else inner
                }
            }
            return parsePrimary()
        }

        private fun parsePrimary(): Double {
            require(!isAtEnd())
            return when (val tok = tokens[pos++]) {
                is Token.Number -> tok.value
                is Token.LParen -> {
                    val inner = parseExpression()
                    require(!isAtEnd() && tokens[pos] is Token.RParen)
                    pos++
                    inner
                }
                is Token.Ident -> {
                    if (!isAtEnd() && tokens[pos] is Token.LParen) {
                        pos++
                        val arg = parseExpression()
                        require(!isAtEnd() && tokens[pos] is Token.RParen)
                        pos++
                        when (tok.name) {
                            "sqrt" -> sqrt(arg)
                            "abs" -> abs(arg)
                            "sin" -> sin(arg)
                            "cos" -> cos(arg)
                            "tan" -> tan(arg)
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            else -> throw IllegalArgumentException("Unknown function ${tok.name}")
                        }
                    } else {
                        when (tok.name) {
                            "pi" -> PI
                            "e" -> E
                            else -> throw IllegalArgumentException("Unknown constant ${tok.name}")
                        }
                    }
                }
                else -> throw IllegalArgumentException("Unexpected token $tok")
            }
        }
    }
}
