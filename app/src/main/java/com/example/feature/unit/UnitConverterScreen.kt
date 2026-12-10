package com.example.feature.unit

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.UnitCategory
import com.example.domain.engine.UnitConverterEngine
import com.example.domain.engine.UnitDefinition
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

private enum class UnitPickerTarget { FROM, TO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    initialCategory: String? = null,
    viewModel: UnitConverterViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    androidx.compose.runtime.LaunchedEffect(initialCategory) {
        viewModel.applyInitialCategory(initialCategory)
    }

    var pickerTarget by remember { mutableStateOf<UnitPickerTarget?>(null) }

    val copyResult = {
        if (state.convertedOutput.isNotBlank()) {
            val text = "${state.convertedOutput} ${state.toUnit.symbol}".localizeDigits(useBanglaDigits)
            clipboard.setText(AnnotatedString(text))
            feedback?.confirm()
            onShowMessage(strings.copiedToClipboard)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.unit,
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
                    icon = CalivIcons.BookmarkAdd,
                    contentDescription = strings.saveToHistory,
                    onClick = {
                        val saved = viewModel.saveSnapshotToHistory()
                        onShowMessage(if (saved) strings.savedToHistory else strings.nothingToSave)
                    }
                )
            }
        )

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                UnitContentPane(
                    state = state,
                    onSelectCategory = viewModel::selectCategory,
                    onPickFrom = { pickerTarget = UnitPickerTarget.FROM },
                    onPickTo = { pickerTarget = UnitPickerTarget.TO },
                    onSwap = viewModel::swapUnits,
                    onCopy = copyResult,
                    modifier = Modifier.weight(0.54f).fillMaxHeight()
                )
                UnitKeypad(
                    rowHeight = 46.dp,
                    allowNegative = state.category == UnitCategory.TEMPERATURE,
                    useBanglaDigits = useBanglaDigits,
                    onDigit = viewModel::onDigit,
                    onDecimal = viewModel::onDecimal,
                    onToggleSign = viewModel::toggleSign,
                    onBackspace = viewModel::onBackspace,
                    onClear = viewModel::onClear,
                    modifier = Modifier.weight(0.46f).fillMaxHeight()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UnitContentPane(
                    state = state,
                    onSelectCategory = viewModel::selectCategory,
                    onPickFrom = { pickerTarget = UnitPickerTarget.FROM },
                    onPickTo = { pickerTarget = UnitPickerTarget.TO },
                    onSwap = viewModel::swapUnits,
                    onCopy = copyResult,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
                UnitKeypad(
                    rowHeight = 49.dp,
                    allowNegative = state.category == UnitCategory.TEMPERATURE,
                    useBanglaDigits = useBanglaDigits,
                    onDigit = viewModel::onDigit,
                    onDecimal = viewModel::onDecimal,
                    onToggleSign = viewModel::toggleSign,
                    onBackspace = viewModel::onBackspace,
                    onClear = viewModel::onClear,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    pickerTarget?.let { target ->
        val units = remember(state.category) {
            UnitConverterEngine.allUnits.filter { it.category == state.category }
        }
        val selectedId = if (target == UnitPickerTarget.FROM) state.fromUnit.id else state.toUnit.id
        UnitPickerSheet(
            title = if (target == UnitPickerTarget.FROM) strings.fromUnit else strings.toUnit,
            units = units,
            selectedId = selectedId,
            onSelect = { u ->
                if (target == UnitPickerTarget.FROM) viewModel.selectFromUnit(u)
                else viewModel.selectToUnit(u)
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null }
        )
    }
}

@Composable
private fun UnitContentPane(
    state: UnitUiState,
    onSelectCategory: (UnitCategory) -> Unit,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    onSwap: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Category chips strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UnitCategory.entries.forEach { cat ->
                NeuButton(
                    onClick = { onSelectCategory(cat) },
                    selected = state.category == cat,
                    cornerRadius = 14.dp,
                    elevation = 3.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("unit_cat_${cat.name}")
                ) { color ->
                    Text(
                        text = strings.unitCategoryLabel(cat),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }

        // From Card + Swap + To Inset Result Card
        NeuCard(
            onClick = onPickFrom,
            cornerRadius = 20.dp,
            contentPadding = 14.dp,
            modifier = Modifier.fillMaxWidth().testTag("unit_from_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(0.45f)) {
                    Text(
                        text = strings.unitName(state.fromUnit.id),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.fromUnit.symbol} • ${strings.selectUnit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = neu.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AutoShrinkNumberText(
                    text = (state.inputText.ifEmpty { "0" }).localizeDigits(useBanglaDigits),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (state.inputText.isEmpty()) neu.textSecondary.copy(alpha = 0.5f) else neu.textPrimary,
                    maxFontSize = 26.sp,
                    minFontSize = 16.sp,
                    modifier = Modifier.weight(0.55f).padding(start = 8.dp).testTag("unit_input_text")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.allUnitsBreakdown,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = neu.textSecondary
            )
            NeuIconButton(
                icon = CalivIcons.SwapVert,
                contentDescription = stringResource(R.string.cd_swap_units),
                onClick = onSwap,
                tint = neu.accent,
                modifier = Modifier.testTag("unit_swap_button")
            )
        }

        NeuInsetField(
            cornerRadius = 20.dp,
            depth = 5.dp,
            contentPadding = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPickTo)
                .testTag("unit_to_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(0.42f)) {
                    Text(
                        text = strings.unitName(state.toUnit.id),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.toUnit.symbol,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.accent
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(0.58f)
                ) {
                    AutoShrinkNumberText(
                        text = state.convertedOutput.ifEmpty { "--" }.localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (state.convertedOutput.isNotEmpty()) neu.accent else neu.textSecondary.copy(alpha = 0.5f),
                        maxFontSize = 28.sp,
                        minFontSize = 15.sp,
                        modifier = Modifier.weight(1f).testTag("unit_result_text")
                    )
                    if (state.convertedOutput.isNotEmpty()) {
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

        // Scrollable all-units overview card
        NeuCard(
            cornerRadius = 20.dp,
            contentPadding = 12.dp,
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            if (state.allConversions.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = strings.unitEmptyPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.allConversions, key = { it.unit.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.unitName(item.unit.id)} (${item.unit.symbol})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = neu.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(0.55f)
                            )
                            Text(
                                text = item.formattedValue.localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = neu.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitKeypad(
    rowHeight: Dp,
    allowNegative: Boolean,
    useBanglaDigits: Boolean,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom)
    ) {
        val rows = listOf(listOf('7', '8', '9'), listOf('4', '5', '6'), listOf('1', '2', '3'))
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(rowHeight),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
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
            modifier = Modifier.fillMaxWidth().height(rowHeight),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (allowNegative) {
                NeuButton(
                    onClick = onToggleSign,
                    variant = NeuButtonVariant.SECONDARY,
                    cornerRadius = 16.dp,
                    elevation = 4.dp,
                    modifier = Modifier.weight(0.85f).fillMaxHeight()
                ) { color ->
                    Text("+/−", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = color)
                }
            }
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
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = CalivIcons.Backspace,
                        contentDescription = stringResource(R.string.cd_backspace),
                        tint = color
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitPickerSheet(
    title: String,
    units: List<UnitDefinition>,
    selectedId: String,
    onSelect: (UnitDefinition) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neu = LocalNeuColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = neu.base
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = neu.textPrimary,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().height(360.dp)
            ) {
                items(units, key = { it.id }) { unit ->
                    val isSelected = unit.id == selectedId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) neu.accent.copy(alpha = 0.14f) else neu.surfaceElevated)
                            .clickable { onSelect(unit) }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = strings.unitName(unit.id),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) neu.accent else neu.textPrimary
                        )
                        Text(
                            text = unit.symbol,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) neu.accent else neu.textSecondary
                        )
                    }
                }
            }
        }
    }
}
