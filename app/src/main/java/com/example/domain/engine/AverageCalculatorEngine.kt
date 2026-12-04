package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class AverageMode {
    ARITHMETIC,
    WEIGHTED
}

data class WeightedEntry(
    val id: Int,
    val value: String = "",
    val weight: String = ""
)

data class ArithmeticAverageResult(
    val meanFormatted: String,
    val medianFormatted: String,
    val sumFormatted: String,
    val minFormatted: String,
    val maxFormatted: String,
    val rangeFormatted: String,
    val count: Int
)

data class WeightedAverageResult(
    val weightedAverageFormatted: String,
    val totalWeightFormatted: String,
    val weightedSumFormatted: String,
    val count: Int
)

sealed interface AverageEval<out T> {
    data class Valid<T>(val data: T) : AverageEval<T>
    data object ZeroWeightError : AverageEval<Nothing>
}

/**
 * Pure Kotlin Arithmetic & Weighted Average calculator engine.
 */
class AverageCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)

    fun calculateArithmetic(rawText: String, precision: Int = 6): ArithmeticAverageResult? {
        val normalized = DigitFormatter.fromBanglaDigits(rawText)
        val tokens = normalized.split(Regex("[,;\\s\\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null

        val numbers = tokens.mapNotNull { it.toBigDecimalOrNull() }
        if (numbers.isEmpty() || numbers.size != tokens.size) {
            if (numbers.isEmpty()) return null
        }

        val sorted = numbers.sorted()
        val count = sorted.size
        val sum = sorted.fold(BigDecimal.ZERO) { acc, v -> acc.add(v, mc) }
        val mean = sum.divide(BigDecimal(count), mc)
        val median = if (count % 2 == 1) {
            sorted[count / 2]
        } else {
            sorted[count / 2 - 1].add(sorted[count / 2], mc).divide(BigDecimal("2"), mc)
        }
        val minVal = sorted.first()
        val maxVal = sorted.last()
        val range = maxVal.subtract(minVal, mc)
        val p = precision.coerceIn(2, 8)

        return ArithmeticAverageResult(
            meanFormatted = DigitFormatter.formatBigDecimal(mean, precision = p),
            medianFormatted = DigitFormatter.formatBigDecimal(median, precision = p),
            sumFormatted = DigitFormatter.formatBigDecimal(sum, precision = p),
            minFormatted = DigitFormatter.formatBigDecimal(minVal, precision = p),
            maxFormatted = DigitFormatter.formatBigDecimal(maxVal, precision = p),
            rangeFormatted = DigitFormatter.formatBigDecimal(range, precision = p),
            count = count
        )
    }

    fun calculateWeighted(entries: List<WeightedEntry>, precision: Int = 6): AverageEval<WeightedAverageResult>? {
        val validPairs = entries.mapNotNull { entry ->
            val vClean = DigitFormatter.fromBanglaDigits(entry.value).trim().replace(",", "")
            val wClean = DigitFormatter.fromBanglaDigits(entry.weight).trim().replace(",", "")
            if (vClean.isEmpty() || wClean.isEmpty()) return@mapNotNull null
            val v = vClean.toBigDecimalOrNull() ?: return@mapNotNull null
            val w = wClean.toBigDecimalOrNull() ?: return@mapNotNull null
            if (w < BigDecimal.ZERO) return AverageEval.ZeroWeightError
            v to w
        }
        if (validPairs.isEmpty()) return null

        val totalWeight = validPairs.fold(BigDecimal.ZERO) { acc, (_, w) -> acc.add(w, mc) }
        if (totalWeight.compareTo(BigDecimal.ZERO) <= 0) return AverageEval.ZeroWeightError

        val weightedSum = validPairs.fold(BigDecimal.ZERO) { acc, (v, w) ->
            acc.add(v.multiply(w, mc), mc)
        }
        val avg = weightedSum.divide(totalWeight, mc)
        val p = precision.coerceIn(2, 8)

        return AverageEval.Valid(
            WeightedAverageResult(
                weightedAverageFormatted = DigitFormatter.formatBigDecimal(avg, precision = p),
                totalWeightFormatted = DigitFormatter.formatBigDecimal(totalWeight, precision = p),
                weightedSumFormatted = DigitFormatter.formatBigDecimal(weightedSum, precision = p),
                count = validPairs.size
            )
        )
    }
}
