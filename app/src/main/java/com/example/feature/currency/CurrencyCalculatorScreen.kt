package com.example.feature.currency

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.CurrencyCatalog
import com.example.domain.engine.CurrencyInfo
import com.example.ui.components.AutoShrinkNumberText
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuButtonVariant
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.theme.LocalNeuColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PickerTarget { FROM, TO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: CurrencyCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val neu = LocalNeuColors.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var pickerTarget by remember { mutableStateOf<PickerTarget?>(null) }
    var showCustomRateDialog by remember { mutableStateOf(false) }

    val fromInfo = remember(state.fromCode) { CurrencyCatalog.find(state.fromCode) }
    val toInfo = remember(state.toCode) { CurrencyCatalog.find(state.toCode) }

    val copyConverted = {
        val conv = state.conversion
        if (conv != null) {
            clipboard.setText(AnnotatedString(conv.formattedConverted.localizeDigits(useBanglaDigits)))
            feedback?.confirm()
            onShowMessage(strings.copiedToClipboard)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.currency,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.DeleteSweep,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = {
                        viewModel.onClear()
                        feedback?.tap()
                    },
                    tint = neu.textSecondary
                )
                NeuIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh_rates),
                    onClick = { viewModel.refreshRates(silentIfOffline = false) }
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

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refreshRates(silentIfOffline = false) },
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 960.dp)
                        .align(Alignment.TopCenter)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CurrencyCardsColumn(
                            state = state,
                            fromInfo = fromInfo,
                            toInfo = toInfo,
                            useBanglaDigits = useBanglaDigits,
                            onPickFrom = { pickerTarget = PickerTarget.FROM },
                            onPickTo = { pickerTarget = PickerTarget.TO },
                            onSwap = viewModel::swapCurrencies,
                            onEditCustomRate = { showCustomRateDialog = true },
                            onCopyTo = copyConverted
                        )
                    }
                    CurrencyKeypad(
                        useBanglaDigits = useBanglaDigits,
                        fillAvailableHeight = true,
                        onDigit = viewModel::onDigit,
                        onDecimal = viewModel::onDecimal,
                        onBackspace = viewModel::onBackspace,
                        onClear = viewModel::onClear,
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                            .padding(bottom = 8.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CurrencyCardsColumn(
                        state = state,
                        fromInfo = fromInfo,
                        toInfo = toInfo,
                        useBanglaDigits = useBanglaDigits,
                        onPickFrom = { pickerTarget = PickerTarget.FROM },
                        onPickTo = { pickerTarget = PickerTarget.TO },
                        onSwap = viewModel::swapCurrencies,
                        onEditCustomRate = { showCustomRateDialog = true },
                        onCopyTo = copyConverted
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    CurrencyKeypad(
                        useBanglaDigits = useBanglaDigits,
                        fillAvailableHeight = false,
                        onDigit = viewModel::onDigit,
                        onDecimal = viewModel::onDecimal,
                        onBackspace = viewModel::onBackspace,
                        onClear = viewModel::onClear,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    )
                }
            }
        }
    }

    pickerTarget?.let { target ->
        CurrencyPickerBottomSheet(
            favorites = state.favorites,
            recents = state.recents,
            selectedCode = if (target == PickerTarget.FROM) state.fromCode else state.toCode,
            onToggleFavorite = viewModel::toggleFavorite,
            onSelect = { code ->
                if (target == PickerTarget.FROM) viewModel.selectFromCurrency(code)
                else viewModel.selectToCurrency(code)
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null }
        )
    }

    if (showCustomRateDialog) {
        CustomRateDialog(
            fromCode = state.fromCode,
            toCode = state.toCode,
            initialRate = viewModel.currentPairNumericRateString(),
            hasCustomRate = state.isCustomRate,
            onConfirm = { raw -> viewModel.saveCustomRate(raw) },
            onResetToFeed = viewModel::clearCustomRateForCurrentPair,
            onDismiss = { showCustomRateDialog = false }
        )
    }
}

