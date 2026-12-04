package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.Duration
import java.time.LocalDateTime

enum class TimeUnitOption(val secondsFactor: BigDecimal) {
    SECONDS(BigDecimal.ONE),
    MINUTES(BigDecimal("60")),
    HOURS(BigDecimal("3600")),
    DAYS(BigDecimal("86400")),
    WEEKS(BigDecimal("604800")),
    // Average Gregorian month (365.2425 / 12 days) and year (365.2425 days)
    MONTHS(BigDecimal("2629746")),
    YEARS(BigDecimal("31556952"))
}

data class HmsDuration(
    val hours: Long,
    val minutes: Long,
    val seconds: Long
) {
    fun toTotalSeconds(): Long = hours * 3600L + minutes * 60L + seconds
}

data class TimeBreakdown(
    val isNegative: Boolean,
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val totalHours: Long,
    val totalMinutes: Long,
    val totalSeconds: Long
)

/**
 * Pure Kotlin Time calculation engine supporting:
 * (a) Add/subtract HH:MM:SS
 * (b) Difference between two date-times
 * (c) Unit conversion between seconds, minutes, hours, days, weeks, months, years
 */
class TimeCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)

    fun addOrSubtractHms(
        first: HmsDuration,
        second: HmsDuration,
        isAdd: Boolean
    ): TimeBreakdown {
        val s1 = first.toTotalSeconds()
        val s2 = second.toTotalSeconds()
        val total = if (isAdd) s1 + s2 else s1 - s2
        return fromTotalSeconds(total)
    }

    fun differenceBetween(start: LocalDateTime, end: LocalDateTime): TimeBreakdown {
        val totalSeconds = Duration.between(start, end).seconds
        return fromTotalSeconds(totalSeconds)
    }

    fun fromTotalSeconds(totalSecondsSigned: Long): TimeBreakdown {
        val isNegative = totalSecondsSigned < 0
        val absTotal = kotlin.math.abs(totalSecondsSigned)
        val days = absTotal / 86400L
        val remAfterDays = absTotal % 86400L
        val hours = remAfterDays / 3600L
        val remAfterHours = remAfterDays % 3600L
        val minutes = remAfterHours / 60L
        val seconds = remAfterHours % 60L

        return TimeBreakdown(
            isNegative = isNegative,
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            totalHours = absTotal / 3600L,
            totalMinutes = absTotal / 60L,
            totalSeconds = totalSecondsSigned
        )
    }

    fun convertUnit(
        rawValue: String,
        fromUnit: TimeUnitOption,
        toUnit: TimeUnitOption,
        precision: Int = 6
    ): String? {
        val clean = DigitFormatter.fromBanglaDigits(rawValue).trim().replace(",", "")
        if (clean.isEmpty() || clean == ".") return null
        val input = clean.toBigDecimalOrNull() ?: return null
        val inSeconds = input.multiply(fromUnit.secondsFactor, mc)
        val converted = inSeconds.divide(toUnit.secondsFactor, mc)
        return DigitFormatter.formatBigDecimal(converted, precision = precision)
    }

    fun convertAllUnits(rawValue: String, fromUnit: TimeUnitOption, precision: Int = 4): Map<TimeUnitOption, String> {
        val clean = DigitFormatter.fromBanglaDigits(rawValue).trim().replace(",", "")
        val input = clean.toBigDecimalOrNull() ?: return emptyMap()
        val inSeconds = input.multiply(fromUnit.secondsFactor, mc)
        return TimeUnitOption.entries.associateWith { unit ->
            val converted = inSeconds.divide(unit.secondsFactor, mc)
            DigitFormatter.formatBigDecimal(converted, precision = precision)
        }
    }
}
