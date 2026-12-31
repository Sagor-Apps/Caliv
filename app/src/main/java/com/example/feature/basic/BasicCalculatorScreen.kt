package com.example.feature.basic

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.BasicCalcState
import com.example.domain.engine.BasicErrorReason
import com.example.domain.model.HistoryItem
import com.example.ui.components.AutoShrinkNumberText
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.theme.LocalNeuColors

@Composable
fun BasicCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: BasicCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val errorMessage = when (state.error) {
        BasicErrorReason.DIVISION_BY_ZERO -> strings.divideByZeroError
        BasicErrorReason.INVALID_EXPRESSION -> strings.syntaxError
        BasicErrorReason.OVERFLOW -> strings.overflowError
        null -> null
    }

    val copyAction = {
        val toCopy = errorMessage ?: state.resultDisplay.localizeDigits(useBanglaDigits)
        clipboard.setText(AnnotatedString(toCopy))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.basic,
            onOpenDrawer = onOpenDrawer
        )

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicDisplayPanel(
                    state = state,
                    recentHistory = recentHistory,
                    errorMessage = errorMessage,
                    useBanglaDigits = useBanglaDigits,
                    onCopy = copyAction,
                    onSwipeBackspace = viewModel::onBackspace,
                    onRecallHistory = viewModel::recallHistoryItem,
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                )
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom)
                ) {
                    BasicMemoryRow(
                        hasMemory = state.hasMemory,
                        onMemoryClear = viewModel::onMemoryClear,
                        onMemoryRecall = viewModel::onMemoryRecall,
                        onMemoryAdd = viewModel::onMemoryAdd,
                        onMemorySubtract = viewModel::onMemorySubtract
                    )
                    BasicKeypad(
                        rowHeight = 48.dp,
                        spacing = 8.dp,
                        onDigit = viewModel::onDigit,
                        onDecimal = viewModel::onDecimal,
                        onOperator = viewModel::onOperator,
                        onToggleSign = viewModel::onToggleSign,
                        onPercent = viewModel::onPercent,
                        onBackspace = viewModel::onBackspace,
                        onClearAll = viewModel::onClearAll,
                        onEquals = viewModel::onEquals,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {
                val isCompactHeight = maxHeight < 480.dp
                val showMemoryRow = maxHeight >= 360.dp
                val spacing = if (isCompactHeight) 6.dp else 10.dp
                val sectionGap = if (isCompactHeight) 6.dp else 12.dp
                val computedRowHeight = ((maxHeight * 0.46f - spacing * 4) / 5f).coerceIn(48.dp, 55.dp)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(sectionGap)
                ) {
                    BasicDisplayPanel(
                        state = state,
                        recentHistory = recentHistory,
                        errorMessage = errorMessage,
                        useBanglaDigits = useBanglaDigits,
                        onCopy = copyAction,
                        onSwipeBackspace = viewModel::onBackspace,
                        onRecallHistory = viewModel::recallHistoryItem,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    if (showMemoryRow) {
                        BasicMemoryRow(
                            hasMemory = state.hasMemory,
                            onMemoryClear = viewModel::onMemoryClear,
                            onMemoryRecall = viewModel::onMemoryRecall,
                            onMemoryAdd = viewModel::onMemoryAdd,
                            onMemorySubtract = viewModel::onMemorySubtract
                        )
                    }
                    BasicKeypad(
                        rowHeight = computedRowHeight,
                        spacing = spacing,
                        onDigit = viewModel::onDigit,
                        onDecimal = viewModel::onDecimal,
                        onOperator = viewModel::onOperator,
                        onToggleSign = viewModel::onToggleSign,
                        onPercent = viewModel::onPercent,
                        onBackspace = viewModel::onBackspace,
                        onClearAll = viewModel::onClearAll,
                        onEquals = viewModel::onEquals,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun BasicDisplayPanel(
    state: BasicCalcState,
    recentHistory: List<HistoryItem>,
    errorMessage: String?,
    useBanglaDigits: Boolean,
    onCopy: () -> Unit,
    onSwipeBackspace: () -> Unit,
    onRecallHistory: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeuColors.current
    val currentCopy by rememberUpdatedState(onCopy)
    val currentBackspace by rememberUpdatedState(onSwipeBackspace)
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    val primaryText = errorMessage ?: state.resultDisplay.localizeDigits(useBanglaDigits)
    val isErr = errorMessage != null
    val hasLivePreview = !state.isResultShown && state.livePreview.isNotBlank() && !isErr

    val exprLine = when {
        state.isResultShown && state.expressionDisplay.isNotBlank() ->
            state.expressionDisplay.localizeDigits(useBanglaDigits)
        hasLivePreview ->
            "= ${state.livePreview.localizeDigits(useBanglaDigits)}"
        else -> ""
    }

    val exprScroll = rememberScrollState()
    LaunchedEffect(exprLine) {
        exprScroll.scrollTo(exprScroll.maxValue)
    }

    BoxWithConstraints(modifier = modifier) {
        val isCompactPanel = maxHeight < 145.dp

        NeuInsetField(
            cornerRadius = 26.dp,
            depth = 6.dp,
            contentPadding = if (isCompactPanel) 8.dp else 16.dp,
            modifier = Modifier
                .fillMaxSize()
                .testTag("basic_display")
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = { currentCopy() })
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulator += dragAmount
                            if (kotlin.math.abs(dragAccumulator) > 60f) {
                                currentBackspace()
                                dragAccumulator = 0f
                            }
                        }
                    )
                }
        ) {
            if (isCompactPanel) {
                Row(
                    modifier = Modifier.fillMaxSize(),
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (state.hasMemory) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(neu.accent.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "M",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = neu.accent
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (exprLine.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier.fillMaxWidth().horizontalScroll(exprScroll)
                            ) {
                                Text(
                                    text = exprLine,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (hasLivePreview) FontWeight.SemiBold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (hasLivePreview) neu.accent else neu.textSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.testTag("basic_expression_text")
                                )
                            }
                        }
                        AutoShrinkNumberText(
                            text = primaryText,
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isErr) neu.error else neu.textPrimary,
                            maxFontSize = if (isErr) 18.sp else 28.sp,
                            minFontSize = 16.sp,
                            modifier = Modifier.fillMaxWidth().testTag("basic_result_text")
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                // Top bar: Copy action + Memory pill (when non-zero) + tappable recent calculation tape
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                        if (state.hasMemory) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(neu.accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "M",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = neu.accent
                                )
                            }
                        }
                    }

                    if (!isCompactPanel && recentHistory.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            recentHistory.forEach { item ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onRecallHistory(item) }
                                        .testTag("basic_tape_item_${item.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(neu.surfaceElevated.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = CalivIcons.History,
                                            contentDescription = null,
                                            tint = neu.accentSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "${item.expression} = ${item.result}".localizeDigits(useBanglaDigits),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = neu.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 200.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom readout area: scrollable expression / live preview + crisp hero value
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
                            text = exprLine,
                            style = (if (isCompactPanel) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                                fontWeight = if (hasLivePreview) FontWeight.SemiBold else FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (hasLivePreview) neu.accent else neu.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End,
                            modifier = Modifier.testTag("basic_expression_text")
                        )
                    }

                    HorizontalDivider(
                        color = neu.divider.copy(alpha = 0.45f),
                        modifier = Modifier.padding(vertical = if (isCompactPanel) 5.dp else 8.dp)
                    )

                    AnimatedContent(
                        targetState = primaryText to isErr,
                        transitionSpec = {
                            (fadeIn(tween(140)) + slideInVertically(tween(140)) { it / 8 }) togetherWith
                                (fadeOut(tween(110)) + slideOutVertically(tween(110)) { -it / 8 })
                        },
                        label = "basic_result_anim"
                    ) { (text, errFlag) ->
                        AutoShrinkNumberText(
                            text = text,
                            style = (if (isCompactPanel) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge).copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (errFlag) neu.error else neu.textPrimary,
                            maxFontSize = if (errFlag) 20.sp else if (isCompactPanel) 32.sp else 46.sp,
                            minFontSize = 18.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("basic_result_text")
                        )
                    }
                }
            }
        }
        }
    }
}