@Composable
private fun CurrencyCardsColumn(
    state: CurrencyUiState,
    fromInfo: CurrencyInfo,
    toInfo: CurrencyInfo,
    useBanglaDigits: Boolean,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    onSwap: () -> Unit,
    onEditCustomRate: () -> Unit,
    onCopyTo: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neu = LocalNeuColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val statusText = when {
            state.isCustomRate -> strings.suite.fin.customRateBadge
            state.isRefreshing -> strings.refreshingRates
            state.isOffline -> strings.offlineBadge
            state.isUsingBaseline -> strings.baselineBadge
            else -> strings.liveRatesBadge
        }
        val isErrorBadge = state.isOffline && !state.isCustomRate
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    if (isErrorBadge) neu.error.copy(alpha = 0.14f)
                    else if (state.isCustomRate) neu.accent.copy(alpha = 0.16f)
                    else neu.accentSecondary.copy(alpha = 0.14f)
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (isErrorBadge) {
                Icon(
                    imageVector = CalivIcons.CloudOff,
                    contentDescription = null,
                    tint = neu.error,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isErrorBadge) neu.error else if (state.isCustomRate) neu.accent else neu.accentSecondary
            )
        }

        val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
        val updatedStr = state.lastUpdatedMs?.let { ms ->
            "${strings.lastUpdatedLabel}: ${dateFormatter.format(Date(ms))}".localizeDigits(useBanglaDigits)
        } ?: strings.baselineBadge
        Text(
            text = updatedStr,
            style = MaterialTheme.typography.labelSmall,
            color = neu.textSecondary
        )
    }

    if (state.networkNotice != null) {
        Text(
            text = strings.networkFallbackNotice,
            style = MaterialTheme.typography.labelSmall,
            color = neu.error
        )
    }

    NeuCard(
        onClick = onPickFrom,
        cornerRadius = 22.dp,
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth().testTag("currency_from_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = fromInfo.flag, fontSize = 26.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "${fromInfo.code} • ${fromInfo.name}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.fromCurrency} (${strings.tapToSelectCurrency})",
                        style = MaterialTheme.typography.labelSmall,
                        color = neu.textSecondary
                    )
                }
            }
            AutoShrinkNumberText(
                text = "${fromInfo.symbol} ${state.amountInput.ifEmpty { "0" }}".localizeDigits(useBanglaDigits),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (state.amountInput.isEmpty()) neu.textSecondary.copy(alpha = 0.5f) else neu.textPrimary,
                maxFontSize = 24.sp,
                minFontSize = 15.sp,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
        }
    }

    // Swap + Unit Rate + Custom Rate Edit row
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = state.unitRateText.localizeDigits(useBanglaDigits),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (state.isCustomRate) neu.accent else neu.accentSecondary,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuIconButton(
                icon = CalivIcons.Edit,
                contentDescription = strings.suite.fin.setCustomRate,
                onClick = onEditCustomRate,
                tint = neu.textSecondary,
                modifier = Modifier.testTag("currency_custom_rate_button")
            )
            NeuIconButton(
                icon = CalivIcons.SwapVert,
                contentDescription = stringResource(R.string.cd_swap_units),
                onClick = onSwap,
                tint = neu.accent,
                modifier = Modifier.testTag("currency_swap_button")
            )
        }
    }

    NeuInsetField(
        cornerRadius = 22.dp,
        contentPadding = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPickTo)
            .testTag("currency_to_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = toInfo.flag, fontSize = 26.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "${toInfo.code} • ${toInfo.name}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.toCurrency} (${strings.tapToSelectCurrency})",
                        style = MaterialTheme.typography.labelSmall,
                        color = neu.textSecondary
                    )
                }
            }
            AutoShrinkNumberText(
                text = "${toInfo.symbol} ${state.conversion?.formattedConverted ?: "--"}".localizeDigits(useBanglaDigits),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (state.conversion != null) neu.accent else neu.textSecondary.copy(alpha = 0.5f),
                maxFontSize = 26.sp,
                minFontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
                    .testTag("currency_result_text")
            )
            if (state.conversion != null) {
                IconButton(
                    onClick = onCopyTo,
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
    }
}

@Composable
private fun CurrencyKeypad(
    useBanglaDigits: Boolean,
    fillAvailableHeight: Boolean,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        val rowModifier = if (fillAvailableHeight) {
            Modifier.fillMaxWidth().weight(1f)
        } else {
            Modifier.fillMaxWidth().height(50.dp)
        }
        val rows = listOf(listOf('7', '8', '9'), listOf('4', '5', '6'), listOf('1', '2', '3'))
        rows.forEach { row ->
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { d ->
                    NeuButton(
                        onClick = { onDigit(d) },
                        cornerRadius = 16.dp,
                        elevation = 4.dp,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { color ->
                        Text(
                            text = d.toString().localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
                            color = color
                        )
                    }
                }
            }
        }
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeuButton(
                onClick = onDecimal,
                cornerRadius = 16.dp,
                elevation = 4.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { color ->
                Text(".", style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp), color = color)
            }
            NeuButton(
                onClick = { onDigit('0') },
                cornerRadius = 16.dp,
                elevation = 4.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { color ->
                Text("0".localizeDigits(useBanglaDigits), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 19.sp), color = color)
            }
            NeuButton(
                onClick = onBackspace,
                onLongClick = onClear,
                variant = NeuButtonVariant.ACCENT,
                cornerRadius = 16.dp,
                elevation = 4.dp,
                contentDescription = stringResource(R.string.cd_backspace),
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { color ->
                Icon(
                    imageVector = CalivIcons.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = color
                )
            }
        }
    }
}
