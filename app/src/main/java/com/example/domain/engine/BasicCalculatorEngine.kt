package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class BasicOperator(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷")
}

sealed interface BasicEvalResult {
    data class Success(val value: BigDecimal, val formatted: String) : BasicEvalResult
    data class Error(val reason: BasicErrorReason) : BasicEvalResult
}

enum class BasicErrorReason {
    DIVISION_BY_ZERO,
    INVALID_EXPRESSION,
    OVERFLOW
}

data class BasicCalcState(
    val tokens: List<String> = listOf("0"),
    val expressionDisplay: String = "",
    val resultDisplay: String = "0",
    val livePreview: String = "",
    val isResultShown: Boolean = false,
    val error: BasicErrorReason? = null,
    val lastOperator: BasicOperator? = null,
    val lastOperand: BigDecimal? = null,
    val memoryValue: BigDecimal? = null
) {
    val hasMemory: Boolean get() = memoryValue != null
}

/**
 * Pure Kotlin BigDecimal calculator engine.
 * Guarantees exact decimal arithmetic (e.g. 0.1 + 0.2 == 0.3),
 * proper operator precedence, percent semantics, chained & repeated "=" operations.
 */
class BasicCalculatorEngine {

    private val mathContext = MathContext(34, RoundingMode.HALF_UP)

    fun inputDigit(state: BasicCalcState, digit: Char, precision: Int): BasicCalcState {
        if (digit !in '0'..'9') return state
        val base = if (state.isResultShown || state.error != null) {
            BasicCalcState(tokens = listOf(digit.toString()), memoryValue = state.memoryValue)
        } else {
            val mutable = state.tokens.toMutableList()
            val last = mutable.lastOrNull()
            if (last == null || isOperatorToken(last)) {
                mutable.add(digit.toString())
            } else if (last == "0") {
                mutable[mutable.lastIndex] = digit.toString()
            } else if (last == "-0") {
                mutable[mutable.lastIndex] = "-$digit"
            } else if (last.removePrefix("-").replace(".", "").length < 18) {
                mutable[mutable.lastIndex] = last + digit
            }
            state.copy(tokens = mutable, isResultShown = false, error = null)
        }
        return recomputeDisplay(base, precision)
    }

    fun inputDecimal(state: BasicCalcState, precision: Int): BasicCalcState {
        val base = if (state.isResultShown || state.error != null) {
            BasicCalcState(tokens = listOf("0."), memoryValue = state.memoryValue)
        } else {
            val mutable = state.tokens.toMutableList()
            val last = mutable.lastOrNull()
            if (last == null || isOperatorToken(last)) {
                mutable.add("0.")
            } else if (!last.contains('.')) {
                mutable[mutable.lastIndex] = "$last."
            }
            state.copy(tokens = mutable, isResultShown = false, error = null)
        }
        return recomputeDisplay(base, precision)
    }

    fun inputOperator(state: BasicCalcState, op: BasicOperator, precision: Int): BasicCalcState {
        if (state.error != null) return state
        val mutable = if (state.isResultShown) {
            // Continue chaining from evaluated result using full-precision token
            val parsed = state.tokens.firstOrNull()?.toBigDecimalOrNull()
                ?: DigitFormatter.fromBanglaDigits(state.resultDisplay).replace(",", "").replace("×10^", "E").toBigDecimalOrNull()
                ?: BigDecimal.ZERO
            mutableListOf(parsed.stripTrailingZeros().toPlainString(), op.symbol)
        } else {
            val list = state.tokens.toMutableList()
            val last = list.lastOrNull()
            if (last == null) {
                list.add("0")
                list.add(op.symbol)
            } else if (isOperatorToken(last)) {
                list[list.lastIndex] = op.symbol
            } else {
                list[list.lastIndex] = sanitizeTrailingDot(last)
                list.add(op.symbol)
            }
            list
        }
        val next = state.copy(
            tokens = mutable,
            isResultShown = false,
            error = null,
            lastOperator = null,
            lastOperand = null
        )
        return recomputeDisplay(next, precision)
    }

