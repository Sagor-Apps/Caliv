package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

enum class FaraidSpouse { NONE, HUSBAND, WIFE }

enum class FaraidHeirRole {
    HUSBAND,
    WIFE,
    FATHER,
    MOTHER,
    SON,
    DAUGHTER
}

enum class FaraidRuleStatus {
    NORMAL,
    UMARIYYATAN,
    AWL,
    RADD
}

data class FaraidHeirShare(
    val role: FaraidHeirRole,
    val count: Int,
    val groupFraction: String,
    val percentFormatted: String,
    val groupAmountFormatted: String,
    val perHeirAmountFormatted: String
)

sealed interface FaraidEvaluation {
    data object Empty : FaraidEvaluation
    data object NoHeirsSelected : FaraidEvaluation
    data object DeductionsExceedEstate : FaraidEvaluation
    data class Valid(
        val netEstateFormatted: String,
        val ruleStatus: FaraidRuleStatus,
        val shares: List<FaraidHeirShare>,
        val unallocatedFraction: String?,
        val unallocatedAmountFormatted: String?
    ) : FaraidEvaluation
}

private data class Rational(val num: BigInteger, val den: BigInteger) {
    init {
        require(den != BigInteger.ZERO)
    }

    val isZero: Boolean get() = num == BigInteger.ZERO
    val isPositive: Boolean get() = num > BigInteger.ZERO

    operator fun plus(other: Rational): Rational =
        of(num * other.den + other.num * den, den * other.den)

    operator fun minus(other: Rational): Rational =
        of(num * other.den - other.num * den, den * other.den)

    operator fun times(other: Rational): Rational =
        of(num * other.num, den * other.den)

    operator fun div(other: Rational): Rational =
        of(num * other.den, den * other.num)

    operator fun compareTo(other: Rational): Int =
        (num * other.den).compareTo(other.num * den)

    fun toBigDecimal(scale: Int = 18): BigDecimal =
        BigDecimal(num).divide(BigDecimal(den), MathContext(scale, RoundingMode.HALF_UP))

    fun display(): String = if (den == BigInteger.ONE) num.toString() else "$num/$den"

    companion object {
        val ZERO = Rational(BigInteger.ZERO, BigInteger.ONE)
        val ONE = Rational(BigInteger.ONE, BigInteger.ONE)

        fun of(n: Long, d: Long = 1L): Rational = of(BigInteger.valueOf(n), BigInteger.valueOf(d))

        fun of(n: BigInteger, d: BigInteger): Rational {
            if (n == BigInteger.ZERO) return ZERO
            val sign = if (d < BigInteger.ZERO) -BigInteger.ONE else BigInteger.ONE
            val absD = d.abs()
            val g = n.abs().gcd(absD)
            return Rational((n * sign) / g, absD / g)
        }
    }
}

class InheritanceCalculatorEngine {

