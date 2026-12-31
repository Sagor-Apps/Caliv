package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class ElectricityMode {
    APPLIANCE,
    METER_BILL
}

enum class PowerUnit { WATTS, KILOWATTS }

data class ElectricityBillResult(
    val totalUnitsKwhFormatted: String,
    val dailyKwhFormatted: String?,
    val monthlyEstKwhFormatted: String?,
    val energyCostFormatted: String,
    val fixedChargeFormatted: String,
    val vatAmountFormatted: String,
    val totalBillFormatted: String,
    val effectiveUnitRateFormatted: String
)

sealed interface ElectricityEvaluation {
    data class Valid(val result: ElectricityBillResult) : ElectricityEvaluation
    data object InvalidMeterRangeError : ElectricityEvaluation
}

/**
 * Pure Kotlin Electricity consumption and bill estimation engine.
 */
class ElectricityCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)
    private val thousand = BigDecimal("1000")
    private val hundred = BigDecimal("100")

    fun calculateAppliance(
        rawPower: String,
        powerUnit: PowerUnit,
        rawQuantity: String,
        rawHoursPerDay: String,
        rawDays: String,
        rawRatePerKwh: String,
        rawFixedCharge: String,
        rawVatPct: String,
        precision: Int = 2
    ): ElectricityBillResult? {
        val powerVal = parsePositive(rawPower) ?: return null
        val qty = (parsePositive(rawQuantity) ?: BigDecimal.ONE).coerceAtLeast(BigDecimal.ONE)
        val hours = parsePositive(rawHoursPerDay) ?: return null
        if (hours > BigDecimal("24")) return null
        val days = parsePositive(rawDays) ?: return null
        val rate = parseNonNegative(rawRatePerKwh)
        val fixed = parseNonNegative(rawFixedCharge)
        val vatPct = parseNonNegative(rawVatPct)

        val kw = when (powerUnit) {
            PowerUnit.WATTS -> powerVal.divide(thousand, mc)
            PowerUnit.KILOWATTS -> powerVal
        }
        val dailyKwh = kw.multiply(qty, mc).multiply(hours, mc)
        val totalKwh = dailyKwh.multiply(days, mc)
        val monthlyKwh = dailyKwh.multiply(BigDecimal("30"), mc)

        return buildBillResult(
            totalKwh = totalKwh,
            dailyKwh = dailyKwh,
            monthlyKwh = monthlyKwh,
            ratePerKwh = rate,
            fixedCharge = fixed,
            vatPct = vatPct,
            precision = precision
        )
    }

    fun calculateMeterBill(
        useMeterReadings: Boolean,
        rawPrevReading: String,
        rawCurrReading: String,
        rawDirectUnits: String,
        rawRatePerKwh: String,
        rawFixedCharge: String,
        rawVatPct: String,
        precision: Int = 2
    ): ElectricityEvaluation? {
        val totalKwh: BigDecimal = if (useMeterReadings) {
            val prev = parseNonNegativeOrNull(rawPrevReading) ?: return null
            val curr = parseNonNegativeOrNull(rawCurrReading) ?: return null
            if (curr < prev) return ElectricityEvaluation.InvalidMeterRangeError
            curr.subtract(prev, mc)
        } else {
            parseNonNegativeOrNull(rawDirectUnits) ?: return null
        }

        val rate = parseNonNegative(rawRatePerKwh)
        val fixed = parseNonNegative(rawFixedCharge)
        val vatPct = parseNonNegative(rawVatPct)

        return ElectricityEvaluation.Valid(
            buildBillResult(
                totalKwh = totalKwh,
                dailyKwh = null,
                monthlyKwh = null,
                ratePerKwh = rate,
                fixedCharge = fixed,
                vatPct = vatPct,
                precision = precision
            )
        )
    }

    private fun buildBillResult(
        totalKwh: BigDecimal,
        dailyKwh: BigDecimal?,
        monthlyKwh: BigDecimal?,
        ratePerKwh: BigDecimal,
        fixedCharge: BigDecimal,
        vatPct: BigDecimal,
        precision: Int
    ): ElectricityBillResult {
        val energyCost = totalKwh.multiply(ratePerKwh, mc)
        val subTotal = energyCost.add(fixedCharge, mc)
        val vat = subTotal.multiply(vatPct, mc).divide(hundred, mc)
        val total = subTotal.add(vat, mc)
        val effectiveRate = if (totalKwh > BigDecimal.ZERO) total.divide(totalKwh, mc) else BigDecimal.ZERO

        val dp = precision.coerceAtLeast(2)
        return ElectricityBillResult(
            totalUnitsKwhFormatted = DigitFormatter.formatBigDecimal(totalKwh, precision = dp),
            dailyKwhFormatted = dailyKwh?.let { DigitFormatter.formatBigDecimal(it, precision = dp) },
            monthlyEstKwhFormatted = monthlyKwh?.let { DigitFormatter.formatBigDecimal(it, precision = dp) },
            energyCostFormatted = DigitFormatter.formatBigDecimal(energyCost, precision = 2),
            fixedChargeFormatted = DigitFormatter.formatBigDecimal(fixedCharge, precision = 2),
            vatAmountFormatted = DigitFormatter.formatBigDecimal(vat, precision = 2),
            totalBillFormatted = DigitFormatter.formatBigDecimal(total, precision = 2),
            effectiveUnitRateFormatted = DigitFormatter.formatBigDecimal(effectiveRate, precision = 2)
        )
    }

    private fun parseNonNegativeOrNull(raw: String): BigDecimal? {
        val clean = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (clean.isEmpty() || clean == ".") return null
        val bd = clean.toBigDecimalOrNull() ?: return null
        return if (bd < BigDecimal.ZERO) null else bd
    }

    private fun parsePositive(raw: String): BigDecimal? {
        val bd = parseNonNegativeOrNull(raw) ?: return null
        return if (bd <= BigDecimal.ZERO) null else bd
    }

    private fun parseNonNegative(raw: String): BigDecimal =
        parseNonNegativeOrNull(raw) ?: BigDecimal.ZERO
}
