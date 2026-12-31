package com.example.domain.util

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object DigitFormatter {

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun fromBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = banglaDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0' + idx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDisplay(text: String, useBanglaDigits: Boolean): String {
        return if (useBanglaDigits) toBanglaDigits(text) else text
    }

    fun formatBigDecimal(
        value: BigDecimal,
        precision: Int = 10,
        useGrouping: Boolean = true,
        scientificThreshold: Int = 12
    ): String {
        val normalized = if (value.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            value.stripTrailingZeros()
        }

        if (normalized.compareTo(BigDecimal.ZERO) == 0) return "0"

        val absVal = normalized.abs()
        val integerDigits = normalized.precision() - normalized.scale()

        // Use scientific notation for very large or very tiny non-zero numbers
        val tinyThreshold = BigDecimal.ONE.movePointLeft(precision.coerceAtLeast(6))
        if (integerDigits > scientificThreshold || (absVal < tinyThreshold && absVal > BigDecimal.ZERO)) {
            val rounded = normalized.round(MathContext(precision.coerceIn(4, 10), RoundingMode.HALF_UP))
            val sciFormat = DecimalFormat("0.########E0", DecimalFormatSymbols(Locale.US)).apply {
                maximumFractionDigits = precision.coerceIn(2, 8)
            }
            return sciFormat.format(rounded).replace("E", "×10^")
        }

        val rounded = normalized.setScale(precision, RoundingMode.HALF_UP).stripTrailingZeros()
        val finalVal = if (rounded.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else rounded
        val plain = finalVal.toPlainString()
        return if (useGrouping) addThousandsSeparators(plain) else plain
    }

    fun addThousandsSeparators(numericString: String): String {
        if (numericString.contains("E", ignoreCase = true) || numericString.contains("×10^")) {
            return numericString
        }
        val negative = numericString.startsWith("-")
        val unsigned = if (negative) numericString.substring(1) else numericString
        val parts = unsigned.split('.', limit = 2)
        val intPart = parts[0]
        if (intPart.length <= 3 || intPart.any { !it.isDigit() }) {
            return numericString
        }
        val sb = StringBuilder()
        var count = 0
        for (i in intPart.length - 1 downTo 0) {
            sb.append(intPart[i])
            count++
            if (count == 3 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        val groupedInt = sb.reverse().toString()
        val prefix = if (negative) "-" else ""
        return if (parts.size == 2) "$prefix$groupedInt.${parts[1]}" else "$prefix$groupedInt"
    }

    fun formatDouble(value: Double, precision: Int = 8): String {
        if (value.isNaN()) return "Error"
        if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
        val bd = try {
            BigDecimal.valueOf(value)
        } catch (_: NumberFormatException) {
            return "Error"
        }
        // Clean near-zero trig residuals (e.g. cos(90 deg) = 6.12e-17)
        val cleaned = if (bd.abs() < BigDecimal("1e-13")) BigDecimal.ZERO else bd
        return formatBigDecimal(cleaned, precision = precision, useGrouping = true, scientificThreshold = 11)
    }
}
