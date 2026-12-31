package com.example.feature.average

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.AverageEval
import com.example.domain.engine.AverageMode
import com.example.ui.components.CalivChipRow
import com.example.ui.components.CalivDecimalField
import com.example.ui.components.CalivHeroResultCard
import com.example.ui.components.CalivStatCard
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuButtonVariant
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.theme.LocalNeuColors

@Composable
fun AverageCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: AverageCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val math = strings.suite.math
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

    val onCopy: (String) -> Unit = { txt ->
        clipboard.setText(AnnotatedString(txt.localizeDigits(useBanglaDigits)))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.suite.nav.averageTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.DeleteSweep,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = {
                        viewModel.clearActiveTab()
                        feedback?.tap()
                    },
                    tint = neu.textSecondary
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

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CalivChipRow(
                items = AverageMode.entries,
                selected = state.mode,
                labelProvider = { m ->
                    if (m == AverageMode.ARITHMETIC) math.avgTabArithmetic else math.avgTabWeighted
                },
                onSelect = viewModel::selectMode,
                tagPrefix = "avg_mode"
            )

            if (state.mode == AverageMode.ARITHMETIC) {
                CalivDecimalField(
                    label = math.avgTabArithmetic,
                    value = state.arithmeticInput,
                    onValueChange = viewModel::setArithmeticInput,
                    placeholder = math.avgNumbersHint,
                    keyboardType = KeyboardType.Text,
                    singleLine = false,
                    showClearWhenFilled = true,
                    testTag = "avg_list_input"
                )

                val res = state.arithmeticResult
                CalivHeroResultCard(
                    title = math.arithmeticMean,
                    value = res?.meanFormatted,
                    emptyPrompt = math.avgNumbersHint,
                    onCopy = { res?.let { onCopy(it.meanFormatted) } },
                    testTag = "avg_result"
                )

                res?.let { r ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivStatCard(math.medianLabel, r.medianFormatted, Modifier.weight(1f), highlightAccent = true)
                        CalivStatCard(math.sumLabel, r.sumFormatted, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivStatCard(math.countLabel, r.count.toString(), Modifier.weight(1f))
                        CalivStatCard(math.rangeLabel, r.rangeFormatted, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivStatCard(math.minLabel, r.minFormatted, Modifier.weight(1f))
                        CalivStatCard(math.maxLabel, r.maxFormatted, Modifier.weight(1f))
                    }
                }
            } else {
                state.weightedEntries.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CalivDecimalField(
                            label = "${math.valueLabel} ${idx + 1}",
                            value = entry.value,
                            onValueChange = { viewModel.updateWeightedValue(entry.id, it) },
                            modifier = Modifier.weight(1f),
                            testTag = "avg_w_val_$idx"
                        )
                        CalivDecimalField(
                            label = math.weightLabel,
                            value = entry.weight,
                            onValueChange = { viewModel.updateWeightedWeight(entry.id, it) },
                            modifier = Modifier.weight(0.85f),
                            testTag = "avg_w_wt_$idx"
                        )
                        if (state.weightedEntries.size > 2) {
                            NeuIconButton(
                                icon = CalivIcons.Remove,
                                contentDescription = math.addRow,
                                onClick = { viewModel.removeWeightedRow(entry.id) },
                                tint = neu.error
                            )
                        }
                    }
                }

                NeuButton(
                    onClick = viewModel::addWeightedRow,
                    variant = NeuButtonVariant.SECONDARY,
                    cornerRadius = 15.dp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { color ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = color)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(math.addRow, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                    }
                }

                when (val eval = state.weightedEval) {
                    null -> CalivHeroResultCard(math.weightedAverageLabel, null, strings.financeEmptyPrompt, {}, testTag = "avg_weighted_result")
                    AverageEval.ZeroWeightError -> CalivHeroResultCard(math.weightedAverageLabel, null, strings.invalidInputError, {}, isError = true, testTag = "avg_weighted_result")
                    is AverageEval.Valid -> {
                        val r = eval.data
                        CalivHeroResultCard(
                            title = math.weightedAverageLabel,
                            value = r.weightedAverageFormatted,
                            emptyPrompt = "",
                            onCopy = { onCopy(r.weightedAverageFormatted) },
                            testTag = "avg_weighted_result"
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CalivStatCard(math.totalWeightLabel, r.totalWeightFormatted, Modifier.weight(1f), highlightAccent = true)
                            CalivStatCard(math.countLabel, r.count.toString(), Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
