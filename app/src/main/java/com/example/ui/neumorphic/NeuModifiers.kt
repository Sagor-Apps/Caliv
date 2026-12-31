package com.example.ui.neumorphic

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNeuColors
import com.example.ui.theme.NeuColors

/**
 * High-performance Neumorphic raised (embossed) shadow modifier.
 */
fun Modifier.neuRaised(
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 4.dp,
    surfaceColor: Color? = null,
    colors: NeuColors? = null
): Modifier = neuInteractive(
    cornerRadius = cornerRadius,
    elevation = elevation,
    pressProgress = { 0f },
    raisedColor = surfaceColor,
    insetColor = surfaceColor,
    colors = colors
)

/**
 * High-performance Neumorphic inset (debossed) shadow modifier for displays and active controls.
 */
fun Modifier.neuInset(
    cornerRadius: Dp = 20.dp,
    depth: Dp = 5.dp,
    surfaceColor: Color? = null,
    colors: NeuColors? = null
): Modifier = neuInteractive(
    cornerRadius = cornerRadius,
    elevation = depth,
    pressProgress = { 1f },
    raisedColor = surfaceColor,
    insetColor = surfaceColor,
    colors = colors
)

/**
 * Zero-reallocation Modifier.Node implementation that interpolates smoothly between
 * Raised (0f) and Pressed/Inset (1f) by reading [pressProgress] only during draw.
 */
fun Modifier.neuInteractive(
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 4.dp,
    pressProgress: () -> Float = { 0f },
    raisedColor: Color? = null,
    insetColor: Color? = null,
    accentBorderColor: Color? = null,
    colors: NeuColors? = null
): Modifier = this then NeuInteractiveElement(
    cornerRadius = cornerRadius,
    elevation = elevation,
    pressProgress = pressProgress,
    raisedColor = raisedColor,
    insetColor = insetColor,
    accentBorderColor = accentBorderColor,
    explicitColors = colors
)