    fun toggleSign(state: BasicCalcState, precision: Int): BasicCalcState {
        if (state.error != null) return state
        if (state.isResultShown) {
            val bd = state.tokens.firstOrNull()?.toBigDecimalOrNull()
                ?: DigitFormatter.fromBanglaDigits(state.resultDisplay).replace(",", "").replace("×10^", "E").toBigDecimalOrNull()
                ?: return state
            val negated = bd.negate()
            val str = if (negated.compareTo(BigDecimal.ZERO) == 0) "0" else negated.stripTrailingZeros().toPlainString()
            return recomputeDisplay(
                state.copy(
                    tokens = listOf(str),
                    isResultShown = false,
                    lastOperator = null,
                    lastOperand = null
                ),
                precision
            )
        }
        val mutable = state.tokens.toMutableList()
        val last = mutable.lastOrNull() ?: return state
        if (isOperatorToken(last)) {
            mutable.add("-0")
        } else if (last.startsWith("-")) {
            mutable[mutable.lastIndex] = last.removePrefix("-")
        } else if (last != "0") {
            mutable[mutable.lastIndex] = "-$last"
        }
        return recomputeDisplay(state.copy(tokens = mutable), precision)
    }

    fun applyPercent(state: BasicCalcState, precision: Int): BasicCalcState {
        if (state.error != null) return state
        val mutable = if (state.isResultShown) {
            val bd = state.tokens.firstOrNull()?.toBigDecimalOrNull()
                ?: DigitFormatter.fromBanglaDigits(state.resultDisplay).replace(",", "").replace("×10^", "E").toBigDecimalOrNull()
                ?: return state
            val pct = bd.divide(BigDecimal(100), mathContext).stripTrailingZeros()
            return state.copy(
                tokens = listOf(pct.toPlainString()),
                expressionDisplay = "${state.resultDisplay}%",
                resultDisplay = DigitFormatter.formatBigDecimal(pct, precision),
                livePreview = "",
                isResultShown = true,
                lastOperator = null,
                lastOperand = null
            )
        } else {
            state.tokens.toMutableList()
        }

        val last = mutable.lastOrNull() ?: return state
        if (isOperatorToken(last)) return state
        val currentVal = sanitizeTrailingDot(last).toBigDecimalOrNull() ?: return state

        // Classic calculator percent semantics:
        // If preceded by + or − with a left sub-expression (e.g. 200 + 10 %), compute 10% of 200 (= 20)
        // Otherwise divide by 100 (e.g. 200 × 10 % -> 200 × 0.1 = 20; 50 % -> 0.5)
        val pctValue = if (mutable.size >= 3) {
            val prevOp = mutable[mutable.size - 2]
            if (prevOp == BasicOperator.ADD.symbol || prevOp == BasicOperator.SUBTRACT.symbol) {
                val leftTokens = mutable.subList(0, mutable.size - 2)
                val leftEval = evaluateTokens(leftTokens, precision)
                if (leftEval is BasicEvalResult.Success) {
                    leftEval.value.multiply(currentVal, mathContext).divide(BigDecimal(100), mathContext)
                } else {
                    currentVal.divide(BigDecimal(100), mathContext)
                }
            } else {
                currentVal.divide(BigDecimal(100), mathContext)
            }
        } else {
            currentVal.divide(BigDecimal(100), mathContext)
        }

        mutable[mutable.lastIndex] = pctValue.stripTrailingZeros().toPlainString()
        return recomputeDisplay(state.copy(tokens = mutable), precision)
    }

