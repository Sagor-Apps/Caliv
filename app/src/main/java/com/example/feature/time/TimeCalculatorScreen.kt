package com.example.feature.time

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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.TimeBreakdown
import com.example.domain.engine.TimeUnitOption
import com.example.domain.util.DigitFormatter
import com.example.ui.components.CalivDatePickerDialog
import com.example.ui.components.CalivTimePickerDialog
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.AppStrings
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.neumorphic.NeuToggle
import com.example.ui.theme.LocalNeuColors
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TimeCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: TimeCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

    val onCopy: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value.localizeDigits(useBanglaDigits)))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.time,
            onOpenDrawer = onOpenDrawer,
            actions = {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 3-tab selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TimeTabButton(
                    label = strings.tabAddSub,
                    selected = state.activeTab == TimeCalcTab.ADD_SUB,
                    onClick = { viewModel.selectTab(TimeCalcTab.ADD_SUB) },
                    modifier = Modifier.weight(1f).testTag("time_tab_addsub")
                )
                TimeTabButton(
                    label = strings.tabDifference,
                    selected = state.activeTab == TimeCalcTab.DIFFERENCE,
                    onClick = { viewModel.selectTab(TimeCalcTab.DIFFERENCE) },
                    modifier = Modifier.weight(1f).testTag("time_tab_diff")
                )
                TimeTabButton(
                    label = strings.tabConvert,
                    selected = state.activeTab == TimeCalcTab.CONVERT,
                    onClick = { viewModel.selectTab(TimeCalcTab.CONVERT) },
                    modifier = Modifier.weight(1f).testTag("time_tab_convert")
                )
            }

            when (state.activeTab) {
                TimeCalcTab.ADD_SUB -> HmsAddSubSection(state, viewModel, onCopy)
                TimeCalcTab.DIFFERENCE -> DateTimeDifferenceSection(state, viewModel, onCopy)
                TimeCalcTab.CONVERT -> TimeUnitConvertSection(state, viewModel, onCopy)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TimeTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeuButton(
        onClick = onClick,
        selected = selected,
        cornerRadius = 16.dp,
        elevation = 4.dp,
        modifier = modifier.height(48.dp)
    ) { color ->
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun HmsAddSubSection(
    state: TimeUiState,
    viewModel: TimeCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Add / Subtract toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TimeTabButton(
                label = strings.addMode,
                selected = state.isAddMode,
                onClick = { viewModel.setAddMode(true) },
                modifier = Modifier.weight(1f)
            )
            TimeTabButton(
                label = strings.subtractMode,
                selected = !state.isAddMode,
                onClick = { viewModel.setAddMode(false) },
                modifier = Modifier.weight(1f)
            )
        }

        HmsInputCard(
            title = strings.firstDuration,
            h = state.h1,
            m = state.m1,
            s = state.s1,
            onHChange = { viewModel.updateHms1(h = it) },
            onMChange = { viewModel.updateHms1(m = it) },
            onSChange = { viewModel.updateHms1(s = it) }
        )

        HmsInputCard(
            title = strings.secondDuration,
            h = state.h2,
            m = state.m2,
            s = state.s2,
            onHChange = { viewModel.updateHms2(h = it) },
            onMChange = { viewModel.updateHms2(m = it) },
            onSChange = { viewModel.updateHms2(s = it) }
        )

        TimeBreakdownResultCard(
            breakdown = state.hmsResult,
            includeDays = false,
            emptyPrompt = strings.timeEmptyPrompt,
            strings = strings,
            useBanglaDigits = useBanglaDigits,
            onCopy = onCopy
        )
    }
}

@Composable
private fun HmsInputCard(
    title: String,
    h: String,
    m: String,
    s: String,
    onHChange: (String) -> Unit,
    onMChange: (String) -> Unit,
    onSChange: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val neu = LocalNeuColors.current

    NeuCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = neu.textSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HmsField(label = strings.hoursShort, value = h, onValueChange = onHChange, modifier = Modifier.weight(1f))
            HmsField(label = strings.minutesShort, value = m, onValueChange = onMChange, modifier = Modifier.weight(1f))
            HmsField(label = strings.secondsShort, value = s, onValueChange = onSChange, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun HmsField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeuColors.current
    NeuInsetField(
        cornerRadius = 16.dp,
        depth = 4.dp,
        contentPadding = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f)
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = "0".localizeDigits(LocalUseBanglaDigits.current),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = neu.textSecondary.copy(alpha = 0.45f),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    cursorBrush = SolidColor(neu.accent),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        color = neu.textPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = neu.textSecondary
            )
        }
    }
}

