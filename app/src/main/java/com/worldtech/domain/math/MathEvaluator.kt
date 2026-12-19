package com.worldtech.domain.math

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleUnit {
    DEG,
    RAD
}

object MathEvaluator {

    private sealed interface Token {
        data class NumberToken(val value: Double) : Token
        data class IdentToken(val name: String) : Token
        data class OpToken(val symbol: Char) : Token
    }

    private val numberRegex = Regex("^(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?")
    private val identRegex = Regex("^[a-zA-Z]+")
    private val whitespaceRegex = Regex("^\\s+")

    fun evaluate(
        expression: String,
        answer: Double = 0.0,
        angleUnit: AngleUnit = AngleUnit.DEG
    ): Double {
        val tokens = tokenize(expression)
        if (tokens.isEmpty()) return 0.0

        val parser = Parser(tokens, answer, angleUnit)
        val result = parser.parse()
        if (!result.isFinite()) {
            throw IllegalArgumentException("Result is out of range.")
        }
        return result
    }

    fun formatResult(
        value: Double,
        maxDecimals: Int = 12,
        useGrouping: Boolean = false
    ): String {
        if (!value.isFinite()) {
            throw IllegalArgumentException("Result is not finite.")
        }
        val clean = if (value == 0.0) 0.0 else value
        val clampedDecimals = maxDecimals.coerceIn(1, 12)
        val bd = if (clampedDecimals == 12) {
            BigDecimal.valueOf(clean)
                .round(java.math.MathContext(12, java.math.RoundingMode.HALF_UP))
        } else {
            BigDecimal.valueOf(clean)
                .setScale(clampedDecimals, java.math.RoundingMode.HALF_UP)
        }
        val rawPlain = if (clean != 0.0 && (abs(clean) >= 1e12 || abs(clean) < 1e-7)) {
            BigDecimal.valueOf(clean)
                .round(java.math.MathContext(clampedDecimals.coerceAtLeast(4), java.math.RoundingMode.HALF_UP))
                .toString()
        } else {
            bd.stripTrailingZeros().toPlainString()
        }
        val normalized = if (rawPlain == "-0") "0" else rawPlain
        if (!useGrouping || 'E' in normalized || 'e' in normalized) {
            return normalized
        }
        val dotIdx = normalized.indexOf('.')
        val intPart = if (dotIdx >= 0) normalized.substring(0, dotIdx) else normalized
        val fracPart = if (dotIdx >= 0) normalized.substring(dotIdx) else ""
        val sign = if (intPart.startsWith("-")) "-" else ""
        val digits = intPart.removePrefix("-")
        if (digits.length <= 3) return normalized
        val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
        return "$sign$grouped$fracPart"
    }

    private fun tokenize(input: String): List<Token> {
        val normalized = input
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√", "sqrt")

        val raw = mutableListOf<Token>()
        var i = 0
        while (i < normalized.length) {
            val rest = normalized.substring(i)
            val wsMatch = whitespaceRegex.find(rest)
            if (wsMatch != null) {
                i += wsMatch.value.length
                continue
            }

            val numMatch = numberRegex.find(rest)
            if (numMatch != null) {
                val parsed = numMatch.value.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid number: ${numMatch.value}")
                raw.add(Token.NumberToken(parsed))
                i += numMatch.value.length
                continue
            }

            val idMatch = identRegex.find(rest)
            if (idMatch != null) {
                raw.add(Token.IdentToken(idMatch.value.lowercase()))
                i += idMatch.value.length
                continue
            }

            val ch = normalized[i]
            if (ch in "+-*/%^!()") {
                raw.add(Token.OpToken(ch))
                i++
                continue
            }

            throw IllegalArgumentException("Unexpected character: $ch")
        }

        // Insert implicit multiplication tokens matching WorldtechMath
        val out = mutableListOf<Token>()
        for (token in raw) {
            val prev = out.lastOrNull()
            if (isImplicitLeft(prev) && isImplicitRight(token)) {
                out.add(Token.OpToken('*'))
            }
            out.add(token)
        }
        return out
    }

    private fun isImplicitLeft(t: Token?): Boolean = when (t) {
        is Token.NumberToken -> true
        is Token.OpToken -> t.symbol == ')' || t.symbol == '!'
        is Token.IdentToken -> t.name in setOf("pi", "e", "ans")
        null -> false
    }

