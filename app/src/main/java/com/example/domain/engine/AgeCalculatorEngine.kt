package com.example.domain.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

data class AgeCalculationResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalMonths: Long,
    val totalWeeks: Long,
    val remainingWeekDays: Long,
    val totalDays: Long,
    val totalHours: Long,
    val totalMinutes: Long,
    val nextBirthdayMonths: Int,
    val nextBirthdayDays: Int,
    val nextBirthdayTotalDays: Long,
    val nextBirthdayDate: LocalDate,
    val milestone10kDate: LocalDate,
    val birthDayOfWeek: DayOfWeek,
    val isBirthdayToday: Boolean
)

sealed interface AgeEvaluation {
    data class Valid(val result: AgeCalculationResult) : AgeEvaluation
    data object FutureBirthDateError : AgeEvaluation
}

enum class OlderPerson { FIRST, SECOND, SAME }

data class AgeDifferenceResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalMonths: Long,
    val totalWeeks: Long,
    val remainingWeekDays: Long,
    val totalDays: Long,
    val olderPerson: OlderPerson,
    val firstDayOfWeek: DayOfWeek,
    val secondDayOfWeek: DayOfWeek
)

/**
 * Pure Kotlin Age calculation engine with accurate leap-year handling.
 */
class AgeCalculatorEngine {

    fun calculate(birthDate: LocalDate, asOfDate: LocalDate): AgeEvaluation {
        if (birthDate.isAfter(asOfDate)) {
            return AgeEvaluation.FutureBirthDateError
        }

        val period = Period.between(birthDate, asOfDate)
        val totalDays = ChronoUnit.DAYS.between(birthDate, asOfDate)
        val totalMonths = ChronoUnit.MONTHS.between(birthDate, asOfDate)
        val totalWeeks = totalDays / 7L
        val remainingWeekDays = totalDays % 7L
        val totalHours = totalDays * 24L
        val totalMinutes = totalHours * 60L

        val isBirthdayToday = isBirthdayMatch(birthDate, asOfDate)
        val nextBirthdayDate = computeNextBirthday(birthDate, asOfDate)
        val nextBirthdayTotalDays = if (isBirthdayToday) {
            0L
        } else {
            ChronoUnit.DAYS.between(asOfDate, nextBirthdayDate)
        }
        val nextPeriod = if (isBirthdayToday) {
            Period.ZERO
        } else {
            Period.between(asOfDate, nextBirthdayDate)
        }

        return AgeEvaluation.Valid(
            AgeCalculationResult(
                years = period.years,
                months = period.months,
                days = period.days,
                totalMonths = totalMonths,
                totalWeeks = totalWeeks,
                remainingWeekDays = remainingWeekDays,
                totalDays = totalDays,
                totalHours = totalHours,
                totalMinutes = totalMinutes,
                nextBirthdayMonths = nextPeriod.months,
                nextBirthdayDays = nextPeriod.days,
                nextBirthdayTotalDays = nextBirthdayTotalDays,
                nextBirthdayDate = if (isBirthdayToday) asOfDate else nextBirthdayDate,
                milestone10kDate = runCatching { birthDate.plusDays(10_000L) }.getOrDefault(LocalDate.MAX),
                birthDayOfWeek = birthDate.dayOfWeek,
                isBirthdayToday = isBirthdayToday
            )
        )
    }

    fun calculateAgeDifference(firstBirthDate: LocalDate, secondBirthDate: LocalDate): AgeDifferenceResult {
        val older = when {
            firstBirthDate.isBefore(secondBirthDate) -> OlderPerson.FIRST
            secondBirthDate.isBefore(firstBirthDate) -> OlderPerson.SECOND
            else -> OlderPerson.SAME
        }
        val (earlier, later) = if (!firstBirthDate.isAfter(secondBirthDate)) {
            firstBirthDate to secondBirthDate
        } else {
            secondBirthDate to firstBirthDate
        }
        val period = Period.between(earlier, later)
        val totalDays = ChronoUnit.DAYS.between(earlier, later)
        val totalMonths = ChronoUnit.MONTHS.between(earlier, later)
        return AgeDifferenceResult(
            years = period.years,
            months = period.months,
            days = period.days,
            totalMonths = totalMonths,
            totalWeeks = totalDays / 7L,
            remainingWeekDays = totalDays % 7L,
            totalDays = totalDays,
            olderPerson = older,
            firstDayOfWeek = firstBirthDate.dayOfWeek,
            secondDayOfWeek = secondBirthDate.dayOfWeek
        )
    }

    private fun isBirthdayMatch(birthDate: LocalDate, asOfDate: LocalDate): Boolean {
        if (birthDate.month == asOfDate.month && birthDate.dayOfMonth == asOfDate.dayOfMonth) {
            return true
        }
        // Handle Feb 29 birthday in a non-leap year as Feb 28 celebration if desired,
        // or March 1. Standard civil convention in South Asia/international: Feb 28 in non-leap year.
        return birthDate.monthValue == 2 && birthDate.dayOfMonth == 29 &&
            !asOfDate.isLeapYear && asOfDate.monthValue == 2 && asOfDate.dayOfMonth == 28
    }

    private fun computeNextBirthday(birthDate: LocalDate, asOfDate: LocalDate): LocalDate {
        val candidate = birthdayInYear(birthDate, asOfDate.year)
        return if (!candidate.isAfter(asOfDate) && asOfDate.year < java.time.Year.MAX_VALUE) {
            birthdayInYear(birthDate, asOfDate.year + 1)
        } else {
            candidate
        }
    }

    private fun birthdayInYear(birthDate: LocalDate, year: Int): LocalDate {
        return if (birthDate.monthValue == 2 && birthDate.dayOfMonth == 29 && !java.time.Year.isLeap(year.toLong())) {
            LocalDate.of(year, 2, 28)
        } else {
            LocalDate.of(year, birthDate.monthValue, birthDate.dayOfMonth)
        }
    }
}
