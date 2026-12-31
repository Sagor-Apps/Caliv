package com.example.feature.ratio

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.RatioEval
import com.example.domain.engine.RatioMode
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
fun RatioCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: RatioCalculatorViewModel = hiltViewModel()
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
            title = strings.suite.nav.ratioTitle,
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
                items = RatioMode.entries,
                selected = state.mode,
                labelProvider = { mode ->
                    when (mode) {
                        RatioMode.SIMPLIFY -> math.ratioTabSimplify
                        RatioMode.PROPORTION -> math.ratioTabProportion
                        RatioMode.SPLIT_TOTAL -> math.ratioTabSplit
                    }
                },
                onSelect = viewModel::selectMode,
                tagPrefix = "ratio_mode"
            )

            when (state.mode) {
                RatioMode.SIMPLIFY -> {
                    RatioTermsEditor(state.terms, viewModel)
                    when (val eval = state.simplifyEval) {
                        null -> CalivHeroResultCard(math.ratioSimplifiedLabel, null, strings.financeEmptyPrompt, {}, testTag = "ratio_result")
                        RatioEval.ZeroOrInvalidError -> CalivHeroResultCard(math.ratioSimplifiedLabel, null, strings.invalidInputError, {}, isError = true, testTag = "ratio_result")
                        is RatioEval.Valid -> {
                            val r = eval.data
                            CalivHeroResultCard(
                                title = math.ratioSimplifiedLabel,
                                value = r.simplifiedDisplay,
                                subtitle = "${math.unitRatioLabel}: ${r.unitFirstRatio}",
                                emptyPrompt = "",
                                onCopy = { onCopy(r.simplifiedDisplay) },
                                testTag = "ratio_result"
                            )
                            CalivStatCard(
                                label = math.shareBreakdownLabel,
                                value = r.percentageShares.joinToString("  •  "),
                                highlightAccent = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                RatioMode.PROPORTION -> {
                    Text(math.proportionHint, style = MaterialTheme.typography.bodySmall, color = neu.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        CalivDecimalField("A", state.propA, viewModel::setPropA, Modifier.weight(1f), testTag = "ratio_prop_a")
                        Text(":", style = MaterialTheme.typography.headlineMedium, color = neu.accent)
                        CalivDecimalField("B", state.propB, viewModel::setPropB, Modifier.weight(1f), testTag = "ratio_prop_b")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        CalivDecimalField("C", state.propC, viewModel::setPropC, Modifier.weight(1f), testTag = "ratio_prop_c")
                        Text(":", style = MaterialTheme.typography.headlineMedium, color = neu.accent)
                        CalivDecimalField("D", state.propD, viewModel::setPropD, Modifier.weight(1f), testTag = "ratio_prop_d")
                    }
                    when (val eval = state.propEval) {
                        null -> CalivHeroResultCard(math.proportionSolvedLabel, null, math.proportionHint, {}, testTag = "ratio_prop_result")
                        RatioEval.ZeroOrInvalidError -> CalivHeroResultCard(math.proportionSolvedLabel, null, strings.divideByZeroError, {}, isError = true, testTag = "ratio_prop_result")
                        is RatioEval.Valid -> {
                            val letter = listOf("A", "B", "C", "D")[eval.data.missingIndex]
                            CalivHeroResultCard(
                                title = "${math.proportionSolvedLabel} ($letter)",
                                value = eval.data.solvedFormatted,
                                emptyPrompt = "",
                                onCopy = { onCopy(eval.data.solvedFormatted) },
                                testTag = "ratio_prop_result"
                            )
                        }
                    }
                }
                RatioMode.SPLIT_TOTAL -> {
                    CalivDecimalField(
                        label = math.totalToSplitLabel,
                        value = state.splitTotalInput,
                        onValueChange = viewModel::setSplitTotal,
                        testTag = "ratio_split_total_input"
                    )
                    RatioTermsEditor(state.terms, viewModel)
                    when (val eval = state.splitEval) {
                        null -> CalivHeroResultCard(math.shareBreakdownLabel, null, strings.financeEmptyPrompt, {}, testTag = "ratio_split_result")
                        RatioEval.ZeroOrInvalidError -> CalivHeroResultCard(math.shareBreakdownLabel, null, strings.invalidInputError, {}, isError = true, testTag = "ratio_split_result")
                        is RatioEval.Valid -> {
                            val shares = eval.data.amounts
                            val pcts = eval.data.percentages
                            CalivHeroResultCard(
                                title = math.shareBreakdownLabel,
                                value = shares.joinToString("  :  "),
                                emptyPrompt = "",
                                onCopy = { onCopy(shares.joinToString(", ")) },
                                testTag = "ratio_split_result"
                            )
                            shares.chunked(2).forEachIndexed { rowIdx, pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pair.forEachIndexed { colIdx, amt ->
                                        val idx = rowIdx * 2 + colIdx
                                        CalivStatCard(
                                            label = "${math.ratioTermLabel} ${idx + 1} (${pcts[idx]})",
                                            value = amt,
                                            highlightAccent = colIdx == 0,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RatioTermsEditor(
    terms: List<String>,
    viewModel: RatioCalculatorViewModel
) {
    val math = LocalAppStrings.current.suite.math
    val neu = LocalNeuColors.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        terms.forEachIndexed { idx, value ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalivDecimalField(
                    label = "${math.ratioTermLabel} ${idx + 1}",
                    value = value,
                    onValueChange = { viewModel.updateTerm(idx, it) },
                    modifier = Modifier.weight(1f),
                    testTag = "ratio_term_$idx"
                )
                if (terms.size > 2) {
                    NeuIconButton(
                        icon = CalivIcons.Remove,
                        contentDescription = math.ratioTermLabel,
                        onClick = { viewModel.removeTerm(idx) },
                        tint = neu.error
                    )
                }
            }
        }
        if (terms.size < 4) {
            NeuButton(
                onClick = viewModel::addTerm,
                variant = NeuButtonVariant.SECONDARY,
                cornerRadius = 15.dp,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { color ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = color)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(math.addRatioTerm, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                }
            }
        }
    }
}
