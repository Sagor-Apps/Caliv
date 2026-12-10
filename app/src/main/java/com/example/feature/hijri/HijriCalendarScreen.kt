package com.example.feature.hijri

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
import com.example.domain.engine.HijriCalDirection
import com.example.domain.model.AppLanguage
import com.example.ui.components.CalivDatePickerDialog
import com.example.ui.components.CalivHeroResultCard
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
fun HijriCalendarScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: HijriCalendarViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isl = strings.suite.islamic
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

    fun occasionName(id: String): String = when (lang) {
        AppLanguage.EN -> when (id) {
            "new_year" -> "Islamic New Year"
            "ashura" -> "Day of Ashura"
            "rabi_awal" -> "12 Rabi' al-Awwal"
            "miraj" -> "Shab-e-Miraj"
            "barat" -> "Shab-e-Barat"
            "ramadan_start" -> "1st Ramadan"
            "qadr" -> "Laylat al-Qadr (27th)"
            "eid_fitr" -> "Eid al-Fitr"
            "arafah" -> "Day of Arafah"
            else -> "Eid al-Adha"
        }
        AppLanguage.BN -> when (id) {
            "new_year" -> "হিজরি নববর্ষ"
            "ashura" -> "পবিত্র আশুরা"
            "rabi_awal" -> "১২ রবিউল আউয়াল"
            "miraj" -> "শবে মিরাজ"
            "barat" -> "শবে বরাত"
            "ramadan_start" -> "১ রমজান"
            "qadr" -> "শবে কদর (২৭ রমজান)"
            "eid_fitr" -> "ঈদুল ফিতর"
            "arafah" -> "আরাফার দিন"
            else -> "ঈদুল আযহা"
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.suite.nav.hijriCalendarTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.Today,
                    contentDescription = strings.todayShortcut,
                    onClick = { viewModel.setToday(); feedback?.tap() },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuButton(
                    onClick = { viewModel.setDirection(HijriCalDirection.GREGORIAN_TO_HIJRI) },
                    selected = state.direction == HijriCalDirection.GREGORIAN_TO_HIJRI,
                    cornerRadius = 15.dp,
                    elevation = 3.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("hijri_dir_g2h")
                ) { color ->
                    Text(isl.gregorianToHijri, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                }
                NeuButton(
                    onClick = { viewModel.setDirection(HijriCalDirection.HIJRI_TO_GREGORIAN) },
                    selected = state.direction == HijriCalDirection.HIJRI_TO_GREGORIAN,
                    cornerRadius = 15.dp,
                    elevation = 3.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("hijri_dir_h2g")
                ) { color ->
                    Text(isl.hijriToGregorian, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                }
            }

            if (state.direction == HijriCalDirection.GREGORIAN_TO_HIJRI) {
                NeuCard(
                    onClick = { pickingGregorian = true },
                    modifier = Modifier.fillMaxWidth().testTag("hijri_greg_picker")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(CalivIcons.Event, contentDescription = null, tint = neu.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(isl.gregorianToHijri, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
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

                val h = state.hijriResult
                val hText = "${h.day} ${isl.hijriMonthName(h.month, lang)} ${h.year} ${isl.hijriDaySuffix}"
                CalivHeroResultCard(
                    title = isl.hijriYearLabel,
                    value = hText,
                    subtitle = "${strings.weekdayName(h.dayOfWeek)} • ${h.daysInMonth} ${strings.days}",
                    emptyPrompt = "",
                    onCopy = { onCopy(hText) },
                    testTag = "hijri_result_card"
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStepperCard(
                        label = isl.hijriDayLabel,
                        value = state.hDay,
                        onDecrement = { viewModel.stepHijriDay(-1) },
                        onIncrement = { viewModel.stepHijriDay(1) },
                        modifier = Modifier.weight(1f)
                    )
                    CalivStepperCard(
                        label = isl.hijriYearLabel,
                        value = state.hYear,
                        onDecrement = { viewModel.stepHijriYear(-1) },
                        onIncrement = { viewModel.stepHijriYear(1) },
                        modifier = Modifier.weight(1.1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..12).forEach { mIdx ->
                        NeuButton(
                            onClick = { viewModel.selectHijriMonth(mIdx) },
                            selected = state.hMonth == mIdx,
                            cornerRadius = 14.dp,
                            elevation = 2.dp,
                            modifier = Modifier.height(48.dp)
                        ) { color ->
                            Text(
                                text = isl.hijriMonthName(mIdx, lang),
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
                    title = isl.hijriToGregorian,
                    value = gregStr,
                    subtitle = greg?.let { strings.weekdayName(it.dayOfWeek) },
                    emptyPrompt = strings.invalidInputError,
                    onCopy = { gregStr?.let(onCopy) },
                    testTag = "hijri_greg_result"
                )
            }

            CalivStepperCard(
                label = isl.hijriAdjustmentLabel,
                value = state.adjustmentDays,
                onDecrement = { viewModel.stepAdjustment(-1) },
                onIncrement = { viewModel.stepAdjustment(1) },
                suffix = " ${strings.daysShort}"
            )

            Text(
                text = isl.hijriEventsTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = neu.textPrimary
            )

            state.occasions.forEach { ev ->
                val g = ev.gregorianDate
                val gText = "${g.dayOfMonth.toString().padStart(2, '0')} ${strings.monthShortName(g.monthValue)} ${g.year}"
                val hText = "${ev.hijriDay} ${isl.hijriMonthName(ev.hijriMonth, lang)}"
                NeuCard(cornerRadius = 16.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(occasionName(ev.id), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = neu.textPrimary)
                            Text(hText.localizeDigits(useBanglaDigits), style = MaterialTheme.typography.labelSmall, color = neu.accentSecondary)
                        }
                        Text(
                            text = gText.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = neu.accent
                        )
                    }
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
