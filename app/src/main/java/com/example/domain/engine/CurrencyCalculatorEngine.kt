package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class CurrencyInfo(
    val code: String,
    val name: String,
    val flag: String,
    val symbol: String,
    val decimalDigits: Int = 2
)

data class CurrencyConversionResult(
    val amount: BigDecimal,
    val converted: BigDecimal,
    val formattedConverted: String,
    val unitRateText: String,
    val isCustomRate: Boolean = false
)

/**
 * Pure Kotlin currency conversion engine with per-currency decimal precision and optional custom rate overrides.
 */
class CurrencyCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)

    fun convert(
        rawAmount: String,
        fromCode: String,
        toCode: String,
        usdRates: Map<String, Double>,
        customPairRates: Map<String, Double> = emptyMap()
    ): CurrencyConversionResult? {
        val clean = DigitFormatter.fromBanglaDigits(rawAmount).trim().replace(",", "")
        if (clean.isEmpty() || clean == ".") return null
        val amount = clean.toBigDecimalOrNull() ?: return null
        if (amount < BigDecimal.ZERO) return null

        val (unitRate, isCustom) = resolveEffectivePairRate(
            fromCode = fromCode,
            toCode = toCode,
            usdRates = usdRates,
            customPairRates = customPairRates
        ) ?: return null

        val converted = amount.multiply(unitRate, mc)

        val targetInfo = CurrencyCatalog.find(toCode)
        val formattedConverted = formatCurrencyAmount(converted, targetInfo.decimalDigits)
        val unitRateFormatted = DigitFormatter.formatBigDecimal(unitRate, precision = 6)

        return CurrencyConversionResult(
            amount = amount,
            converted = converted,
            formattedConverted = formattedConverted,
            unitRateText = "1 $fromCode = $unitRateFormatted $toCode",
            isCustomRate = isCustom
        )
    }

    fun unitRateText(
        fromCode: String,
        toCode: String,
        usdRates: Map<String, Double>,
        customPairRates: Map<String, Double> = emptyMap()
    ): String {
        val (unitRate, _) = resolveEffectivePairRate(
            fromCode = fromCode,
            toCode = toCode,
            usdRates = usdRates,
            customPairRates = customPairRates
        ) ?: return ""
        val unitRateFormatted = DigitFormatter.formatBigDecimal(unitRate, precision = 6)
        return "1 $fromCode = $unitRateFormatted $toCode"
    }

    fun resolveEffectivePairRate(
        fromCode: String,
        toCode: String,
        usdRates: Map<String, Double>,
        customPairRates: Map<String, Double> = emptyMap()
    ): Pair<BigDecimal, Boolean>? {
        val f = fromCode.uppercase()
        val t = toCode.uppercase()
        if (f == t) return BigDecimal.ONE to false

        val direct = customPairRates["$f>$t"]
        if (direct != null && direct > 0.0) {
            return BigDecimal.valueOf(direct) to true
        }
        val reverse = customPairRates["$t>$f"]
        if (reverse != null && reverse > 0.0) {
            return BigDecimal.ONE.divide(BigDecimal.valueOf(reverse), mc) to true
        }

        val fromRateDouble = usdRates[f] ?: return null
        val toRateDouble = usdRates[t] ?: return null
        if (fromRateDouble <= 0.0 || toRateDouble <= 0.0) return null

        val rate = BigDecimal.valueOf(toRateDouble).divide(BigDecimal.valueOf(fromRateDouble), mc)
        return rate to false
    }

    fun formatCurrencyAmount(value: BigDecimal, decimalDigits: Int): String {
        val scaled = value.setScale(decimalDigits, RoundingMode.HALF_UP)
        val plain = scaled.toPlainString()
        return DigitFormatter.addThousandsSeparators(plain)
    }
}
