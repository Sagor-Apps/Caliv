package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.RoundingMode

enum class BmiWeightUnit { KG, LB }
enum class BmiHeightUnit { CM, FT_IN }
enum class BmiSex { MALE, FEMALE }

enum class BmiCategory {
    UNDERWEIGHT,
    NORMAL,
    OVERWEIGHT,
    OBESE
}

data class BmiResult(
    val bmi: Double,
    val bmiFormatted: String,
    val category: BmiCategory,
    val bmiPrimeFormatted: String,
    val weightKg: Double,
    val heightCm: Double,
    val healthyMinFormatted: String,
    val healthyMaxFormatted: String,
    val idealWeightFormatted: String,
    val deltaKg: Double,
    val deltaFormatted: String,
    val isHealthy: Boolean
)

data class BmrResult(
    val bmrCalories: Int,
    val sedentaryCalories: Int,
    val moderateCalories: Int,
    val activeCalories: Int
)

/**
 * Pure Kotlin BMI (Body Mass Index) & BMR calculation engine supporting kg/lb & cm/ft+in inputs.
 */
class BmiCalculatorEngine {

    fun calculate(
        rawWeight: String,
        weightUnit: BmiWeightUnit,
        rawHeightCm: String,
        rawFeet: String,
        rawInches: String,
        heightUnit: BmiHeightUnit
    ): BmiResult? {
        val wClean = DigitFormatter.fromBanglaDigits(rawWeight).trim().replace(",", "")
        val weightVal = wClean.toDoubleOrNull() ?: return null
        if (weightVal <= 0.0 || weightVal > 1000.0) return null

        val weightKg = when (weightUnit) {
            BmiWeightUnit.KG -> weightVal
            BmiWeightUnit.LB -> weightVal * KG_PER_LB
        }

        val heightCm = when (heightUnit) {
            BmiHeightUnit.CM -> {
                val cm = DigitFormatter.fromBanglaDigits(rawHeightCm).trim().replace(",", "").toDoubleOrNull()
                    ?: return null
                cm
            }
            BmiHeightUnit.FT_IN -> {
                val ft = DigitFormatter.fromBanglaDigits(rawFeet).trim().replace(",", "").toDoubleOrNull() ?: 0.0
                val inch = DigitFormatter.fromBanglaDigits(rawInches).trim().replace(",", "").toDoubleOrNull() ?: 0.0
                (ft * 12.0 + inch) * CM_PER_INCH
            }
        }
        if (heightCm < 30.0 || heightCm > 300.0) return null

        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)
        if (bmi.isNaN() || bmi.isInfinite()) return null

        val category = when {
            bmi < 18.5 -> BmiCategory.UNDERWEIGHT
            bmi < 25.0 -> BmiCategory.NORMAL
            bmi < 30.0 -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESE
        }

        val minHealthyKg = 18.5 * heightM * heightM
        val maxHealthyKg = 24.9 * heightM * heightM
        val idealKg = 22.0 * heightM * heightM
        val displayMin = if (weightUnit == BmiWeightUnit.KG) minHealthyKg else minHealthyKg / KG_PER_LB
        val displayMax = if (weightUnit == BmiWeightUnit.KG) maxHealthyKg else maxHealthyKg / KG_PER_LB
        val displayIdeal = if (weightUnit == BmiWeightUnit.KG) idealKg else idealKg / KG_PER_LB

        val deltaKg = when {
            weightKg < minHealthyKg -> minHealthyKg - weightKg
            weightKg > maxHealthyKg -> maxHealthyKg - weightKg
            else -> 0.0
        }
        val displayDelta = if (weightUnit == BmiWeightUnit.KG) deltaKg else deltaKg / KG_PER_LB

        val bmiPrime = bmi / 25.0

        return BmiResult(
            bmi = bmi,
            bmiFormatted = formatFixed1(bmi),
            category = category,
            bmiPrimeFormatted = formatFixed2(bmiPrime),
            weightKg = weightKg,
            heightCm = heightCm,
            healthyMinFormatted = formatFixed1(displayMin),
            healthyMaxFormatted = formatFixed1(displayMax),
            idealWeightFormatted = formatFixed1(displayIdeal),
            deltaKg = deltaKg,
            deltaFormatted = formatFixed1(kotlin.math.abs(displayDelta)),
            isHealthy = category == BmiCategory.NORMAL
        )
    }

    /**
     * Mifflin-St Jeor Basal Metabolic Rate (kcal/day) and activity multipliers.
     */
    fun calculateBmr(
        weightKg: Double,
        heightCm: Double,
        rawAgeYears: String,
        sex: BmiSex
    ): BmrResult? {
        val age = DigitFormatter.fromBanglaDigits(rawAgeYears).trim().toIntOrNull() ?: return null
        if (age !in 5..120) return null
        val sexOffset = if (sex == BmiSex.MALE) 5.0 else -161.0
        val bmr = (10.0 * weightKg + 6.25 * heightCm - 5.0 * age + sexOffset).coerceAtLeast(300.0)
        return BmrResult(
            bmrCalories = kotlin.math.round(bmr).toInt(),
            sedentaryCalories = kotlin.math.round(bmr * 1.2).toInt(),
            moderateCalories = kotlin.math.round(bmr * 1.55).toInt(),
            activeCalories = kotlin.math.round(bmr * 1.725).toInt()
        )
    }

    private fun formatFixed1(value: Double): String =
        BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).toPlainString()

    private fun formatFixed2(value: Double): String =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString()

    companion object {
        private const val KG_PER_LB = 0.45359237
        private const val CM_PER_INCH = 2.54
    }
}
