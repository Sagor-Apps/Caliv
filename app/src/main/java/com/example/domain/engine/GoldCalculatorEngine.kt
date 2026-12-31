package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class GoldInputMode {
    TRADITIONAL, // Bhori, Ana, Roti, Point
    GRAMS
}

enum class GoldPurity(val label: String, val purityFactor: BigDecimal) {
    K24("24K", BigDecimal.ONE),
    K22("22K", BigDecimal("22").divide(BigDecimal("24"), MathContext(12, RoundingMode.HALF_UP))),
    K21("21K", BigDecimal("21").divide(BigDecimal("24"), MathContext(12, RoundingMode.HALF_UP))),
    K18("18K", BigDecimal("18").divide(BigDecimal("24"), MathContext(12, RoundingMode.HALF_UP))),
    TRADITIONAL("Traditional", BigDecimal("0.80"))
}

enum class GoldPriceUnit {
    PER_BHORI,
    PER_GRAM
}

data class GoldTraditionalWeight(
    val bhori: Long,
    val ana: Int,
    val roti: Int,
    val point: BigDecimal
)

data class GoldCalculationResult(
    val totalGramsFormatted: String,
    val totalBhoriFormatted: String,
    val pureGramsFormatted: String,
    val pureBhoriFormatted: String,
    val breakdown: GoldTraditionalWeight,
    val baseGoldValueFormatted: String?,
    val makingChargeFormatted: String?,
    val vatAmountFormatted: String?,
    val totalEstimatedValueFormatted: String?
)

/**
 * Pure Kotlin Bangladesh Gold weight (Bhori/Ana/Roti/Point <-> Gram), purity, and manual valuation engine.
 * Standards:
 * - 1 Bhori = 11.6638038 grams
 * - 1 Bhori = 16 Ana = 96 Roti = 960 Point
 */
class GoldCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)
    private val gramsPerBhori = BigDecimal("11.6638038")
    private val anaPerBhori = BigDecimal("16")
    private val rotiPerBhori = BigDecimal("96")
    private val pointPerBhori = BigDecimal("960")
    private val hundred = BigDecimal("100")

    fun calculate(
        inputMode: GoldInputMode,
        rawBhori: String,
        rawAna: String,
        rawRoti: String,
        rawPoint: String,
        rawGrams: String,
        purity: GoldPurity,
        rawPricePerUnit: String,
        priceUnit: GoldPriceUnit,
        rawMakingChargePerBhori: String = "",
        rawVatPct: String = "",
        precision: Int = 4
    ): GoldCalculationResult? {
        val totalBhori: BigDecimal
        val totalGrams: BigDecimal

        when (inputMode) {
            GoldInputMode.TRADITIONAL -> {
                if (rawBhori.isBlank() && rawAna.isBlank() && rawRoti.isBlank() && rawPoint.isBlank()) return null
                val b = parseNonNegative(rawBhori)
                val a = parseNonNegative(rawAna)
                val r = parseNonNegative(rawRoti)
                val pt = parseNonNegative(rawPoint)
                totalBhori = b
                    .add(a.divide(anaPerBhori, mc), mc)
                    .add(r.divide(rotiPerBhori, mc), mc)
                    .add(pt.divide(pointPerBhori, mc), mc)
                totalGrams = totalBhori.multiply(gramsPerBhori, mc)
            }
            GoldInputMode.GRAMS -> {
                val g = parseNonNegativeOrNull(rawGrams) ?: return null
                totalGrams = g
                totalBhori = totalGrams.divide(gramsPerBhori, mc)
            }
        }

        val pureBhori = totalBhori.multiply(purity.purityFactor, mc)
        val pureGrams = totalGrams.multiply(purity.purityFactor, mc)
        val breakdown = decomposeToTraditional(totalBhori)

        val unitPrice = parseNonNegativeOrNull(rawPricePerUnit)
        val baseValue: BigDecimal?
        val makingCharge: BigDecimal?
        val vatAmount: BigDecimal?
        val totalValue: BigDecimal?

        if (unitPrice != null && unitPrice > BigDecimal.ZERO) {
            baseValue = when (priceUnit) {
                GoldPriceUnit.PER_BHORI -> totalBhori.multiply(unitPrice, mc)
                GoldPriceUnit.PER_GRAM -> totalGrams.multiply(unitPrice, mc)
            }
            val makingRate = parseNonNegative(rawMakingChargePerBhori)
            makingCharge = totalBhori.multiply(makingRate, mc)
            val vatPct = parseNonNegative(rawVatPct)
            val taxable = baseValue.add(makingCharge, mc)
            vatAmount = taxable.multiply(vatPct, mc).divide(hundred, mc)
            totalValue = taxable.add(vatAmount, mc)
        } else {
            baseValue = null
            makingCharge = null
            vatAmount = null
            totalValue = null
        }

        val dp = precision.coerceIn(2, 6)
        return GoldCalculationResult(
            totalGramsFormatted = DigitFormatter.formatBigDecimal(totalGrams, precision = dp),
            totalBhoriFormatted = DigitFormatter.formatBigDecimal(totalBhori, precision = dp),
            pureGramsFormatted = DigitFormatter.formatBigDecimal(pureGrams, precision = dp),
            pureBhoriFormatted = DigitFormatter.formatBigDecimal(pureBhori, precision = dp),
            breakdown = breakdown,
            baseGoldValueFormatted = baseValue?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            makingChargeFormatted = makingCharge?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            vatAmountFormatted = vatAmount?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            totalEstimatedValueFormatted = totalValue?.let { DigitFormatter.formatBigDecimal(it, precision = 2) }
        )
    }

    private fun decomposeToTraditional(totalBhori: BigDecimal): GoldTraditionalWeight {
        if (totalBhori <= BigDecimal.ZERO) {
            return GoldTraditionalWeight(0L, 0, 0, BigDecimal.ZERO)
        }
        val totalPoints = totalBhori.multiply(pointPerBhori, mc).setScale(2, RoundingMode.HALF_UP)
        val wholePointsBd = totalPoints.setScale(0, RoundingMode.DOWN)
        val bhoriBd = wholePointsBd.divideToIntegralValue(pointPerBhori)
        val remAfterBhori = wholePointsBd.remainder(pointPerBhori).toInt()
        val ana = remAfterBhori / 60
        val remAfterAna = remAfterBhori % 60
        val roti = remAfterAna / 10
        val fracBase = bhoriBd.multiply(pointPerBhori).add(BigDecimal(ana * 60 + roti * 10))
        val fracPoint = totalPoints.subtract(fracBase)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .let { if (it < BigDecimal.ZERO) BigDecimal.ZERO else it }

        val clampedBhori = bhoriBd.min(BigDecimal.valueOf(Long.MAX_VALUE)).toLong()
        return GoldTraditionalWeight(
            bhori = clampedBhori,
            ana = ana,
            roti = roti,
            point = fracPoint
        )
    }

    private fun parseNonNegativeOrNull(raw: String): BigDecimal? {
        val clean = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (clean.isEmpty() || clean == ".") return null
        val bd = clean.toBigDecimalOrNull() ?: return null
        return if (bd < BigDecimal.ZERO) null else bd
    }

    private fun parseNonNegative(raw: String): BigDecimal =
        parseNonNegativeOrNull(raw) ?: BigDecimal.ZERO
}
