package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

enum class RatioMode {
    SIMPLIFY,
    PROPORTION,
    SPLIT_TOTAL
}

data class RatioSimplifiedResult(
    val simplifiedParts: List<String>,
    val simplifiedDisplay: String,
    val unitFirstRatio: String,
    val percentageShares: List<String>
)

data class ProportionResult(
    val missingIndex: Int, // 0=A, 1=B, 2=C, 3=D
    val solvedFormatted: String,
    val solvedValue: BigDecimal
)

data class RatioSplitResult(
    val amounts: List<String>,
    val percentages: List<String>
)

sealed interface RatioEval<out T> {
    data class Valid<T>(val data: T) : RatioEval<T>
    data object ZeroOrInvalidError : RatioEval<Nothing>
}

/**
 * Pure Kotlin Ratio & Proportion calculator engine.
 */
class RatioCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)
    private val hundred = BigDecimal("100")

    fun simplify(rawTerms: List<String>, precision: Int = 4): RatioEval<RatioSimplifiedResult>? {
        val activeRaw = rawTerms.dropLastWhile { it.isBlank() }
        if (activeRaw.size < 2 || activeRaw.any { it.isBlank() }) return null
        val decimals = activeRaw.map { parsePositiveOrZero(it) ?: return RatioEval.ZeroOrInvalidError }
        if (decimals.all { it.compareTo(BigDecimal.ZERO) == 0 }) return RatioEval.ZeroOrInvalidError
        if (decimals.any { it < BigDecimal.ZERO }) return RatioEval.ZeroOrInvalidError

        val maxScale = decimals.maxOf { it.stripTrailingZeros().scale().coerceAtLeast(0) }.coerceAtMost(8)
        val factor = BigDecimal.TEN.pow(maxScale)
        val scaledInts = decimals.map { it.multiply(factor, mc).setScale(0, RoundingMode.HALF_UP).toBigInteger() }

        val nonZeroGcd = scaledInts.filter { it != BigInteger.ZERO }
            .reduceOrNull { acc, v -> acc.gcd(v) }
            ?.coerceAtLeast(BigInteger.ONE)
            ?: BigInteger.ONE

        val simplifiedInts = scaledInts.map { it / nonZeroGcd }
        val partsStr = simplifiedInts.map { DigitFormatter.addThousandsSeparators(it.toString()) }
        val sum = decimals.fold(BigDecimal.ZERO) { acc, v -> acc.add(v, mc) }
        val pctShares = decimals.map { d ->
            val pct = if (sum > BigDecimal.ZERO) d.multiply(hundred, mc).divide(sum, mc) else BigDecimal.ZERO
            "${DigitFormatter.formatBigDecimal(pct, precision = 2)}%"
        }

        val first = decimals.first()
        val unitRatio = if (first > BigDecimal.ZERO) {
            decimals.joinToString(" : ") { d ->
                DigitFormatter.formatBigDecimal(d.divide(first, mc), precision = precision.coerceIn(2, 6))
            }
        } else {
            partsStr.joinToString(" : ")
        }

        return RatioEval.Valid(
            RatioSimplifiedResult(
                simplifiedParts = partsStr,
                simplifiedDisplay = partsStr.joinToString(" : "),
                unitFirstRatio = unitRatio,
                percentageShares = pctShares
            )
        )
    }

    /**
     * Solves A : B = C : D where exactly one of the four strings is empty.
     */
    fun solveProportion(
        rawA: String,
        rawB: String,
        rawC: String,
        rawD: String,
        precision: Int = 6
    ): RatioEval<ProportionResult>? {
        val inputs = listOf(rawA, rawB, rawC, rawD)
        val blanks = inputs.withIndex().filter { it.value.isBlank() }
        if (blanks.size != 1) return null

        val missingIdx = blanks.first().index
        val parsed = inputs.mapIndexed { idx, s ->
            if (idx == missingIdx) null else (parseDecimal(s) ?: return RatioEval.ZeroOrInvalidError)
        }

        val a = parsed[0]
        val b = parsed[1]
        val c = parsed[2]
        val d = parsed[3]

        val solved: BigDecimal = when (missingIdx) {
            0 -> {
                if (d == null || d.compareTo(BigDecimal.ZERO) == 0) return RatioEval.ZeroOrInvalidError
                b!!.multiply(c!!, mc).divide(d, mc)
            }
            1 -> {
                if (c == null || c.compareTo(BigDecimal.ZERO) == 0) return RatioEval.ZeroOrInvalidError
                a!!.multiply(d!!, mc).divide(c, mc)
            }
            2 -> {
                if (b == null || b.compareTo(BigDecimal.ZERO) == 0) return RatioEval.ZeroOrInvalidError
                a!!.multiply(d!!, mc).divide(b, mc)
            }
            else -> {
                if (a == null || a.compareTo(BigDecimal.ZERO) == 0) return RatioEval.ZeroOrInvalidError
                b!!.multiply(c!!, mc).divide(a, mc)
            }
        }

        return RatioEval.Valid(
            ProportionResult(
                missingIndex = missingIdx,
                solvedFormatted = DigitFormatter.formatBigDecimal(solved, precision = precision.coerceIn(2, 8)),
                solvedValue = solved
            )
        )
    }

    fun splitTotal(
        rawTotal: String,
        rawParts: List<String>,
        precision: Int = 2
    ): RatioEval<RatioSplitResult>? {
        val total = parseDecimal(rawTotal) ?: return null
        val active = rawParts.dropLastWhile { it.isBlank() }
        if (active.size < 2 || active.any { it.isBlank() }) return null
        val weights = active.map { parsePositiveOrZero(it) ?: return RatioEval.ZeroOrInvalidError }
        if (weights.any { it < BigDecimal.ZERO }) return RatioEval.ZeroOrInvalidError

        val weightSum = weights.fold(BigDecimal.ZERO) { acc, w -> acc.add(w, mc) }
        if (weightSum.compareTo(BigDecimal.ZERO) <= 0) return RatioEval.ZeroOrInvalidError

        val p = precision.coerceAtLeast(2)
        val amounts = weights.map { w ->
            val share = total.multiply(w, mc).divide(weightSum, mc)
            DigitFormatter.formatBigDecimal(share, precision = p)
        }
        val pcts = weights.map { w ->
            val pct = w.multiply(hundred, mc).divide(weightSum, mc)
            "${DigitFormatter.formatBigDecimal(pct, precision = 2)}%"
        }

        return RatioEval.Valid(RatioSplitResult(amounts = amounts, percentages = pcts))
    }

    private fun parseDecimal(raw: String): BigDecimal? {
        val clean = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (clean.isEmpty() || clean == "." || clean == "-") return null
        return clean.toBigDecimalOrNull()
    }

    private fun parsePositiveOrZero(raw: String): BigDecimal? {
        val bd = parseDecimal(raw) ?: return null
        return if (bd < BigDecimal.ZERO) null else bd
    }
}