    fun backspace(state: BasicCalcState, precision: Int): BasicCalcState {
        if (state.error != null) return clearAll()
        if (state.isResultShown) {
            val raw = state.resultDisplay.replace(",", "")
            if (raw.contains("×10^")) return clearAll()
            val trimmed = if (raw.length <= 1 || (raw.startsWith("-") && raw.length == 2)) "0" else raw.dropLast(1)
            return recomputeDisplay(
                BasicCalcState(tokens = listOf(trimmed)),
                precision
            )
        }
        val mutable = state.tokens.toMutableList()
        if (mutable.isEmpty()) return clearAll()
        val last = mutable.last()
        if (isOperatorToken(last)) {
            mutable.removeAt(mutable.lastIndex)
        } else if (last.length <= 1 || (last.startsWith("-") && last.length == 2)) {
            if (mutable.size == 1) {
                mutable[0] = "0"
            } else {
                mutable.removeAt(mutable.lastIndex)
            }
        } else {
            mutable[mutable.lastIndex] = last.dropLast(1)
        }
        return recomputeDisplay(state.copy(tokens = mutable), precision)
    }

    fun clearAll(keepMemory: BasicCalcState? = null): BasicCalcState =
        BasicCalcState(memoryValue = keepMemory?.memoryValue)

    fun memoryAdd(state: BasicCalcState, precision: Int): BasicCalcState {
        val current = currentNumericValue(state, precision) ?: return state
        val updated = (state.memoryValue ?: BigDecimal.ZERO).add(current, mathContext)
        return state.copy(memoryValue = updated.stripTrailingZeros())
    }

    fun memorySubtract(state: BasicCalcState, precision: Int): BasicCalcState {
        val current = currentNumericValue(state, precision) ?: return state
        val updated = (state.memoryValue ?: BigDecimal.ZERO).subtract(current, mathContext)
        return state.copy(memoryValue = updated.stripTrailingZeros())
    }

    fun memoryClear(state: BasicCalcState): BasicCalcState =
        state.copy(memoryValue = null)

    fun memoryRecall(state: BasicCalcState, precision: Int): BasicCalcState {
        val mem = state.memoryValue ?: return state
        val memStr = if (mem.compareTo(BigDecimal.ZERO) == 0) "0" else mem.stripTrailingZeros().toPlainString()
        val base = if (state.isResultShown || state.error != null) {
            BasicCalcState(tokens = listOf(memStr), memoryValue = state.memoryValue)
        } else {
            val mutable = state.tokens.toMutableList()
            val last = mutable.lastOrNull()
            if (last == null || isOperatorToken(last)) {
                mutable.add(memStr)
            } else {
                mutable[mutable.lastIndex] = memStr
            }
            state.copy(tokens = mutable, isResultShown = false, error = null)
        }
        return recomputeDisplay(base, precision)
    }

    private fun currentNumericValue(state: BasicCalcState, precision: Int): BigDecimal? {
        if (state.error != null) return null
        if (state.isResultShown) {
            return state.tokens.firstOrNull()?.toBigDecimalOrNull()
                ?: DigitFormatter.fromBanglaDigits(state.resultDisplay).replace(",", "").replace("×10^", "E").toBigDecimalOrNull()
        }
        val evalTokens = if (state.tokens.isNotEmpty() && isOperatorToken(state.tokens.last())) {
            state.tokens.dropLast(1)
        } else {
            state.tokens
        }
        val res = evaluateTokens(evalTokens, precision)
        return (res as? BasicEvalResult.Success)?.value
    }

