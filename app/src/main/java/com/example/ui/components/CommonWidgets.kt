package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.theme.LocalNeuColors

@Composable
fun CalivTopBar(
    title: String,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val neu = LocalNeuColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        NeuIconButton(
            icon = Icons.Rounded.Menu,
            contentDescription = stringResource(R.string.cd_open_drawer),
            onClick = onOpenDrawer,
            modifier = Modifier.testTag("drawer_menu_button")
        )
        Spacer(modifier = Modifier.width(14.dp))
        AnimatedContent(
            targetState = title,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "topbar_title",
            modifier = Modifier.weight(1f)
        ) { targetTitle ->
            Text(
                text = targetTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = neu.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = actions
        )
    }
}

/**
 * Single-pass flicker-free auto-shrinking display text using TextMeasurer.
 * Measures synchronously against available width before drawing so digits never jump.
 */
@Composable
fun AutoShrinkNumberText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxFontSize: TextUnit = 46.sp,
    minFontSize: TextUnit = 18.sp,
    textAlign: TextAlign = TextAlign.End
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.semantics(mergeDescendants = true) {}) {
        val maxWidthPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)

        val fittingSize = remember(text, maxWidthPx, maxFontSize, minFontSize, style.fontFamily, style.fontWeight) {
            var candidate = maxFontSize.value
            val min = minFontSize.value
            while (candidate > min) {
                val measured = textMeasurer.measure(
                    text = text,
                    style = style.copy(fontSize = candidate.sp),
                    maxLines = 1,
                    softWrap = false
                )
                if (measured.size.width <= maxWidthPx) break
                candidate = (candidate * 0.90f).coerceAtLeast(min)
            }
            candidate.sp
        }

        Text(
            text = text,
            style = style.copy(
                fontSize = fittingSize,
                lineHeight = (fittingSize.value * 1.15f).sp
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
