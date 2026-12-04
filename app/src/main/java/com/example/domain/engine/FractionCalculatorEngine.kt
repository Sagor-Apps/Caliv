package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

enum class FractionOp(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷")
}

data class FractionTermInput(
    val whole: String = "",
    val numerator: String = "",
    val denominator: String = ""
)

data class FractionResult(
    val numerator: BigInteger,
    val denominator: BigInteger,
    val isNegative: Boolean,
    val mixedWhole: BigInteger,
    val mixedNumerator: BigInteger,
    val mixedDenominator: BigInteger,
    val isWholeNumber: Boolean,
    val improperFormatted: String,
    val mixedFormatted: String?,
    val decimalFormatted: String,
    val percentFormatted: String
)

sealed interface FractionEvaluation {
    data class Valid(val result: FractionResult) : FractionEvaluation
    data object DivideByZeroError : FractionEvaluation
    data object InvalidInputError : FractionEvaluation
}

/**
 * Pure Kotlin exact Fraction & Mixed Number arithmetic engine using BigInteger GCD simplification.
 */
class FractionCalculatorEngine {

    private val mc = MathContext(24, RoundingMode.HALF_UP)

    fun evaluate(
        left: FractionTermInput,
        op: FractionOp,
        right: FractionTermInput,
        precision: Int = 6
    ): FractionEvaluation? {
        val leftFrac = parseFraction(left) ?: return null
        val rightFrac = parseFraction(right) ?: return null

        val (lNum, lDen) = leftFrac.getOrElse { return FractionEvaluation.InvalidInputError }
        val (rNum, rDen) = rightFrac.getOrElse { return FractionEvaluation.InvalidInputError }

        val rawNum: BigInteger
        val rawDen: BigInteger
        when (op) {
            FractionOp.ADD -> {
                rawNum = lNum * rDen + rNum * lDen
                rawDen = lDen * rDen
            }
            FractionOp.SUBTRACT -> {
                rawNum = lNum * rDen - rNum * lDen
                rawDen = lDen * rDen
            }
            FractionOp.MULTIPLY -> {
                rawNum = lNum * rNum
                rawDen = lDen * rDen
            }
            FractionOp.DIVIDE -> {
                if (rNum == BigInteger.ZERO) return FractionEvaluation.DivideByZeroError
                rawNum = lNum * rDen
                rawDen = lDen * rNum
            }
        }

        if (rawDen == BigInteger.ZERO) return FractionEvaluation.DivideByZeroError

        val sign = if ((rawNum < BigInteger.ZERO) xor (rawDen < BigInteger.ZERO)) -1 else 1
        val absNum = rawNum.abs()
        val absDen = rawDen.abs()
        val gcd = absNum.gcd(absDen).coerceAtLeast(BigInteger.ONE)

        val simAbsNum = absNum / gcd
        val simDen = absDen / gcd
        val signedNum = if (sign < 0 && simAbsNum != BigInteger.ZERO) -simAbsNum else simAbsNum
        val isNeg = signedNum < BigInteger.ZERO

        val isWhole = simDen == BigInteger.ONE || simAbsNum == BigInteger.ZERO
        val mixedWholeAbs = simAbsNum / simDen
        val mixedRem = simAbsNum % simDen
        val signedMixedWhole = if (isNeg && mixedWholeAbs != BigInteger.ZERO) -mixedWholeAbs else mixedWholeAbs

        val improperStr = if (isWhole) {
            signedNum.toString()
        } else {
            "$signedNum/$simDen"
        }

        val mixedStr = if (!isWhole && mixedWholeAbs > BigInteger.ZERO && mixedRem > BigInteger.ZERO) {
            "$signedMixedWhole $mixedRem/$simDen"
        } else {
            null
        }

        val dec = BigDecimal(signedNum).divide(BigDecimal(simDen), mc)
        val pct = dec.multiply(BigDecimal("100"), mc)
        val p = precision.coerceIn(2, 8)

        return FractionEvaluation.Valid(
            FractionResult(
                numerator = signedNum,
                denominator = simDen,
                isNegative = isNeg,
                mixedWhole = signedMixedWhole,
                mixedNumerator = mixedRem,
                mixedDenominator = simDen,
                isWholeNumber = isWhole,
                improperFormatted = improperStr,
                mixedFormatted = mixedStr,
                decimalFormatted = DigitFormatter.formatBigDecimal(dec, precision = p),
                percentFormatted = "${DigitFormatter.formatBigDecimal(pct, precision = 2)}%"
            )
        )
    }

    private fun parseFraction(input: FractionTermInput): Result<Pair<BigInteger, BigInteger>>? {
        val wClean = DigitFormatter.fromBanglaDigits(input.whole).trim()
        val nClean = DigitFormatter.fromBanglaDigits(input.numerator).trim()
        val dClean = DigitFormatter.fromBanglaDigits(input.denominator).trim()

        if (wClean.isEmpty() && nClean.isEmpty() && dClean.isEmpty()) return null
        if (wClean == "-" || nClean == "-" || dClean == "-") return null

        val whole = if (wClean.isEmpty()) BigInteger.ZERO else {
            wClean.toBigIntegerOrNull() ?: return Result.failure(IllegalArgumentException("bad_whole"))
        }
        val num = if (nClean.isEmpty()) BigInteger.ZERO else {
            nClean.toBigIntegerOrNull() ?: return Result.failure(IllegalArgumentException("bad_num"))
        }
        val den = if (dClean.isEmpty()) {
            if (nClean.isEmpty()) BigInteger.ONE else return null
        } else {
            dClean.toBigIntegerOrNull() ?: return Result.failure(IllegalArgumentException("bad_den"))
        }

        if (den == BigInteger.ZERO) return Result.failure(ArithmeticException("div_zero"))

        val neg = whole < BigInteger.ZERO || num < BigInteger.ZERO
        val normDen = den.abs()
        val combinedAbs = whole.abs() * normDen + num.abs()
        val signedCombined = if (neg && combinedAbs != BigInteger.ZERO) -combinedAbs else combinedAbs
        val effectiveDen = if (den < BigInteger.ZERO) -normDen else normDen
        val finalNum = if (effectiveDen < BigInteger.ZERO) -signedCombined else signedCombined
        val finalDen = effectiveDen.abs()

        return Result.success(finalNum to finalDen)
    }
}
