package com.example.feature.date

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.util.DigitFormatter
import com.example.ui.components.CalivDatePickerDialog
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
import java.time.LocalDate

private enum class DateTarget { START, END, BASE }

@Composable
fun DateCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: DateCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val math = strings.suite.math
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

    var pickerTarget by remember { mutableStateOf<DateTarget?>(null) }

    val onCopy: (String) -> Unit = { txt ->
        clipboard.setText(AnnotatedString(txt.localizeDigits(useBanglaDigits)))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    val formatDate: (LocalDate) -> String = { d ->
        "${d.dayOfMonth.toString().padStart(2, '0')} ${strings.monthShortName(d.monthValue)} ${d.year}"
            .localizeDigits(useBanglaDigits)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.suite.nav.dateTitle,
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuButton(
                    onClick = { viewModel.selectTab(DateCalcTab.DIFFERENCE) },
                    selected = state.activeTab == DateCalcTab.DIFFERENCE,
                    cornerRadius = 15.dp,
                    elevation = 3.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("date_tab_diff")
                ) { color ->
                    Text(math.tabDateDiff, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                }
                NeuButton(
                    onClick = { viewModel.selectTab(DateCalcTab.ADD_SUB) },
                    selected = state.activeTab == DateCalcTab.ADD_SUB,
                    cornerRadius = 15.dp,
                    elevation = 3.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("date_tab_addsub")
                ) { color ->
                    Text(math.tabDateAddSub, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                }
            }

            if (state.activeTab == DateCalcTab.DIFFERENCE) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeuCard(
                        onClick = { pickerTarget = DateTarget.START },
                        modifier = Modifier.weight(1f).testTag("date_start_picker")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(CalivIcons.Event, contentDescription = null, tint = neu.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(math.startDate, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.startDate?.let(formatDate) ?: strings.selectDateHint,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (state.startDate != null) neu.textPrimary else neu.textSecondary
                        )
                    }
                    NeuCard(
                        onClick = { pickerTarget = DateTarget.END },
                        modifier = Modifier.weight(1f).testTag("date_end_picker")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(CalivIcons.CalendarToday, contentDescription = null, tint = neu.accentSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(math.endDate, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.endDate?.let(formatDate) ?: strings.selectDateHint,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (state.endDate != null) neu.textPrimary else neu.textSecondary
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NeuIconButton(
                        icon = CalivIcons.SwapHoriz,
                        contentDescription = stringResource(R.string.cd_swap_units),
                        onClick = viewModel::swapDiffDates,
                        tint = neu.accent
                    )
                }

                val diff = state.diffResult
                val summary = diff?.let {
                    "${it.years} ${strings.years}, ${it.months} ${strings.months}, ${it.days} ${strings.days}"
                }
                CalivHeroResultCard(
                    title = math.tabDateDiff,
                    value = summary,
                    emptyPrompt = strings.ageEmptyPrompt,
                    onCopy = { summary?.let(onCopy) },
                    testTag = "date_diff_result"
                )

                diff?.let { d ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CalivStatCard(
                            label = strings.totalDays,
                            value = DigitFormatter.addThousandsSeparators(d.totalDays.toString()),
                            highlightAccent = true,
                            modifier = Modifier.weight(1f)
                        )
                        CalivStatCard(
                            label = math.weeksAndDays,
                            value = "${DigitFormatter.addThousandsSeparators(d.totalWeeks.toString())}${strings.weeksShort} ${d.remainingWeekDays}${strings.daysShort}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CalivStatCard(
                            label = math.weekdaysLabel,
                            value = DigitFormatter.addThousandsSeparators(d.weekdaysCount.toString()),
                            modifier = Modifier.weight(1f)
                        )
                        CalivStatCard(
                            label = math.weekendDaysLabel,
                            value = DigitFormatter.addThousandsSeparators(d.weekendDaysCount.toString()),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    NeuCard(
                        onClick = { pickerTarget = DateTarget.BASE },
                        modifier = Modifier.weight(1f).testTag("date_base_picker")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(CalivIcons.Event, contentDescription = null, tint = neu.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(math.baseDate, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${formatDate(state.baseDate)} (${strings.weekdayName(state.baseDate.dayOfWeek)})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = neu.textPrimary
                        )
                    }
                    NeuIconButton(
                        icon = CalivIcons.Today,
                        contentDescription = strings.todayShortcut,
                        onClick = viewModel::setBaseToday,
                        tint = neu.accentSecondary
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeuButton(
                        onClick = { viewModel.setIsAdd(true) },
                        selected = state.isAdd,
                        cornerRadius = 15.dp,
                        elevation = 3.dp,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { color ->
                        Text(strings.addMode, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                    }
                    NeuButton(
                        onClick = { viewModel.setIsAdd(false) },
                        selected = !state.isAdd,
                        cornerRadius = 15.dp,
                        elevation = 3.dp,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { color ->
                        Text(strings.subtractMode, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivDecimalField(strings.years, state.yearsInput, viewModel::setYears, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    CalivDecimalField(strings.months, state.monthsInput, viewModel::setMonths, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivDecimalField(strings.unitWeeks, state.weeksInput, viewModel::setWeeks, Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    CalivDecimalField(strings.days, state.daysInput, viewModel::setDays, Modifier.weight(1f), keyboardType = KeyboardType.Number, testTag = "date_days_input")
                }

                val res = state.addSubResult
                CalivHeroResultCard(
                    title = math.resultedDateLabel,
                    value = res?.let { formatDate(it.resultDate) },
                    subtitle = res?.let { "${strings.weekdayName(it.dayOfWeek)} (${if (it.totalDaysDelta >= 0) "+" else ""}${it.totalDaysDelta} ${strings.daysShort})" },
                    emptyPrompt = strings.financeEmptyPrompt,
                    onCopy = { res?.let { onCopy(formatDate(it.resultDate)) } },
                    testTag = "date_addsub_result"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    pickerTarget?.let { target ->
        val initial = when (target) {
            DateTarget.START -> state.startDate ?: LocalDate.now()
            DateTarget.END -> state.endDate ?: LocalDate.now()
            DateTarget.BASE -> state.baseDate
        }
        CalivDatePickerDialog(
            initialDate = initial,
            onDismiss = { pickerTarget = null },
            onConfirm = { picked ->
                when (target) {
                    DateTarget.START -> viewModel.setStartDate(picked)
                    DateTarget.END -> viewModel.setEndDate(picked)
                    DateTarget.BASE -> viewModel.setBaseDate(picked)
                }
                pickerTarget = null
            }
        )
    }
}
