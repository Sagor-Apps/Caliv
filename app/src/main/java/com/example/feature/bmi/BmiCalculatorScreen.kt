package com.example.feature.bmi

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.BmiCategory
import com.example.domain.engine.BmiHeightUnit
import com.example.domain.engine.BmiResult
import com.example.domain.engine.BmiSex
import com.example.domain.engine.BmiWeightUnit
import com.example.domain.engine.BmrResult
import com.example.ui.components.AutoShrinkNumberText
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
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
fun BmiCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: BmiCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.bmi,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.BookmarkAdd,
                    contentDescription = strings.saveToHistory,
                    onClick = {
                        val saved = viewModel.saveSnapshotToHistory()
                        onShowMessage(if (saved) strings.savedToHistory else strings.nothingToSave)
                    }
                )
            }
        )

        val contentModifier = Modifier
            .widthIn(max = if (isLandscape) 940.dp else 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)

        if (isLandscape) {
            Row(
                modifier = contentModifier,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                BmiInputColumn(
                    state = state,
                    viewModel = viewModel,
                    useBanglaDigits = useBanglaDigits,
                    modifier = Modifier.weight(0.48f)
                )
                BmiResultColumn(
                    result = state.result,
                    weightUnit = state.weightUnit,
                    ageText = state.ageText,
                    sex = state.sex,
                    bmrResult = state.bmrResult,
                    onAgeChange = viewModel::setAgeYears,
                    onSexChange = viewModel::setSex,
                    useBanglaDigits = useBanglaDigits,
                    onCopy = {
                        val r = state.result ?: return@BmiResultColumn
                        clipboard.setText(AnnotatedString(r.bmiFormatted.localizeDigits(useBanglaDigits)))
                        feedback?.confirm()
                        onShowMessage(strings.copiedToClipboard)
                    },
                    modifier = Modifier.weight(0.52f)
                )
            }
        } else {
            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BmiResultColumn(
                    result = state.result,
                    weightUnit = state.weightUnit,
                    ageText = state.ageText,
                    sex = state.sex,
                    bmrResult = state.bmrResult,
                    onAgeChange = viewModel::setAgeYears,
                    onSexChange = viewModel::setSex,
                    useBanglaDigits = useBanglaDigits,
                    onCopy = {
                        val r = state.result ?: return@BmiResultColumn
                        clipboard.setText(AnnotatedString(r.bmiFormatted.localizeDigits(useBanglaDigits)))
                        feedback?.confirm()
                        onShowMessage(strings.copiedToClipboard)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                BmiInputColumn(
                    state = state,
                    viewModel = viewModel,
                    useBanglaDigits = useBanglaDigits,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BmiInputColumn(
    state: BmiUiState,
    viewModel: BmiCalculatorViewModel,
    useBanglaDigits: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neu = LocalNeuColors.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Weight Card
        NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.bmiWeightLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuButton(
                        onClick = { viewModel.setWeightUnit(BmiWeightUnit.KG) },
                        selected = state.weightUnit == BmiWeightUnit.KG,
                        cornerRadius = 12.dp,
                        elevation = 2.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bmi_unit_kg")
                    ) { color ->
                        Text(
                            text = "kg",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                    NeuButton(
                        onClick = { viewModel.setWeightUnit(BmiWeightUnit.LB) },
                        selected = state.weightUnit == BmiWeightUnit.LB,
                        cornerRadius = 12.dp,
                        elevation = 2.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bmi_unit_lb")
                    ) { color ->
                        Text(
                            text = "lb",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeuIconButton(
                    icon = CalivIcons.Remove,
                    contentDescription = "Decrease weight",
                    onClick = { viewModel.adjustWeight(-1.0) },
                    size = 48.dp
                )
                NeuInsetField(
                    cornerRadius = 16.dp,
                    depth = 4.dp,
                    contentPadding = 12.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (state.weightText.isEmpty()) {
                                Text(
                                    text = "0".localizeDigits(useBanglaDigits),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = neu.textSecondary.copy(alpha = 0.45f),
                                        textAlign = TextAlign.Center
                                    )
                                )
                            }
                            BasicTextField(
                                value = state.weightText,
                                onValueChange = viewModel::setWeight,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                cursorBrush = SolidColor(neu.accent),
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    color = neu.textPrimary,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bmi_weight_input")
                            )
                        }
                        Text(
                            text = if (state.weightUnit == BmiWeightUnit.KG) "kg" else "lb",
                            style = MaterialTheme.typography.labelMedium,
                            color = neu.textSecondary
                        )
                    }
                }
                NeuIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Increase weight",
                    onClick = { viewModel.adjustWeight(1.0) },
                    size = 48.dp
                )
            }
        }

        // Height Card
        NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.bmiHeightLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuButton(
                        onClick = { viewModel.setHeightUnit(BmiHeightUnit.CM) },
                        selected = state.heightUnit == BmiHeightUnit.CM,
                        cornerRadius = 12.dp,
                        elevation = 2.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bmi_unit_cm")
                    ) { color ->
                        Text(
                            text = "cm",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                    NeuButton(
                        onClick = { viewModel.setHeightUnit(BmiHeightUnit.FT_IN) },
                        selected = state.heightUnit == BmiHeightUnit.FT_IN,
                        cornerRadius = 12.dp,
                        elevation = 2.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bmi_unit_ftin")
                    ) { color ->
                        Text(
                            text = "${strings.bmiFeetShort}·${strings.bmiInchesShort}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (state.heightUnit == BmiHeightUnit.CM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeuIconButton(
                        icon = CalivIcons.Remove,
                        contentDescription = "Decrease height",
                        onClick = { viewModel.adjustHeightCm(-1.0) },
                        size = 48.dp
                    )
                    NeuInsetField(
                        cornerRadius = 16.dp,
                        depth = 4.dp,
                        contentPadding = 12.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (state.heightCmText.isEmpty()) {
                                    Text(
                                        text = "0".localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                            color = neu.textSecondary.copy(alpha = 0.45f),
                                            textAlign = TextAlign.Center
                                        )
                                    )
                                }
                                BasicTextField(
                                    value = state.heightCmText,
                                    onValueChange = viewModel::setHeightCm,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    cursorBrush = SolidColor(neu.accent),
                                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = neu.textPrimary,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bmi_height_cm_input")
                                )
                            }
                            Text(
                                text = "cm",
                                style = MaterialTheme.typography.labelMedium,
                                color = neu.textSecondary
                            )
                        }
                    }
                    NeuIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Increase height",
                        onClick = { viewModel.adjustHeightCm(1.0) },
                        size = 48.dp
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeuInsetField(
                        cornerRadius = 16.dp,
                        depth = 4.dp,
                        contentPadding = 12.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (state.feetText.isEmpty()) {
                                    Text(
                                        text = "0".localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                            color = neu.textSecondary.copy(alpha = 0.45f),
                                            textAlign = TextAlign.Center
                                        )
                                    )
                                }
                                BasicTextField(
                                    value = state.feetText,
                                    onValueChange = viewModel::setFeet,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    cursorBrush = SolidColor(neu.accent),
                                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = neu.textPrimary,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bmi_feet_input")
                                )
                            }
                            Text(
                                text = strings.bmiFeetShort,
                                style = MaterialTheme.typography.labelMedium,
                                color = neu.textSecondary
                            )
                        }
                    }
                    NeuInsetField(
                        cornerRadius = 16.dp,
                        depth = 4.dp,
                        contentPadding = 12.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (state.inchesText.isEmpty()) {
                                    Text(
                                        text = "0".localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                            color = neu.textSecondary.copy(alpha = 0.45f),
                                            textAlign = TextAlign.Center
                                        )
                                    )
                                }
                                BasicTextField(
                                    value = state.inchesText,
                                    onValueChange = viewModel::setInches,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    cursorBrush = SolidColor(neu.accent),
                                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = neu.textPrimary,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bmi_inches_input")
                                )
                            }
                            Text(
                                text = strings.bmiInchesShort,
                                style = MaterialTheme.typography.labelMedium,
                                color = neu.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BmiResultColumn(
    result: BmiResult?,
    weightUnit: BmiWeightUnit,
    ageText: String,
    sex: BmiSex,
    bmrResult: BmrResult?,
    onAgeChange: (String) -> Unit,
    onSexChange: (BmiSex) -> Unit,
    useBanglaDigits: Boolean,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neu = LocalNeuColors.current
    var showBmr by remember { mutableStateOf(false) }

    val categoryColor = when (result?.category) {
        BmiCategory.UNDERWEIGHT -> Color(0xFF38BDF8)
        BmiCategory.NORMAL -> neu.success
        BmiCategory.OVERWEIGHT -> Color(0xFFF59E0B)
        BmiCategory.OBESE -> neu.error
        null -> neu.textSecondary
    }

    val categoryLabel = when (result?.category) {
        BmiCategory.UNDERWEIGHT -> strings.bmiUnderweight
        BmiCategory.NORMAL -> strings.bmiNormal
        BmiCategory.OVERWEIGHT -> strings.bmiOverweight
        BmiCategory.OBESE -> strings.bmiObese
        null -> strings.bmiInvalidPrompt
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Score & Gauge Card
        NeuInsetField(
            cornerRadius = 24.dp,
            depth = 5.dp,
            contentPadding = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.bmiScoreLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = neu.textSecondary
                    )
                    if (result != null) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = CalivIcons.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_result),
                                tint = neu.textSecondary.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoShrinkNumberText(
                        text = (result?.bmiFormatted ?: "--").localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (result != null) categoryColor else neu.textSecondary.copy(alpha = 0.55f),
                        maxFontSize = 44.sp,
                        minFontSize = 24.sp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bmi_score_text")
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(categoryColor.copy(alpha = 0.16f))
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = categoryColor,
                            modifier = Modifier.testTag("bmi_category_text")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                BmiScaleGauge(
                    bmi = result?.bmi ?: 22.0,
                    showMarker = result != null,
                    markerColor = categoryColor,
                    underColor = Color(0xFF38BDF8),
                    normalColor = neu.success,
                    overColor = Color(0xFFF59E0B),
                    obeseColor = neu.error
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("15", "18.5", "25", "30", "40").forEach { tick ->
                        Text(
                            text = tick.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = neu.textSecondary
                        )
                    }
                }
            }
        }

        if (result != null) {
            val unitLabel = if (weightUnit == BmiWeightUnit.KG) "kg" else "lb"
            NeuCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.bmiHealthyRange,
                            style = MaterialTheme.typography.labelMedium,
                            color = neu.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${result.healthyMinFormatted} – ${result.healthyMaxFormatted} $unitLabel"
                                .localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = neu.success
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.bmiIdealWeight,
                            style = MaterialTheme.typography.labelMedium,
                            color = neu.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${result.idealWeightFormatted} $unitLabel".localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = neu.accent
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.bmiPrimeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = neu.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = result.bmiPrimeFormatted.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = neu.accentSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val goalText = when {
                    result.isHealthy -> strings.bmiInHealthyRange
                    result.deltaKg > 0 -> "${strings.bmiGainToHealthy}: +${result.deltaFormatted} $unitLabel"
                    else -> "${strings.bmiLoseToHealthy}: −${result.deltaFormatted} $unitLabel"
                }.localizeDigits(useBanglaDigits)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(categoryColor.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = goalText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = categoryColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Expandable Daily Calories (BMR) Card
            NeuCard(
                onClick = { showBmr = !showBmr },
                cornerRadius = 20.dp,
                contentPadding = 14.dp,
                modifier = Modifier.fillMaxWidth().testTag("bmi_bmr_toggle")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.bmiBmrSectionTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.textPrimary
                    )
                    Text(
                        text = if (showBmr) "▲" else "▼",
                        style = MaterialTheme.typography.labelMedium,
                        color = neu.accent
                    )
                }

                AnimatedVisibility(visible = showBmr) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeuInsetField(
                                cornerRadius = 14.dp,
                                depth = 3.dp,
                                contentPadding = 10.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${strings.bmiAgeLabel}: ",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = neu.textSecondary
                                    )
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (ageText.isEmpty()) {
                                            Text(
                                                text = "--",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = neu.textSecondary.copy(alpha = 0.45f)
                                            )
                                        }
                                        BasicTextField(
                                            value = ageText,
                                            onValueChange = onAgeChange,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            cursorBrush = SolidColor(neu.accent),
                                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                                color = neu.textPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("bmi_age_input")
                                        )
                                    }
                                }
                            }

                            NeuButton(
                                onClick = { onSexChange(BmiSex.MALE) },
                                selected = sex == BmiSex.MALE,
                                cornerRadius = 14.dp,
                                elevation = 2.dp,
                                modifier = Modifier.height(48.dp)
                            ) { color ->
                                Text(
                                    text = strings.bmiMale,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = color,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                            NeuButton(
                                onClick = { onSexChange(BmiSex.FEMALE) },
                                selected = sex == BmiSex.FEMALE,
                                cornerRadius = 14.dp,
                                elevation = 2.dp,
                                modifier = Modifier.height(48.dp)
                            ) { color ->
                                Text(
                                    text = strings.bmiFemale,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = color,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }

                        bmrResult?.let { bmr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(strings.bmiBmrLabel, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                                    Text(
                                        text = "${bmr.bmrCalories} kcal".localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                        color = neu.accent
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(strings.bmiCaloriesSedentary, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                                    Text(
                                        text = "${bmr.sedentaryCalories} kcal".localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                        color = neu.textPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(strings.bmiCaloriesModerate, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                                    Text(
                                        text = "${bmr.moderateCalories} kcal".localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                        color = neu.accentSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(strings.bmiCaloriesActive, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                                    Text(
                                        text = "${bmr.activeCalories} kcal".localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                        color = neu.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BmiScaleGauge(
    bmi: Double,
    showMarker: Boolean,
    markerColor: Color,
    underColor: Color,
    normalColor: Color,
    overColor: Color,
    obeseColor: Color
) {
    // Map BMI [15..40] into [0..1]
    val rawRatio = ((bmi - 15.0) / 25.0).toFloat().coerceIn(0.02f, 0.98f)
    val animatedRatio by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bmi_gauge_marker"
    )
    val neu = LocalNeuColors.current

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
    ) {
        val barHeight = 10.dp.toPx()
        val cy = size.height / 2f
        val top = cy - barHeight / 2f
        val totalW = size.width

        // Zone boundaries in [15..40]: 18.5 -> 0.14, 25 -> 0.40, 30 -> 0.60
        val w1 = totalW * 0.14f
        val w2 = totalW * 0.26f
        val w3 = totalW * 0.20f
        val w4 = totalW * 0.40f
        val gap = 2.dp.toPx()

        drawRoundRect(
            color = underColor,
            topLeft = Offset(0f, top),
            size = Size((w1 - gap).coerceAtLeast(2f), barHeight),
            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
        )
        drawRoundRect(
            color = normalColor,
            topLeft = Offset(w1, top),
            size = Size((w2 - gap).coerceAtLeast(2f), barHeight),
            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
        )
        drawRoundRect(
            color = overColor,
            topLeft = Offset(w1 + w2, top),
            size = Size((w3 - gap).coerceAtLeast(2f), barHeight),
            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
        )
        drawRoundRect(
            color = obeseColor,
            topLeft = Offset(w1 + w2 + w3, top),
            size = Size(w4.coerceAtLeast(2f), barHeight),
            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
        )

        if (showMarker) {
            val mx = totalW * animatedRatio
            drawCircle(
                color = neu.base,
                radius = 9.dp.toPx(),
                center = Offset(mx, cy)
            )
            drawCircle(
                color = markerColor,
                radius = 6.dp.toPx(),
                center = Offset(mx, cy)
            )
        }
    }
}