private data class NeuInteractiveElement(
    val cornerRadius: Dp,
    val elevation: Dp,
    val pressProgress: () -> Float,
    val raisedColor: Color?,
    val insetColor: Color?,
    val accentBorderColor: Color?,
    val explicitColors: NeuColors?
) : ModifierNodeElement<NeuInteractiveNode>() {

    override fun create(): NeuInteractiveNode = NeuInteractiveNode(
        cornerRadius = cornerRadius,
        elevation = elevation,
        pressProgress = pressProgress,
        raisedColor = raisedColor,
        insetColor = insetColor,
        accentBorderColor = accentBorderColor,
        explicitColors = explicitColors
    )

    override fun update(node: NeuInteractiveNode) {
        node.updateParams(
            cornerRadius = cornerRadius,
            elevation = elevation,
            pressProgress = pressProgress,
            raisedColor = raisedColor,
            insetColor = insetColor,
            accentBorderColor = accentBorderColor,
            explicitColors = explicitColors
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "neuInteractive"
        properties["cornerRadius"] = cornerRadius
        properties["elevation"] = elevation
    }
}

private class NeuInteractiveNode(
    private var cornerRadius: Dp,
    private var elevation: Dp,
    private var pressProgress: () -> Float,
    private var raisedColor: Color?,
    private var insetColor: Color?,
    private var accentBorderColor: Color?,
    private var explicitColors: NeuColors?
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private var cachedSize: Size = Size.Unspecified
    private var cachedNeu: NeuColors? = null
    private var cachedRadiusDp: Dp = Dp.Unspecified
    private var cachedElevationDp: Dp = Dp.Unspecified
    private var cachedRaisedColor: Color? = null

    private var radiusPx = 0f
    private var offsetPx = 0f
    private var strokeHalf = 0f
    private var innerShift = 0f
    private var rimStrokeWidth = 0f

    private var outerLightPaint: Paint? = null
    private var outerDarkPaint: Paint? = null
    private var innerDarkPaint: Paint? = null
    private var innerLightPaint: Paint? = null
    private var clipPath: Path? = null
    private var raisedSheenBrush: Brush? = null

    fun updateParams(
        cornerRadius: Dp,
        elevation: Dp,
        pressProgress: () -> Float,
        raisedColor: Color?,
        insetColor: Color?,
        accentBorderColor: Color?,
        explicitColors: NeuColors?
    ) {
        val visualChanged = this.cornerRadius != cornerRadius ||
            this.elevation != elevation ||
            this.raisedColor != raisedColor ||
            this.insetColor != insetColor ||
            this.accentBorderColor != accentBorderColor ||
            this.explicitColors != explicitColors ||
            this.pressProgress() != pressProgress()
        this.cornerRadius = cornerRadius
        this.elevation = elevation
        this.pressProgress = pressProgress
        this.raisedColor = raisedColor
        this.insetColor = insetColor
        this.accentBorderColor = accentBorderColor
        this.explicitColors = explicitColors
        if (visualChanged) {
            invalidateDraw()
        }
    }

    private fun ContentDrawScope.ensureCache(neu: NeuColors, effectiveRaised: Color) {
        if (cachedSize == size &&
            cachedNeu == neu &&
            cachedRadiusDp == cornerRadius &&
            cachedElevationDp == elevation &&
            cachedRaisedColor == effectiveRaised &&
            outerLightPaint != null
        ) {
            return
        }

        cachedSize = size
        cachedNeu = neu
        cachedRadiusDp = cornerRadius
        cachedElevationDp = elevation
        cachedRaisedColor = effectiveRaised

        radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
        offsetPx = elevation.toPx().coerceAtLeast(0.5f)
        val blurPx = (offsetPx * 1.75f).coerceAtLeast(1f)
        val innerBlurPx = (offsetPx * 1.35f).coerceAtLeast(1f)
        val strokePx = offsetPx * 1.55f
        strokeHalf = strokePx / 2f
        innerShift = offsetPx * 0.72f
        rimStrokeWidth = 0.9.dp.toPx()

        outerLightPaint = Paint().apply {
            isAntiAlias = true
            color = neu.lightShadow.toArgb()
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        outerDarkPaint = Paint().apply {
            isAntiAlias = true
            color = neu.darkShadow.toArgb()
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        innerDarkPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = neu.darkShadow.toArgb()
            maskFilter = BlurMaskFilter(innerBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
        innerLightPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = neu.lightShadow.toArgb()
            maskFilter = BlurMaskFilter(innerBlurPx, BlurMaskFilter.Blur.NORMAL)
        }

        clipPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            )
        }

        // Subtle sculpted diagonal sheen on raised surfaces
        val topTint = lerp(effectiveRaised, neu.lightShadow, if (neu.isDark) 0.08f else 0.22f)
        val bottomTint = lerp(effectiveRaised, neu.darkShadow, if (neu.isDark) 0.10f else 0.06f)
        raisedSheenBrush = Brush.linearGradient(
            colors = listOf(topTint, effectiveRaised, bottomTint),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    }

    override fun ContentDrawScope.draw() {
        if (size.width <= 0f || size.height <= 0f) {
            drawContent()
            return
        }
        val neu = explicitColors ?: currentValueOf(LocalNeuColors)
        val rColor = raisedColor ?: neu.surfaceElevated
        val iColor = insetColor ?: neu.surfaceInset

        ensureCache(neu, rColor)

        val w = size.width
        val h = size.height
        val p = pressProgress().coerceIn(0f, 1f)
        val raisedFactor = (1f - p * 1.35f).coerceIn(0f, 1f)
        val insetFactor = ((p - 0.15f) / 0.85f).coerceIn(0f, 1f)

        val lightPaint = outerLightPaint!!
        val darkPaint = outerDarkPaint!!
        val inDarkPaint = innerDarkPaint!!
        val inLightPaint = innerLightPaint!!

        // 1. Outer embossed shadows (when raised)
        if (raisedFactor > 0.02f) {
            val curOffset = offsetPx * raisedFactor
            lightPaint.alpha = (255 * raisedFactor * (if (neu.isDark) 0.68f else 0.90f)).toInt()
            darkPaint.alpha = (255 * raisedFactor * (if (neu.isDark) 0.85f else 0.72f)).toInt()
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.drawRoundRect(
                    -curOffset, -curOffset,
                    w - curOffset, h - curOffset,
                    radiusPx, radiusPx,
                    lightPaint
                )
                nc.drawRoundRect(
                    curOffset, curOffset,
                    w + curOffset, h + curOffset,
                    radiusPx, radiusPx,
                    darkPaint
                )
            }
        }

        // 2. Surface fill (sculpted sheen when raised, blended recessed color when pressed/inset)
        if (p < 0.05f && raisedSheenBrush != null) {
            drawRoundRect(
                brush = raisedSheenBrush!!,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
        } else {
            val fill = lerp(rColor, iColor, p)
            drawRoundRect(
                color = fill,
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )
        }

        // 3. Inner debossed shadows (when pressed / selected / inset)
        if (insetFactor > 0.02f) {
            inDarkPaint.alpha = (255 * insetFactor * (if (neu.isDark) 0.90f else 0.76f)).toInt()
            inLightPaint.alpha = (255 * insetFactor * (if (neu.isDark) 0.48f else 0.90f)).toInt()
            val curShift = innerShift * insetFactor
            drawIntoCanvas { canvas ->
                canvas.save()
                canvas.clipPath(clipPath!!)
                val nc = canvas.nativeCanvas
                nc.drawRoundRect(
                    -strokeHalf + curShift, -strokeHalf + curShift,
                    w + strokeHalf + curShift, h + strokeHalf + curShift,
                    radiusPx, radiusPx,
                    inDarkPaint
                )
                nc.drawRoundRect(
                    -strokeHalf - curShift, -strokeHalf - curShift,
                    w + strokeHalf - curShift, h + strokeHalf - curShift,
                    radiusPx, radiusPx,
                    inLightPaint
                )
                canvas.restore()
            }
        }

        // 4. Crisp top-left rim or active accent ring
        if (accentBorderColor != null) {
            drawRoundRect(
                color = accentBorderColor!!,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.4.dp.toPx())
            )
        } else if (raisedFactor > 0.1f) {
            drawRoundRect(
                color = neu.lightShadow.copy(alpha = (if (neu.isDark) 0.20f else 0.70f) * raisedFactor),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = rimStrokeWidth)
            )
        }

        drawContent()
    }
}
