package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.theme.LocalNeuColors

@Composable
fun CalivDecimalField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "0",
    suffix: String = "",
    keyboardType: KeyboardType = KeyboardType.Decimal,
    singleLine: Boolean = true,
    showClearWhenFilled: Boolean = false,
    testTag: String? = null
) {
    val neu = LocalNeuColors.current
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current

    NeuInsetField(
        cornerRadius = 18.dp,
        depth = 4.dp,
        contentPadding = 12.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = neu.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder.localizeDigits(useBanglaDigits),
                            style = if (singleLine) {
                                MaterialTheme.typography.titleLarge.copy(
                                    color = neu.textSecondary.copy(alpha = 0.45f),
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            } else {
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = neu.textSecondary.copy(alpha = 0.58f)
                                )
                            },
                            maxLines = if (singleLine) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        cursorBrush = SolidColor(neu.accent),
                        textStyle = if (singleLine) {
                            MaterialTheme.typography.titleLarge.copy(
                                color = neu.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                        } else {
                            MaterialTheme.typography.bodyLarge.copy(
                                color = neu.textPrimary,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                    )
                }
                if (suffix.isNotEmpty()) {
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neu.accent
                    )
                }
                if (showClearWhenFilled && value.isNotEmpty()) {
                    IconButton(
                        onClick = { onValueChange("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = CalivIcons.Clear,
                            contentDescription = strings.suite.nav.resetClear,
                            tint = neu.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalivHeroResultCard(
    title: String,
    value: String?,
    emptyPrompt: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isError: Boolean = false,
    testTag: String? = null
) {
    val neu = LocalNeuColors.current
    val useBanglaDigits = LocalUseBanglaDigits.current

    NeuInsetField(
        cornerRadius = 24.dp,
        depth = 5.dp,
        contentPadding = 18.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(if (value != null) 42.dp else 28.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isError -> neu.error
                            value != null -> neu.accent
                            else -> neu.textSecondary.copy(alpha = 0.25f)
                        }
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = neu.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (value != null) {
                    AutoShrinkNumberText(
                        text = value.localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isError) neu.error else neu.accent,
                        maxFontSize = 34.sp,
                        minFontSize = 18.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = neu.accentSecondary
                        )
                    }
                } else {
                    Text(
                        text = emptyPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) neu.error else neu.textSecondary.copy(alpha = 0.74f),
                        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
                    )
                }
            }
            if (value != null) {
                IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = CalivIcons.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_result),
                        tint = neu.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CalivStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightAccent: Boolean = false
) {
    val neu = LocalNeuColors.current
    val useBanglaDigits = LocalUseBanglaDigits.current

    NeuCard(modifier = modifier, cornerRadius = 18.dp, contentPadding = 14.dp) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = neu.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value.localizeDigits(useBanglaDigits),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlightAccent) neu.accentSecondary else neu.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun <T> CalivChipRow(
    items: List<T>,
    selected: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val tagMod = if (tagPrefix != null) Modifier.testTag("${tagPrefix}_$item") else Modifier
            NeuButton(
                onClick = { onSelect(item) },
                selected = selected == item,
                cornerRadius = 15.dp,
                elevation = 3.dp,
                modifier = Modifier
                    .height(48.dp)
                    .then(tagMod)
            ) { color ->
                Text(
                    text = labelProvider(item),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }
    }
}

@Composable
fun CalivStepperCard(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    suffix: String = ""
) {
    val neu = LocalNeuColors.current
    val useBanglaDigits = LocalUseBanglaDigits.current

    NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = neu.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeuIconButton(
                    icon = CalivIcons.Remove,
                    contentDescription = "Decrease $label",
                    onClick = onDecrement,
                    size = 48.dp
                )
                Text(
                    text = "$value$suffix".localizeDigits(useBanglaDigits),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = neu.accent
                )
                NeuIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Increase $label",
                    onClick = onIncrement,
                    size = 48.dp
                )
            }
        }
    }
}
