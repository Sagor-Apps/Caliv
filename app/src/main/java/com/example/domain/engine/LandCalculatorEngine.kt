package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class LandUnit {
    SQ_FT,
    DECIMAL,
    KATHA,
    BIGHA,
    ACRE,
    HECTARE,
    SQ_METER
}

enum class LandStandardPreset(
    val defaultSqFtPerKatha: String,
    val defaultKathaPerBigha: String
) {
    DHAKA_GOVT("720", "20"),      // 1 Katha = 720 sq ft, 1 Bigha = 20 Katha (14,400 sq ft ≈ 33.06 dec)
    BENGAL_33_DEC("718.74", "20"), // 1 Bigha = 33 Decimal = 14,374.8 sq ft
    RAJSHAHI_REGION("1620", "20"), // Regional variation example (customizable)
    CUSTOM("720", "20")
}

data class LandConversionResult(
    val sqFtFormatted: String,
    val decimalFormatted: String,
    val kathaFormatted: String,
    val bighaFormatted: String,
    val acreFormatted: String,
    val hectareFormatted: String,
    val sqMeterFormatted: String,
    val totalValueFormatted: String?,
    val pricePerDecimalFormatted: String?,
    val pricePerKathaFormatted: String?,
    val valuesByUnit: Map<LandUnit, String>
)

/**
 * Pure Kotlin Bangladesh Land measurement & valuation calculator with configurable regional standards.
 */
class LandCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)

    // Statutory fixed equivalences in Square Feet
    private val sqFtPerDecimal = BigDecimal("435.6")
    private val sqFtPerAcre = BigDecimal("43560")
    private val sqFtPerSqMeter = BigDecimal("10.763910416709722")
    private val sqFtPerHectare = BigDecimal("107639.10416709722")

    fun calculate(
        rawArea: String,
        inputUnit: LandUnit,
        rawSqFtPerKatha: String,
        rawKathaPerBigha: String,
        rawPricePerUnit: String = "",
        priceUnit: LandUnit = LandUnit.DECIMAL,
        precision: Int = 4
    ): LandConversionResult? {
        val area = parseNonNegativeOrNull(rawArea) ?: return null
        val kathaSqFt = parsePositiveOrDefault(rawSqFtPerKatha, BigDecimal("720"))
        val bighaKatha = parsePositiveOrDefault(rawKathaPerBigha, BigDecimal("20"))
        val sqFtPerBigha = kathaSqFt.multiply(bighaKatha, mc)

        fun factorToSqFt(unit: LandUnit): BigDecimal = when (unit) {
            LandUnit.SQ_FT -> BigDecimal.ONE
            LandUnit.DECIMAL -> sqFtPerDecimal
            LandUnit.KATHA -> kathaSqFt
            LandUnit.BIGHA -> sqFtPerBigha
            LandUnit.ACRE -> sqFtPerAcre
            LandUnit.HECTARE -> sqFtPerHectare
            LandUnit.SQ_METER -> sqFtPerSqMeter
        }

        val totalSqFt = area.multiply(factorToSqFt(inputUnit), mc)
        val p = precision.coerceIn(2, 6)

        val map = LandUnit.entries.associateWith { u ->
            val converted = totalSqFt.divide(factorToSqFt(u), mc)
            DigitFormatter.formatBigDecimal(converted, precision = p)
        }

        val price = parseNonNegativeOrNull(rawPricePerUnit)
        val totalValue: BigDecimal?
        val pricePerDecimal: BigDecimal?
        val pricePerKatha: BigDecimal?

        if (price != null && price > BigDecimal.ZERO) {
            val unitsInPriceUnit = totalSqFt.divide(factorToSqFt(priceUnit), mc)
            totalValue = unitsInPriceUnit.multiply(price, mc)
            val pricePerSqFt = price.divide(factorToSqFt(priceUnit), mc)
            pricePerDecimal = pricePerSqFt.multiply(sqFtPerDecimal, mc)
            pricePerKatha = pricePerSqFt.multiply(kathaSqFt, mc)
        } else {
            totalValue = null
            pricePerDecimal = null
            pricePerKatha = null
        }

        return LandConversionResult(
            sqFtFormatted = map[LandUnit.SQ_FT]!!,
            decimalFormatted = map[LandUnit.DECIMAL]!!,
            kathaFormatted = map[LandUnit.KATHA]!!,
            bighaFormatted = map[LandUnit.BIGHA]!!,
            acreFormatted = map[LandUnit.ACRE]!!,
            hectareFormatted = map[LandUnit.HECTARE]!!,
            sqMeterFormatted = map[LandUnit.SQ_METER]!!,
            totalValueFormatted = totalValue?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            pricePerDecimalFormatted = pricePerDecimal?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            pricePerKathaFormatted = pricePerKatha?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            valuesByUnit = map
        )
    }

    private fun parseNonNegativeOrNull(raw: String): BigDecimal? {
        val clean = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (clean.isEmpty() || clean == ".") return null
        val bd = clean.toBigDecimalOrNull() ?: return null
        return if (bd < BigDecimal.ZERO) null else bd
    }

    private fun parsePositiveOrDefault(raw: String, fallback: BigDecimal): BigDecimal {
        val bd = parseNonNegativeOrNull(raw) ?: return fallback
        return if (bd <= BigDecimal.ZERO) fallback else bd
    }
}
