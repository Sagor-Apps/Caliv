package com.example.feature.bengalicalendar

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CalivDatePickerDialog
import com.example.ui.components.CalivHeroResultCard
import com.example.ui.components.CalivStatCard
import com.example.ui.components.CalivStepperCard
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
fun BengaliCalendarScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: BengaliCalendarViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val util = strings.suite.util
    val lang = strings.language
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

    var pickingGregorian by remember { mutableStateOf(false) }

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
            title = strings.suite.nav.bengaliCalendarTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.Today,
                    contentDescription = strings.todayShortcut,
                    onClick = {
                        viewModel.setToday()
                        feedback?.tap()
                    },
                    tint = neu.accentSecondary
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
                    onClick = { viewModel.setDirection(BengaliCalDirection.GREGORIAN_TO_BENGALI) },
                    selected = state.direction == BengaliCalDirection.GREGORIAN_TO_BENGALI,
                    cornerRadius = 15.dp,
                    elevation = 3.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("bn_dir_g2b")
                ) { color ->
                    Text(util.gregorianToBengali, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                }
                NeuButton(
                    onClick = { viewModel.setDirection(BengaliCalDirection.BENGALI_TO_GREGORIAN) },
                    selected = state.direction == BengaliCalDirection.BENGALI_TO_GREGORIAN,
                    cornerRadius = 15.dp,
                    elevation = 3.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("bn_dir_b2g")
                ) { color ->
                    Text(util.bengaliToGregorian, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                }
            }

            if (state.direction == BengaliCalDirection.GREGORIAN_TO_BENGALI) {
                NeuCard(
                    onClick = { pickingGregorian = true },
                    modifier = Modifier.fillMaxWidth().testTag("bn_greg_picker")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(CalivIcons.Event, contentDescription = null, tint = neu.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(util.gregorianToBengali, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val g = state.gregorianDate
                    val formatted = "${g.dayOfMonth.toString().padStart(2, '0')} ${strings.monthShortName(g.monthValue)} ${g.year}"
                    Text(
                        text = "$formatted • ${strings.weekdayName(g.dayOfWeek)}".localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = neu.textPrimary
                    )
                }

                val bn = state.bengaliResult
                val bnText = "${bn.day} ${util.bengaliMonthName(bn.monthIndex, lang)} ${bn.year}"
                CalivHeroResultCard(
                    title = util.bengaliYearLabel,
                    value = bnText,
                    subtitle = "${strings.weekdayName(bn.dayOfWeek)} • ${util.bengaliSeasonName(bn.seasonIndex, lang)}",
                    emptyPrompt = "",
                    onCopy = { onCopy(bnText) },
                    testTag = "bn_result_card"
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CalivStatCard(
                        label = util.bengaliSeasonLabel,
                        value = util.bengaliSeasonName(bn.seasonIndex, lang),
                        highlightAccent = true,
                        modifier = Modifier.weight(1f)
                    )
                    CalivStatCard(
                        label = util.bengaliMonthLabel,
                        value = "${bn.daysInMonth} ${strings.days}",
                        modifier = Modifier.weight(1f)
                    )
                }

                NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (bn.isLeapYear) util.bengaliLeapNote else util.bengaliCommonNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStepperCard(
                        label = util.bengaliDayLabel,
                        value = state.bnDay,
                        onDecrement = { viewModel.stepBengaliDay(-1) },
                        onIncrement = { viewModel.stepBengaliDay(1) },
                        modifier = Modifier.weight(1f)
                    )
                    CalivStepperCard(
                        label = util.bengaliYearLabel,
                        value = state.bnYear,
                        onDecrement = { viewModel.stepBengaliYear(-1) },
                        onIncrement = { viewModel.stepBengaliYear(1) },
                        modifier = Modifier.weight(1.1f)
                    )
                }

                // Bengali Month selector chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..12).forEach { mIdx ->
                        NeuButton(
                            onClick = { viewModel.selectBengaliMonth(mIdx) },
                            selected = state.bnMonth == mIdx,
                            cornerRadius = 14.dp,
                            elevation = 2.dp,
                            modifier = Modifier.height(48.dp)
                        ) { color ->
                            Text(
                                text = util.bengaliMonthName(mIdx, lang),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = color,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }

                val greg = state.gregorianResult
                val gregStr = greg?.let {
                    "${it.dayOfMonth.toString().padStart(2, '0')} ${strings.monthShortName(it.monthValue)} ${it.year}"
                }
                CalivHeroResultCard(
                    title = util.bengaliToGregorian,
                    value = gregStr,
                    subtitle = greg?.let { strings.weekdayName(it.dayOfWeek) },
                    emptyPrompt = strings.invalidInputError,
                    onCopy = { gregStr?.let(onCopy) },
                    testTag = "bn_greg_result"
                )

                NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (state.isBnLeapYear) util.bengaliLeapNote else util.bengaliCommonNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (pickingGregorian) {
        CalivDatePickerDialog(
            initialDate = state.gregorianDate,
            onDismiss = { pickingGregorian = false },
            onConfirm = { picked ->
                viewModel.setGregorianDate(picked)
                pickingGregorian = false
            }
        )
    }
}
