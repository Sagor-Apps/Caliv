package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

enum class SpeedSolveTarget {
    SPEED,
    DISTANCE,
    TIME
}

enum class SpeedUnitOption(val symbol: String, val toMpsFactor: BigDecimal) {
    KMH("km/h", BigDecimal("0.2777777777777778")),
    MPH("mph", BigDecimal("0.44704")),
    MPS("m/s", BigDecimal.ONE),
    KNOT("kn", BigDecimal("0.5144444444444445"))
}

enum class DistanceUnitOption(val symbol: String, val toMetersFactor: BigDecimal) {
    KM("km", BigDecimal("1000")),
    MI("mi", BigDecimal("1609.344")),
    METER("m", BigDecimal.ONE)
}

data class SpeedCalculationResult(
    val primaryFormatted: String,
    val primaryUnitLabel: String,
    val kmhFormatted: String,
    val mphFormatted: String,
    val mpsFormatted: String,
    val kmFormatted: String,
    val milesFormatted: String,
    val hmsFormatted: String,
    val totalMinutesFormatted: String,
    val totalHoursFormatted: String
)

/**
 * Pure Kotlin Speed / Distance / Travel Time solver with full unit conversions.
 */
class SpeedCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)
    private val secPerHour = BigDecimal("3600")
    private val secPerMin = BigDecimal("60")

    fun calculate(
        target: SpeedSolveTarget,
        rawSpeed: String,
        speedUnit: SpeedUnitOption,
        rawDistance: String,
        distanceUnit: DistanceUnitOption,
        rawHours: String,
        rawMinutes: String,
        rawSeconds: String,
        precision: Int = 4
    ): SpeedCalculationResult? {
        val p = precision.coerceIn(2, 6)

        val speedMps: BigDecimal
        val distanceMeters: BigDecimal
        val totalSeconds: BigDecimal

        when (target) {
            SpeedSolveTarget.SPEED -> {
                val distVal = parsePositive(rawDistance) ?: return null
                val secs = parseTotalSeconds(rawHours, rawMinutes, rawSeconds) ?: return null
                if (secs <= BigDecimal.ZERO) return null
                distanceMeters = distVal.multiply(distanceUnit.toMetersFactor, mc)
                totalSeconds = secs
                speedMps = distanceMeters.divide(totalSeconds, mc)
            }
            SpeedSolveTarget.DISTANCE -> {
                val spdVal = parseNonNegativeOrNull(rawSpeed) ?: return null
                val secs = parseTotalSeconds(rawHours, rawMinutes, rawSeconds) ?: return null
                if (spdVal <= BigDecimal.ZERO || secs <= BigDecimal.ZERO) return null
                speedMps = spdVal.multiply(speedUnit.toMpsFactor, mc)
                totalSeconds = secs
                distanceMeters = speedMps.multiply(totalSeconds, mc)
            }
            SpeedSolveTarget.TIME -> {
                val spdVal = parseNonNegativeOrNull(rawSpeed) ?: return null
                val distVal = parsePositive(rawDistance) ?: return null
                if (spdVal <= BigDecimal.ZERO) return null
                speedMps = spdVal.multiply(speedUnit.toMpsFactor, mc)
                distanceMeters = distVal.multiply(distanceUnit.toMetersFactor, mc)
                totalSeconds = distanceMeters.divide(speedMps, mc)
            }
        }

        val kmh = speedMps.divide(SpeedUnitOption.KMH.toMpsFactor, mc)
        val mph = speedMps.divide(SpeedUnitOption.MPH.toMpsFactor, mc)
        val km = distanceMeters.divide(DistanceUnitOption.KM.toMetersFactor, mc)
        val miles = distanceMeters.divide(DistanceUnitOption.MI.toMetersFactor, mc)

        val maxDisplaySecs = BigDecimal.valueOf(999_999_999L * 3600L)
        val roundedSecs = totalSeconds
            .setScale(0, RoundingMode.HALF_UP)
            .coerceIn(BigDecimal.ZERO, maxDisplaySecs)
            .toLong()
        val h = roundedSecs / 3600L
        val m = (roundedSecs % 3600L) / 60L
        val s = roundedSecs % 60L
        val hms = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        val totalMin = totalSeconds.divide(secPerMin, mc)
        val totalHr = totalSeconds.divide(secPerHour, mc)

        val primaryValue: String
        val primaryUnit: String
        when (target) {
            SpeedSolveTarget.SPEED -> {
                val selectedSpeed = speedMps.divide(speedUnit.toMpsFactor, mc)
                primaryValue = DigitFormatter.formatBigDecimal(selectedSpeed, precision = p)
                primaryUnit = speedUnit.symbol
            }
            SpeedSolveTarget.DISTANCE -> {
                val selectedDist = distanceMeters.divide(distanceUnit.toMetersFactor, mc)
                primaryValue = DigitFormatter.formatBigDecimal(selectedDist, precision = p)
                primaryUnit = distanceUnit.symbol
            }
            SpeedSolveTarget.TIME -> {
                primaryValue = hms
                primaryUnit = ""
            }
        }

        return SpeedCalculationResult(
            primaryFormatted = primaryValue,
            primaryUnitLabel = primaryUnit,
            kmhFormatted = DigitFormatter.formatBigDecimal(kmh, precision = 2),
            mphFormatted = DigitFormatter.formatBigDecimal(mph, precision = 2),
            mpsFormatted = DigitFormatter.formatBigDecimal(speedMps, precision = 2),
            kmFormatted = DigitFormatter.formatBigDecimal(km, precision = 3),
            milesFormatted = DigitFormatter.formatBigDecimal(miles, precision = 3),
            hmsFormatted = hms,
            totalMinutesFormatted = DigitFormatter.formatBigDecimal(totalMin, precision = 2),
            totalHoursFormatted = DigitFormatter.formatBigDecimal(totalHr, precision = 2)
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

    private fun parseTotalSeconds(rawH: String, rawM: String, rawS: String): BigDecimal? {
        if (rawH.isBlank() && rawM.isBlank() && rawS.isBlank()) return null
        val h = parseNonNegativeOrNull(rawH) ?: BigDecimal.ZERO
        val m = parseNonNegativeOrNull(rawM) ?: BigDecimal.ZERO
        val s = parseNonNegativeOrNull(rawS) ?: BigDecimal.ZERO
        val total = h.multiply(secPerHour, mc).add(m.multiply(secPerMin, mc), mc).add(s, mc)
        return if (total > BigDecimal.ZERO) total else null
    }
}
