package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.util.DigitFormatter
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
import java.time.LocalTime
import java.time.YearMonth
import kotlin.math.min

private enum class DatePickerViewMode {
    CALENDAR_DAYS,
    MONTH_GRID,
    YEAR_GRID,
    DIRECT_INPUT
}

/**
 * Custom Neumorphic Date Picker supporting:
 * - Instant Year Grid (1900..2100) and 12-Month Grid jumping (no tedious month-by-month swiping)
 * - Direct DD / MM / YYYY keyboard entry toggle
 * - Quick "Today" shortcut & EN/BN + Bangla digit localization
 */
@Composable
fun CalivDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
    minYear: Int = 1900,
    maxYear: Int = 2100
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val today = remember { LocalDate.now() }

    var selectedDate by remember(initialDate) { mutableStateOf(initialDate) }
    var visibleMonth by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }
    var viewMode by remember { mutableStateOf(DatePickerViewMode.CALENDAR_DAYS) }

    var dayDraft by remember(initialDate) { mutableStateOf(initialDate.dayOfMonth.toString().padStart(2, '0')) }
    var monthDraft by remember(initialDate) { mutableStateOf(initialDate.monthValue.toString().padStart(2, '0')) }
    var yearDraft by remember(initialDate) { mutableStateOf(initialDate.year.toString()) }
    var inputError by remember { mutableStateOf(false) }

    fun syncDrafts(date: LocalDate) {
        dayDraft = date.dayOfMonth.toString().padStart(2, '0')
        monthDraft = date.monthValue.toString().padStart(2, '0')
        yearDraft = date.year.toString()
        inputError = false
    }

    fun tryUpdateFromDrafts(dStr: String, mStr: String, yStr: String) {
        val d = DigitFormatter.fromBanglaDigits(dStr).toIntOrNull()
        val m = DigitFormatter.fromBanglaDigits(mStr).toIntOrNull()
        val y = DigitFormatter.fromBanglaDigits(yStr).toIntOrNull()
        if (d != null && m != null && y != null && y in minYear..maxYear && m in 1..12) {
            val parsed = runCatching { LocalDate.of(y, m, d) }.getOrNull()
            if (parsed != null) {
                selectedDate = parsed
                visibleMonth = YearMonth.from(parsed)
                inputError = false
                return
            }
        }
        inputError = dStr.isNotEmpty() && mStr.isNotEmpty() && yStr.length == 4
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NeuCard(
            cornerRadius = 28.dp,
            elevation = 8.dp,
            contentPadding = 18.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .testTag("caliv_date_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
            // Top Selected Date Summary + Input Mode Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.weekdayName(selectedDate.dayOfWeek),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.accent
                    )
                    Text(
                        text = "${selectedDate.dayOfMonth.toString().padStart(2, '0')} ${strings.monthShortName(selectedDate.monthValue)} ${selectedDate.year}"
                            .localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = neu.textPrimary
                    )
                }
                NeuIconButton(
                    icon = if (viewMode == DatePickerViewMode.DIRECT_INPUT) CalivIcons.CalendarToday else CalivIcons.Edit,
                    contentDescription = if (viewMode == DatePickerViewMode.DIRECT_INPUT) strings.pickerCalendar else strings.pickerEnterDate,
                    selected = viewMode == DatePickerViewMode.DIRECT_INPUT,
                    onClick = {
                        viewMode = if (viewMode == DatePickerViewMode.DIRECT_INPUT) {
                            DatePickerViewMode.CALENDAR_DAYS
                        } else {
                            syncDrafts(selectedDate)
                            DatePickerViewMode.DIRECT_INPUT
                        }
                    },
                    modifier = Modifier.testTag("date_picker_mode_toggle")
                )
            }

            HorizontalDivider(
                color = neu.divider.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Month & Year Quick Navigation Bar (visible in calendar modes)
            if (viewMode != DatePickerViewMode.DIRECT_INPUT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NeuIconButton(
                        icon = CalivIcons.ChevronLeft,
                        contentDescription = "Previous month",
                        onClick = {
                            val prev = visibleMonth.minusMonths(1)
                            if (prev.year >= minYear) {
                                visibleMonth = prev
                                viewMode = DatePickerViewMode.CALENDAR_DAYS
                            }
                        },
                        size = 44.dp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeuButton(
                            onClick = {
                                viewMode = if (viewMode == DatePickerViewMode.MONTH_GRID) {
                                    DatePickerViewMode.CALENDAR_DAYS
                                } else {
                                    DatePickerViewMode.MONTH_GRID
                                }
                            },
                            selected = viewMode == DatePickerViewMode.MONTH_GRID,
                            cornerRadius = 12.dp,
                            elevation = 3.dp,
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("date_picker_month_button")
                        ) { color ->
                            Text(
                                text = strings.monthShortName(visibleMonth.monthValue),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = color,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }

                        NeuButton(
                            onClick = {
                                viewMode = if (viewMode == DatePickerViewMode.YEAR_GRID) {
                                    DatePickerViewMode.CALENDAR_DAYS
                                } else {
                                    DatePickerViewMode.YEAR_GRID
                                }
                            },
                            selected = viewMode == DatePickerViewMode.YEAR_GRID,
                            cornerRadius = 12.dp,
                            elevation = 3.dp,
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("date_picker_year_button")
                        ) { color ->
                            Text(
                                text = visibleMonth.year.toString().localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = color,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }

                    NeuIconButton(
                        icon = CalivIcons.ChevronRight,
                        contentDescription = "Next month",
                        onClick = {
                            val next = visibleMonth.plusMonths(1)
                            if (next.year <= maxYear) {
                                visibleMonth = next
                                viewMode = DatePickerViewMode.CALENDAR_DAYS
                            }
                        },
                        size = 44.dp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Main Body View
            AnimatedContent(
                targetState = viewMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "date_picker_body"
            ) { mode ->
                when (mode) {
                    DatePickerViewMode.CALENDAR_DAYS -> {
                        CalendarDaysGrid(
                            visibleMonth = visibleMonth,
                            selectedDate = selectedDate,
                            today = today,
                            weekdayInitials = strings.weekdayShortNames(),
                            useBanglaDigits = useBanglaDigits,
                            onSelectDate = { d ->
                                selectedDate = d
                                syncDrafts(d)
                            }
                        )
                    }

                    DatePickerViewMode.MONTH_GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(258.dp)
                        ) {
                            items((1..12).toList()) { m ->
                                val isSelected = visibleMonth.monthValue == m
                                NeuButton(
                                    onClick = {
                                        visibleMonth = YearMonth.of(visibleMonth.year, m)
                                        val clampedDay = min(selectedDate.dayOfMonth, visibleMonth.lengthOfMonth())
                                        selectedDate = LocalDate.of(visibleMonth.year, m, clampedDay)
                                        syncDrafts(selectedDate)
                                        viewMode = DatePickerViewMode.CALENDAR_DAYS
                                    },
                                    selected = isSelected,
                                    cornerRadius = 14.dp,
                                    elevation = 3.dp,
                                    modifier = Modifier.height(54.dp)
                                ) { color ->
                                    Text(
                                        text = strings.monthShortName(m),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = color
                                    )
                                }
                            }
                        }
                    }

                    DatePickerViewMode.YEAR_GRID -> {
                        val years = remember(minYear, maxYear) { (minYear..maxYear).toList() }
                        val targetIndex = (visibleMonth.year - minYear - 6).coerceIn(0, years.lastIndex)
                        val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = targetIndex)

                        LaunchedEffect(visibleMonth.year) {
                            gridState.scrollToItem(targetIndex)
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            state = gridState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(258.dp)
                                .testTag("date_picker_year_grid")
                        ) {
                            items(years) { y ->
                                val isSelected = visibleMonth.year == y
                                NeuButton(
                                    onClick = {
                                        visibleMonth = YearMonth.of(y, visibleMonth.monthValue)
                                        val clampedDay = min(selectedDate.dayOfMonth, visibleMonth.lengthOfMonth())
                                        selectedDate = LocalDate.of(y, visibleMonth.monthValue, clampedDay)
                                        syncDrafts(selectedDate)
                                        viewMode = DatePickerViewMode.CALENDAR_DAYS
                                    },
                                    selected = isSelected,
                                    cornerRadius = 14.dp,
                                    elevation = 3.dp,
                                    modifier = Modifier.height(48.dp)
                                ) { color ->
                                    Text(
                                        text = y.toString().localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = color
                                    )
                                }
                            }
                        }
                    }

                    DatePickerViewMode.DIRECT_INPUT -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DirectDatePartField(
                                    label = strings.pickerDay,
                                    value = dayDraft,
                                    placeholder = "DD",
                                    maxLen = 2,
                                    onValueChange = { raw ->
                                        dayDraft = DigitFormatter.fromBanglaDigits(raw).filter { it.isDigit() }.take(2)
                                        tryUpdateFromDrafts(dayDraft, monthDraft, yearDraft)
                                    },
                                    modifier = Modifier.weight(1f).testTag("date_input_day")
                                )
                                DirectDatePartField(
                                    label = strings.pickerMonth,
                                    value = monthDraft,
                                    placeholder = "MM",
                                    maxLen = 2,
                                    onValueChange = { raw ->
                                        monthDraft = DigitFormatter.fromBanglaDigits(raw).filter { it.isDigit() }.take(2)
                                        tryUpdateFromDrafts(dayDraft, monthDraft, yearDraft)
                                    },
                                    modifier = Modifier.weight(1f).testTag("date_input_month")
                                )
                                DirectDatePartField(
                                    label = strings.pickerYear,
                                    value = yearDraft,
                                    placeholder = "YYYY",
                                    maxLen = 4,
                                    onValueChange = { raw ->
                                        yearDraft = DigitFormatter.fromBanglaDigits(raw).filter { it.isDigit() }.take(4)
                                        tryUpdateFromDrafts(dayDraft, monthDraft, yearDraft)
                                    },
                                    modifier = Modifier.weight(1.35f).testTag("date_input_year")
                                )
                            }
                            if (inputError) {
                                Text(
                                    text = strings.pickerInvalidDate,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = neu.error
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Footer: Today shortcut + Cancel + Confirm
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeuButton(
                    onClick = {
                        selectedDate = today
                        visibleMonth = YearMonth.from(today)
                        syncDrafts(today)
                        if (viewMode != DatePickerViewMode.DIRECT_INPUT) {
                            viewMode = DatePickerViewMode.CALENDAR_DAYS
                        }
                    },
                    variant = NeuButtonVariant.SECONDARY,
                    cornerRadius = 12.dp,
                    elevation = 3.dp,
                    modifier = Modifier.height(44.dp)
                ) { color ->
                    Text(
                        text = strings.todayShortcut,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(strings.cancel, color = neu.textSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    NeuButton(
                        onClick = { onConfirm(selectedDate) },
                        enabled = !inputError,
                        variant = NeuButtonVariant.ACCENT,
                        cornerRadius = 14.dp,
                        elevation = 4.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("date_picker_confirm")
                    ) { color ->
                        Text(
                            text = strings.confirm,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun CalendarDaysGrid(
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    weekdayInitials: List<String>,
    useBanglaDigits: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val neu = LocalNeuColors.current
    val firstDayOfMonth = visibleMonth.atDay(1)
    // Sunday-start offset: Sunday=0, Monday=1 .. Saturday=6
    val leadingBlanks = firstDayOfMonth.dayOfWeek.value % 7
    val daysInMonth = visibleMonth.lengthOfMonth()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Weekday header row
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayInitials.forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val totalCells = leadingBlanks + daysInMonth
        val rows = (totalCells + 6) / 7
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val dayNum = cellIndex - leadingBlanks + 1
                    if (dayNum in 1..daysInMonth) {
                        val date = visibleMonth.atDay(dayNum)
                        val isSelected = date == selectedDate
                        val isToday = date == today
                        val bg = if (isSelected) neu.accent else Color.Transparent
                        val borderMod = if (!isSelected && isToday) {
                            Modifier.border(1.5.dp, neu.accent.copy(alpha = 0.7f), CircleShape)
                        } else {
                            Modifier
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(bg)
                                .then(borderMod)
                                .clickable { onSelectDate(date) }
                        ) {
                            Text(
                                text = dayNum.toString().localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = when {
                                    isSelected -> neu.accentText
                                    isToday -> neu.accent
                                    else -> neu.textPrimary
                                }
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectDatePartField(
    label: String,
    value: String,
    placeholder: String,
    maxLen: Int,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeuColors.current
    NeuInsetField(
        cornerRadius = 16.dp,
        depth = 4.dp,
        contentPadding = 12.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = neu.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = neu.textSecondary.copy(alpha = 0.45f),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { if (it.length <= maxLen) onValueChange(it) else onValueChange(it.take(maxLen)) },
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
        }
    }
}

/**
 * Custom Neumorphic Time Picker Dialog supporting +/- steppers, direct numeric entry,
 * 12h AM/PM or 24h mode, and quick presets.
 */
@Composable
fun CalivTimePickerDialog(
    initialTime: LocalTime,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    var hour24 by remember(initialTime) { mutableIntStateOf(initialTime.hour) }
    var minute by remember(initialTime) { mutableIntStateOf(initialTime.minute) }

    val isPm = hour24 >= 12
    val displayHour = if (is24Hour) {
        hour24
    } else {
        when (val h12 = hour24 % 12) {
            0 -> 12
            else -> h12
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NeuCard(
            cornerRadius = 28.dp,
            elevation = 8.dp,
            contentPadding = 18.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .testTag("caliv_time_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
            Text(
                text = strings.selectTimeHint,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = neu.textPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hour Stepper
                TimeUnitStepper(
                    label = strings.pickerHour,
                    valueText = displayHour.toString().padStart(2, '0').localizeDigits(useBanglaDigits),
                    onIncrement = { hour24 = (hour24 + 1) % 24 },
                    onDecrement = { hour24 = (hour24 + 23) % 24 },
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = ":",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = neu.accent
                )

                // Minute Stepper
                TimeUnitStepper(
                    label = strings.pickerMinute,
                    valueText = minute.toString().padStart(2, '0').localizeDigits(useBanglaDigits),
                    onIncrement = { minute = (minute + 1) % 60 },
                    onDecrement = { minute = (minute + 59) % 60 },
                    modifier = Modifier.weight(1f)
                )

                if (!is24Hour) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeuButton(
                            onClick = { if (hour24 >= 12) hour24 -= 12 },
                            selected = !isPm,
                            cornerRadius = 12.dp,
                            elevation = 3.dp,
                            modifier = Modifier.width(64.dp).height(48.dp)
                        ) { color ->
                            Text(strings.pickerAm, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                        }
                        NeuButton(
                            onClick = { if (hour24 < 12) hour24 += 12 },
                            selected = isPm,
                            cornerRadius = 12.dp,
                            elevation = 3.dp,
                            modifier = Modifier.width(64.dp).height(48.dp)
                        ) { color ->
                            Text(strings.pickerPm, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick time presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "09:00" to LocalTime.of(9, 0),
                    "12:00" to LocalTime.of(12, 0),
                    "18:00" to LocalTime.of(18, 0)
                ).forEach { (lbl, t) ->
                    NeuButton(
                        onClick = {
                            hour24 = t.hour
                            minute = t.minute
                        },
                        variant = NeuButtonVariant.SECONDARY,
                        cornerRadius = 12.dp,
                        elevation = 2.dp,
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) { color ->
                        Text(
                            text = lbl.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = color
                        )
                    }
                }
                NeuButton(
                    onClick = {
                        val now = LocalTime.now()
                        hour24 = now.hour
                        minute = now.minute
                    },
                    variant = NeuButtonVariant.SECONDARY,
                    cornerRadius = 12.dp,
                    elevation = 2.dp,
                    modifier = Modifier.weight(1f).height(44.dp)
                ) { color ->
                    Text(
                        text = strings.pickerNow,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = color
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(strings.cancel, color = neu.textSecondary, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.width(8.dp))
                NeuButton(
                    onClick = { onConfirm(LocalTime.of(hour24, minute)) },
                    variant = NeuButtonVariant.ACCENT,
                    cornerRadius = 14.dp,
                    elevation = 4.dp,
                    modifier = Modifier.height(48.dp)
                ) { color ->
                    Text(
                        text = strings.confirm,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun TimeUnitStepper(
    label: String,
    valueText: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = LocalNeuColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
        NeuIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = "Increase $label",
            onClick = onIncrement,
            size = 44.dp
        )
        NeuInsetField(
            cornerRadius = 16.dp,
            depth = 4.dp,
            contentPadding = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = neu.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        NeuIconButton(
            icon = CalivIcons.Remove,
            contentDescription = "Decrease $label",
            onClick = onDecrement,
            size = 44.dp
        )
    }
}
