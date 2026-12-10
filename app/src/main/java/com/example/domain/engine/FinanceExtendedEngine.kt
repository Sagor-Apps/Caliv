package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.pow

enum class InterestType {
    SIMPLE,
    COMPOUND
}

data class InterestCalculationResult(
    val maturityAmount: String,
    val totalInterest: String,
    val totalPrincipal: String,
    val effectiveAnnualPct: String,
    val principalRatio: Float
)

data class VatTaxResult(
    val primaryAmount: String,
    val baseAmount: String,
    val taxAmount: String,
    val grossAmount: String
)

data class ProfitLossResult(
    val profitOrLossAmount: String,
    val profitOrLossPct: String,
    val marginPct: String,
    val markupPct: String,
    val isProfit: Boolean,
    val isBreakEven: Boolean
)

data class SavingsResult(
    val futureValue: String,
    val totalDeposited: String,
    val totalInterest: String,
    val principalRatio: Float
)

enum class SalaryBasis {
    MONTHLY,
    WEEKLY,
    DAILY,
    HOURLY
}

data class SalaryResult(
    val yearly: String,
    val monthly: String,
    val weekly: String,
    val daily: String,
    val hourly: String,
    val overtimePay: String,
    val totalWithOvertime: String
)

/**
 * Pure Kotlin Finance math engine covering Simple & Compound Interest,
 * VAT/Tax (inclusive & exclusive), Profit & Loss, Savings, and Salary + Overtime.
 */
class FinanceExtendedEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)
    private val hundred = BigDecimal("100")

    fun calculateInterest(
        rawPrincipal: String,
        rawAnnualRatePct: String,
        years: Int,
        extraMonths: Int,
        interestType: InterestType,
        frequency: CompoundFrequency,
        precision: Int = 2
    ): InterestCalculationResult? {
        val principal = parseDecimalOrNull(rawPrincipal) ?: return null
        if (principal <= BigDecimal.ZERO) return null
        val rate = parseNonNegative(rawAnnualRatePct)
        val totalMonths = years.coerceAtLeast(0) * 12 + extraMonths.coerceAtLeast(0)
        if (totalMonths <= 0) return null

        val tYears = totalMonths.toDouble() / 12.0
        val pVal = principal.toDouble()
        val rDecimal = rate.toDouble() / 100.0

        val maturityVal: Double
        if (rDecimal <= 0.0) {
            maturityVal = pVal
        } else if (interestType == InterestType.SIMPLE) {
            maturityVal = pVal * (1.0 + rDecimal * tYears)
        } else {
            val n = frequency.periodsPerYear.toDouble()
            maturityVal = pVal * (1.0 + rDecimal / n).pow(n * tYears)
        }

        if (!maturityVal.isFinite() || !pVal.isFinite()) return null
        val interestVal = (maturityVal - pVal).coerceAtLeast(0.0)
        if (!interestVal.isFinite()) return null
        val ratio = if (maturityVal > 0.0) (pVal / maturityVal).toFloat().coerceIn(0f, 1f) else 1f
        val effectiveAnnual = if (interestType == InterestType.SIMPLE || rDecimal <= 0.0) {
            rate.toDouble()
        } else {
            val n = frequency.periodsPerYear.toDouble()
            ((1.0 + rDecimal / n).pow(n) - 1.0) * 100.0
        }
        if (!effectiveAnnual.isFinite()) return null

        val p = precision.coerceAtLeast(2)
        return InterestCalculationResult(
            maturityAmount = DigitFormatter.formatBigDecimal(BigDecimal.valueOf(maturityVal), precision = p),
            totalInterest = DigitFormatter.formatBigDecimal(BigDecimal.valueOf(interestVal), precision = p),
            totalPrincipal = DigitFormatter.formatBigDecimal(principal, precision = p),
            effectiveAnnualPct = DigitFormatter.formatBigDecimal(BigDecimal.valueOf(effectiveAnnual), precision = 2),
            principalRatio = ratio
        )
    }

    fun calculateVatTax(
        rawAmount: String,
        rawTaxRatePct: String,
        isInclusive: Boolean,
        precision: Int = 2
    ): VatTaxResult? {
        val amount = parseDecimalOrNull(rawAmount) ?: return null
        if (amount < BigDecimal.ZERO) return null
        val rate = parseNonNegative(rawTaxRatePct)
        val p = precision.coerceAtLeast(2)

        val base: BigDecimal
        val tax: BigDecimal
        val gross: BigDecimal
        val primary: BigDecimal

        if (isInclusive) {
            gross = amount
            val divisor = BigDecimal.ONE.add(rate.divide(hundred, mc), mc)
            base = gross.divide(divisor, mc)
            tax = gross.subtract(base, mc)
            primary = base
        } else {
            base = amount
            tax = base.multiply(rate, mc).divide(hundred, mc)
            gross = base.add(tax, mc)
            primary = gross
        }

        return VatTaxResult(
            primaryAmount = DigitFormatter.formatBigDecimal(primary, precision = p),
            baseAmount = DigitFormatter.formatBigDecimal(base, precision = p),
            taxAmount = DigitFormatter.formatBigDecimal(tax, precision = p),
            grossAmount = DigitFormatter.formatBigDecimal(gross, precision = p)
        )
    }

    fun calculateProfitLoss(
        rawCostPrice: String,
        rawSellingPrice: String,
        precision: Int = 2
    ): ProfitLossResult? {
        val cp = parseDecimalOrNull(rawCostPrice) ?: return null
        val sp = parseDecimalOrNull(rawSellingPrice) ?: return null
        if (cp <= BigDecimal.ZERO || sp < BigDecimal.ZERO) return null

        val diff = sp.subtract(cp, mc)
        val absDiff = diff.abs()
        val isProfit = diff > BigDecimal.ZERO
        val isBreakEven = diff.compareTo(BigDecimal.ZERO) == 0

        val pctOfCost = absDiff.multiply(hundred, mc).divide(cp, mc)
        val marginPct = if (sp > BigDecimal.ZERO) {
            diff.multiply(hundred, mc).divide(sp, mc)
        } else {
            BigDecimal.ZERO
        }
        val markupPct = diff.multiply(hundred, mc).divide(cp, mc)
        val p = precision.coerceAtLeast(2)

        return ProfitLossResult(
            profitOrLossAmount = DigitFormatter.formatBigDecimal(absDiff, precision = p),
            profitOrLossPct = DigitFormatter.formatBigDecimal(pctOfCost, precision = 2),
            marginPct = DigitFormatter.formatBigDecimal(marginPct, precision = 2),
            markupPct = DigitFormatter.formatBigDecimal(markupPct, precision = 2),
            isProfit = isProfit,
            isBreakEven = isBreakEven
        )
    }

    fun calculateSavings(
        rawInitialDeposit: String,
        rawMonthlyContribution: String,
        rawAnnualRatePct: String,
        years: Int,
        extraMonths: Int = 0,
        precision: Int = 2
    ): SavingsResult? {
        val initial = parseDecimalOrNull(rawInitialDeposit) ?: BigDecimal.ZERO
        val monthly = parseDecimalOrNull(rawMonthlyContribution) ?: BigDecimal.ZERO
        if (initial < BigDecimal.ZERO || monthly < BigDecimal.ZERO) return null
        if (initial == BigDecimal.ZERO && monthly == BigDecimal.ZERO) return null

        val months = years.coerceAtLeast(0) * 12 + extraMonths.coerceAtLeast(0)
        if (months <= 0) return null

        val rateAnnual = parseNonNegative(rawAnnualRatePct).toDouble()
        val r = rateAnnual / 100.0 / 12.0
        val pInit = initial.toDouble()
        val pmt = monthly.toDouble()

        val fv: Double = if (r <= 0.0) {
            pInit + pmt * months
        } else {
            val growth = (1.0 + r).pow(months.toDouble())
            pInit * growth + pmt * ((growth - 1.0) / r)
        }
        if (!fv.isFinite()) return null

        val totalDep = pInit + pmt * months
        val interest = (fv - totalDep).coerceAtLeast(0.0)
        if (!totalDep.isFinite() || !interest.isFinite()) return null
        val ratio = if (fv > 0.0) (totalDep / fv).toFloat().coerceIn(0f, 1f) else 1f
        val p = precision.coerceAtLeast(2)

        return SavingsResult(
            futureValue = DigitFormatter.formatBigDecimal(BigDecimal.valueOf(fv), precision = p),
            totalDeposited = DigitFormatter.formatBigDecimal(BigDecimal.valueOf(totalDep), precision = p),
            totalInterest = DigitFormatter.formatBigDecimal(BigDecimal.valueOf(interest), precision = p),
            principalRatio = ratio
        )
    }

    fun calculateSalary(
        rawAmount: String,
        basis: SalaryBasis,
        rawDaysPerWeek: String,
        rawHoursPerDay: String,
        rawOvertimeHours: String,
        rawOvertimeMultiplier: String,
        precision: Int = 2
    ): SalaryResult? {
        val amount = parseDecimalOrNull(rawAmount) ?: return null
        if (amount <= BigDecimal.ZERO) return null

        val daysPerWeek = (parseDecimalOrNull(rawDaysPerWeek) ?: BigDecimal("5"))
            .coerceIn(BigDecimal.ONE, BigDecimal("7"))
        val hoursPerDay = (parseDecimalOrNull(rawHoursPerDay) ?: BigDecimal("8"))
            .coerceIn(BigDecimal.ONE, BigDecimal("24"))
        val otHours = parseNonNegative(rawOvertimeHours)
        val otMult = (parseDecimalOrNull(rawOvertimeMultiplier) ?: BigDecimal("1.5"))
            .coerceAtLeast(BigDecimal.ZERO)

        val weeksPerYear = BigDecimal("52")
        val monthsPerYear = BigDecimal("12")
        val workDaysPerYear = daysPerWeek.multiply(weeksPerYear, mc)
        val workHoursPerYear = workDaysPerYear.multiply(hoursPerDay, mc)

        val yearlyBase = when (basis) {
            SalaryBasis.MONTHLY -> amount.multiply(monthsPerYear, mc)
            SalaryBasis.WEEKLY -> amount.multiply(weeksPerYear, mc)
            SalaryBasis.DAILY -> amount.multiply(workDaysPerYear, mc)
            SalaryBasis.HOURLY -> amount.multiply(workHoursPerYear, mc)
        }

        val monthlyBase = yearlyBase.divide(monthsPerYear, mc)
        val weeklyBase = yearlyBase.divide(weeksPerYear, mc)
        val dailyBase = yearlyBase.divide(workDaysPerYear, mc)
        val hourlyBase = yearlyBase.divide(workHoursPerYear, mc)
        val overtimePay = hourlyBase.multiply(otHours, mc).multiply(otMult, mc)

        val primaryBase = when (basis) {
            SalaryBasis.MONTHLY -> monthlyBase
            SalaryBasis.WEEKLY -> weeklyBase
            SalaryBasis.DAILY -> dailyBase
            SalaryBasis.HOURLY -> hourlyBase
        }
        val totalWithOt = primaryBase.add(overtimePay, mc)

        val p = precision.coerceAtLeast(2)
        return SalaryResult(
            yearly = DigitFormatter.formatBigDecimal(yearlyBase, precision = p),
            monthly = DigitFormatter.formatBigDecimal(monthlyBase, precision = p),
            weekly = DigitFormatter.formatBigDecimal(weeklyBase, precision = p),
            daily = DigitFormatter.formatBigDecimal(dailyBase, precision = p),
            hourly = DigitFormatter.formatBigDecimal(hourlyBase, precision = p),
            overtimePay = DigitFormatter.formatBigDecimal(overtimePay, precision = p),
            totalWithOvertime = DigitFormatter.formatBigDecimal(totalWithOt, precision = p)
        )
    }

    private fun parseDecimalOrNull(raw: String): BigDecimal? {
        val clean = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        if (clean.isEmpty() || clean == "." || clean == "-") return null
        return clean.toBigDecimalOrNull()
    }

    private fun parseNonNegative(raw: String): BigDecimal {
        val bd = parseDecimalOrNull(raw) ?: return BigDecimal.ZERO
        return if (bd < BigDecimal.ZERO) BigDecimal.ZERO else bd
    }
}
