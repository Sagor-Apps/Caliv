package com.example.feature.speed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.DistanceUnitOption
import com.example.domain.engine.SpeedSolveTarget
import com.example.domain.engine.SpeedUnitOption
import com.example.ui.components.CalivChipRow
import com.example.ui.components.CalivDecimalField
import com.example.ui.components.CalivHeroResultCard
import com.example.ui.components.CalivStatCard
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.theme.LocalNeuColors

@Composable
fun SpeedCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: SpeedCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val math = strings.suite.math
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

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
            title = strings.suite.nav.speedTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.DeleteSweep,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = {
                        viewModel.clearAll()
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CalivChipRow(
                items = SpeedSolveTarget.entries,
                selected = state.target,
                labelProvider = { t ->
                    when (t) {
                        SpeedSolveTarget.SPEED -> math.solveForSpeed
                        SpeedSolveTarget.DISTANCE -> math.solveForDistance
                        SpeedSolveTarget.TIME -> math.solveForTime
                    }
                },
                onSelect = viewModel::selectTarget,
                tagPrefix = "spd_target"
            )

            // Speed unit selector (used for both speed input or output)
            if (state.target != SpeedSolveTarget.SPEED) {
                CalivDecimalField(
                    label = "${math.speedLabel} (${state.speedUnit.symbol})",
                    value = state.speedInput,
                    onValueChange = viewModel::setSpeedInput,
                    suffix = state.speedUnit.symbol,
                    testTag = "spd_speed_input"
                )
            }
            CalivChipRow(
                items = SpeedUnitOption.entries,
                selected = state.speedUnit,
                labelProvider = { it.symbol },
                onSelect = viewModel::selectSpeedUnit
            )

            if (state.target != SpeedSolveTarget.DISTANCE) {
                CalivDecimalField(
                    label = "${math.distanceLabel} (${state.distanceUnit.symbol})",
                    value = state.distanceInput,
                    onValueChange = viewModel::setDistanceInput,
                    suffix = state.distanceUnit.symbol,
                    testTag = "spd_distance_input"
                )
            }
            CalivChipRow(
                items = DistanceUnitOption.entries,
                selected = state.distanceUnit,
                labelProvider = { it.symbol },
                onSelect = viewModel::selectDistanceUnit
            )

            if (state.target != SpeedSolveTarget.TIME) {
                Text(math.travelTimeLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = neu.textSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalivDecimalField(strings.unitHours, state.hoursInput, viewModel::setHoursInput, Modifier.weight(1f), keyboardType = KeyboardType.Number, testTag = "spd_hours_input")
                    CalivDecimalField(strings.unitMinutes, state.minutesInput, viewModel::setMinutesInput, Modifier.weight(1f), keyboardType = KeyboardType.Number, testTag = "spd_minutes_input")
                    CalivDecimalField(strings.unitSeconds, state.secondsInput, viewModel::setSecondsInput, Modifier.weight(1f), keyboardType = KeyboardType.Number, testTag = "spd_seconds_input")
                }
            }

            val heroTitle = when (state.target) {
                SpeedSolveTarget.SPEED -> math.speedLabel
                SpeedSolveTarget.DISTANCE -> math.distanceLabel
                SpeedSolveTarget.TIME -> math.travelTimeLabel
            }
            val res = state.result
            val heroVal = res?.let {
                if (it.primaryUnitLabel.isNotBlank()) "${it.primaryFormatted} ${it.primaryUnitLabel}" else it.primaryFormatted
            }
            CalivHeroResultCard(
                title = heroTitle,
                value = heroVal,
                emptyPrompt = strings.financeEmptyPrompt,
                onCopy = { heroVal?.let(onCopy) },
                testTag = "spd_result"
            )

            res?.let { r ->
                Text(math.equivalentsLabel, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStatCard("km/h", r.kmhFormatted, Modifier.weight(1f), highlightAccent = true)
                    CalivStatCard("mph", r.mphFormatted, Modifier.weight(1f))
                    CalivStatCard("m/s", r.mpsFormatted, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStatCard("km", r.kmFormatted, Modifier.weight(1f))
                    CalivStatCard("mi", r.milesFormatted, Modifier.weight(1f))
                    CalivStatCard("HH:MM:SS", r.hmsFormatted, Modifier.weight(1.2f))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
