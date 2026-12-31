package com.example.feature.mon

import android.content.res.Configuration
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.MonConversionMode
import com.example.domain.engine.MonPriceUnit
import com.example.domain.util.DigitFormatter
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

@Composable
fun MonCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: MonCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var showMonConfigDialog by remember { mutableStateOf(false) }

    val onCopy: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value.localizeDigits(useBanglaDigits)))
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
            title = strings.mon,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.BookmarkAdd,
                    contentDescription = strings.saveToHistory,
                    onClick = {
                        val saved = viewModel.saveToHistory()
                        onShowMessage(if (saved) strings.savedToHistory else strings.nothingToSave)
                    }
                )
            }
        )

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .widthIn(max = 940.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                MonPrimaryConversionColumn(
                    state = state,
                    onSetMode = viewModel::setMode,
                    onSwap = viewModel::swapMode,
                    onWeightChange = viewModel::setWeightText,
                    onOpenMonConfig = { showMonConfigDialog = true },
                    onCopy = onCopy,
                    modifier = Modifier.weight(1f)
                )
                MonPriceAndBreakdownColumn(
                    state = state,
                    onSelectPriceUnit = viewModel::setPriceUnit,
                    onPriceChange = viewModel::setPriceText,
                    onCopy = onCopy,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MonPrimaryConversionColumn(
                    state = state,
                    onSetMode = viewModel::setMode,
                    onSwap = viewModel::swapMode,
                    onWeightChange = viewModel::setWeightText,
                    onOpenMonConfig = { showMonConfigDialog = true },
                    onCopy = onCopy,
                    modifier = Modifier.fillMaxWidth()
                )
                MonPriceAndBreakdownColumn(
                    state = state,
                    onSelectPriceUnit = viewModel::setPriceUnit,
                    onPriceChange = viewModel::setPriceText,
                    onCopy = onCopy,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showMonConfigDialog) {
        MonValueConfigDialog(
            currentKgPerMon = state.kgPerMonText,
            onConfirm = { newVal ->
                viewModel.setKgPerMon(newVal)
                showMonConfigDialog = false
            },
            onDismiss = { showMonConfigDialog = false }
        )
    }
}

@Composable
private fun MonPrimaryConversionColumn(
    state: MonUiState,
    onSetMode: (MonConversionMode) -> Unit,
    onSwap: () -> Unit,
    onWeightChange: (String) -> Unit,
    onOpenMonConfig: () -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val isKgToMon = state.mode == MonConversionMode.KG_TO_MON
    val res = state.result

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mode switcher + Swap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeuButton(
                onClick = { onSetMode(MonConversionMode.KG_TO_MON) },
                selected = isKgToMon,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) { color ->
                Text(
                    text = strings.kgToMon,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = color
                )
            }
            NeuIconButton(
                icon = CalivIcons.SwapVert,
                contentDescription = stringResource(R.string.cd_swap_units),
                onClick = onSwap,
                tint = neu.accent,
                modifier = Modifier.testTag("mon_swap_button")
            )
            NeuButton(
                onClick = { onSetMode(MonConversionMode.MON_TO_KG) },
                selected = !isKgToMon,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) { color ->
                Text(
                    text = strings.monToKg,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = color
                )
            }
        }

        // Configurable 1 Mon = X kg Pill
        NeuButton(
            onClick = onOpenMonConfig,
            variant = NeuButtonVariant.SECONDARY,
            cornerRadius = 14.dp,
            elevation = 3.dp,
            contentDescription = strings.setMonValueTitle,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("mon_config_button")
        ) { color ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = CalivIcons.Tune,
                        contentDescription = null,
                        tint = neu.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "1 ${strings.monLabel} = ${state.kgPerMonText} kg".localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = neu.textPrimary
                    )
                }
                Text(
                    text = strings.tapToSelectCurrency,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = color
                )
            }
        }

        // Direct Weight Input & Conversion Output
        NeuInsetField(
            cornerRadius = 22.dp,
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isKgToMon) strings.kilogramLabel else strings.monLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = neu.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.inputText.isEmpty()) {
                            Text(
                                text = "0".localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    color = neu.textSecondary.copy(alpha = 0.45f)
                                )
                            )
                        }
                        BasicTextField(
                            value = state.inputText,
                            onValueChange = onWeightChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            cursorBrush = SolidColor(neu.accent),
                            textStyle = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                color = neu.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mon_input_text")
                        )
                    }
                    if (state.inputText.isNotEmpty()) {
                        IconButton(
                            onClick = { onWeightChange("") },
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

                HorizontalDivider(
                    color = neu.divider.copy(alpha = 0.45f),
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isKgToMon) strings.monLabel else strings.kilogramLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = neu.accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        AutoShrinkNumberText(
                            text = (res?.primaryFormatted ?: "--").localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (res != null) neu.accent else neu.textSecondary.copy(alpha = 0.5f),
                            maxFontSize = 32.sp,
                            minFontSize = 18.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mon_result_text")
                        )
                    }
                    if (res != null) {
                        IconButton(
                            onClick = { onCopy(res.primaryFormatted) },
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
    }
}

@Composable
private fun MonPriceAndBreakdownColumn(
    state: MonUiState,
    onSelectPriceUnit: (MonPriceUnit) -> Unit,
    onPriceChange: (String) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val res = state.result

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Price per kg / Mon & Total Price Card
        NeuCard(
            cornerRadius = 22.dp,
            contentPadding = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeuButton(
                    onClick = { onSelectPriceUnit(MonPriceUnit.PER_KG) },
                    selected = state.priceUnit == MonPriceUnit.PER_KG,
                    cornerRadius = 12.dp,
                    elevation = 2.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mon_price_unit_kg")
                ) { color ->
                    Text(
                        text = strings.pricePerKgLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = color
                    )
                }
                NeuButton(
                    onClick = { onSelectPriceUnit(MonPriceUnit.PER_MON) },
                    selected = state.priceUnit == MonPriceUnit.PER_MON,
                    cornerRadius = 12.dp,
                    elevation = 2.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mon_price_unit_mon")
                ) { color ->
                    Text(
                        text = strings.pricePerMonLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = color
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            NeuInsetField(
                cornerRadius = 16.dp,
                depth = 4.dp,
                contentPadding = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (state.priceUnit == MonPriceUnit.PER_KG) {
                            strings.pricePerKgLabel
                        } else {
                            strings.pricePerMonLabel
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = neu.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.priceText.isEmpty()) {
                                Text(
                                    text = "0".localizeDigits(useBanglaDigits),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = neu.textSecondary.copy(alpha = 0.5f)
                                    )
                                )
                            }
                            BasicTextField(
                                value = state.priceText,
                                onValueChange = onPriceChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                cursorBrush = SolidColor(neu.accent),
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    color = neu.textPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mon_price_input_text")
                            )
                        }
                        if (state.priceText.isNotEmpty()) {
                            IconButton(
                                onClick = { onPriceChange("") },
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

            if (res?.totalPriceFormatted != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.totalPriceLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = neu.textSecondary
                        )
                        Text(
                            text = "${strings.pricePerKgLabel}: ${res.pricePerKgFormatted ?: "-"} • ${strings.pricePerMonLabel}: ${res.pricePerMonFormatted ?: "-"}"
                                .localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = neu.accentSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = res.totalPriceFormatted.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = neu.accent,
                            modifier = Modifier.testTag("mon_total_price_text")
                        )
                        IconButton(
                            onClick = { onCopy(res.totalPriceFormatted) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = CalivIcons.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_result),
                                tint = neu.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Traditional Breakdown: Mon, Ser, Chhatak
        NeuCard(
            cornerRadius = 22.dp,
            contentPadding = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.traditionalBreakdown,
                    style = MaterialTheme.typography.labelMedium,
                    color = neu.textSecondary
                )
                if (res != null) {
                    Text(
                        text = "${strings.totalSerLabel}: ${res.totalSerFormatted.localizeDigits(useBanglaDigits)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.accentSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val b = res?.breakdown
                BreakdownUnit(
                    value = (b?.mon?.let { DigitFormatter.addThousandsSeparators(it.toString()) } ?: "--")
                        .localizeDigits(useBanglaDigits),
                    label = strings.monLabel
                )
                BreakdownUnit(
                    value = (b?.ser?.toString() ?: "--").localizeDigits(useBanglaDigits),
                    label = strings.serLabel
                )
                BreakdownUnit(
                    value = (b?.chhatak?.toPlainString() ?: "--").localizeDigits(useBanglaDigits),
                    label = strings.chhatakLabel
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.monFormulaNote.localizeDigits(useBanglaDigits),
                style = MaterialTheme.typography.labelSmall,
                color = neu.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MonValueConfigDialog(
    currentKgPerMon: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    var draft by remember(currentKgPerMon) { mutableStateOf(currentKgPerMon) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = neu.base,
        title = {
            Text(
                text = strings.setMonValueTitle,
                color = neu.textPrimary,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeuButton(
                        onClick = { draft = "40" },
                        selected = draft == "40",
                        cornerRadius = 12.dp,
                        elevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { color ->
                        Text(
                            text = strings.monStandardPreset,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = color,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    NeuButton(
                        onClick = { draft = "37.3242" },
                        selected = draft == "37.3242",
                        cornerRadius = 12.dp,
                        elevation = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { color ->
                        Text(
                            text = strings.monTraditionalPreset,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = color,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("38", "42", "45").forEach { preset ->
                        NeuButton(
                            onClick = { draft = preset },
                            selected = draft == preset,
                            cornerRadius = 12.dp,
                            elevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) { color ->
                            Text(
                                text = "$preset kg".localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = color
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { raw ->
                        val normalized = DigitFormatter.fromBanglaDigits(raw)
                        var seenDot = false
                        draft = buildString {
                            for (ch in normalized) {
                                if (ch.isDigit()) append(ch)
                                else if (ch == '.' && !seenDot) {
                                    seenDot = true
                                    append(ch)
                                }
                                if (length >= 10) break
                            }
                        }
                    },
                    label = { Text(strings.monCustomKgLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mon_custom_kg_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(draft.ifBlank { "40" }) },
                modifier = Modifier.testTag("mon_config_confirm")
            ) {
                Text(strings.confirm, color = neu.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = neu.textSecondary)
            }
        }
    )
}

@Composable
private fun BreakdownUnit(value: String, label: String) {
    val neu = LocalNeuColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = neu.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = neu.textSecondary
        )
    }
}