@Composable
private fun DateTimeDifferenceSection(
    state: TimeUiState,
    viewModel: TimeCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    var pickStartDate by remember { mutableStateOf(false) }
    var pickStartTime by remember { mutableStateOf(false) }
    var pickEndDate by remember { mutableStateOf(false) }
    var pickEndTime by remember { mutableStateOf(false) }

    val timeFormatter = remember(state.is24Hour) {
        DateTimeFormatter.ofPattern(if (state.is24Hour) "HH:mm" else "hh:mm a")
    }

    fun formatDate(date: LocalDate): String =
        "${date.dayOfMonth.toString().padStart(2, '0')} ${strings.monthShortName(date.monthValue)} ${date.year}"
            .localizeDigits(useBanglaDigits)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeuCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.use24Hour,
                    style = MaterialTheme.typography.titleMedium,
                    color = neu.textPrimary
                )
                NeuToggle(
                    checked = state.is24Hour,
                    onCheckedChange = { viewModel.toggle24Hour() },
                    contentDescription = strings.use24Hour
                )
            }
        }

        DateTimePickerCard(
            title = strings.startTime,
            dateText = state.startDateTime?.toLocalDate()?.let(::formatDate) ?: strings.selectDateHint,
            timeText = state.startDateTime?.toLocalTime()?.format(timeFormatter)?.localizeDigits(useBanglaDigits)
                ?: strings.selectTimeHint,
            hasDate = state.startDateTime != null,
            hasTime = state.startDateTime != null,
            onPickDate = { pickStartDate = true },
            onPickTime = { pickStartTime = true }
        )

        DateTimePickerCard(
            title = strings.endTime,
            dateText = state.endDateTime?.toLocalDate()?.let(::formatDate) ?: strings.selectDateHint,
            timeText = state.endDateTime?.toLocalTime()?.format(timeFormatter)?.localizeDigits(useBanglaDigits)
                ?: strings.selectTimeHint,
            hasDate = state.endDateTime != null,
            hasTime = state.endDateTime != null,
            onPickDate = { pickEndDate = true },
            onPickTime = { pickEndTime = true }
        )

        TimeBreakdownResultCard(
            breakdown = state.diffResult,
            includeDays = true,
            emptyPrompt = strings.timeDiffEmptyPrompt,
            strings = strings,
            useBanglaDigits = useBanglaDigits,
            onCopy = onCopy
        )
    }

    val defaultTime = remember { LocalTime.now().withSecond(0).withNano(0) }
    val defaultDate = remember { LocalDate.now() }

    if (pickStartDate) {
        CalivDatePickerDialog(
            initialDate = state.startDateTime?.toLocalDate() ?: defaultDate,
            onDismiss = { pickStartDate = false },
            onConfirm = { d ->
                viewModel.setStartDateTime(LocalDateTime.of(d, state.startDateTime?.toLocalTime() ?: defaultTime))
                pickStartDate = false
            }
        )
    }
    if (pickEndDate) {
        CalivDatePickerDialog(
            initialDate = state.endDateTime?.toLocalDate() ?: defaultDate,
            onDismiss = { pickEndDate = false },
            onConfirm = { d ->
                viewModel.setEndDateTime(LocalDateTime.of(d, state.endDateTime?.toLocalTime() ?: defaultTime))
                pickEndDate = false
            }
        )
    }
    if (pickStartTime) {
        CalivTimePickerDialog(
            initialTime = state.startDateTime?.toLocalTime() ?: defaultTime,
            is24Hour = state.is24Hour,
            onDismiss = { pickStartTime = false },
            onConfirm = { t ->
                viewModel.setStartDateTime(LocalDateTime.of(state.startDateTime?.toLocalDate() ?: defaultDate, t))
                pickStartTime = false
            }
        )
    }
    if (pickEndTime) {
        CalivTimePickerDialog(
            initialTime = state.endDateTime?.toLocalTime() ?: defaultTime,
            is24Hour = state.is24Hour,
            onDismiss = { pickEndTime = false },
            onConfirm = { t ->
                viewModel.setEndDateTime(LocalDateTime.of(state.endDateTime?.toLocalDate() ?: defaultDate, t))
                pickEndTime = false
            }
        )
    }
}

@Composable
private fun DateTimePickerCard(
    title: String,
    dateText: String,
    timeText: String,
    hasDate: Boolean,
    hasTime: Boolean,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit
) {
    val neu = LocalNeuColors.current
    NeuCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
        Text(text = title, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeuButton(
                onClick = onPickDate,
                cornerRadius = 16.dp,
                modifier = Modifier.weight(1f).height(48.dp)
            ) { color ->
                Text(
                    dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasDate) color else neu.textSecondary
                )
            }
            NeuButton(
                onClick = onPickTime,
                cornerRadius = 16.dp,
                modifier = Modifier.weight(0.8f).height(48.dp)
            ) { color ->
                Text(
                    timeText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (hasTime) color else neu.textSecondary
                )
            }
        }
    }
}