    private fun isImplicitRight(t: Token): Boolean = when (t) {
        is Token.NumberToken -> true
        is Token.IdentToken -> true
        is Token.OpToken -> t.symbol == '('
    }

    private class Parser(
        private val tokens: List<Token>,
        private val answer: Double,
        private val angleUnit: AngleUnit
    ) {
        private var pos = 0

        fun parse(): Double {
            val value = parseAdd()
            if (pos != tokens.size) {
                throw IllegalArgumentException("Check brackets and operators.")
            }
            return value
        }

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun takeOp(ch: Char): Boolean {
            val t = peek() as? Token.OpToken ?: return false
            if (t.symbol == ch) {
                pos++
                return true
            }
            return false
        }

        private fun needOp(ch: Char) {
            if (!takeOp(ch)) {
                throw IllegalArgumentException("Expected '$ch'.")
            }
        }

        private fun toRadians(value: Double): Double =
            if (angleUnit == AngleUnit.DEG) value * PI / 180.0 else value

        private fun evalFunc(name: String, arg: Double): Double = when (name) {
            "sin" -> sin(toRadians(arg))
            "cos" -> cos(toRadians(arg))
            "tan" -> {
                val rad = toRadians(arg)
                if (abs(cos(rad)) < 1e-12) {
                    throw IllegalArgumentException("Tangent undefined at this angle.")
                }
                tan(rad)
            }
            "sqrt" -> {
                if (arg < 0.0) throw IllegalArgumentException("Square root of negative number.")
                sqrt(arg)
            }
            "log" -> {
                if (arg <= 0.0) throw IllegalArgumentException("Log needs a positive number.")
                log10(arg)
            }
            "ln" -> {
                if (arg <= 0.0) throw IllegalArgumentException("ln needs a positive number.")
                ln(arg)
            }
            "abs" -> abs(arg)
            else -> throw IllegalArgumentException("Unknown function: $name")
        }

        private fun parsePrimary(): Double {
            if (takeOp('+')) return parsePrimary()
            if (takeOp('-')) return -parsePrimary()
            if (takeOp('(')) {
                val v = parseAdd()
                needOp(')')
                return v
            }

            val t = peek() ?: throw IllegalArgumentException("Incomplete expression.")
            if (t is Token.NumberToken) {
                pos++
                return t.value
            }
            if (t is Token.IdentToken) {
                pos++
                return when (t.name) {
                    "pi" -> PI
                    "e" -> Math.E
                    "ans" -> answer
                    "sin", "cos", "tan", "sqrt", "log", "ln", "abs" -> {
                        needOp('(')
                        val arg = parseAdd()
                        needOp(')')
                        evalFunc(t.name, arg)
                    }
                    else -> throw IllegalArgumentException("Unknown function '${t.name}'.")
                }
            }
            throw IllegalArgumentException("Expected a number.")
        }

        private fun parsePostfix(): Double {
            var v = parsePrimary()
            while (takeOp('!')) {
                if (v < 0.0 || v > 170.0 || v % 1.0 != 0.0) {
                    throw IllegalArgumentException("Factorial requires an integer from 0 to 170.")
                }
                var fact = 1.0
                val n = v.toInt()
                for (j in 2..n) {
                    fact *= j
                }
                v = fact
            }
            return v
        }

        private fun parsePower(): Double {
            var v = parsePostfix()
            if (takeOp('^')) {
                v = v.pow(parseUnary())
            }
            return v
        }

        private fun parseUnary(): Double {
            if (takeOp('+')) return parseUnary()
            if (takeOp('-')) return -parseUnary()
            return parsePower()
        }

        private fun parseMul(): Double {
            var v = parseUnary()
            while (true) {
                when {
                    takeOp('*') -> v *= parseUnary()
                    takeOp('/') -> {
                        val d = parseUnary()
                        if (d == 0.0) throw IllegalArgumentException("Cannot divide by zero.")
                        v /= d
                    }
                    takeOp('%') -> {
                        val d = parseUnary()
                        if (d == 0.0) throw IllegalArgumentException("Cannot divide by zero.")
                        v %= d
                    }
                    else -> return v
                }
            }
        }

        private fun parseAdd(): Double {
            var v = parseMul()
            while (true) {
                when {
                    takeOp('+') -> v += parseMul()
                    takeOp('-') -> v -= parseMul()
                    else -> return v
                }
            }
        }
    }
}
