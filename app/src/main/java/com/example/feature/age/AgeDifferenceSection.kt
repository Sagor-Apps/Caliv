package com.example.feature.age

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.OlderPerson
import com.example.domain.util.DigitFormatter
import com.example.ui.components.CalivStatCard
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.AppStrings
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuButtonVariant
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.theme.LocalNeuColors
import java.time.LocalDate

@Composable
internal fun AgeDifferenceSection(
    state: AgeUiState,
    onPickPerson1: () -> Unit,
    onPickPerson2: () -> Unit,
    onCopyDifference: (String) -> Unit,
    onSaveHistory: () -> Unit
) {
    val strings = LocalAppStrings.current
    val math = strings.suite.math
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NeuCard(
            onClick = onPickPerson1,
            modifier = Modifier.weight(1f).testTag("age_person1_picker")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(CalivIcons.Event, contentDescription = null, tint = neu.accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(math.person1Dob, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.person1BirthDate?.let { formatAgeDateHelper(it, strings, useBanglaDigits) }
                    ?: strings.selectDateHint,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (state.person1BirthDate != null) neu.textPrimary else neu.textSecondary
            )
        }

        NeuCard(
            onClick = onPickPerson2,
            modifier = Modifier.weight(1f).testTag("age_person2_picker")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(CalivIcons.CalendarToday, contentDescription = null, tint = neu.accentSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(math.person2Dob, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.person2BirthDate?.let { formatAgeDateHelper(it, strings, useBanglaDigits) }
                    ?: strings.selectDateHint,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (state.person2BirthDate != null) neu.textPrimary else neu.textSecondary
            )
        }
    }

    val diff = state.differenceResult
    if (diff == null) {
        NeuInsetField(cornerRadius = 26.dp, contentPadding = 24.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(CalivIcons.CompareArrows, contentDescription = null, tint = neu.accent.copy(alpha = 0.7f), modifier = Modifier.size(34.dp))
                Text(
                    text = strings.ageEmptyPrompt,
                    style = MaterialTheme.typography.bodyLarge,
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    } else {
        NeuInsetField(
            cornerRadius = 26.dp,
            contentPadding = 20.dp,
            modifier = Modifier.fillMaxWidth().testTag("age_diff_result_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.size(48.dp))
                    Text(math.ageDifferenceLabel, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                    IconButton(
                        onClick = {
                            val txt = "${diff.years} ${strings.years}, ${diff.months} ${strings.months}, ${diff.days} ${strings.days}"
                            onCopyDifference(txt)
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
                    AgeDiffCol(diff.years.toString().localizeDigits(useBanglaDigits), strings.years, true)
                    AgeDiffCol(diff.months.toString().localizeDigits(useBanglaDigits), strings.months, false)
                    AgeDiffCol(diff.days.toString().localizeDigits(useBanglaDigits), strings.days, false)
                }
                Spacer(modifier = Modifier.height(12.dp))
                val olderText = when (diff.olderPerson) {
                    OlderPerson.FIRST -> math.person1Older
                    OlderPerson.SECOND -> math.person2Older
                    OlderPerson.SAME -> math.sameBirthday
                }
                Text(
                    text = olderText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.accentSecondary
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CalivStatCard(
                label = strings.totalMonths,
                value = DigitFormatter.addThousandsSeparators(diff.totalMonths.toString()),
                modifier = Modifier.weight(1f)
            )
            CalivStatCard(
                label = strings.totalWeeks,
                value = "${DigitFormatter.addThousandsSeparators(diff.totalWeeks.toString())}${strings.weeksShort} ${diff.remainingWeekDays}${strings.daysShort}",
                modifier = Modifier.weight(1f)
            )
        }
        CalivStatCard(
            label = strings.totalDays,
            value = DigitFormatter.addThousandsSeparators(diff.totalDays.toString()),
            highlightAccent = true,
            modifier = Modifier.fillMaxWidth()
        )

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

@Composable
private fun AgeDiffCol(value: String, label: String, accent: Boolean) {
    val neu = LocalNeuColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
            color = if (accent) neu.accent else neu.textPrimary
        )
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
    }
}

internal fun formatAgeDateHelper(date: LocalDate, strings: AppStrings, useBanglaDigits: Boolean): String =
    "${date.dayOfMonth.toString().padStart(2, '0')} ${strings.monthShortName(date.monthValue)} ${date.year}"
        .localizeDigits(useBanglaDigits)
