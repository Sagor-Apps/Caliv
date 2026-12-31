package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

enum class AngleUnit(val label: String) {
    DEG("DEG"),
    RAD("RAD"),
    GRAD("GRAD")
}

sealed interface ScientificEvalResult {
    data class Success(val value: Double, val formatted: String) : ScientificEvalResult
    data class Error(val messageKey: ScientificError) : ScientificEvalResult
}

enum class ScientificError {
    SYNTAX_ERROR,
    DIVISION_BY_ZERO,
    DOMAIN_ERROR,
    OVERFLOW
}

/**
 * Custom, safe recursive-descent mathematical expression parser & evaluator.
 * Supports operator precedence, parentheses, implicit multiplication (e.g., 2π, 3(4+5), 2sin(30)),
 * DEG/RAD/GRAD angle modes, unary signs, factorial (!), powers (^), scientific E-notation, and Ans.
 * Zero reflection or script engines used.
 */
class ScientificExpressionEngine {

    private sealed interface Token {
        data class Number(val value: Double) : Token
        data class Constant(val name: String, val value: Double) : Token
        data class Function(val name: String) : Token
        data class Operator(val symbol: Char) : Token
        data object LeftParen : Token
        data object RightParen : Token
        data object Factorial : Token
        data object Percent : Token
    }

