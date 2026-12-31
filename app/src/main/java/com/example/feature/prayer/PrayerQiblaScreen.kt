package com.example.feature.prayer

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.AsrMadhhab
import com.example.domain.engine.PrayerCalcMethod
import com.example.domain.engine.PrayerCityCatalog
import com.example.domain.model.AppLanguage
import com.example.ui.components.CalivChipRow
import com.example.ui.components.CalivDatePickerDialog
import com.example.ui.components.CalivDecimalField
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuToggle
import com.example.ui.theme.LocalNeuColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PrayerQiblaScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: PrayerQiblaViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isl = strings.suite.islamic
    val lang = strings.language
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val feedback = LocalFeedbackController.current

    var pickingDate by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.suite.nav.prayerQiblaTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.Today,
                    contentDescription = strings.todayShortcut,
                    onClick = { viewModel.selectToday(); feedback?.tap() },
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
            NeuCard(
                onClick = { pickingDate = true },
                modifier = Modifier.fillMaxWidth().testTag("prayer_date_picker")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(CalivIcons.Event, contentDescription = null, tint = neu.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        val g = state.date
                        val formatted = "${g.dayOfMonth.toString().padStart(2, '0')} ${strings.monthShortName(g.monthValue)} ${g.year}"
                        Text(
                            text = formatted.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = neu.textPrimary
                        )
                    }
                    Text(
                        text = strings.weekdayName(state.date.dayOfWeek),
                        style = MaterialTheme.typography.labelLarge,
                        color = neu.accentSecondary
                    )
                }
            }

            // City chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrayerCityCatalog.presets.forEach { city ->
                    val selected = !state.useCustomCoords && state.selectedCity?.id == city.id
                    NeuButton(
                        onClick = { viewModel.selectCity(city) },
                        selected = selected,
                        cornerRadius = 14.dp,
                        elevation = 2.dp,
                        modifier = Modifier.height(48.dp).testTag("prayer_city_${city.id}")
                    ) { color ->
                        Text(
                            text = if (lang == AppLanguage.BN) city.nameBn else city.nameEn,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }

            NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(isl.prayerCustomCoords, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = neu.textPrimary)
                    NeuToggle(
                        checked = state.useCustomCoords,
                        onCheckedChange = viewModel::toggleCustomCoords,
                        contentDescription = isl.prayerCustomCoords
                    )
                }
                if (state.useCustomCoords) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalivDecimalField(isl.prayerLatitude, state.latInput, viewModel::setLat, Modifier.weight(1f))
                        CalivDecimalField(isl.prayerLongitude, state.lngInput, viewModel::setLng, Modifier.weight(1f))
                        CalivDecimalField(isl.prayerUtcOffset, state.utcOffsetInput, viewModel::setUtcOffset, Modifier.weight(0.8f))
                    }
                }
            }

            // Madhhab + Method
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AsrMadhhab.entries.forEach { m ->
                    NeuButton(
                        onClick = { viewModel.selectMadhhab(m) },
                        selected = state.madhhab == m,
                        cornerRadius = 15.dp,
                        elevation = 2.dp,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("prayer_madhhab_$m")
                    ) { color ->
                        Text(
                            text = if (m == AsrMadhhab.HANAFI) isl.prayerHanafi else isl.prayerStandard,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = color
                        )
                    }
                }
            }

            CalivChipRow(
                items = PrayerCalcMethod.entries,
                selected = state.method,
                labelProvider = { m -> if (lang == AppLanguage.BN) m.labelBn else m.labelEn },
                onSelect = viewModel::selectMethod,
                tagPrefix = "prayer_method"
            )

            val res = state.result
            if (res != null) {
                // Qibla Compass Card
                NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth().testTag("qibla_compass_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                            val accent = neu.accent
                            val accentSec = neu.accentSecondary
                            val ringColor = neu.divider
                            val markerColor = neu.textSecondary
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension / 2f - 4.dp.toPx()
                                val center = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(color = ringColor, radius = r, style = Stroke(width = 3.dp.toPx()))
                                // North dot
                                drawCircle(color = markerColor, radius = 3.dp.toPx(), center = Offset(center.x, center.y - r + 8.dp.toPx()))
                                // Qibla arrow
                                val rad = (res.qiblaDegrees - 90.0) * PI / 180.0
                                val tip = Offset(
                                    x = center.x + (r * 0.72f) * cos(rad).toFloat(),
                                    y = center.y + (r * 0.72f) * sin(rad).toFloat()
                                )
                                drawLine(
                                    color = accent,
                                    start = center,
                                    end = tip,
                                    strokeWidth = 4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(color = accentSec, radius = 5.dp.toPx(), center = center)
                                drawCircle(color = accent, radius = 4.dp.toPx(), center = tip)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(isl.qiblaHeadingTitle, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                            Text(
                                text = "${res.qiblaDegrees}° ${res.qiblaCardinal}".localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = neu.accent
                            )
                            Text(isl.qiblaFromNorthLabel, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${isl.qiblaDistanceTitle}: ${res.distanceToKaabaKm} ${isl.qiblaKmUnit}".localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = neu.accentSecondary
                            )
                        }
                    }
                }

                // Prayer schedule grid (3 rows x 2 cards)
                val slots = listOf(
                    isl.prayerFajr to res.fajr,
                    isl.prayerSunrise to res.sunrise,
                    isl.prayerDhuhr to res.dhuhr,
                    isl.prayerAsr to res.asr,
                    isl.prayerMaghrib to res.maghrib,
                    isl.prayerIsha to res.isha
                )
                slots.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (label, time) ->
                            NeuCard(
                                cornerRadius = 18.dp,
                                contentPadding = 14.dp,
                                modifier = Modifier.weight(1f).testTag("prayer_slot_$label")
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = time.localizeDigits(useBanglaDigits),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = neu.textPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                NeuCard(cornerRadius = 18.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.invalidInputError, color = neu.error, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (pickingDate) {
        CalivDatePickerDialog(
            initialDate = state.date,
            onDismiss = { pickingDate = false },
            onConfirm = { picked ->
                viewModel.setDate(picked)
                pickingDate = false
            }
        )
    }
}
