package com.example.domain.engine

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.temporal.ChronoUnit

data class BengaliDate(
    val year: Int,
    val monthIndex: Int, // 1..12 (Boishakh = 1 .. Chaitra = 12)
    val day: Int,
    val seasonIndex: Int, // 1..6 (Grishmo = 1 .. Basanto = 6)
    val isLeapYear: Boolean,
    val daysInMonth: Int,
    val dayOfWeek: DayOfWeek
)

/**
 * Pure Kotlin Bangla Academy Revised Bengali Calendar (2019 revision) converter.
 * Rules:
 * - 1 Boishakh always corresponds to April 14 in the Gregorian calendar.
 * - Boishakh..Ashwin (months 1..6): 31 days each.
 * - Kartik..Magh & Chaitra (months 7..10, 12): 30 days each.
 * - Phalgun (month 11): 30 days in Gregorian leap years (matching Feb of that Bengali year), 29 days otherwise.
 */
class BengaliCalendarEngine {

    fun isBengaliLeapYear(bengaliYear: Int): Boolean {
        val gregorianYearWithFeb = bengaliYear + 594L
        return Year.isLeap(gregorianYearWithFeb)
    }

    fun daysInMonth(bengaliYear: Int, monthIndex: Int): Int {
        return when (monthIndex) {
            in 1..6 -> 31
            11 -> if (isBengaliLeapYear(bengaliYear)) 30 else 29
            in 7..10, 12 -> 30
            else -> 30
        }
    }

    fun toBengaliDate(gregorian: LocalDate): BengaliDate {
        val apr14ThisYear = LocalDate.of(gregorian.year, 4, 14)
        val bengaliYear = if (!gregorian.isBefore(apr14ThisYear)) {
            gregorian.year - 593
        } else {
            gregorian.year - 594
        }
        val yearStart = LocalDate.of(bengaliYear + 593, 4, 14)
        var remainingDays = ChronoUnit.DAYS.between(yearStart, gregorian).toInt()

        var month = 1
        while (month <= 12) {
            val len = daysInMonth(bengaliYear, month)
            if (remainingDays < len) {
                val day = remainingDays + 1
                val season = ((month - 1) / 2) + 1
                return BengaliDate(
                    year = bengaliYear,
                    monthIndex = month,
                    day = day,
                    seasonIndex = season,
                    isLeapYear = isBengaliLeapYear(bengaliYear),
                    daysInMonth = len,
                    dayOfWeek = gregorian.dayOfWeek
                )
            }
            remainingDays -= len
            month++
        }

        // Unreachable fallback
        return BengaliDate(
            year = bengaliYear,
            monthIndex = 12,
            day = 30,
            seasonIndex = 6,
            isLeapYear = isBengaliLeapYear(bengaliYear),
            daysInMonth = 30,
            dayOfWeek = gregorian.dayOfWeek
        )
    }

    fun toGregorianDate(bengaliYear: Int, monthIndex: Int, day: Int): LocalDate? {
        if (bengaliYear < 1 || bengaliYear > 9000) return null
        if (monthIndex !in 1..12) return null
        val maxDay = daysInMonth(bengaliYear, monthIndex)
        if (day !in 1..maxDay) return null

        var offset = 0L
        for (m in 1 until monthIndex) {
            offset += daysInMonth(bengaliYear, m)
        }
        offset += (day - 1)
        val yearStart = LocalDate.of(bengaliYear + 593, 4, 14)
        return yearStart.plusDays(offset)
    }
}
