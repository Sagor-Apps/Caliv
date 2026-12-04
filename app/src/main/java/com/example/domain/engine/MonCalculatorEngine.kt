package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Centralized traditional Bengali weight constants.
 * Standard market Mon (মণ) = 40 kg (user-configurable; traditional = 37.3242 kg)
 * 1 Mon = 40 Ser (সের), 1 Ser = 16 Chhatak (ছটাক)
 */
object MonConstants {
    val KG_PER_MON = BigDecimal("40")
    val TRADITIONAL_KG_PER_MON = BigDecimal("37.3242")
    val SER_PER_MON = BigDecimal("40")
    val CHHATAK_PER_SER = BigDecimal("16")
    val CHHATAK_PER_MON = SER_PER_MON.multiply(CHHATAK_PER_SER) // 640
}

enum class MonConversionMode {
    KG_TO_MON,
    MON_TO_KG
}

enum class MonPriceUnit {
    PER_KG,
    PER_MON
}

data class TraditionalMonBreakdown(
    val mon: Long,
    val ser: Int,
    val chhatak: BigDecimal
)

data class MonConversionResult(
    val inputValue: BigDecimal,
    val primaryResult: BigDecimal,
    val primaryFormatted: String,
    val kgPerMonUsed: BigDecimal,
    val kgValue: BigDecimal,
    val monValue: BigDecimal,
    val totalSer: BigDecimal,
    val totalSerFormatted: String,
    val breakdown: TraditionalMonBreakdown,
    val totalPrice: BigDecimal? = null,
    val totalPriceFormatted: String? = null,
    val pricePerKgFormatted: String? = null,
    val pricePerMonFormatted: String? = null,
    val isOverflow: Boolean = false
)

/**
 * Pure Kotlin Mon (মণ) conversion & pricing engine using exact BigDecimal arithmetic.
 */
class MonCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)

    fun convert(
        rawInput: String,
        mode: MonConversionMode,
        precision: Int = 6,
        kgPerMonRaw: String = MonConstants.KG_PER_MON.toPlainString(),
        priceRaw: String = "",
        priceUnit: MonPriceUnit = MonPriceUnit.PER_MON
    ): MonConversionResult? {
        val clean = DigitFormatter.fromBanglaDigits(rawInput).trim().replace(",", "")
        if (clean.isEmpty() || clean == ".") return null
        val input = clean.toBigDecimalOrNull() ?: return null
        if (input < BigDecimal.ZERO) return null

        val kgPerMonClean = DigitFormatter.fromBanglaDigits(kgPerMonRaw).trim().replace(",", "")
        val kgPerMonParsed = kgPerMonClean.toBigDecimalOrNull()
        val kgPerMon = if (kgPerMonParsed != null && kgPerMonParsed > BigDecimal.ZERO) {
            kgPerMonParsed
        } else {
            MonConstants.KG_PER_MON
        }

        val kgValue: BigDecimal
        val monValue: BigDecimal
        val primaryResult: BigDecimal
        when (mode) {
            MonConversionMode.KG_TO_MON -> {
                kgValue = input
                monValue = input.divide(kgPerMon, mc)
                primaryResult = monValue
            }
            MonConversionMode.MON_TO_KG -> {
                monValue = input
                kgValue = input.multiply(kgPerMon, mc)
                primaryResult = kgValue
            }
        }

        val totalSer = monValue.multiply(MonConstants.SER_PER_MON, mc)
        val breakdown = computeBreakdown(monValue)

        // Optional pricing calculation
        val priceClean = DigitFormatter.fromBanglaDigits(priceRaw).trim().replace(",", "")
        val priceBd = if (priceClean.isNotEmpty() && priceClean != ".") priceClean.toBigDecimalOrNull() else null
        var totalPrice: BigDecimal? = null
        var totalPriceFormatted: String? = null
        var pricePerKgFormatted: String? = null
        var pricePerMonFormatted: String? = null

        if (priceBd != null && priceBd > BigDecimal.ZERO) {
            val perKg: BigDecimal
            val perMon: BigDecimal
            when (priceUnit) {
                MonPriceUnit.PER_KG -> {
                    perKg = priceBd
                    perMon = priceBd.multiply(kgPerMon, mc)
                    totalPrice = kgValue.multiply(priceBd, mc)
                }
                MonPriceUnit.PER_MON -> {
                    perMon = priceBd
                    perKg = priceBd.divide(kgPerMon, mc)
                    totalPrice = monValue.multiply(priceBd, mc)
                }
            }
            val pricePrecision = precision.coerceIn(2, 4)
            totalPriceFormatted = DigitFormatter.formatBigDecimal(totalPrice, precision = pricePrecision)
            pricePerKgFormatted = DigitFormatter.formatBigDecimal(perKg, precision = pricePrecision)
            pricePerMonFormatted = DigitFormatter.formatBigDecimal(perMon, precision = pricePrecision)
        }

        return MonConversionResult(
            inputValue = input,
            primaryResult = primaryResult,
            primaryFormatted = DigitFormatter.formatBigDecimal(primaryResult, precision = precision),
            kgPerMonUsed = kgPerMon,
            kgValue = kgValue,
            monValue = monValue,
            totalSer = totalSer,
            totalSerFormatted = DigitFormatter.formatBigDecimal(totalSer, precision = precision),
            breakdown = breakdown,
            totalPrice = totalPrice,
            totalPriceFormatted = totalPriceFormatted,
            pricePerKgFormatted = pricePerKgFormatted,
            pricePerMonFormatted = pricePerMonFormatted
        )
    }

    fun computeBreakdown(monValue: BigDecimal): TraditionalMonBreakdown {
        val totalChhatak = monValue.multiply(MonConstants.CHHATAK_PER_MON, mc)
            .setScale(2, RoundingMode.HALF_UP)

        val chhatakPerMon = MonConstants.CHHATAK_PER_MON
        val wholeMon = totalChhatak.divideToIntegralValue(chhatakPerMon)
        val remAfterMon = totalChhatak.remainder(chhatakPerMon)

        val chhatakPerSer = MonConstants.CHHATAK_PER_SER
        val wholeSer = remAfterMon.divideToIntegralValue(chhatakPerSer)
        val remChhatak = remAfterMon.remainder(chhatakPerSer).stripTrailingZeros()

        val monLong = try {
            wholeMon.longValueExact()
        } catch (_: ArithmeticException) {
            Long.MAX_VALUE
        }
        return TraditionalMonBreakdown(
            mon = monLong,
            ser = wholeSer.toInt(),
            chhatak = if (remChhatak.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else remChhatak
        )
    }
}
