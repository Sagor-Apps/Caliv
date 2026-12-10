package com.example.feature.age

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.AgeEvaluation
import com.example.domain.util.DigitFormatter
import com.example.ui.components.CalivDatePickerDialog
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
import java.time.LocalDate

private enum class AgeDateTarget { BIRTH, AS_OF, PERSON_1, PERSON_2 }

@Composable
fun AgeCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: AgeCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val math = strings.suite.math
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

    var pickerTarget by remember { mutableStateOf<AgeDateTarget?>(null) }

    val copyValue: (String) -> Unit = { txt ->
        clipboard.setText(AnnotatedString(txt.localizeDigits(useBanglaDigits)))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.age,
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
                if (state.activeTab == AgeTab.MY_AGE) {
                    NeuButton(
                        onClick = viewModel::setAsOfToday,
                        variant = NeuButtonVariant.SECONDARY,
                        cornerRadius = 14.dp,
                        elevation = 4.dp,
                        modifier = Modifier.height(48.dp)
                    ) { color ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(CalivIcons.Today, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.todayShortcut, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode tabs: My Age vs Age Difference
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeuButton(
                    onClick = { viewModel.selectTab(AgeTab.MY_AGE) },
                    selected = state.activeTab == AgeTab.MY_AGE,
                    cornerRadius = 16.dp,
                    elevation = 3.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("age_tab_my")
                ) { color ->
                    Text(math.tabMyAge, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                }
                NeuButton(
                    onClick = { viewModel.selectTab(AgeTab.DIFFERENCE) },
                    selected = state.activeTab == AgeTab.DIFFERENCE,
                    cornerRadius = 16.dp,
                    elevation = 3.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("age_tab_diff")
                ) { color ->
                    Text(math.tabAgeDifference, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                }
            }

            if (state.activeTab == AgeTab.DIFFERENCE) {
                AgeDifferenceSection(
                    state = state,
                    onPickPerson1 = { pickerTarget = AgeDateTarget.PERSON_1 },
                    onPickPerson2 = { pickerTarget = AgeDateTarget.PERSON_2 },
                    onCopyDifference = copyValue,
                    onSaveHistory = {
                        val saved = viewModel.saveSnapshotToHistory()
                        onShowMessage(if (saved) strings.savedToHistory else strings.nothingToSave)
                    }
                )
            } else {
                MyAgeSection(
                    state = state,
                    onPickBirth = { pickerTarget = AgeDateTarget.BIRTH },
                    onPickAsOf = { pickerTarget = AgeDateTarget.AS_OF },
                    onCopy = copyValue,
                    onSaveHistory = {
                        val saved = viewModel.saveSnapshotToHistory()
                        onShowMessage(if (saved) strings.savedToHistory else strings.nothingToSave)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    pickerTarget?.let { target ->
        val initial = when (target) {
            AgeDateTarget.BIRTH -> state.birthDate ?: LocalDate.now()
            AgeDateTarget.AS_OF -> state.asOfDate
            AgeDateTarget.PERSON_1 -> state.person1BirthDate ?: LocalDate.now()
            AgeDateTarget.PERSON_2 -> state.person2BirthDate ?: LocalDate.now()
        }
        CalivDatePickerDialog(
            initialDate = initial,
            onDismiss = { pickerTarget = null },
            onConfirm = { picked ->
                when (target) {
                    AgeDateTarget.BIRTH -> viewModel.setBirthDate(picked)
                    AgeDateTarget.AS_OF -> viewModel.setAsOfDate(picked)
                    AgeDateTarget.PERSON_1 -> viewModel.setPerson1BirthDate(picked)
                    AgeDateTarget.PERSON_2 -> viewModel.setPerson2BirthDate(picked)
                }
                pickerTarget = null
            }
        )
    }
}

@Composable
private fun MyAgeSection(
    state: AgeUiState,
    onPickBirth: () -> Unit,
    onPickAsOf: () -> Unit,
    onCopy: (String) -> Unit,
    onSaveHistory: () -> Unit
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NeuCard(
            onClick = onPickBirth,
            modifier = Modifier.weight(1f).testTag("age_dob_picker")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(CalivIcons.Event, contentDescription = null, tint = neu.accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.dateOfBirth, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.birthDate?.let { formatAgeDateHelper(it, strings, useBanglaDigits) }
                    ?: strings.selectDateHint,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (state.birthDate != null) neu.textPrimary else neu.textSecondary
            )
        }

        NeuCard(
            onClick = onPickAsOf,
            modifier = Modifier.weight(1f).testTag("age_asof_picker")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(CalivIcons.CalendarToday, contentDescription = null, tint = neu.accentSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.asOfDate, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatAgeDateHelper(state.asOfDate, strings, useBanglaDigits),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = neu.textPrimary
            )
        }
    }

    when (val eval = state.evaluation) {
        null -> {
            NeuInsetField(cornerRadius = 26.dp, contentPadding = 24.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(CalivIcons.Cake, contentDescription = null, tint = neu.accent.copy(alpha = 0.7f), modifier = Modifier.size(34.dp))
                    Text(
                        text = strings.ageEmptyPrompt,
                        style = MaterialTheme.typography.bodyLarge,
                        color = neu.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        AgeEvaluation.FutureBirthDateError -> {
            NeuInsetField(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.futureBirthDateError,
                    style = MaterialTheme.typography.titleMedium,
                    color = neu.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }
        }
        is AgeEvaluation.Valid -> {
            val res = eval.result
            NeuInsetField(
                cornerRadius = 26.dp,
                contentPadding = 20.dp,
                modifier = Modifier.fillMaxWidth().testTag("age_result_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.size(48.dp))
                        Text(strings.exactAge, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                        IconButton(
                            onClick = {
                                onCopy("${res.years} ${strings.years}, ${res.months} ${strings.months}, ${res.days} ${strings.days}")
                            },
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
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        AgeUnitColumn(res.years.toString().localizeDigits(useBanglaDigits), strings.years, true)
                        AgeUnitColumn(res.months.toString().localizeDigits(useBanglaDigits), strings.months, false)
                        AgeUnitColumn(res.days.toString().localizeDigits(useBanglaDigits), strings.days, false)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "${strings.bornOn}: ${strings.weekdayName(res.birthDayOfWeek)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = neu.accentSecondary
                    )
                }
            }

            NeuCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(CalivIcons.Cake, contentDescription = null, tint = neu.accent, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.nextBirthday, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                        Spacer(modifier = Modifier.height(2.dp))
                        val countdownText = if (res.isBirthdayToday) strings.happyBirthdayToday
                        else "${res.nextBirthdayMonths} ${strings.months}, ${res.nextBirthdayDays} ${strings.days} (${res.nextBirthdayTotalDays} ${strings.days})"
                            .localizeDigits(useBanglaDigits)
                        Text(countdownText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = neu.textPrimary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${formatAgeDateHelper(res.nextBirthdayDate, strings, useBanglaDigits)} • ${strings.weekdayName(res.nextBirthdayDate.dayOfWeek)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = neu.accentSecondary
                        )
                    }
                }
            }

            NeuCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.ageMilestoneDays, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                    Text(
                        text = "${formatAgeDateHelper(res.milestone10kDate, strings, useBanglaDigits)} (${strings.weekdayName(res.milestone10kDate.dayOfWeek)})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                        color = neu.textPrimary
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatNeuCard(strings.totalMonths, DigitFormatter.addThousandsSeparators(res.totalMonths.toString()).localizeDigits(useBanglaDigits), Modifier.weight(1f))
                StatNeuCard(strings.totalWeeks, "${DigitFormatter.addThousandsSeparators(res.totalWeeks.toString())}${strings.weeksShort} ${res.remainingWeekDays}${strings.daysShort}".localizeDigits(useBanglaDigits), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatNeuCard(strings.totalDays, DigitFormatter.addThousandsSeparators(res.totalDays.toString()).localizeDigits(useBanglaDigits), Modifier.weight(1f))
                StatNeuCard(strings.totalHours, DigitFormatter.addThousandsSeparators(res.totalHours.toString()).localizeDigits(useBanglaDigits), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatNeuCard(strings.totalMinutes, DigitFormatter.addThousandsSeparators(res.totalMinutes.toString()).localizeDigits(useBanglaDigits), Modifier.weight(1f))
                StatNeuCard(strings.totalSeconds, DigitFormatter.addThousandsSeparators((res.totalMinutes * 60L).toString()).localizeDigits(useBanglaDigits), Modifier.weight(1f))
            }

            NeuButton(
                onClick = onSaveHistory,
                variant = NeuButtonVariant.ACCENT,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { color ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(CalivIcons.BookmarkAdd, contentDescription = null, tint = color)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.saveToHistory, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
                }
            }
        }
    }
}

@Composable
private fun AgeUnitColumn(value: String, label: String, accent: Boolean) {
    val neu = LocalNeuColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold), color = if (accent) neu.accent else neu.textPrimary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
    }
}

@Composable
private fun StatNeuCard(label: String, value: String, modifier: Modifier = Modifier) {
    val neu = LocalNeuColors.current
    NeuCard(modifier = modifier, contentPadding = 14.dp) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = neu.textPrimary)
    }
}
