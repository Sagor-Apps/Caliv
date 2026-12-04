package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class GpaScale(val maxGpa: BigDecimal) {
    SCALE_4(BigDecimal("4.00")),
    SCALE_5(BigDecimal("5.00"))
}

data class GradePreset(
    val letter: String,
    val point: String
)

data class GpaCourseInput(
    val id: Int,
    val name: String = "",
    val credits: String = "",
    val gradePoint: String = ""
)

data class GpaResult(
    val termGpaFormatted: String,
    val cumulativeCgpaFormatted: String?,
    val totalTermCreditsFormatted: String,
    val totalAllCreditsFormatted: String,
    val totalQualityPointsFormatted: String,
    val validCourseCount: Int,
    val exceedsScale: Boolean
)

/**
 * Pure Kotlin GPA & Cumulative CGPA calculation engine supporting 4.0 (University) and 5.0 (SSC/HSC) scales.
 */
class GpaCalculatorEngine {

    private val mc = MathContext(16, RoundingMode.HALF_UP)

    fun presetsFor(scale: GpaScale): List<GradePreset> = when (scale) {
        GpaScale.SCALE_4 -> listOf(
            GradePreset("A+", "4.00"),
            GradePreset("A", "3.75"),
            GradePreset("A-", "3.50"),
            GradePreset("B+", "3.25"),
            GradePreset("B", "3.00"),
            GradePreset("B-", "2.75"),
            GradePreset("C+", "2.50"),
            GradePreset("C", "2.25"),
            GradePreset("D", "2.00"),
            GradePreset("F", "0.00")
        )
        GpaScale.SCALE_5 -> listOf(
            GradePreset("A+", "5.00"),
            GradePreset("A", "4.00"),
            GradePreset("A-", "3.50"),
            GradePreset("B", "3.00"),
            GradePreset("C", "2.00"),
            GradePreset("D", "1.00"),
            GradePreset("F", "0.00")
        )
    }

    fun calculate(
        courses: List<GpaCourseInput>,
        scale: GpaScale,
        includeCumulative: Boolean = false,
        rawPrevCgpa: String = "",
        rawPrevCredits: String = ""
    ): GpaResult? {
        var termCredits = BigDecimal.ZERO
        var termPoints = BigDecimal.ZERO
        var validCount = 0
        var exceedsScale = false

        for (course in courses) {
            val cred = parseNonNegative(course.credits) ?: continue
            val gp = parseNonNegative(course.gradePoint) ?: continue
            if (cred <= BigDecimal.ZERO) continue
            if (gp > scale.maxGpa) exceedsScale = true
            termCredits = termCredits.add(cred, mc)
            termPoints = termPoints.add(cred.multiply(gp, mc), mc)
            validCount++
        }

        if (validCount == 0 || termCredits <= BigDecimal.ZERO) {
            return null
        }

        val termGpa = termPoints.divide(termCredits, mc)

        var cumulativeCgpaFormatted: String? = null
        var allCredits = termCredits
        var allPoints = termPoints

        if (includeCumulative) {
            val prevCgpa = parseNonNegative(rawPrevCgpa)
            val prevCred = parseNonNegative(rawPrevCredits)
            if (prevCgpa != null && prevCred != null && prevCred > BigDecimal.ZERO) {
                if (prevCgpa > scale.maxGpa) exceedsScale = true
                allCredits = termCredits.add(prevCred, mc)
                allPoints = termPoints.add(prevCgpa.multiply(prevCred, mc), mc)
                val cgpa = allPoints.divide(allCredits, mc)
                cumulativeCgpaFormatted = formatGpa(cgpa)
            }
        }

        return GpaResult(
            termGpaFormatted = formatGpa(termGpa),
            cumulativeCgpaFormatted = cumulativeCgpaFormatted,
            totalTermCreditsFormatted = DigitFormatter.formatBigDecimal(termCredits, precision = 2),
            totalAllCreditsFormatted = DigitFormatter.formatBigDecimal(allCredits, precision = 2),
            totalQualityPointsFormatted = DigitFormatter.formatBigDecimal(allPoints, precision = 2),
            validCourseCount = validCount,
            exceedsScale = exceedsScale
        )
    }

    private fun formatGpa(value: BigDecimal): String =
        value.setScale(2, RoundingMode.HALF_UP).toPlainString()

    private fun parseNonNegative(raw: String): BigDecimal? {
        val clean = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (clean.isEmpty() || clean == ".") return null
        val bd = clean.toBigDecimalOrNull() ?: return null
        return if (bd < BigDecimal.ZERO) null else bd
    }
}
