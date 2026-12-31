package com.example.domain.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

data class DateDiffResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val remainingWeekDays: Long,
    val weekdaysCount: Long,
    val weekendDaysCount: Long,
    val isReversed: Boolean
)

data class DateAddSubResult(
    val resultDate: LocalDate,
    val dayOfWeek: DayOfWeek,
    val totalDaysDelta: Long
)

/**
 * Pure Kotlin Date calculator engine supporting:
 * 1) Exact calendar difference & weekday/weekend counts between two dates
 * 2) Adding or subtracting years, months, weeks, and days from a base date
 */
class DateCalculatorEngine {

    fun calculateDifference(startDate: LocalDate, endDate: LocalDate): DateDiffResult {
        val isReversed = startDate.isAfter(endDate)
        val (from, to) = if (isReversed) endDate to startDate else startDate to endDate

        val period = Period.between(from, to)
        val totalDays = ChronoUnit.DAYS.between(from, to)
        val weekdays = countWeekdaysBetween(from, to)
        val weekends = totalDays - weekdays

        return DateDiffResult(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            totalWeeks = totalDays / 7L,
            remainingWeekDays = totalDays % 7L,
            weekdaysCount = weekdays,
            weekendDaysCount = weekends,
            isReversed = isReversed
        )
    }

    fun addOrSubtract(
        baseDate: LocalDate,
        years: Int,
        months: Int,
        weeks: Int,
        days: Int,
        isAdd: Boolean
    ): DateAddSubResult {
        val y = years.coerceIn(0, 10_000).toLong()
        val m = months.coerceIn(0, 120_000).toLong()
        val w = weeks.coerceIn(0, 500_000).toLong()
        val d = days.coerceIn(0, 3_650_000).toLong()

        val result = runCatching {
            if (isAdd) {
                baseDate.plusYears(y).plusMonths(m).plusWeeks(w).plusDays(d)
            } else {
                baseDate.minusYears(y).minusMonths(m).minusWeeks(w).minusDays(d)
            }
        }.getOrElse {
            if (isAdd) LocalDate.MAX else LocalDate.MIN
        }
        val delta = ChronoUnit.DAYS.between(baseDate, result)
        return DateAddSubResult(
            resultDate = result,
            dayOfWeek = result.dayOfWeek,
            totalDaysDelta = delta
        )
    }

    /**
     * O(1) weekday count over [from, to) (Mon..Fri).
     */
    private fun countWeekdaysBetween(from: LocalDate, to: LocalDate): Long {
        val totalDays = ChronoUnit.DAYS.between(from, to)
        if (totalDays <= 0L) return 0L
        val fullWeeks = totalDays / 7L
        val extraDays = (totalDays % 7L).toInt()
        var weekdays = fullWeeks * 5L
        var currentDow = from.dayOfWeek
        repeat(extraDays) {
            if (currentDow != DayOfWeek.SATURDAY && currentDow != DayOfWeek.SUNDAY) {
                weekdays++
            }
            currentDow = currentDow.plus(1)
        }
        return weekdays
    }
}
