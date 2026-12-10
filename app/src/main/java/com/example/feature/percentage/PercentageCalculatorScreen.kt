package com.example.feature.percentage

import android.content.res.Configuration
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.PercentageEvaluation
import com.example.domain.engine.PercentageMode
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
fun PercentageCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: PercentageCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val onCopy: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value.localizeDigits(useBanglaDigits)))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val neu = LocalNeuColors.current
        CalivTopBar(
            title = strings.percentage,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.DeleteSweep,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = {
                        viewModel.clearAll()
                        feedback?.tap()
                    },
                    tint = neu.textSecondary,
                    modifier = Modifier.testTag("pct_clear_all")
                )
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

        val scrollModifier = Modifier
            .widthIn(max = if (isLandscape) 940.dp else 620.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)

        Column(
            modifier = scrollModifier,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    PercentageMode.PERCENT_OF to strings.pctTabPercentOf,
                    PercentageMode.WHAT_PERCENT to strings.pctTabWhatPercent,
                    PercentageMode.PERCENT_CHANGE to strings.pctTabChange,
                    PercentageMode.PERCENT_DIFF to strings.suite.math.pctTabDiff,
                    PercentageMode.FIND_WHOLE to strings.pctTabFindWhole
                )
                modes.forEach { (mode, label) ->
                    NeuButton(
                        onClick = { viewModel.selectMode(mode) },
                        selected = state.mode == mode,
                        cornerRadius = 15.dp,
                        elevation = 3.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pct_mode_${mode.name}")
                    ) { color ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    PercentageInputsColumn(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                    PercentageResultColumn(
                        state = state,
                        onCopy = onCopy,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                PercentageInputsColumn(
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxWidth()
                )
                PercentageResultColumn(
                    state = state,
                    onCopy = onCopy,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PercentageInputsColumn(
    state: PercentageUiState,
    viewModel: PercentageCalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val neu = LocalNeuColors.current

    val (labelA, suffixA, labelB, suffixB) = when (state.mode) {
        PercentageMode.PERCENT_OF -> Quad(strings.pctRateLabel, "%", strings.pctBaseLabel, "")
        PercentageMode.WHAT_PERCENT -> Quad(strings.pctPartLabel, "", strings.pctBaseLabel, "")
        PercentageMode.PERCENT_CHANGE -> Quad(strings.pctFromLabel, "", strings.pctToLabel, "")
        PercentageMode.PERCENT_DIFF -> Quad(strings.pctFromLabel, "", strings.pctToLabel, "")
        PercentageMode.FIND_WHOLE -> Quad(strings.pctPartLabel, "", strings.pctRateLabel, "%")
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PercentageInputField(
            label = labelA,
            value = state.inputA,
            suffix = suffixA,
            onValueChange = viewModel::setInputA,
            testTag = "pct_input_a"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            NeuIconButton(
                icon = CalivIcons.SwapVert,
                contentDescription = stringResource(R.string.cd_swap_units),
                onClick = viewModel::swapInputs,
                tint = neu.accent
            )
        }

        PercentageInputField(
            label = labelB,
            value = state.inputB,
            suffix = suffixB,
            onValueChange = viewModel::setInputB,
            testTag = "pct_input_b"
        )
    }
}

private data class Quad(val a: String, val b: String, val c: String, val d: String)

@Composable
private fun PercentageInputField(
    label: String,
    value: String,
    suffix: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    NeuInsetField(
        cornerRadius = 20.dp,
        depth = 4.dp,
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = "0".localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                color = neu.textSecondary.copy(alpha = 0.45f)
                            )
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        cursorBrush = SolidColor(neu.accent),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            color = neu.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(testTag)
                    )
                }
                if (suffix.isNotEmpty()) {
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = neu.accent
                    )
                }
                if (value.isNotEmpty()) {
                    IconButton(
                        onClick = { onValueChange("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = CalivIcons.Clear,
                            contentDescription = strings.cancel,
                            tint = neu.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PercentageResultColumn(
    state: PercentageUiState,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (val eval = state.evaluation) {
            null -> {
                NeuInsetField(
                    cornerRadius = 24.dp,
                    depth = 5.dp,
                    contentPadding = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.pctEmptyPrompt,
                        style = MaterialTheme.typography.bodyLarge,
                        color = neu.textSecondary.copy(alpha = 0.78f),
                        modifier = Modifier.testTag("pct_result_text")
                    )
                }
            }
            PercentageEvaluation.DivideByZeroError -> {
                NeuInsetField(
                    cornerRadius = 24.dp,
                    depth = 5.dp,
                    contentPadding = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.divideByZeroError,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.error,
                        modifier = Modifier.testTag("pct_result_text")
                    )
                }
            }
            is PercentageEvaluation.Valid -> {
                val r = eval.result
                val displayText = "${r.primaryFormatted}${r.primarySuffix}".localizeDigits(useBanglaDigits)
                NeuInsetField(
                    cornerRadius = 24.dp,
                    depth = 5.dp,
                    contentPadding = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.pctResultLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = neu.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            AutoShrinkNumberText(
                                text = displayText,
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (r.isNegative) neu.error else neu.accent,
                                maxFontSize = 36.sp,
                                minFontSize = 20.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pct_result_text")
                            )
                        }
                        IconButton(
                            onClick = { onCopy(displayText) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = CalivIcons.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_result),
                                tint = neu.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Secondary breakdown stats
                val multLabel = if (state.mode == PercentageMode.PERCENT_DIFF) {
                    strings.suite.math.pctAverageLabel
                } else {
                    strings.pctMultiplierLabel
                }
                val stats = buildList {
                    r.addedFormatted?.let { add(strings.pctAddedLabel to it) }
                    r.subtractedFormatted?.let { add(strings.pctSubtractedLabel to it) }
                    r.differenceFormatted?.let { add(strings.pctDifferenceLabel to it) }
                    r.multiplierFormatted?.let { add(multLabel to it) }
                    r.remainderFormatted?.let { add(strings.pctRemainderLabel to it) }
                }
                if (stats.isNotEmpty()) {
                    stats.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { (label, valStr) ->
                                NeuCard(
                                    cornerRadius = 18.dp,
                                    contentPadding = 14.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = neu.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = valStr.localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = neu.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