    fun evaluateEquals(state: BasicCalcState, precision: Int): Pair<BasicCalcState, Boolean> {
        if (state.error != null) return state to false

        // Repeated "=" support
        if (state.isResultShown && state.lastOperator != null && state.lastOperand != null) {
            val currentVal = state.tokens.firstOrNull()?.toBigDecimalOrNull()
                ?: DigitFormatter.fromBanglaDigits(state.resultDisplay).replace(",", "").replace("×10^", "E")
                    .toBigDecimalOrNull()
                ?: return state to false
            val exprTokens = listOf(
                currentVal.stripTrailingZeros().toPlainString(),
                state.lastOperator.symbol,
                state.lastOperand.stripTrailingZeros().toPlainString()
            )
            return when (val res = evaluateTokens(exprTokens, precision)) {
                is BasicEvalResult.Success -> {
                    val exprStr = formatExpression(exprTokens)
                    val newState = BasicCalcState(
                        tokens = listOf(res.value.stripTrailingZeros().toPlainString()),
                        expressionDisplay = exprStr,
                        resultDisplay = res.formatted,
                        livePreview = "",
                        isResultShown = true,
                        error = null,
                        lastOperator = state.lastOperator,
                        lastOperand = state.lastOperand,
                        memoryValue = state.memoryValue
                    )
                    newState to true
                }
                is BasicEvalResult.Error -> {
                    state.copy(
                        expressionDisplay = formatExpression(exprTokens),
                        error = res.reason,
                        livePreview = "",
                        isResultShown = true
                    ) to false
                }
            }
        }

        val cleanTokens = state.tokens.toMutableList()
        if (cleanTokens.isNotEmpty() && isOperatorToken(cleanTokens.last())) {
            cleanTokens.removeAt(cleanTokens.lastIndex)
        }
        if (cleanTokens.isEmpty()) return state to false
        cleanTokens[cleanTokens.lastIndex] = sanitizeTrailingDot(cleanTokens.last())

        val hadOperation = cleanTokens.any { isOperatorToken(it) }
        var lastOp: BasicOperator? = null
        var lastOperand: BigDecimal? = null
        if (cleanTokens.size >= 3) {
            val opSym = cleanTokens[cleanTokens.size - 2]
            lastOp = BasicOperator.entries.find { it.symbol == opSym }
            lastOperand = cleanTokens.last().toBigDecimalOrNull()
        }

        return when (val res = evaluateTokens(cleanTokens, precision)) {
            is BasicEvalResult.Success -> {
                val exprStr = formatExpression(cleanTokens)
                val newState = BasicCalcState(
                    tokens = listOf(res.value.stripTrailingZeros().toPlainString()),
                    expressionDisplay = if (hadOperation) exprStr else "",
                    resultDisplay = res.formatted,
                    livePreview = "",
                    isResultShown = true,
                    error = null,
                    lastOperator = lastOp,
                    lastOperand = lastOperand,
                    memoryValue = state.memoryValue
                )
                newState to hadOperation
            }
            is BasicEvalResult.Error -> {
                state.copy(
                    expressionDisplay = formatExpression(cleanTokens),
                    error = res.reason,
                    livePreview = "",
                    isResultShown = true
                ) to false
            }
        }
    }

    fun loadFromHistory(expression: String, result: String, precision: Int): BasicCalcState {
        val clean = DigitFormatter.fromBanglaDigits(result).trim().replace(",", "").replace("×10^", "E")
        val bd = clean.toBigDecimalOrNull()
        return if (bd != null) {
            BasicCalcState(
                tokens = listOf(bd.stripTrailingZeros().toPlainString()),
                expressionDisplay = expression,
                resultDisplay = DigitFormatter.formatBigDecimal(bd, precision),
                isResultShown = true
            )
        } else {
            BasicCalcState()
        }
    }

    private fun recomputeDisplay(state: BasicCalcState, precision: Int): BasicCalcState {
        val tokens = state.tokens
        val hasOperator = tokens.any { isOperatorToken(it) }
        if (!hasOperator) {
            val raw = tokens.firstOrNull() ?: "0"
            val formattedCurrent = formatTypingNumber(raw)
            return state.copy(
                expressionDisplay = "",
                resultDisplay = formattedCurrent,
                livePreview = ""
            )
        }

        val exprText = formatExpression(tokens)
        val evalTokens = if (isOperatorToken(tokens.last())) tokens.dropLast(1) else tokens
        val preview = when (val res = evaluateTokens(evalTokens, precision)) {
            is BasicEvalResult.Success -> res.formatted
            is BasicEvalResult.Error -> if (res.reason == BasicErrorReason.DIVISION_BY_ZERO) "÷0" else ""
        }
        return state.copy(
            expressionDisplay = exprText,
            resultDisplay = exprText,
            livePreview = preview
        )
    }

