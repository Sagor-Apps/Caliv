package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class UnitCategory {
    LENGTH,
    MASS,
    AREA,
    TEMPERATURE,
    VOLUME,
    SPEED,
    DATA
}

data class UnitDefinition(
    val id: String,
    val symbol: String,
    val category: UnitCategory,
    val toBaseFactor: BigDecimal
)

data class UnitConversionItem(
    val unit: UnitDefinition,
    val formattedValue: String
)

/**
 * Pure Kotlin BigDecimal unit converter covering everyday, scientific, digital,
 * and South Asian/Bengali traditional mass & land area units.
 */
class UnitConverterEngine {

    private val mc = MathContext(34, RoundingMode.HALF_UP)

    fun unitsFor(category: UnitCategory): List<UnitDefinition> =
        allUnits.filter { it.category == category }

    fun findUnit(id: String): UnitDefinition? =
        allUnits.find { it.id == id }

    fun convert(
        rawValue: String,
        fromUnit: UnitDefinition,
        toUnit: UnitDefinition,
        precision: Int = 6
    ): String? {
        if (fromUnit.category != toUnit.category) return null
        val clean = DigitFormatter.fromBanglaDigits(rawValue).trim().replace(",", "")
        if (clean.isEmpty() || clean == "-" || clean == "." || clean == "-.") return null
        val input = clean.toBigDecimalOrNull() ?: return null

        val result = if (fromUnit.category == UnitCategory.TEMPERATURE) {
            convertTemperature(input, fromUnit.id, toUnit.id)
        } else {
            val baseVal = input.multiply(fromUnit.toBaseFactor, mc)
            baseVal.divide(toUnit.toBaseFactor, mc)
        }
        return DigitFormatter.formatBigDecimal(result, precision = precision)
    }

    fun convertAll(
        rawValue: String,
        fromUnit: UnitDefinition,
        precision: Int = 4
    ): List<UnitConversionItem> {
        return unitsFor(fromUnit.category)
            .filter { it.id != fromUnit.id }
            .mapNotNull { target ->
                val formatted = convert(rawValue, fromUnit, target, precision) ?: return@mapNotNull null
                UnitConversionItem(target, formatted)
            }
    }

    private fun convertTemperature(value: BigDecimal, fromId: String, toId: String): BigDecimal {
        if (fromId == toId) return value
        val kelvinOffset = BigDecimal("273.15")
        val nineFifths = BigDecimal("1.8")
        val thirtyTwo = BigDecimal("32")

        val celsius = when (fromId) {
            "c" -> value
            "f" -> value.subtract(thirtyTwo, mc).divide(nineFifths, mc)
            "k" -> value.subtract(kelvinOffset, mc)
            else -> value
        }
        return when (toId) {
            "c" -> celsius
            "f" -> celsius.multiply(nineFifths, mc).add(thirtyTwo, mc)
            "k" -> celsius.add(kelvinOffset, mc)
            else -> celsius
        }
    }

