package com.example.feature.binary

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.BinaryError
import com.example.domain.engine.BinaryOperation
import com.example.domain.engine.NumberBase
import com.example.domain.engine.WordSize
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuButtonVariant
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.theme.LocalNeuColors

@Composable
fun BinaryCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    viewModel: BinaryCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val errorText = when (state.error) {
        BinaryError.OVERFLOW -> strings.overflowError
        BinaryError.INVALID_INPUT -> strings.invalidInputError
        BinaryError.DIVISION_BY_ZERO -> strings.divideByZeroError
        BinaryError.NEGATIVE_SHIFT -> strings.negativeShiftError
        null -> null
    }

    val onCopyActive = {
        val value = when (state.activeBase) {
            NumberBase.HEX -> state.representations.hex
            NumberBase.DEC -> state.representations.dec
            NumberBase.OCT -> state.representations.oct
            NumberBase.BIN -> state.representations.bin
        }
        clipboard.setText(AnnotatedString(value))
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
            title = strings.binary,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuButton(
                    onClick = viewModel::toggleSigned,
                    variant = NeuButtonVariant.SECONDARY,
                    cornerRadius = 14.dp,
                    elevation = 4.dp,
                    modifier = Modifier.height(48.dp).testTag("bin_signed_toggle")
                ) { color ->
                    Text(
                        text = if (state.isSigned) strings.signedMode else strings.unsignedMode,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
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
                    .widthIn(max = 960.dp)
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WordSizeSelectorRow(state = state, onSelectWordSize = viewModel::selectWordSize)
                    BinaryBaseDisplayCard(
                        state = state,
                        errorText = errorText,
                        onSelectBase = viewModel::selectBase,
                        onCopy = onCopyActive
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BitwiseOperationsStrip(viewModel = viewModel)
                    BinaryKeypadGrid(
                        state = state,
                        viewModel = viewModel,
                        fillAvailableHeight = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WordSizeSelectorRow(state = state, onSelectWordSize = viewModel::selectWordSize)
                BinaryBaseDisplayCard(
                    state = state,
                    errorText = errorText,
                    onSelectBase = viewModel::selectBase,
                    onCopy = onCopyActive
                )
                BitwiseOperationsStrip(viewModel = viewModel)
                Spacer(modifier = Modifier.weight(1f))
                BinaryKeypadGrid(
                    state = state,
                    viewModel = viewModel,
                    fillAvailableHeight = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WordSizeSelectorRow(
    state: BinaryUiState,
    onSelectWordSize: (WordSize) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WordSize.entries.forEach { ws ->
            NeuButton(
                onClick = { onSelectWordSize(ws) },
                selected = state.wordSize == ws,
                cornerRadius = 14.dp,
                elevation = 3.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("bin_word_${ws.bits}")
            ) { color ->
                Text(
                    text = ws.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = color
                )
            }
        }
    }
}

@Composable
private fun BinaryBaseDisplayCard(
    state: BinaryUiState,
    errorText: String?,
    onSelectBase: (NumberBase) -> Unit,
    onCopy: () -> Unit
) {
    val neu = LocalNeuColors.current
    NeuInsetField(
        cornerRadius = 22.dp,
        depth = 5.dp,
        contentPadding = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = errorText ?: state.expressionPreview,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (errorText != null) neu.error else neu.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onCopy,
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
            BaseRow(
                label = "HEX",
                value = state.representations.hex,
                active = state.activeBase == NumberBase.HEX,
                onClick = { onSelectBase(NumberBase.HEX) },
                tag = "bin_row_hex"
            )
            BaseRow(
                label = "DEC",
                value = state.representations.dec,
                active = state.activeBase == NumberBase.DEC,
                onClick = { onSelectBase(NumberBase.DEC) },
                tag = "bin_row_dec"
            )
            BaseRow(
                label = "OCT",
                value = state.representations.oct,
                active = state.activeBase == NumberBase.OCT,
                onClick = { onSelectBase(NumberBase.OCT) },
                tag = "bin_row_oct"
            )
            BaseRow(
                label = "BIN",
                value = state.representations.bin,
                active = state.activeBase == NumberBase.BIN,
                onClick = { onSelectBase(NumberBase.BIN) },
                tag = "bin_row_bin"
            )
        }
    }
}

@Composable
private fun BitwiseOperationsStrip(viewModel: BinaryCalculatorViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        val bitOps = listOf(
            BinaryOperation.AND,
            BinaryOperation.OR,
            BinaryOperation.XOR,
            BinaryOperation.NAND,
            BinaryOperation.NOR,
            BinaryOperation.SHL,
            BinaryOperation.SHR
        )
        BinKey("NOT", variant = NeuButtonVariant.SECONDARY, onClick = viewModel::applyNot, modifier = Modifier.height(48.dp).width(58.dp))
        bitOps.forEach { op ->
            BinKey(
                label = op.symbol,
                variant = NeuButtonVariant.SECONDARY,
                onClick = { viewModel.applyOperation(op) },
                modifier = Modifier.height(48.dp).width(58.dp)
            )
        }
    }
}

@Composable
private fun BinaryKeypadGrid(
    state: BinaryUiState,
    viewModel: BinaryCalculatorViewModel,
    fillAvailableHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val base = state.activeBase
    val hexEnabled = base == NumberBase.HEX
    val decEnabled = base == NumberBase.DEC || base == NumberBase.HEX
    val octEnabled = base != NumberBase.BIN

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val rowModifier = if (fillAvailableHeight) {
            Modifier.fillMaxWidth().weight(1f)
        } else {
            Modifier.fillMaxWidth().height(48.dp)
        }

        // Row 1: A, B, C, AC, Backspace
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf('A', 'B', 'C').forEach { c ->
                BinKey(c.toString(), enabled = hexEnabled, onClick = { viewModel.inputSymbol(c) }, modifier = Modifier.weight(1f).fillMaxHeight())
            }
            BinKey("AC", variant = NeuButtonVariant.SECONDARY, onClick = viewModel::clearAll, modifier = Modifier.weight(1f).fillMaxHeight())
            NeuButton(
                onClick = viewModel::backspace,
                onLongClick = viewModel::clearAll,
                cornerRadius = 14.dp,
                elevation = 4.dp,
                contentDescription = stringResource(R.string.cd_backspace),
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) { color ->
                Icon(CalivIcons.Backspace, contentDescription = stringResource(R.string.cd_backspace), tint = color)
            }
        }

        // Row 2: D, 7, 8, 9, ÷
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BinKey("D", enabled = hexEnabled, onClick = { viewModel.inputSymbol('D') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("7", enabled = octEnabled, onClick = { viewModel.inputSymbol('7') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("8", enabled = decEnabled, onClick = { viewModel.inputSymbol('8') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("9", enabled = decEnabled, onClick = { viewModel.inputSymbol('9') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("÷", variant = NeuButtonVariant.ACCENT, onClick = { viewModel.applyOperation(BinaryOperation.DIV) }, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        // Row 3: E, 4, 5, 6, ×
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BinKey("E", enabled = hexEnabled, onClick = { viewModel.inputSymbol('E') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("4", enabled = octEnabled, onClick = { viewModel.inputSymbol('4') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("5", enabled = octEnabled, onClick = { viewModel.inputSymbol('5') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("6", enabled = octEnabled, onClick = { viewModel.inputSymbol('6') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("×", variant = NeuButtonVariant.ACCENT, onClick = { viewModel.applyOperation(BinaryOperation.MUL) }, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        // Row 4: F, 1, 2, 3, −
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BinKey("F", enabled = hexEnabled, onClick = { viewModel.inputSymbol('F') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("1", enabled = true, onClick = { viewModel.inputSymbol('1') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("2", enabled = octEnabled, onClick = { viewModel.inputSymbol('2') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("3", enabled = octEnabled, onClick = { viewModel.inputSymbol('3') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("−", variant = NeuButtonVariant.ACCENT, onClick = { viewModel.applyOperation(BinaryOperation.SUB) }, modifier = Modifier.weight(1f).fillMaxHeight())
        }

        // Row 5: +/−, 0, mod, +, =
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BinKey("+/−", variant = NeuButtonVariant.SECONDARY, onClick = viewModel::toggleSign, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("0", enabled = true, onClick = { viewModel.inputSymbol('0') }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("mod", variant = NeuButtonVariant.SECONDARY, onClick = { viewModel.applyOperation(BinaryOperation.MOD) }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("+", variant = NeuButtonVariant.ACCENT, onClick = { viewModel.applyOperation(BinaryOperation.ADD) }, modifier = Modifier.weight(1f).fillMaxHeight())
            BinKey("=", variant = NeuButtonVariant.ACCENT, onClick = viewModel::evaluate, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun BaseRow(
    label: String,
    value: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val neu = LocalNeuColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) neu.accent.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (active) neu.accent else neu.textSecondary,
            modifier = Modifier.width(38.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = if (active) neu.textPrimary else neu.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BinKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: NeuButtonVariant = NeuButtonVariant.DEFAULT
) {
    NeuButton(
        onClick = onClick,
        enabled = enabled,
        variant = variant,
        cornerRadius = 14.dp,
        elevation = 4.dp,
        contentDescription = label,
        modifier = modifier.testTag("bin_key_$label")
    ) { color ->
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (label.length > 2) 12.sp else 17.sp,
                    fontWeight = if (variant == NeuButtonVariant.ACCENT) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = color,
                maxLines = 1
            )
        }
    }
}
