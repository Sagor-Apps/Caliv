package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sqrt

enum class GeometryDimension {
    SHAPE_2D,
    SOLID_3D
}

enum class GeometryShape(val dimension: GeometryDimension) {
    RECTANGLE(GeometryDimension.SHAPE_2D),
    CIRCLE(GeometryDimension.SHAPE_2D),
    TRIANGLE_BH(GeometryDimension.SHAPE_2D),
    TRIANGLE_3S(GeometryDimension.SHAPE_2D),
    TRAPEZOID(GeometryDimension.SHAPE_2D),
    CUBE(GeometryDimension.SOLID_3D),
    CUBOID(GeometryDimension.SOLID_3D),
    CYLINDER(GeometryDimension.SOLID_3D),
    SPHERE(GeometryDimension.SOLID_3D),
    CONE(GeometryDimension.SOLID_3D)
}

enum class GeometryMetricKey {
    AREA,
    PERIMETER,
    CIRCUMFERENCE,
    DIAGONAL,
    DIAMETER,
    VOLUME,
    SURFACE_AREA,
    CURVED_AREA,
    SLANT_HEIGHT
}

data class GeometryMetric(
    val key: GeometryMetricKey,
    val valueFormatted: String
)

sealed interface GeometryResult {
    data class Valid(
        val primary: GeometryMetric,
        val secondary: List<GeometryMetric>
    ) : GeometryResult
    data object InvalidTriangle : GeometryResult
}

class GeometryCalculatorEngine {

    fun calculate(
        shape: GeometryShape,
        a: Double?,
        b: Double?,
        c: Double?,
        precision: Int
    ): GeometryResult? {
        return when (shape) {
            GeometryShape.RECTANGLE -> {
                if (a == null || b == null || a <= 0.0 || b <= 0.0) return null
                val area = a * b
                val perim = 2.0 * (a + b)
                val diag = hypot(a, b)
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.AREA, area, precision),
                    secondary = listOf(
                        metric(GeometryMetricKey.PERIMETER, perim, precision),
                        metric(GeometryMetricKey.DIAGONAL, diag, precision)
                    )
                )
            }
            GeometryShape.CIRCLE -> {
                if (a == null || a <= 0.0) return null
                val area = PI * a * a
                val circ = 2.0 * PI * a
                val diam = 2.0 * a
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.AREA, area, precision),
                    secondary = listOf(
                        metric(GeometryMetricKey.CIRCUMFERENCE, circ, precision),
                        metric(GeometryMetricKey.DIAMETER, diam, precision)
                    )
                )
            }
            GeometryShape.TRIANGLE_BH -> {
                if (a == null || b == null || a <= 0.0 || b <= 0.0) return null
                val area = 0.5 * a * b
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.AREA, area, precision),
                    secondary = emptyList()
                )
            }
            GeometryShape.TRIANGLE_3S -> {
                if (a == null || b == null || c == null || a <= 0.0 || b <= 0.0 || c <= 0.0) return null
                if (a + b <= c || a + c <= b || b + c <= a) return GeometryResult.InvalidTriangle
                val perim = a + b + c
                val s = perim / 2.0
                val area = sqrt((s * (s - a) * (s - b) * (s - c)).coerceAtLeast(0.0))
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.AREA, area, precision),
                    secondary = listOf(metric(GeometryMetricKey.PERIMETER, perim, precision))
                )
            }
            GeometryShape.TRAPEZOID -> {
                if (a == null || b == null || c == null || a <= 0.0 || b <= 0.0 || c <= 0.0) return null
                val area = 0.5 * (a + b) * c
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.AREA, area, precision),
                    secondary = emptyList()
                )
            }
            GeometryShape.CUBE -> {
                if (a == null || a <= 0.0) return null
                val vol = a * a * a
                val sa = 6.0 * a * a
                val diag = a * sqrt(3.0)
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.VOLUME, vol, precision),
                    secondary = listOf(
                        metric(GeometryMetricKey.SURFACE_AREA, sa, precision),
                        metric(GeometryMetricKey.DIAGONAL, diag, precision)
                    )
                )
            }
            GeometryShape.CUBOID -> {
                if (a == null || b == null || c == null || a <= 0.0 || b <= 0.0 || c <= 0.0) return null
                val vol = a * b * c
                val sa = 2.0 * (a * b + b * c + c * a)
                val diag = sqrt(a * a + b * b + c * c)
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.VOLUME, vol, precision),
                    secondary = listOf(
                        metric(GeometryMetricKey.SURFACE_AREA, sa, precision),
                        metric(GeometryMetricKey.DIAGONAL, diag, precision)
                    )
                )
            }
            GeometryShape.CYLINDER -> {
                if (a == null || b == null || a <= 0.0 || b <= 0.0) return null
                val vol = PI * a * a * b
                val curved = 2.0 * PI * a * b
                val total = curved + 2.0 * PI * a * a
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.VOLUME, vol, precision),
                    secondary = listOf(
                        metric(GeometryMetricKey.SURFACE_AREA, total, precision),
                        metric(GeometryMetricKey.CURVED_AREA, curved, precision)
                    )
                )
            }
            GeometryShape.SPHERE -> {
                if (a == null || a <= 0.0) return null
                val vol = (4.0 / 3.0) * PI * a * a * a
                val sa = 4.0 * PI * a * a
                val circ = 2.0 * PI * a
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.VOLUME, vol, precision),
                    secondary = listOf(
                        metric(GeometryMetricKey.SURFACE_AREA, sa, precision),
                        metric(GeometryMetricKey.CIRCUMFERENCE, circ, precision)
                    )
                )
            }
            GeometryShape.CONE -> {
                if (a == null || b == null || a <= 0.0 || b <= 0.0) return null
                val slant = hypot(a, b)
                val vol = (1.0 / 3.0) * PI * a * a * b
                val curved = PI * a * slant
                val total = curved + PI * a * a
                GeometryResult.Valid(
                    primary = metric(GeometryMetricKey.VOLUME, vol, precision),
                    secondary = listOf(
                        metric(GeometryMetricKey.SURFACE_AREA, total, precision),
                        metric(GeometryMetricKey.CURVED_AREA, curved, precision),
                        metric(GeometryMetricKey.SLANT_HEIGHT, slant, precision)
                    )
                )
            }
        }
    }

    private fun metric(key: GeometryMetricKey, value: Double, precision: Int): GeometryMetric =
        GeometryMetric(key, DigitFormatter.formatDouble(value, precision))
}