    fun evaluate(
        expression: String,
        angleUnit: AngleUnit,
        ans: Double = 0.0,
        precision: Int = 8
    ): ScientificEvalResult {
        if (expression.isBlank()) return ScientificEvalResult.Error(ScientificError.SYNTAX_ERROR)
        return try {
            val tokens = tokenize(expression, ans)
            if (tokens.isEmpty()) return ScientificEvalResult.Error(ScientificError.SYNTAX_ERROR)
            val expanded = insertImplicitMultiplication(tokens)
            val parser = Parser(expanded, angleUnit)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return ScientificEvalResult.Error(ScientificError.SYNTAX_ERROR)
            }
            if (result.isNaN()) return ScientificEvalResult.Error(ScientificError.DOMAIN_ERROR)
            if (result.isInfinite()) return ScientificEvalResult.Error(ScientificError.OVERFLOW)
            val cleaned = if (abs(result) < 1e-13) 0.0 else result
            ScientificEvalResult.Success(cleaned, DigitFormatter.formatDouble(cleaned, precision))
        } catch (e: EvalException) {
            ScientificEvalResult.Error(e.error)
        } catch (_: Exception) {
            ScientificEvalResult.Error(ScientificError.SYNTAX_ERROR)
        }
    }

    private class EvalException(val error: ScientificError) : RuntimeException()

    private fun tokenize(raw: String, ans: Double): List<Token> {
        val input = DigitFormatter.fromBanglaDigits(raw)
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√", "sqrt")
            .replace("∛", "cbrt")
            .replace(" ", "")

        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var hasDot = ch == '.'
                    i++
                    while (i < input.length) {
                        val c = input[i]
                        if (c.isDigit()) {
                            i++
                        } else if (c == '.' && !hasDot) {
                            hasDot = true
                            i++
                        } else if ((c == 'E' || c == 'e') && i + 1 < input.length &&
                            (input[i + 1].isDigit() || ((input[i + 1] == '+' || input[i + 1] == '-') && i + 2 < input.length && input[i + 2].isDigit()))
                        ) {
                            i++
                            if (input[i] == '+' || input[i] == '-') i++
                            while (i < input.length && input[i].isDigit()) i++
                            break
                        } else {
                            break
                        }
                    }
                    val numStr = input.substring(start, i)
                    val value = numStr.toDoubleOrNull() ?: throw EvalException(ScientificError.SYNTAX_ERROR)
                    tokens.add(Token.Number(value))
                }
                ch.isLetter() -> {
                    val start = i
                    while (i < input.length && (input[i].isLetter() || input[i].isDigit())) {
                        // Split constants like "pi" or "e" if followed by another letter like "ep" or "pisin"
                        val sub = input.substring(start, i + 1)
                        if (sub == "pi" || sub == "Ans") {
                            i++
                            break
                        }
                        if (sub == "e" && (i + 1 >= input.length || !input[i + 1].isLetter())) {
                            i++
                            break
                        }
                        if (sub in knownFunctions) {
                            // Check if longer function matches (e.g. "sin" vs "sinh", "asin" vs "asinh")
                            val nextChar = input.getOrNull(i + 1)
                            if (nextChar == 'h' && "${sub}h" in knownFunctions) {
                                i += 2
                                break
                            }
                            i++
                            break
                        }
                        i++
                    }
                    val ident = input.substring(start, i)
                    when (ident) {
                        "pi" -> tokens.add(Token.Constant("pi", PI))
                        "e" -> tokens.add(Token.Constant("e", kotlin.math.E))
                        "Ans" -> tokens.add(Token.Constant("Ans", ans))
                        in knownFunctions -> tokens.add(Token.Function(ident))
                        else -> throw EvalException(ScientificError.SYNTAX_ERROR)
                    }
                }
                ch == '(' -> {
                    tokens.add(Token.LeftParen)
                    i++
                }
                ch == ')' -> {
                    tokens.add(Token.RightParen)
                    i++
                }
                ch == '!' -> {
                    tokens.add(Token.Factorial)
                    i++
                }
                ch == '%' -> {
                    tokens.add(Token.Percent)
                    i++
                }
                ch in charArrayOf('+', '-', '*', '/', '^') -> {
                    tokens.add(Token.Operator(ch))
                    i++
                }
                else -> throw EvalException(ScientificError.SYNTAX_ERROR)
            }
        }
        return tokens
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        if (tokens.isEmpty()) return tokens
        val out = mutableListOf<Token>()
        for (i in tokens.indices) {
            val cur = tokens[i]
            if (i > 0) {
                val prev = tokens[i - 1]
                val prevEndsValue = prev is Token.Number ||
                    prev is Token.Constant ||
                    prev is Token.RightParen ||
                    prev is Token.Factorial ||
                    prev is Token.Percent
                val curStartsValue = cur is Token.Number ||
                    cur is Token.Constant ||
                    cur is Token.Function ||
                    cur is Token.LeftParen
                if (prevEndsValue && curStartsValue) {
                    out.add(Token.Operator('*'))
                }
            }
            out.add(cur)
        }
        return out
    }

    private inner class Parser(
        private val tokens: List<Token>,
        private val angleUnit: AngleUnit
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                val next = peek()
                if (next is Token.Operator && (next.symbol == '+' || next.symbol == '-')) {
                    consume()
                    val right = parseTerm()
                    left = if (next.symbol == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parseUnary()
            while (true) {
                val next = peek()
                if (next is Token.Operator && (next.symbol == '*' || next.symbol == '/')) {
                    consume()
                    val right = parseUnary()
                    if (next.symbol == '/') {
                        if (right == 0.0) throw EvalException(ScientificError.DIVISION_BY_ZERO)
                        left /= right
                    } else {
                        left *= right
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            val next = peek()
            if (next is Token.Operator && (next.symbol == '+' || next.symbol == '-')) {
                consume()
                val v = parseUnary()
                return if (next.symbol == '-') -v else v
            }
            return parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            val next = peek()
            return if (next is Token.Operator && next.symbol == '^') {
                consume()
                val exponent = parseUnary() // right-associative, supports 2^-3
                val res = base.pow(exponent)
                if (res.isNaN()) throw EvalException(ScientificError.DOMAIN_ERROR)
                if (res.isInfinite()) throw EvalException(ScientificError.OVERFLOW)
                res
            } else {
                base
            }
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                when (peek()) {
                    is Token.Factorial -> {
                        consume()
                        value = factorial(value)
                    }
                    is Token.Percent -> {
                        consume()
                        value /= 100.0
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            val tok = peek() ?: throw EvalException(ScientificError.SYNTAX_ERROR)
            return when (tok) {
                is Token.Number -> {
                    consume()
                    tok.value
                }
                is Token.Constant -> {
                    consume()
                    tok.value
                }
                is Token.LeftParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() !is Token.RightParen) {
                        throw EvalException(ScientificError.SYNTAX_ERROR)
                    }
                    consume()
                    inner
                }
                is Token.Function -> {
                    consume()
                    val arg = if (peek() is Token.LeftParen) {
                        consume()
                        val inner = parseExpression()
                        if (peek() !is Token.RightParen) {
                            throw EvalException(ScientificError.SYNTAX_ERROR)
                        }
                        consume()
                        inner
                    } else {
                        parseUnary()
                    }
                    evalFunction(tok.name, arg)
                }
                else -> throw EvalException(ScientificError.SYNTAX_ERROR)
            }
        }

        private fun toRadians(angle: Double): Double = when (angleUnit) {
            AngleUnit.DEG -> Math.toRadians(angle)
            AngleUnit.RAD -> angle
            AngleUnit.GRAD -> angle * (PI / 200.0)
        }

        private fun fromRadians(radians: Double): Double = when (angleUnit) {
            AngleUnit.DEG -> Math.toDegrees(radians)
            AngleUnit.RAD -> radians
            AngleUnit.GRAD -> radians * (200.0 / PI)
        }

        private fun evalFunction(name: String, arg: Double): Double {
            return when (name) {
                "sin" -> sin(toRadians(arg))
                "cos" -> cos(toRadians(arg))
                "tan" -> {
                    val rad = toRadians(arg)
                    val c = cos(rad)
                    if (abs(c) < 1e-15) throw EvalException(ScientificError.DOMAIN_ERROR)
                    tan(rad)
                }
                "asin" -> {
                    if (arg < -1.0 || arg > 1.0) throw EvalException(ScientificError.DOMAIN_ERROR)
                    fromRadians(asin(arg))
                }
                "acos" -> {
                    if (arg < -1.0 || arg > 1.0) throw EvalException(ScientificError.DOMAIN_ERROR)
                    fromRadians(acos(arg))
                }
                "atan" -> fromRadians(atan(arg))
                "sinh" -> sinh(arg)
                "cosh" -> cosh(arg)
                "tanh" -> tanh(arg)
                "log" -> {
                    if (arg <= 0.0) throw EvalException(ScientificError.DOMAIN_ERROR)
                    log10(arg)
                }
                "ln" -> {
                    if (arg <= 0.0) throw EvalException(ScientificError.DOMAIN_ERROR)
                    ln(arg)
                }
                "sqrt" -> {
                    if (arg < 0.0) throw EvalException(ScientificError.DOMAIN_ERROR)
                    sqrt(arg)
                }
                "cbrt" -> cbrt(arg)
                "abs" -> abs(arg)
                "exp" -> {
                    val r = exp(arg)
                    if (r.isInfinite()) throw EvalException(ScientificError.OVERFLOW)
                    r
                }
                "tenPow" -> {
                    val r = 10.0.pow(arg)
                    if (r.isInfinite()) throw EvalException(ScientificError.OVERFLOW)
                    r
                }
                "inv" -> {
                    if (arg == 0.0) throw EvalException(ScientificError.DIVISION_BY_ZERO)
                    1.0 / arg
                }
                else -> throw EvalException(ScientificError.SYNTAX_ERROR)
            }
        }

        private fun factorial(x: Double): Double {
            if (x < 0.0 || x != kotlin.math.floor(x)) {
                throw EvalException(ScientificError.DOMAIN_ERROR)
            }
            if (x > 170.0) {
                throw EvalException(ScientificError.OVERFLOW)
            }
            var result = 1.0
            val n = x.toInt()
            for (k in 2..n) {
                result *= k
            }
            return result
        }
    }

    companion object {
        private val knownFunctions = setOf(
            "sin", "cos", "tan",
            "asin", "acos", "atan",
            "sinh", "cosh", "tanh",
            "log", "ln", "sqrt", "cbrt",
            "abs", "exp", "tenPow", "inv"
        )
    }
}
