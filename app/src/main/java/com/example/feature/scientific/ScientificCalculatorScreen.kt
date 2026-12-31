package com.example.feature.scientific

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.ScientificError
import com.example.ui.components.AutoShrinkNumberText
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuButtonVariant
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.theme.LocalNeuColors

@Composable
fun ScientificCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ScientificCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val errorMsg = when (state.error) {
        ScientificError.DIVISION_BY_ZERO -> strings.divideByZeroError
        ScientificError.SYNTAX_ERROR -> strings.syntaxError
        ScientificError.DOMAIN_ERROR -> strings.domainError
        ScientificError.OVERFLOW -> strings.overflowError
        null -> null
    }

    val onCopy = {
        val text = errorMsg ?: state.result.localizeDigits(useBanglaDigits)
        clipboard.setText(AnnotatedString(text))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.scientific,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuButton(
                    onClick = viewModel::cycleAngleUnit,
                    variant = NeuButtonVariant.SECONDARY,
                    cornerRadius = 14.dp,
                    elevation = 4.dp,
                    contentDescription = state.angleUnit.label,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sci_angle_toggle")
                ) { color ->
                    Text(
                        text = state.angleUnit.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        )

        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = if (isLandscape) 940.dp else 480.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            val sciRowHeight = if (isLandscape) 40.dp else ((maxHeight * 0.27f) / 4f).coerceIn(38.dp, 44.dp)
            val numRowHeight = if (isLandscape) 42.dp else ((maxHeight * 0.40f) / 5f).coerceIn(44.dp, 50.dp)

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val exprScroll = rememberScrollState()
                val exprText = state.expression.ifEmpty { "0" }.localizeDigits(useBanglaDigits)
                LaunchedEffect(exprText) {
                    exprScroll.scrollTo(exprScroll.maxValue)
                }

                // Spacious Inset Display
                NeuInsetField(
                    cornerRadius = 22.dp,
                    depth = 5.dp,
                    contentPadding = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("sci_display")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = onCopy,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = CalivIcons.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_result),
                                        tint = neu.textSecondary.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(neu.accentSecondary.copy(alpha = 0.14f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = buildString {
                                            append(state.angleUnit.label)
                                            if (state.hasMemory) append(" • M")
                                            if (state.isSecondFunction) append(" • 2nd")
                                            if (state.isHyperbolic) append(" • HYP")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = neu.accentSecondary
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(exprScroll)
                            ) {
                                Text(
                                    text = exprText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (state.isResultShown) FontWeight.Normal else FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (state.isResultShown) neu.textSecondary else neu.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.testTag("sci_expression")
                                )
                            }
                            HorizontalDivider(
                                color = neu.divider.copy(alpha = 0.45f),
                                modifier = Modifier.padding(vertical = 5.dp)
                            )
                            val showingPreview = !state.isResultShown && state.livePreview.isNotBlank() && errorMsg == null
                            val displayResult = errorMsg ?: if (state.isResultShown) {
                                state.result.localizeDigits(useBanglaDigits)
                            } else if (state.livePreview.isNotBlank()) {
                                "= ${state.livePreview.localizeDigits(useBanglaDigits)}"
                            } else {
                                state.result.localizeDigits(useBanglaDigits)
                            }
                            AutoShrinkNumberText(
                                text = displayResult,
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    errorMsg != null -> neu.error
                                    showingPreview -> neu.accent
                                    else -> neu.textPrimary
                                },
                                maxFontSize = if (errorMsg != null) 20.sp else 36.sp,
                                minFontSize = 18.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sci_result")
                            )
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        LandscapeScientificPanel(
                            state = state,
                            rowHeight = sciRowHeight,
                            viewModel = viewModel,
                            modifier = Modifier.weight(0.56f)
                        )
                        StandardNumberPad(
                            rowHeight = numRowHeight,
                            useBanglaDigits = useBanglaDigits,
                            onToken = viewModel::appendToken,
                            onBackspace = viewModel::backspace,
                            onClearAll = viewModel::clearAll,
                            onToggleSign = viewModel::toggleSign,
                            onEvaluate = viewModel::evaluate,
                            modifier = Modifier.weight(0.44f)
                        )
                    }
                } else {
                    PortraitScientificHeader(
                        state = state,
                        rowHeight = sciRowHeight,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxWidth()
                    )
                    StandardNumberPad(
                        rowHeight = numRowHeight,
                        useBanglaDigits = useBanglaDigits,
                        onToken = viewModel::appendToken,
                        onBackspace = viewModel::backspace,
                        onClearAll = viewModel::clearAll,
                        onToggleSign = viewModel::toggleSign,
                        onEvaluate = viewModel::evaluate,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitScientificHeader(
    state: ScientificUiState,
    rowHeight: Dp,
    viewModel: ScientificCalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val inv = state.isSecondFunction
    val hyp = state.isHyperbolic

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            SciKey("2nd", selected = inv, variant = NeuButtonVariant.SECONDARY, onClick = viewModel::toggleSecondFunction, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("hyp", selected = hyp, variant = NeuButtonVariant.SECONDARY, onClick = viewModel::toggleHyperbolic, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("MC", enabled = state.hasMemory, onClick = viewModel::memoryClear, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("MR", enabled = state.hasMemory, onClick = viewModel::memoryRecall, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("M+", onClick = viewModel::memoryAdd, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("M−", onClick = viewModel::memorySubtract, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            val sinLabel = when { hyp -> "sinh"; inv -> "sin⁻¹"; else -> "sin" }
            val sinFn = when { hyp -> "sinh"; inv -> "asin"; else -> "sin" }
            val cosLabel = when { hyp -> "cosh"; inv -> "cos⁻¹"; else -> "cos" }
            val cosFn = when { hyp -> "cosh"; inv -> "acos"; else -> "cos" }
            val tanLabel = when { hyp -> "tanh"; inv -> "tan⁻¹"; else -> "tan" }
            val tanFn = when { hyp -> "tanh"; inv -> "atan"; else -> "tan" }
            SciKey(sinLabel, onClick = { viewModel.appendFunction(sinFn) }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey(cosLabel, onClick = { viewModel.appendFunction(cosFn) }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey(tanLabel, onClick = { viewModel.appendFunction(tanFn) }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("log", onClick = { viewModel.appendFunction("log") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("ln", onClick = { viewModel.appendFunction("ln") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("Ans", variant = NeuButtonVariant.SECONDARY, onClick = { viewModel.appendToken("Ans") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            SciKey(if (inv) "∛" else "√", onClick = { viewModel.appendFunction(if (inv) "cbrt" else "sqrt") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey(if (inv) "x³" else "x²", onClick = { viewModel.appendToken(if (inv) "^3" else "^2") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("xʸ", onClick = { viewModel.appendToken("^") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey(if (inv) "eˣ" else "10ˣ", onClick = { viewModel.appendFunction(if (inv) "exp" else "tenPow") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("n!", onClick = { viewModel.appendToken("!") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("EXP", onClick = viewModel::appendExpNotation, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            SciKey("(", onClick = { viewModel.appendToken("(") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey(")", onClick = { viewModel.appendToken(")") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("π", onClick = { viewModel.appendToken("π") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("e", onClick = { viewModel.appendToken("e") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("1/x", onClick = { viewModel.appendFunction("inv") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("|x|", onClick = { viewModel.appendFunction("abs") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun LandscapeScientificPanel(
    state: ScientificUiState,
    rowHeight: Dp,
    viewModel: ScientificCalculatorViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SciKey("MC", enabled = state.hasMemory, onClick = viewModel::memoryClear, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("MR", enabled = state.hasMemory, onClick = viewModel::memoryRecall, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("M+", onClick = viewModel::memoryAdd, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("M−", onClick = viewModel::memorySubtract, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("(", onClick = { viewModel.appendToken("(") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey(")", onClick = { viewModel.appendToken(")") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("EXP", onClick = viewModel::appendExpNotation, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SciKey("sin", onClick = { viewModel.appendFunction("sin") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("cos", onClick = { viewModel.appendFunction("cos") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("tan", onClick = { viewModel.appendFunction("tan") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("sin⁻¹", onClick = { viewModel.appendFunction("asin") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("cos⁻¹", onClick = { viewModel.appendFunction("acos") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("tan⁻¹", onClick = { viewModel.appendFunction("atan") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("n!", onClick = { viewModel.appendToken("!") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SciKey("sinh", onClick = { viewModel.appendFunction("sinh") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("cosh", onClick = { viewModel.appendFunction("cosh") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("tanh", onClick = { viewModel.appendFunction("tanh") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("log", onClick = { viewModel.appendFunction("log") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("ln", onClick = { viewModel.appendFunction("ln") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("√", onClick = { viewModel.appendFunction("sqrt") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("∛", onClick = { viewModel.appendFunction("cbrt") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SciKey("x²", onClick = { viewModel.appendToken("^2") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("x³", onClick = { viewModel.appendToken("^3") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("xʸ", onClick = { viewModel.appendToken("^") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("10ˣ", onClick = { viewModel.appendFunction("tenPow") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("eˣ", onClick = { viewModel.appendFunction("exp") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("1/x", onClick = { viewModel.appendFunction("inv") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("|x|", onClick = { viewModel.appendFunction("abs") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SciKey("π", onClick = { viewModel.appendToken("π") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("e", onClick = { viewModel.appendToken("e") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("Ans", variant = NeuButtonVariant.SECONDARY, onClick = { viewModel.appendToken("Ans") }, modifier = Modifier.weight(2f).fillMaxHeight())
        }
    }
}

@Composable
private fun StandardNumberPad(
    rowHeight: Dp,
    useBanglaDigits: Boolean,
    onToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onToggleSign: () -> Unit,
    onEvaluate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciKey("AC", variant = NeuButtonVariant.SECONDARY, onClick = onClearAll, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("+/−", variant = NeuButtonVariant.SECONDARY, onClick = onToggleSign, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("%", variant = NeuButtonVariant.SECONDARY, onClick = { onToken("%") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey("÷", variant = NeuButtonVariant.ACCENT, onClick = { onToken("÷") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("7", "8", "9").forEach { d ->
                SciKey(d.localizeDigits(useBanglaDigits), onClick = { onToken(d) }, modifier = Modifier.weight(1f).fillMaxHeight())
            }
            SciKey("×", variant = NeuButtonVariant.ACCENT, onClick = { onToken("×") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("4", "5", "6").forEach { d ->
                SciKey(d.localizeDigits(useBanglaDigits), onClick = { onToken(d) }, modifier = Modifier.weight(1f).fillMaxHeight())
            }
            SciKey("−", variant = NeuButtonVariant.ACCENT, onClick = { onToken("−") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("1", "2", "3").forEach { d ->
                SciKey(d.localizeDigits(useBanglaDigits), onClick = { onToken(d) }, modifier = Modifier.weight(1f).fillMaxHeight())
            }
            SciKey("+", variant = NeuButtonVariant.ACCENT, onClick = { onToken("+") }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciKey("0".localizeDigits(useBanglaDigits), onClick = { onToken("0") }, modifier = Modifier.weight(1f).fillMaxHeight())
            SciKey(".", onClick = { onToken(".") }, modifier = Modifier.weight(1f).fillMaxHeight())
            NeuButton(
                onClick = onBackspace,
                onLongClick = onClearAll,
                cornerRadius = 14.dp,
                elevation = 3.5.dp,
                contentDescription = stringResource(R.string.cd_backspace),
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("sci_backspace")
            ) { color ->
                Icon(
                    imageVector = CalivIcons.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            SciKey("=", variant = NeuButtonVariant.ACCENT, onClick = onEvaluate, testTag = "sci_equals", modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun SciKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    variant: NeuButtonVariant = NeuButtonVariant.DEFAULT,
    testTag: String? = null
) {
    NeuButton(
        onClick = onClick,
        selected = selected,
        enabled = enabled,
        variant = variant,
        cornerRadius = 14.dp,
        elevation = 3.5.dp,
        contentDescription = label,
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) { contentColor ->
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = if (label.length > 3) 12.sp else 16.sp,
                    fontWeight = if (variant == NeuButtonVariant.ACCENT) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