    fun calculate(
        rawGrossEstate: String,
        rawDeductions: String,
        spouse: FaraidSpouse,
        wivesCount: Int,
        hasFather: Boolean,
        hasMother: Boolean,
        sonsCount: Int,
        daughtersCount: Int,
        precision: Int = 2
    ): FaraidEvaluation {
        val grossStr = DigitFormatter.fromBanglaDigits(rawGrossEstate).trim().replace(",", "")
        if (grossStr.isEmpty()) return FaraidEvaluation.Empty
        val gross = grossStr.toBigDecimalOrNull() ?: return FaraidEvaluation.Empty
        if (gross <= BigDecimal.ZERO) return FaraidEvaluation.Empty

        val dedStr = DigitFormatter.fromBanglaDigits(rawDeductions).trim().replace(",", "")
        val ded = if (dedStr.isEmpty()) BigDecimal.ZERO else (dedStr.toBigDecimalOrNull() ?: return FaraidEvaluation.Empty)
        if (ded < BigDecimal.ZERO || ded >= gross) return FaraidEvaluation.DeductionsExceedEstate

        val safeWives = if (spouse == FaraidSpouse.WIFE) wivesCount.coerceIn(1, 4) else 0
        val safeSons = sonsCount.coerceIn(0, 20)
        val safeDaughters = daughtersCount.coerceIn(0, 20)

        val anyHeir = spouse != FaraidSpouse.NONE || hasFather || hasMother || safeSons > 0 || safeDaughters > 0
        if (!anyHeir) return FaraidEvaluation.NoHeirsSelected

        val netEstate = gross - ded
        val hasChildren = safeSons > 0 || safeDaughters > 0

        val sharesMap = linkedMapOf<FaraidHeirRole, Pair<Int, Rational>>()
        var ruleStatus = FaraidRuleStatus.NORMAL

        val spouseShare = when (spouse) {
            FaraidSpouse.NONE -> Rational.ZERO
            FaraidSpouse.HUSBAND -> if (hasChildren) Rational.of(1, 4) else Rational.of(1, 2)
            FaraidSpouse.WIFE -> if (hasChildren) Rational.of(1, 8) else Rational.of(1, 4)
        }
        if (spouse == FaraidSpouse.HUSBAND) sharesMap[FaraidHeirRole.HUSBAND] = 1 to spouseShare
        if (spouse == FaraidSpouse.WIFE) sharesMap[FaraidHeirRole.WIFE] = safeWives to spouseShare

        val isUmariyyatan = spouse != FaraidSpouse.NONE && hasFather && hasMother && !hasChildren
        if (isUmariyyatan) {
            val remAfterSpouse = Rational.ONE - spouseShare
            val motherFrac = remAfterSpouse * Rational.of(1, 3)
            val fatherFrac = remAfterSpouse * Rational.of(2, 3)
            sharesMap[FaraidHeirRole.MOTHER] = 1 to motherFrac
            sharesMap[FaraidHeirRole.FATHER] = 1 to fatherFrac
            ruleStatus = FaraidRuleStatus.UMARIYYATAN
        } else {
            // Fixed Quranic Shares
            if (hasMother) {
                val motherShare = if (hasChildren) Rational.of(1, 6) else Rational.of(1, 3)
                sharesMap[FaraidHeirRole.MOTHER] = 1 to motherShare
            }

            if (hasFather && hasChildren) {
                sharesMap[FaraidHeirRole.FATHER] = 1 to Rational.of(1, 6)
            }

            if (safeSons == 0 && safeDaughters > 0) {
                val daughtersFixed = if (safeDaughters == 1) Rational.of(1, 2) else Rational.of(2, 3)
                sharesMap[FaraidHeirRole.DAUGHTER] = safeDaughters to daughtersFixed
            }

            val totalFixed = sharesMap.values.fold(Rational.ZERO) { acc, pair -> acc + pair.second }

            val hasResiduary = safeSons > 0 || hasFather
            if (hasResiduary) {
                if (totalFixed > Rational.ONE) {
                    // Awl: fixed heirs exceed 100%, scale fixed shares proportionally; pure Asabah receives 0
                    ruleStatus = FaraidRuleStatus.AWL
                    for ((role, pair) in sharesMap.toMap()) {
                        sharesMap[role] = pair.first to (pair.second / totalFixed)
                    }
                    if (safeSons > 0) {
                        sharesMap[FaraidHeirRole.SON] = safeSons to Rational.ZERO
                        if (safeDaughters > 0) sharesMap[FaraidHeirRole.DAUGHTER] = safeDaughters to Rational.ZERO
                    }
                } else {
                    val residue = Rational.ONE - totalFixed
                    if (safeSons > 0) {
                        val totalParts = (2L * safeSons) + safeDaughters.toLong()
                        sharesMap[FaraidHeirRole.SON] = safeSons to (residue * Rational.of(2L * safeSons, totalParts))
                        if (safeDaughters > 0) {
                            sharesMap[FaraidHeirRole.DAUGHTER] = safeDaughters to (residue * Rational.of(safeDaughters.toLong(), totalParts))
                        }
                    } else if (hasFather) {
                        // Father gets fixed 1/6 (if daughters exist) + surplus residue (or full residue if no children)
                        val existingFather = sharesMap[FaraidHeirRole.FATHER]?.second ?: Rational.ZERO
                        sharesMap[FaraidHeirRole.FATHER] = 1 to (existingFather + residue)
                    }
                }
            } else {
                // No Asabah heirs (no sons and no father)
                if (totalFixed > Rational.ONE) {
                    ruleStatus = FaraidRuleStatus.AWL
                    for ((role, pair) in sharesMap.toMap()) {
                        sharesMap[role] = pair.first to (pair.second / totalFixed)
                    }
                } else if (totalFixed < Rational.ONE) {
                    val nonSpouseKeys = sharesMap.keys.filter { it != FaraidHeirRole.HUSBAND && it != FaraidHeirRole.WIFE }
                    if (nonSpouseKeys.isNotEmpty()) {
                        // Classical Radd: spouse keeps fixed Quranic share; remainder redistributes among non-spouse fixed heirs
                        ruleStatus = FaraidRuleStatus.RADD
                        val nonSpouseSum = nonSpouseKeys.fold(Rational.ZERO) { acc, key -> acc + sharesMap.getValue(key).second }
                        val poolToDistribute = Rational.ONE - spouseShare
                        for (key in nonSpouseKeys) {
                            val pair = sharesMap.getValue(key)
                            val raddShare = (pair.second / nonSpouseSum) * poolToDistribute
                            sharesMap[key] = pair.first to raddShare
                        }
                    }
                }
            }
        }

        val scale = precision.coerceIn(0, 4)
        val allocatedSum = sharesMap.values.fold(Rational.ZERO) { acc, p -> acc + p.second }
        val unallocated = (Rational.ONE - allocatedSum).takeIf { it.isPositive }

        val shareResults = sharesMap.map { (role, pair) ->
            val (count, frac) = pair
            val groupBd = netEstate.multiply(frac.toBigDecimal())
            val perHeirBd = groupBd.divide(BigDecimal.valueOf(count.toLong()), MathContext(18, RoundingMode.HALF_UP))
            val pctBd = frac.toBigDecimal().multiply(BigDecimal("100"))
            FaraidHeirShare(
                role = role,
                count = count,
                groupFraction = frac.display(),
                percentFormatted = DigitFormatter.formatBigDecimal(pctBd, precision = 2, useGrouping = false) + "%",
                groupAmountFormatted = DigitFormatter.formatBigDecimal(groupBd.setScale(scale, RoundingMode.HALF_UP), scale, true),
                perHeirAmountFormatted = DigitFormatter.formatBigDecimal(perHeirBd.setScale(scale, RoundingMode.HALF_UP), scale, true)
            )
        }

        return FaraidEvaluation.Valid(
            netEstateFormatted = DigitFormatter.formatBigDecimal(netEstate.setScale(scale, RoundingMode.HALF_UP), scale, true),
            ruleStatus = ruleStatus,
            shares = shareResults,
            unallocatedFraction = unallocated?.display(),
            unallocatedAmountFormatted = unallocated?.let {
                val amt = netEstate.multiply(it.toBigDecimal())
                DigitFormatter.formatBigDecimal(amt.setScale(scale, RoundingMode.HALF_UP), scale, true)
            }
        )
    }
}
