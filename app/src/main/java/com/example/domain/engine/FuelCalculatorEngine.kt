package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class FuelCalcMode {
    TRIP_COST,
    MILEAGE
}

enum class FuelDistanceUnit { KM, MILES }
enum class FuelEfficiencyUnit { KM_PER_LITER, LITERS_PER_100KM, MPG_US }
enum class FuelVolumeUnit { LITERS, GALLONS_US }

data class FuelTripCostResult(
    val fuelNeededLitersFormatted: String,
    val fuelNeededGallonsFormatted: String,
    val totalCostFormatted: String?,
    val costPerKmFormatted: String?,
    val costPer100KmFormatted: String?
)

data class FuelMileageResult(
    val kmPerLiterFormatted: String,
    val litersPer100KmFormatted: String,
    val mpgUsFormatted: String,
    val totalCostFormatted: String?,
    val costPerKmFormatted: String?
)

/**
 * Pure Kotlin Fuel consumption, mileage, distance, and trip cost calculator engine.
 */
class FuelCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)
    private val kmPerMile = BigDecimal("1.609344")
    private val litersPerGallonUs = BigDecimal("3.785411784")
    private val hundred = BigDecimal("100")

    fun calculateTripCost(
        rawDistance: String,
        distanceUnit: FuelDistanceUnit,
        rawEfficiency: String,
        efficiencyUnit: FuelEfficiencyUnit,
        rawPricePerUnit: String,
        pricePerVolumeUnit: FuelVolumeUnit,
        precision: Int = 2
    ): FuelTripCostResult? {
        val dist = parsePositive(rawDistance) ?: return null
        val eff = parsePositive(rawEfficiency) ?: return null

        val distKm = when (distanceUnit) {
            FuelDistanceUnit.KM -> dist
            FuelDistanceUnit.MILES -> dist.multiply(kmPerMile, mc)
        }

        val litersNeeded: BigDecimal = when (efficiencyUnit) {
            FuelEfficiencyUnit.KM_PER_LITER -> distKm.divide(eff, mc)
            FuelEfficiencyUnit.LITERS_PER_100KM -> distKm.multiply(eff, mc).divide(hundred, mc)
            FuelEfficiencyUnit.MPG_US -> {
                val distMiles = distKm.divide(kmPerMile, mc)
                val gallons = distMiles.divide(eff, mc)
                gallons.multiply(litersPerGallonUs, mc)
            }
        }
        val gallonsNeeded = litersNeeded.divide(litersPerGallonUs, mc)

        val price = parseNonNegativeOrNull(rawPricePerUnit)
        val totalCost = price?.let { p ->
            when (pricePerVolumeUnit) {
                FuelVolumeUnit.LITERS -> litersNeeded.multiply(p, mc)
                FuelVolumeUnit.GALLONS_US -> gallonsNeeded.multiply(p, mc)
            }
        }
        val costPerKm = totalCost?.divide(distKm, mc)
        val costPer100Km = costPerKm?.multiply(hundred, mc)

        val dp = precision.coerceAtLeast(2)
        return FuelTripCostResult(
            fuelNeededLitersFormatted = DigitFormatter.formatBigDecimal(litersNeeded, precision = dp),
            fuelNeededGallonsFormatted = DigitFormatter.formatBigDecimal(gallonsNeeded, precision = dp),
            totalCostFormatted = totalCost?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            costPerKmFormatted = costPerKm?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            costPer100KmFormatted = costPer100Km?.let { DigitFormatter.formatBigDecimal(it, precision = 2) }
        )
    }

    fun calculateMileage(
        rawDistance: String,
        distanceUnit: FuelDistanceUnit,
        rawFuelUsed: String,
        fuelUnit: FuelVolumeUnit,
        rawPricePerUnit: String,
        precision: Int = 2
    ): FuelMileageResult? {
        val dist = parsePositive(rawDistance) ?: return null
        val fuel = parsePositive(rawFuelUsed) ?: return null

        val distKm = when (distanceUnit) {
            FuelDistanceUnit.KM -> dist
            FuelDistanceUnit.MILES -> dist.multiply(kmPerMile, mc)
        }
        val liters = when (fuelUnit) {
            FuelVolumeUnit.LITERS -> fuel
            FuelVolumeUnit.GALLONS_US -> fuel.multiply(litersPerGallonUs, mc)
        }

        val kmPerL = distKm.divide(liters, mc)
        val lPer100Km = liters.multiply(hundred, mc).divide(distKm, mc)
        val distMiles = distKm.divide(kmPerMile, mc)
        val gallons = liters.divide(litersPerGallonUs, mc)
        val mpgUs = distMiles.divide(gallons, mc)

        val price = parseNonNegativeOrNull(rawPricePerUnit)
        val totalCost = price?.multiply(fuel, mc)
        val costPerKm = totalCost?.divide(distKm, mc)

        val dp = precision.coerceAtLeast(2)
        return FuelMileageResult(
            kmPerLiterFormatted = DigitFormatter.formatBigDecimal(kmPerL, precision = dp),
            litersPer100KmFormatted = DigitFormatter.formatBigDecimal(lPer100Km, precision = dp),
            mpgUsFormatted = DigitFormatter.formatBigDecimal(mpgUs, precision = dp),
            totalCostFormatted = totalCost?.let { DigitFormatter.formatBigDecimal(it, precision = 2) },
            costPerKmFormatted = costPerKm?.let { DigitFormatter.formatBigDecimal(it, precision = 2) }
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
}
