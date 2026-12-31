package com.example.feature.basic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.engine.BasicOperator
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuButtonVariant
import com.example.ui.theme.LocalNeuColors

@Composable
internal fun BasicMemoryRow(
    hasMemory: Boolean,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MemoryPillButton("MC", enabled = hasMemory, onClick = onMemoryClear, testTag = "key_mc", modifier = Modifier.weight(1f))
        MemoryPillButton("MR", enabled = hasMemory, onClick = onMemoryRecall, testTag = "key_mr", modifier = Modifier.weight(1f))
        MemoryPillButton("M+", enabled = true, onClick = onMemoryAdd, testTag = "key_m_plus", modifier = Modifier.weight(1f))
        MemoryPillButton("M−", enabled = true, onClick = onMemorySubtract, testTag = "key_m_minus", modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MemoryPillButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    NeuButton(
        onClick = onClick,
        enabled = enabled,
        variant = NeuButtonVariant.SECONDARY,
        cornerRadius = 14.dp,
        elevation = 3.dp,
        contentDescription = label,
        modifier = modifier.height(48.dp).testTag(testTag)
    ) { color ->
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
    }
}

@Composable
internal fun BasicKeypad(
    rowHeight: Dp,
    spacing: Dp,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (BasicOperator) -> Unit,
    onToggleSign: () -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing, Alignment.Bottom)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            CalcKeyButton("AC", onClearAll, NeuButtonVariant.SECONDARY, "key_ac", Modifier.weight(1f).fillMaxHeight())
            CalcKeyButton("+/−", onToggleSign, NeuButtonVariant.SECONDARY, "key_sign", Modifier.weight(1f).fillMaxHeight())
            CalcKeyButton("%", onPercent, NeuButtonVariant.SECONDARY, "key_percent", Modifier.weight(1f).fillMaxHeight())
            CalcKeyButton("÷", { onOperator(BasicOperator.DIVIDE) }, NeuButtonVariant.ACCENT, "key_div", Modifier.weight(1f).fillMaxHeight())
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            listOf('7', '8', '9').forEach { d ->
                CalcKeyButton(
                    d.toString().localizeDigits(useBanglaDigits),
                    { onDigit(d) },
                    testTag = "key_$d",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            CalcKeyButton("×", { onOperator(BasicOperator.MULTIPLY) }, NeuButtonVariant.ACCENT, "key_mul", Modifier.weight(1f).fillMaxHeight())
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            listOf('4', '5', '6').forEach { d ->
                CalcKeyButton(
                    d.toString().localizeDigits(useBanglaDigits),
                    { onDigit(d) },
                    testTag = "key_$d",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            CalcKeyButton("−", { onOperator(BasicOperator.SUBTRACT) }, NeuButtonVariant.ACCENT, "key_sub", Modifier.weight(1f).fillMaxHeight())
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            listOf('1', '2', '3').forEach { d ->
                CalcKeyButton(
                    d.toString().localizeDigits(useBanglaDigits),
                    { onDigit(d) },
                    testTag = "key_$d",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            CalcKeyButton("+", { onOperator(BasicOperator.ADD) }, NeuButtonVariant.ACCENT, "key_add", Modifier.weight(1f).fillMaxHeight())
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            CalcKeyButton("0".localizeDigits(useBanglaDigits), { onDigit('0') }, testTag = "key_0", modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKeyButton(".", onDecimal, testTag = "key_dot", modifier = Modifier.weight(1f).fillMaxHeight())
            NeuButton(
                onClick = onBackspace,
                onLongClick = onClearAll,
                contentDescription = stringResource(R.string.cd_backspace),
                cornerRadius = 18.dp,
                elevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("key_backspace")
            ) { contentColor ->
                Icon(
                    imageVector = CalivIcons.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = neu.textSecondary.takeIf { contentColor == neu.textPrimary } ?: contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            CalcKeyButton("=", onEquals, NeuButtonVariant.ACCENT, "key_equals", Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    onClick: () -> Unit,
    variant: NeuButtonVariant = NeuButtonVariant.DEFAULT,
    testTag: String,
    modifier: Modifier = Modifier
) {
    NeuButton(
        onClick = onClick,
        variant = variant,
        cornerRadius = 18.dp,
        elevation = 4.dp,
        contentDescription = label,
        modifier = modifier.testTag(testTag)
    ) { contentColor ->
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = if (variant == NeuButtonVariant.ACCENT) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 20.sp
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
