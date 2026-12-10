package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.pow

data class DiscountResult(
    val finalPrice: String,
    val discountSaved: String,
    val taxAmount: String
)

data class TipSplitResult(
    val perPerson: String,
    val totalTip: String,
    val grandTotal: String
)

data class LoanEmiResult(
    val monthlyEmi: String,
    val totalInterest: String,
    val totalPayment: String,
    val principalRatio: Float
)

enum class CompoundFrequency(val periodsPerYear: Int) {
    MONTHLY(12),
    QUARTERLY(4),
    HALF_YEARLY(2),
    YEARLY(1)
}

data class CompoundInterestResult(
    val maturityAmount: String,
    val totalInterest: String,
    val totalPrincipal: String,
    val principalRatio: Float
)

/**
 * Pure Kotlin Finance math engine for Discount & VAT, Tip & Split Bill, Loan EMI, and Compound Interest.
 */
class FinanceCalculatorEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)
    private val hundred = BigDecimal("100")

    fun calculateDiscount(
        rawPrice: String,
        rawDiscountPct: String,
        rawTaxPct: String,
        precision: Int = 2
    ): DiscountResult {
        val price = parseNonNegative(rawPrice)
        val discPct = parseNonNegative(rawDiscountPct).coerceAtMost(hundred)
        val taxPct = parseNonNegative(rawTaxPct)

        val saved = price.multiply(discPct, mc).divide(hundred, mc)
        val afterDiscount = price.subtract(saved, mc)
        val tax = afterDiscount.multiply(taxPct, mc).divide(hundred, mc)
        val finalAmount = afterDiscount.add(tax, mc)

        return DiscountResult(
            finalPrice = DigitFormatter.formatBigDecimal(finalAmount, precision = precision.coerceAtLeast(2)),
            discountSaved = DigitFormatter.formatBigDecimal(saved, precision = precision.coerceAtLeast(2)),
            taxAmount = DigitFormatter.formatBigDecimal(tax, precision = precision.coerceAtLeast(2))
        )
    }

    fun calculateTipSplit(
        rawBill: String,
        rawTipPct: String,
        peopleCount: Int,
        precision: Int = 2
    ): TipSplitResult {
        val bill = parseNonNegative(rawBill)
        val tipPct = parseNonNegative(rawTipPct)
        val people = peopleCount.coerceAtLeast(1)

        val tip = bill.multiply(tipPct, mc).divide(hundred, mc)
        val total = bill.add(tip, mc)
        val perPerson = total.divide(BigDecimal(people), mc)

        val p = precision.coerceAtLeast(2)
        return TipSplitResult(
            perPerson = DigitFormatter.formatBigDecimal(perPerson, precision = p),
            totalTip = DigitFormatter.formatBigDecimal(tip, precision = p),
            grandTotal = DigitFormatter.formatBigDecimal(total, precision = p)
        )
    }

    fun calculateLoanEmi(
        rawPrincipal: String,
        rawAnnualRatePct: String,
        monthsCount: Int,
        precision: Int = 2
    ): LoanEmiResult {
        val principal = parseNonNegative(rawPrincipal).toDouble()
        val annualRate = parseNonNegative(rawAnnualRatePct).toDouble()
        val n = monthsCount.coerceAtLeast(1)

        val monthlyEmiBd: BigDecimal
        val totalPayBd: BigDecimal
        if (principal <= 0.0 || !principal.isFinite()) {
            monthlyEmiBd = BigDecimal.ZERO
            totalPayBd = BigDecimal.ZERO
        } else if (annualRate <= 0.0 || !annualRate.isFinite()) {
            monthlyEmiBd = parseNonNegative(rawPrincipal).divide(BigDecimal(n), mc)
            totalPayBd = parseNonNegative(rawPrincipal)
        } else {
            val r = annualRate / 12.0 / 100.0
            val factor = (1.0 + r).pow(n.toDouble())
            val monthlyEmiVal = if (!factor.isFinite() || factor - 1.0 == 0.0) {
                principal * r
            } else {
                (principal * r * factor) / (factor - 1.0)
            }
            if (monthlyEmiVal.isFinite()) {
                monthlyEmiBd = BigDecimal.valueOf(monthlyEmiVal)
                val totalPayVal = monthlyEmiVal * n
                totalPayBd = if (totalPayVal.isFinite()) {
                    BigDecimal.valueOf(totalPayVal)
                } else {
                    monthlyEmiBd.multiply(BigDecimal(n), mc)
                }
            } else {
                val principalBd = parseNonNegative(rawPrincipal)
                val monthlyRateBd = parseNonNegative(rawAnnualRatePct)
                    .divide(hundred, mc)
                    .divide(BigDecimal("12"), mc)
                monthlyEmiBd = principalBd.multiply(monthlyRateBd, mc)
                totalPayBd = monthlyEmiBd.multiply(BigDecimal(n), mc)
            }
        }

        val principalBd = parseNonNegative(rawPrincipal)
        val totalInterestBd = totalPayBd.subtract(principalBd, mc).coerceAtLeast(BigDecimal.ZERO)
        val ratio = if (totalPayBd > BigDecimal.ZERO) {
            principalBd.divide(totalPayBd, mc).toFloat().coerceIn(0f, 1f)
        } else {
            1f
        }
        val p = precision.coerceAtLeast(2)

        return LoanEmiResult(
            monthlyEmi = DigitFormatter.formatBigDecimal(monthlyEmiBd, precision = p),
            totalInterest = DigitFormatter.formatBigDecimal(totalInterestBd, precision = p),
            totalPayment = DigitFormatter.formatBigDecimal(totalPayBd, precision = p),
            principalRatio = ratio
        )
    }

    fun calculateCompoundInterest(
        rawPrincipal: String,
        rawAnnualRatePct: String,
        years: Int,
        frequency: CompoundFrequency,
        precision: Int = 2
    ): CompoundInterestResult {
        val principal = parseNonNegative(rawPrincipal)
        val annualRate = parseNonNegative(rawAnnualRatePct)
        val t = years.coerceIn(1, 50)
        val n = frequency.periodsPerYear

        val p = precision.coerceAtLeast(2)
        if (principal <= BigDecimal.ZERO) {
            return CompoundInterestResult("0", "0", "0", 1f)
        }

        val maturityBd = if (annualRate <= BigDecimal.ZERO) {
            principal
        } else {
            val ratePerPeriod = annualRate.divide(hundred, mc).divide(BigDecimal(n), mc)
            val onePlusR = BigDecimal.ONE.add(ratePerPeriod, mc)
            val totalPeriods = n * t
            val factor = onePlusR.pow(totalPeriods, mc)
            principal.multiply(factor, mc)
        }
        val interestBd = (maturityBd.subtract(principal, mc)).coerceAtLeast(BigDecimal.ZERO)
        val ratio = if (maturityBd > BigDecimal.ZERO) {
            principal.divide(maturityBd, mc).toFloat().coerceIn(0f, 1f)
        } else {
            1f
        }

        return CompoundInterestResult(
            maturityAmount = DigitFormatter.formatBigDecimal(maturityBd, precision = p),
            totalInterest = DigitFormatter.formatBigDecimal(interestBd, precision = p),
            totalPrincipal = DigitFormatter.formatBigDecimal(principal, precision = p),
            principalRatio = ratio
        )
    }

    private fun parseNonNegative(raw: String): BigDecimal {
        val clean = DigitFormatter.fromBanglaDigits(raw).trim().replace(",", "")
        val bd = clean.toBigDecimalOrNull() ?: return BigDecimal.ZERO
        return if (bd < BigDecimal.ZERO) BigDecimal.ZERO else bd
    }
}