    companion object {
        val allUnits: List<UnitDefinition> = listOf(
            // Length (base: meter)
            UnitDefinition("mm", "mm", UnitCategory.LENGTH, BigDecimal("0.001")),
            UnitDefinition("cm", "cm", UnitCategory.LENGTH, BigDecimal("0.01")),
            UnitDefinition("m", "m", UnitCategory.LENGTH, BigDecimal.ONE),
            UnitDefinition("km", "km", UnitCategory.LENGTH, BigDecimal("1000")),
            UnitDefinition("in", "in", UnitCategory.LENGTH, BigDecimal("0.0254")),
            UnitDefinition("ft", "ft", UnitCategory.LENGTH, BigDecimal("0.3048")),
            UnitDefinition("yd", "yd", UnitCategory.LENGTH, BigDecimal("0.9144")),
            UnitDefinition("mi", "mi", UnitCategory.LENGTH, BigDecimal("1609.344")),

            // Mass (base: kilogram)
            UnitDefinition("mg", "mg", UnitCategory.MASS, BigDecimal("0.000001")),
            UnitDefinition("g", "g", UnitCategory.MASS, BigDecimal("0.001")),
            UnitDefinition("kg", "kg", UnitCategory.MASS, BigDecimal.ONE),
            UnitDefinition("ton", "t", UnitCategory.MASS, BigDecimal("1000")),
            UnitDefinition("oz", "oz", UnitCategory.MASS, BigDecimal("0.028349523125")),
            UnitDefinition("lb", "lb", UnitCategory.MASS, BigDecimal("0.45359237")),
            UnitDefinition("bhori", "bhori", UnitCategory.MASS, BigDecimal("0.0116638038")),
            UnitDefinition("ser", "ser", UnitCategory.MASS, BigDecimal("0.933105")),
            UnitDefinition("mon", "mon", UnitCategory.MASS, BigDecimal("37.3242")),

            // Area (base: square meter)
            UnitDefinition("sqm", "m²", UnitCategory.AREA, BigDecimal.ONE),
            UnitDefinition("sqft", "ft²", UnitCategory.AREA, BigDecimal("0.09290304")),
            UnitDefinition("sqyd", "yd²", UnitCategory.AREA, BigDecimal("0.83612736")),
            UnitDefinition("sqkm", "km²", UnitCategory.AREA, BigDecimal("1000000")),
            UnitDefinition("decimal", "dec", UnitCategory.AREA, BigDecimal("40.468564224")),
            UnitDefinition("katha", "katha", UnitCategory.AREA, BigDecimal("66.8901888")),
            UnitDefinition("bigha", "bigha", UnitCategory.AREA, BigDecimal("1337.803776")),
            UnitDefinition("acre", "acre", UnitCategory.AREA, BigDecimal("4046.8564224")),
            UnitDefinition("hectare", "ha", UnitCategory.AREA, BigDecimal("10000")),

            // Temperature (handled specially)
            UnitDefinition("c", "°C", UnitCategory.TEMPERATURE, BigDecimal.ONE),
            UnitDefinition("f", "°F", UnitCategory.TEMPERATURE, BigDecimal.ONE),
            UnitDefinition("k", "K", UnitCategory.TEMPERATURE, BigDecimal.ONE),

            // Volume (base: liter)
            UnitDefinition("ml", "mL", UnitCategory.VOLUME, BigDecimal("0.001")),
            UnitDefinition("l", "L", UnitCategory.VOLUME, BigDecimal.ONE),
            UnitDefinition("m3", "m³", UnitCategory.VOLUME, BigDecimal("1000")),
            UnitDefinition("floz", "fl oz", UnitCategory.VOLUME, BigDecimal("0.0295735295625")),
            UnitDefinition("cup", "cup", UnitCategory.VOLUME, BigDecimal("0.2365882365")),
            UnitDefinition("gal", "gal", UnitCategory.VOLUME, BigDecimal("3.785411784")),

            // Speed (base: m/s)
            UnitDefinition("mps", "m/s", UnitCategory.SPEED, BigDecimal.ONE),
            UnitDefinition("kmh", "km/h", UnitCategory.SPEED, BigDecimal("0.2777777777777778")),
            UnitDefinition("mph", "mph", UnitCategory.SPEED, BigDecimal("0.44704")),
            UnitDefinition("knot", "kn", UnitCategory.SPEED, BigDecimal("0.5144444444444445")),

            // Data (base: Byte, binary 1024 multiples)
            UnitDefinition("bit", "bit", UnitCategory.DATA, BigDecimal("0.125")),
            UnitDefinition("nibble", "nibble", UnitCategory.DATA, BigDecimal("0.5")),
            UnitDefinition("byte", "B", UnitCategory.DATA, BigDecimal.ONE),
            UnitDefinition("kb", "KB", UnitCategory.DATA, BigDecimal("1024")),
            UnitDefinition("mb", "MB", UnitCategory.DATA, BigDecimal("1048576")),
            UnitDefinition("gb", "GB", UnitCategory.DATA, BigDecimal("1073741824")),
            UnitDefinition("tb", "TB", UnitCategory.DATA, BigDecimal("1099511627776")),
            UnitDefinition("pb", "PB", UnitCategory.DATA, BigDecimal("1125899906842624"))
        )
    }
}