@Composable
private fun TimeUnitConvertSection(
    state: TimeUiState,
    viewModel: TimeCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeuInsetField(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = strings.fromUnit, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.convertInput.isEmpty()) {
                            Text(
                                text = "0".localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    color = neu.textSecondary.copy(alpha = 0.45f),
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        BasicTextField(
                            value = state.convertInput,
                            onValueChange = viewModel::setConvertInput,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            cursorBrush = SolidColor(neu.accent),
                            textStyle = MaterialTheme.typography.displayMedium.copy(
                                color = neu.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.convertInput.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.setConvertInput("") },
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

        // Unit selector rows
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimeUnitOption.entries.forEach { unit ->
                    NeuButton(
                        onClick = { viewModel.setFromUnit(unit) },
                        selected = state.fromUnit == unit,
                        cornerRadius = 14.dp,
                        elevation = 3.dp,
                        modifier = Modifier.height(48.dp)
                    ) { color ->
                        Text(
                            text = unitLabel(unit, strings),
                            style = MaterialTheme.typography.labelMedium,
                            color = color,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
            NeuIconButton(
                icon = CalivIcons.SwapHoriz,
                contentDescription = stringResource(R.string.cd_swap_units),
                onClick = viewModel::swapConvertUnits,
                tint = neu.accent
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimeUnitOption.entries.forEach { unit ->
                NeuButton(
                    onClick = { viewModel.setToUnit(unit) },
                    selected = state.toUnit == unit,
                    cornerRadius = 14.dp,
                    elevation = 3.dp,
                    modifier = Modifier.height(48.dp)
                ) { color ->
                    Text(
                        text = unitLabel(unit, strings),
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }

        NeuInsetField(cornerRadius = 22.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.toUnit} (${unitLabel(state.toUnit, strings)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = neu.accent
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.convertedOutput.ifEmpty { "--" }.localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (state.convertedOutput.isNotEmpty()) neu.accent else neu.textSecondary.copy(alpha = 0.5f)
                    )
                }
                if (state.convertedOutput.isNotEmpty()) {
                    IconButton(
                        onClick = { onCopy(state.convertedOutput) },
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

        // All-units overview card
        if (state.allConversions.isNotEmpty()) {
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
                TimeUnitOption.entries.forEach { unit ->
                    val v = state.allConversions[unit] ?: "--"
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(unitLabel(unit, strings), style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
                        Text(
                            text = v.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                            color = neu.textPrimary
                        )
                    }
                }
            }
        } else {
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
                Text(
                    text = strings.unitEmptyPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TimeBreakdownResultCard(
    breakdown: TimeBreakdown?,
    includeDays: Boolean,
    emptyPrompt: String,
    strings: AppStrings,
    useBanglaDigits: Boolean,
    onCopy: (String) -> Unit
) {
    val neu = LocalNeuColors.current
    if (breakdown == null) {
        NeuInsetField(cornerRadius = 24.dp, contentPadding = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = emptyPrompt,
                style = MaterialTheme.typography.bodyLarge,
                color = neu.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("time_readable_result")
            )
        }
        return
    }

    val sign = if (breakdown.isNegative) "−" else ""
    val readable = if (includeDays && breakdown.days > 0) {
        "$sign${breakdown.days} ${strings.daysShort} ${breakdown.hours} ${strings.hoursShort} ${breakdown.minutes} ${strings.minutesShort} ${breakdown.seconds} ${strings.secondsShort}"
    } else {
        "$sign${breakdown.totalHours} ${strings.hoursShort} ${breakdown.minutes} ${strings.minutesShort} ${breakdown.seconds} ${strings.secondsShort}"
    }.localizeDigits(useBanglaDigits)

    NeuInsetField(cornerRadius = 24.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.readableDuration, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                IconButton(
                    onClick = { onCopy(readable) },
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
            Text(
                text = readable,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = neu.accent,
                modifier = Modifier.testTag("time_readable_result")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.totalSecondsLabel, style = MaterialTheme.typography.bodyMedium, color = neu.textSecondary)
                Text(
                    text = "${DigitFormatter.addThousandsSeparators(breakdown.totalSeconds.toString())} ${strings.secondsShort}"
                        .localizeDigits(useBanglaDigits),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                    color = neu.textPrimary
                )
            }
        }
    }
}

private fun unitLabel(unit: TimeUnitOption, strings: AppStrings): String = when (unit) {
    TimeUnitOption.SECONDS -> strings.unitSeconds
    TimeUnitOption.MINUTES -> strings.unitMinutes
    TimeUnitOption.HOURS -> strings.unitHours
    TimeUnitOption.DAYS -> strings.unitDays
    TimeUnitOption.WEEKS -> strings.unitWeeks
    TimeUnitOption.MONTHS -> strings.unitMonths
    TimeUnitOption.YEARS -> strings.unitYears
}
