package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class PercentageMode {
    PERCENT_OF,     // A% of B
    WHAT_PERCENT,   // A is what % of B
    PERCENT_CHANGE, // % change from A to B
    PERCENT_DIFF,   // % difference between A and B
    FIND_WHOLE      // A is B% of what whole?
}

data class PercentageResult(
    val primaryFormatted: String,
    val primarySuffix: String,
    val addedFormatted: String?,
    val subtractedFormatted: String?,
    val differenceFormatted: String?,
    val multiplierFormatted: String?,
    val remainderFormatted: String?,
    val isNegative: Boolean = false
)

sealed interface PercentageEvaluation {
    data class Valid(val result: PercentageResult) : PercentageEvaluation
    data object DivideByZeroError : PercentageEvaluation
}

/**
 * Pure Kotlin BigDecimal Percentage calculation engine.
 */
class PercentageCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)
    private val hundred = BigDecimal("100")

    fun evaluate(
        mode: PercentageMode,
        rawA: String,
        rawB: String,
        precision: Int = 6
    ): PercentageEvaluation? {
        val a = parseDecimalOrNull(rawA) ?: return null
        val b = parseDecimalOrNull(rawB) ?: return null
        val p = precision.coerceIn(2, 8)

        return when (mode) {
            PercentageMode.PERCENT_OF -> {
                // A% of B
                val part = a.multiply(b, mc).divide(hundred, mc)
                val added = b.add(part, mc)
                val subtracted = b.subtract(part, mc)
                val multiplier = a.divide(hundred, mc)
                val remainderPct = hundred.subtract(a, mc)
                PercentageEvaluation.Valid(
                    PercentageResult(
                        primaryFormatted = DigitFormatter.formatBigDecimal(part, precision = p),
                        primarySuffix = "",
                        addedFormatted = DigitFormatter.formatBigDecimal(added, precision = p),
                        subtractedFormatted = DigitFormatter.formatBigDecimal(subtracted, precision = p),
                        differenceFormatted = null,
                        multiplierFormatted = DigitFormatter.formatBigDecimal(multiplier, precision = 4, useGrouping = false),
                        remainderFormatted = "${DigitFormatter.formatBigDecimal(remainderPct, precision = p)}%",
                        isNegative = part < BigDecimal.ZERO
                    )
                )
            }
            PercentageMode.WHAT_PERCENT -> {
                // A is what % of B
                if (b.compareTo(BigDecimal.ZERO) == 0) {
                    return PercentageEvaluation.DivideByZeroError
                }
                val pct = a.multiply(hundred, mc).divide(b, mc)
                val remainder = hundred.subtract(pct, mc)
                val diff = b.subtract(a, mc)
                PercentageEvaluation.Valid(
                    PercentageResult(
                        primaryFormatted = DigitFormatter.formatBigDecimal(pct, precision = p),
                        primarySuffix = "%",
                        addedFormatted = null,
                        subtractedFormatted = null,
                        differenceFormatted = DigitFormatter.formatBigDecimal(diff, precision = p),
                        multiplierFormatted = DigitFormatter.formatBigDecimal(a.divide(b, mc), precision = 4, useGrouping = false),
                        remainderFormatted = "${DigitFormatter.formatBigDecimal(remainder, precision = p)}%",
                        isNegative = pct < BigDecimal.ZERO
                    )
                )
            }
            PercentageMode.PERCENT_CHANGE -> {
                // % change from A to B
                if (a.compareTo(BigDecimal.ZERO) == 0) {
                    return PercentageEvaluation.DivideByZeroError
                }
                val diff = b.subtract(a, mc)
                val pctChange = diff.multiply(hundred, mc).divide(a.abs(), mc)
                val multiplier = b.divide(a, mc)
                val signPrefix = if (pctChange > BigDecimal.ZERO) "+" else ""
                PercentageEvaluation.Valid(
                    PercentageResult(
                        primaryFormatted = "$signPrefix${DigitFormatter.formatBigDecimal(pctChange, precision = p)}",
                        primarySuffix = "%",
                        addedFormatted = null,
                        subtractedFormatted = null,
                        differenceFormatted = "${if (diff > BigDecimal.ZERO) "+" else ""}${DigitFormatter.formatBigDecimal(diff, precision = p)}",
                        multiplierFormatted = "${DigitFormatter.formatBigDecimal(multiplier, precision = 4, useGrouping = false)}×",
                        remainderFormatted = null,
                        isNegative = pctChange < BigDecimal.ZERO
                    )
                )
            }
            PercentageMode.PERCENT_DIFF -> {
                // |A - B| / ((|A| + |B|) / 2) * 100
                val diff = a.subtract(b, mc).abs()
                val sumAbs = a.abs().add(b.abs(), mc)
                val avgSigned = a.add(b, mc).divide(BigDecimal("2"), mc)
                if (sumAbs.compareTo(BigDecimal.ZERO) == 0) {
                    PercentageEvaluation.Valid(
                        PercentageResult(
                            primaryFormatted = "0",
                            primarySuffix = "%",
                            addedFormatted = null,
                            subtractedFormatted = null,
                            differenceFormatted = "0",
                            multiplierFormatted = "0",
                            remainderFormatted = null,
                            isNegative = false
                        )
                    )
                } else {
                    val avgAbs = sumAbs.divide(BigDecimal("2"), mc)
                    val pctDiff = diff.multiply(hundred, mc).divide(avgAbs, mc)
                    PercentageEvaluation.Valid(
                        PercentageResult(
                            primaryFormatted = DigitFormatter.formatBigDecimal(pctDiff, precision = p),
                            primarySuffix = "%",
                            addedFormatted = null,
                            subtractedFormatted = null,
                            differenceFormatted = DigitFormatter.formatBigDecimal(diff, precision = p),
                            multiplierFormatted = DigitFormatter.formatBigDecimal(avgSigned, precision = p),
                            remainderFormatted = null,
                            isNegative = false
                        )
                    )
                }
            }
            PercentageMode.FIND_WHOLE -> {
                // A is B% of what whole (100%)
                if (b.compareTo(BigDecimal.ZERO) == 0) {
                    return PercentageEvaluation.DivideByZeroError
                }
                val whole = a.multiply(hundred, mc).divide(b, mc)
                val remainder = whole.subtract(a, mc)
                val remainderPct = hundred.subtract(b, mc)
                PercentageEvaluation.Valid(
                    PercentageResult(
                        primaryFormatted = DigitFormatter.formatBigDecimal(whole, precision = p),
                        primarySuffix = "",
                        addedFormatted = null,
                        subtractedFormatted = null,
                        differenceFormatted = DigitFormatter.formatBigDecimal(remainder, precision = p),
                        multiplierFormatted = null,
                        remainderFormatted = "${DigitFormatter.formatBigDecimal(remainderPct, precision = p)}%",
                        isNegative = whole < BigDecimal.ZERO
                    )
                )
            }
        }
    }

    private fun parseDecimalOrNull(raw: String): BigDecimal? {
        val clean = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (clean.isEmpty() || clean == "-" || clean == ".") return null
        return clean.toBigDecimalOrNull()
    }
}
