package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.RoundingMode

enum class ZakatTab { WEALTH, FITRAH, USHR }

enum class NisabStandard { SILVER, GOLD, CUSTOM }

enum class NisabRateUnit { PER_BHORI, PER_GRAM }

enum class FitrahSubMode { FITRAH, FIDYAH }

enum class FitrahMeasure { HALF_SAA, FULL_SAA }

enum class UshrMethod(val rate: BigDecimal) {
    RAIN_FED(BigDecimal("0.10")),
    IRRIGATED(BigDecimal("0.05")),
    MIXED(BigDecimal("0.075"))
}

data class ZakatWealthResult(
    val totalAssetsFormatted: String,
    val totalDebtsFormatted: String,
    val netWealthFormatted: String,
    val nisabThresholdFormatted: String?,
    val zakatPayableFormatted: String,
    val estimatedRefFormatted: String,
    val isEligible: Boolean?,
    val hasNetPositive: Boolean
)

data class FitrahResult(
    val totalFoodKgFormatted: String,
    val perUnitAmountFormatted: String,
    val totalAmountFormatted: String
)

data class UshrResult(
    val ratePercentFormatted: String,
    val dueQuantityFormatted: String,
    val dueValueFormatted: String?
)

object ZakatConstants {
    val SILVER_NISAB_BHORI = BigDecimal("52.5")
    val SILVER_NISAB_GRAMS = BigDecimal("612.36")
    val GOLD_NISAB_BHORI = BigDecimal("7.5")
    val GOLD_NISAB_GRAMS = BigDecimal("87.48")
    val ZAKAT_RATE = BigDecimal("0.025")
    val HALF_SAA_KG = BigDecimal("1.65")
    val FULL_SAA_KG = BigDecimal("3.30")
}

class ZakatCalculatorEngine {

    fun calculateWealth(
        rawCash: String,
        rawGold: String,
        rawSilver: String,
        rawBusiness: String,
        rawInvestments: String,
        rawDebts: String,
        nisabStandard: NisabStandard,
        nisabRateUnit: NisabRateUnit,
        rawNisabRateOrCustom: String,
        precision: Int = 2
    ): ZakatWealthResult? {
        val anyAsset = listOf(rawCash, rawGold, rawSilver, rawBusiness, rawInvestments, rawDebts)
            .any { it.isNotBlank() }
        if (!anyAsset && rawNisabRateOrCustom.isBlank()) return null

        val cash = parseOrZero(rawCash) ?: return null
        val gold = parseOrZero(rawGold) ?: return null
        val silver = parseOrZero(rawSilver) ?: return null
        val business = parseOrZero(rawBusiness) ?: return null
        val investments = parseOrZero(rawInvestments) ?: return null
        val debts = parseOrZero(rawDebts) ?: return null

        val totalAssets = cash + gold + silver + business + investments
        val netWealth = totalAssets - debts
        val hasNetPositive = netWealth > BigDecimal.ZERO

        val nisabInput = parsePositiveOrNull(rawNisabRateOrCustom)
        val nisabThreshold: BigDecimal? = when {
            nisabInput == null -> null
            nisabStandard == NisabStandard.CUSTOM -> nisabInput
            nisabStandard == NisabStandard.SILVER && nisabRateUnit == NisabRateUnit.PER_BHORI ->
                nisabInput.multiply(ZakatConstants.SILVER_NISAB_BHORI)
            nisabStandard == NisabStandard.SILVER ->
                nisabInput.multiply(ZakatConstants.SILVER_NISAB_GRAMS)
            nisabStandard == NisabStandard.GOLD && nisabRateUnit == NisabRateUnit.PER_BHORI ->
                nisabInput.multiply(ZakatConstants.GOLD_NISAB_BHORI)
            else ->
                nisabInput.multiply(ZakatConstants.GOLD_NISAB_GRAMS)
        }

        val estimatedRef = if (hasNetPositive) {
            netWealth.multiply(ZakatConstants.ZAKAT_RATE)
        } else {
            BigDecimal.ZERO
        }

        val isEligible = nisabThreshold?.let { netWealth >= it && hasNetPositive }
        val payable = when (isEligible) {
            true -> estimatedRef
            false -> BigDecimal.ZERO
            null -> estimatedRef
        }

        return ZakatWealthResult(
            totalAssetsFormatted = fmt(totalAssets, precision),
            totalDebtsFormatted = fmt(debts, precision),
            netWealthFormatted = fmt(netWealth, precision),
            nisabThresholdFormatted = nisabThreshold?.let { fmt(it, precision) },
            zakatPayableFormatted = fmt(payable, precision),
            estimatedRefFormatted = fmt(estimatedRef, precision),
            isEligible = isEligible,
            hasNetPositive = hasNetPositive
        )
    }

    fun calculateFitrahOrFidyah(
        count: Int,
        measure: FitrahMeasure,
        rawPricePerKg: String,
        precision: Int = 2
    ): FitrahResult? {
        if (count <= 0) return null
        val price = parsePositiveOrNull(rawPricePerKg) ?: return null
        val kgPerUnit = when (measure) {
            FitrahMeasure.HALF_SAA -> ZakatConstants.HALF_SAA_KG
            FitrahMeasure.FULL_SAA -> ZakatConstants.FULL_SAA_KG
        }
        val countBd = BigDecimal.valueOf(count.toLong())
        val totalKg = kgPerUnit.multiply(countBd)
        val perUnit = kgPerUnit.multiply(price)
        val total = totalKg.multiply(price)
        return FitrahResult(
            totalFoodKgFormatted = fmt(totalKg, 2),
            perUnitAmountFormatted = fmt(perUnit, precision),
            totalAmountFormatted = fmt(total, precision)
        )
    }

    fun calculateUshr(
        rawHarvestQty: String,
        method: UshrMethod,
        rawUnitPrice: String,
        precision: Int = 2
    ): UshrResult? {
        val qty = parsePositiveOrNull(rawHarvestQty) ?: return null
        val dueQty = qty.multiply(method.rate)
        val unitPrice = parsePositiveOrNull(rawUnitPrice)
        val dueValue = unitPrice?.let { dueQty.multiply(it) }
        val pctDisplay = method.rate.multiply(BigDecimal("100")).stripTrailingZeros().toPlainString() + "%"
        return UshrResult(
            ratePercentFormatted = pctDisplay,
            dueQuantityFormatted = fmt(dueQty, precision),
            dueValueFormatted = dueValue?.let { fmt(it, precision) }
        )
    }

    private fun parseOrZero(raw: String): BigDecimal? {
        val norm = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (norm.isEmpty()) return BigDecimal.ZERO
        val bd = norm.toBigDecimalOrNull() ?: return null
        return if (bd < BigDecimal.ZERO) null else bd
    }

    private fun parsePositiveOrNull(raw: String): BigDecimal? {
        val norm = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (norm.isEmpty()) return null
        val bd = norm.toBigDecimalOrNull() ?: return null
        return if (bd <= BigDecimal.ZERO) null else bd
    }

    private fun fmt(value: BigDecimal, precision: Int): String =
        DigitFormatter.formatBigDecimal(
            value.setScale(precision.coerceIn(0, 6), RoundingMode.HALF_UP),
            precision = precision.coerceIn(0, 6),
            useGrouping = true
        )
}
