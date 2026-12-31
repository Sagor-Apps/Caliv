package com.example.domain.engine

import java.time.DayOfWeek
import java.time.LocalDate

enum class HijriCalDirection { GREGORIAN_TO_HIJRI, HIJRI_TO_GREGORIAN }

data class HijriDateResult(
    val day: Int,
    val month: Int,
    val year: Int,
    val daysInMonth: Int,
    val dayOfWeek: DayOfWeek
)

data class IslamicOccasionItem(
    val id: String,
    val hijriDay: Int,
    val hijriMonth: Int,
    val gregorianDate: LocalDate
)

class HijriCalendarEngine {

    fun gregorianToHijri(date: LocalDate, adjustmentDays: Int = 0): HijriDateResult {
        val shifted = date.plusDays(adjustmentDays.toLong())
        val jdn = gregorianToJulianDay(shifted.year, shifted.monthValue, shifted.dayOfMonth)
        val (hYear, hMonth, hDay) = julianDayToHijri(jdn)
        return HijriDateResult(
            day = hDay,
            month = hMonth,
            year = hYear,
            daysInMonth = daysInHijriMonth(hYear, hMonth),
            dayOfWeek = date.dayOfWeek
        )
    }

    fun hijriToGregorian(
        hijriYear: Int,
        hijriMonth: Int,
        hijriDay: Int,
        adjustmentDays: Int = 0
    ): LocalDate? {
        if (hijriYear !in 1..3000 || hijriMonth !in 1..12) return null
        val maxDay = daysInHijriMonth(hijriYear, hijriMonth)
        if (hijriDay !in 1..maxDay) return null
        val jdn = hijriToJulianDay(hijriYear, hijriMonth, hijriDay)
        val baseGregorian = julianDayToGregorian(jdn)
        return baseGregorian.minusDays(adjustmentDays.toLong())
    }

    fun daysInHijriMonth(hijriYear: Int, hijriMonth: Int): Int = when {
        hijriMonth % 2 == 1 -> 30
        hijriMonth < 12 -> 29
        isHijriLeapYear(hijriYear) -> 30
        else -> 29
    }

    fun isHijriLeapYear(hijriYear: Int): Boolean =
        ((11 * hijriYear + 14) % 30) < 11

    fun occasionsForHijriYear(hijriYear: Int, adjustmentDays: Int = 0): List<IslamicOccasionItem> {
        val specs = listOf(
            Triple("new_year", 1, 1),
            Triple("ashura", 10, 1),
            Triple("rabi_awal", 12, 3),
            Triple("miraj", 27, 7),
            Triple("barat", 15, 8),
            Triple("ramadan_start", 1, 9),
            Triple("qadr", 27, 9),
            Triple("eid_fitr", 1, 10),
            Triple("arafah", 9, 12),
            Triple("eid_adha", 10, 12)
        )
        return specs.mapNotNull { (id, day, month) ->
            hijriToGregorian(hijriYear, month, day, adjustmentDays)?.let { gDate ->
                IslamicOccasionItem(
                    id = id,
                    hijriDay = day,
                    hijriMonth = month,
                    gregorianDate = gDate
                )
            }
        }
    }

    private fun gregorianToJulianDay(year: Int, month: Int, day: Int): Long {
        val y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        val a = (14L - m) / 12L
        val yAdj = y + 4800L - a
        val mAdj = m + 12L * a - 3L
        return d + (153L * mAdj + 2L) / 5L + 365L * yAdj + yAdj / 4L - yAdj / 100L + yAdj / 400L - 32045L
    }

    private fun julianDayToGregorian(jdn: Long): LocalDate {
        val a = jdn + 32044L
        val b = (4L * a + 3L) / 146097L
        val c = a - (146097L * b) / 4L
        val d = (4L * c + 3L) / 1461L
        val e = c - (1461L * d) / 4L
        val m = (5L * e + 2L) / 153L
        val day = (e - (153L * m + 2L) / 5L + 1L).toInt()
        val month = (m + 3L - 12L * (m / 10L)).toInt()
        val year = (100L * b + d - 4800L + m / 10L).toInt()
        return LocalDate.of(year, month, day)
    }

    private fun julianDayToHijri(jdn: Long): Triple<Int, Int, Int> {
        var l = jdn - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        l = l - 10631L * n + 354L
        val j = ((10985L - l) / 5316L) * ((50L * l) / 17719L) +
            (l / 5670L) * ((43L * l) / 15238L)
        l = l - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val month = ((24L * l) / 709L).toInt()
        val day = (l - (709L * month) / 24L).toInt()
        val year = (30L * n + j - 30L).toInt()
        return Triple(year, month.coerceIn(1, 12), day.coerceIn(1, 30))
    }

    private fun hijriToJulianDay(year: Int, month: Int, day: Int): Long {
        val y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        return ((11L * y + 3L) / 30L) + 354L * y + 30L * m - ((m - 1L) / 2L) + d + 1948440L - 385L
    }
}