    fun evaluateTokens(tokens: List<String>, precision: Int): BasicEvalResult {
        if (tokens.isEmpty()) return BasicEvalResult.Error(BasicErrorReason.INVALID_EXPRESSION)
        return try {
            val values = mutableListOf<BigDecimal>()
            val ops = mutableListOf<BasicOperator>()

            for (token in tokens) {
                val op = BasicOperator.entries.find { it.symbol == token }
                if (op != null) {
                    ops.add(op)
                } else {
                    val bd = sanitizeTrailingDot(token).toBigDecimalOrNull()
                        ?: return BasicEvalResult.Error(BasicErrorReason.INVALID_EXPRESSION)
                    values.add(bd)
                }
            }

            if (values.size != ops.size + 1) {
                return BasicEvalResult.Error(BasicErrorReason.INVALID_EXPRESSION)
            }

            // First pass: × and ÷
            val reducedValues = mutableListOf(values[0])
            val reducedOps = mutableListOf<BasicOperator>()
            for (i in ops.indices) {
                val op = ops[i]
                val nextVal = values[i + 1]
                when (op) {
                    BasicOperator.MULTIPLY -> {
                        val prev = reducedValues.removeAt(reducedValues.lastIndex)
                        reducedValues.add(prev.multiply(nextVal, mathContext))
                    }
                    BasicOperator.DIVIDE -> {
                        if (nextVal.compareTo(BigDecimal.ZERO) == 0) {
                            return BasicEvalResult.Error(BasicErrorReason.DIVISION_BY_ZERO)
                        }
                        val prev = reducedValues.removeAt(reducedValues.lastIndex)
                        reducedValues.add(prev.divide(nextVal, mathContext))
                    }
                    BasicOperator.ADD, BasicOperator.SUBTRACT -> {
                        reducedOps.add(op)
                        reducedValues.add(nextVal)
                    }
                }
            }

            // Second pass: + and −
            var acc = reducedValues[0]
            for (i in reducedOps.indices) {
                val nextVal = reducedValues[i + 1]
                acc = when (reducedOps[i]) {
                    BasicOperator.ADD -> acc.add(nextVal, mathContext)
                    BasicOperator.SUBTRACT -> acc.subtract(nextVal, mathContext)
                    else -> acc
                }
            }

            val normalized = if (acc.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else acc.stripTrailingZeros()
            BasicEvalResult.Success(
                value = normalized,
                formatted = DigitFormatter.formatBigDecimal(normalized, precision = precision)
            )
        } catch (_: ArithmeticException) {
            BasicEvalResult.Error(BasicErrorReason.OVERFLOW)
        }
    }

    private fun isOperatorToken(token: String): Boolean =
        BasicOperator.entries.any { it.symbol == token }

    private fun sanitizeTrailingDot(num: String): String =
        when {
            num.endsWith(".") -> num.dropLast(1).ifEmpty { "0" }.let { if (it == "-") "0" else it }
            num == "-" || num == "-0" -> "0"
            else -> num
        }

    private fun formatTypingNumber(raw: String): String {
        val endsWithDot = raw.endsWith(".")
        val grouped = DigitFormatter.addThousandsSeparators(if (endsWithDot) raw.dropLast(1) else raw)
        return if (endsWithDot) "$grouped." else grouped
    }

    private fun formatExpression(tokens: List<String>): String =
        tokens.mapIndexed { idx, token ->
            if (isOperatorToken(token)) token
            else {
                val isNeg = token.startsWith("-") && idx > 0
                val formatted = formatTypingNumber(token)
                if (isNeg) "($formatted)" else formatted
            }
        }.joinToString(" ")
}
