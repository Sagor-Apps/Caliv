package com.example.feature.fraction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.FractionEvaluation
import com.example.domain.engine.FractionOp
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
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.theme.LocalNeuColors

@Composable
fun FractionCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: FractionCalculatorViewModel = hiltViewModel()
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
            title = strings.suite.nav.fractionTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.SwapVert,
                    contentDescription = stringResource(R.string.cd_swap_units),
                    onClick = viewModel::swapSides,
                    tint = neu.accent
                )
                NeuIconButton(
                    icon = CalivIcons.DeleteSweep,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = {
                        viewModel.clearAll()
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
            FractionInputCard(
                whole = state.leftWhole,
                num = state.leftNum,
                den = state.leftDen,
                onWholeChange = viewModel::setLeftWhole,
                onNumChange = viewModel::setLeftNum,
                onDenChange = viewModel::setLeftDen,
                tagPrefix = "frac_left"
            )

            // Operator buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FractionOp.entries.forEach { op ->
                    NeuButton(
                        onClick = { viewModel.setOp(op) },
                        selected = state.op == op,
                        cornerRadius = 16.dp,
                        elevation = 3.dp,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("frac_op_${op.name}")
                    ) { color ->
                        Text(op.symbol, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
                    }
                }
            }

            FractionInputCard(
                whole = state.rightWhole,
                num = state.rightNum,
                den = state.rightDen,
                onWholeChange = viewModel::setRightWhole,
                onNumChange = viewModel::setRightNum,
                onDenChange = viewModel::setRightDen,
                tagPrefix = "frac_right"
            )

            when (val eval = state.evaluation) {
                null -> CalivHeroResultCard(
                    title = math.simplifiedFraction,
                    value = null,
                    emptyPrompt = strings.financeEmptyPrompt,
                    onCopy = {},
                    testTag = "frac_result"
                )
                FractionEvaluation.DivideByZeroError -> CalivHeroResultCard(
                    title = math.simplifiedFraction,
                    value = null,
                    emptyPrompt = strings.divideByZeroError,
                    isError = true,
                    onCopy = {},
                    testTag = "frac_result"
                )
                FractionEvaluation.InvalidInputError -> CalivHeroResultCard(
                    title = math.simplifiedFraction,
                    value = null,
                    emptyPrompt = strings.invalidInputError,
                    isError = true,
                    onCopy = {},
                    testTag = "frac_result"
                )
                is FractionEvaluation.Valid -> {
                    val r = eval.result
                    CalivHeroResultCard(
                        title = math.simplifiedFraction,
                        value = r.improperFormatted,
                        subtitle = r.mixedFormatted?.let { "${math.mixedNumberLabel}: $it" },
                        onCopy = { onCopy(r.mixedFormatted ?: r.improperFormatted) },
                        emptyPrompt = "",
                        testTag = "frac_result"
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CalivStatCard(
                            label = math.decimalValueLabel,
                            value = r.decimalFormatted,
                            highlightAccent = true,
                            modifier = Modifier.weight(1f)
                        )
                        CalivStatCard(
                            label = strings.percentage,
                            value = r.percentFormatted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FractionInputCard(
    whole: String,
    num: String,
    den: String,
    onWholeChange: (String) -> Unit,
    onNumChange: (String) -> Unit,
    onDenChange: (String) -> Unit,
    tagPrefix: String
) {
    val math = LocalAppStrings.current.suite.math
    val neu = LocalNeuColors.current

    NeuCard(cornerRadius = 20.dp, contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalivDecimalField(
                label = math.wholeNumberOpt,
                value = whole,
                onValueChange = onWholeChange,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(0.85f),
                testTag = "${tagPrefix}_whole"
            )
            Column(
                modifier = Modifier.weight(1.25f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalivDecimalField(
                    label = math.numerator,
                    value = num,
                    onValueChange = onNumChange,
                    keyboardType = KeyboardType.Number,
                    testTag = "${tagPrefix}_num"
                )
                HorizontalDivider(color = neu.accent.copy(alpha = 0.5f), thickness = 2.dp)
                CalivDecimalField(
                    label = math.denominator,
                    value = den,
                    onValueChange = onDenChange,
                    keyboardType = KeyboardType.Number,
                    testTag = "${tagPrefix}_den"
                )
            }
        }
    }
}
