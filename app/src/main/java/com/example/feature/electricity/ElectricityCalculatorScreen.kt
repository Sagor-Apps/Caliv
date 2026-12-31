package com.example.feature.electricity

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.ElectricityBillResult
import com.example.domain.engine.ElectricityEvaluation
import com.example.domain.engine.ElectricityMode
import com.example.domain.engine.PowerUnit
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
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuButtonVariant
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuToggle
import com.example.ui.theme.LocalNeuColors

@Composable
fun ElectricityCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ElectricityCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val util = strings.suite.util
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
            title = strings.suite.nav.electricityTitle,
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CalivChipRow(
                items = ElectricityMode.entries,
                selected = state.mode,
                labelProvider = { m ->
                    if (m == ElectricityMode.APPLIANCE) util.elecTabAppliance else util.elecTabMeter
                },
                onSelect = viewModel::selectMode,
                tagPrefix = "elec_mode"
            )

            if (state.mode == ElectricityMode.APPLIANCE) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivDecimalField(
                        label = util.elecPowerLabel,
                        value = state.powerInput,
                        onValueChange = viewModel::setPower,
                        suffix = if (state.powerUnit == PowerUnit.WATTS) "W" else "kW",
                        modifier = Modifier.weight(1.3f),
                        testTag = "elec_power_input"
                    )
                    CalivDecimalField(
                        label = util.elecQuantityLabel,
                        value = state.quantityInput,
                        onValueChange = viewModel::setQuantity,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                // Unit toggle + quick appliance wattage presets
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PowerUnit.entries.forEach { u ->
                        NeuButton(
                            onClick = { viewModel.selectPowerUnit(u) },
                            selected = state.powerUnit == u,
                            cornerRadius = 14.dp,
                            elevation = 2.dp,
                            modifier = Modifier.height(48.dp)
                        ) { color ->
                            Text(if (u == PowerUnit.WATTS) "W" else "kW", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color, modifier = Modifier.padding(horizontal = 12.dp))
                        }
                    }
                    listOf(15, 75, 150, 1000, 1500).forEach { w ->
                        NeuButton(
                            onClick = { viewModel.applyWattPreset(w) },
                            variant = NeuButtonVariant.SECONDARY,
                            cornerRadius = 14.dp,
                            elevation = 2.dp,
                            modifier = Modifier.height(48.dp)
                        ) { color ->
                            Text("${w}W".localizeDigits(useBanglaDigits), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color, modifier = Modifier.padding(horizontal = 10.dp))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivDecimalField(util.elecHoursPerDay, state.hoursPerDayInput, viewModel::setHoursPerDay, Modifier.weight(1f), testTag = "elec_hours_input")
                    CalivDecimalField(util.elecDaysLabel, state.daysInput, viewModel::setDays, Modifier.weight(1f))
                }
            } else {
                NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(util.elecUseMeterDiff, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = neu.textPrimary)
                        NeuToggle(
                            checked = state.useMeterReadings,
                            onCheckedChange = viewModel::setUseMeterReadings,
                            contentDescription = util.elecUseMeterDiff,
                            modifier = Modifier.testTag("elec_meter_toggle")
                        )
                    }
                }

                if (state.useMeterReadings) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivDecimalField(util.elecPrevReading, state.prevReadingInput, viewModel::setPrevReading, Modifier.weight(1f), testTag = "elec_prev_input")
                        CalivDecimalField(util.elecCurrReading, state.currReadingInput, viewModel::setCurrReading, Modifier.weight(1f), testTag = "elec_curr_input")
                    }
                } else {
                    CalivDecimalField(
                        label = util.elecDirectUnits,
                        value = state.directUnitsInput,
                        onValueChange = viewModel::setDirectUnits,
                        suffix = "kWh",
                        testTag = "elec_units_input"
                    )
                }
            }

            // Shared Tariff fields
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivDecimalField(util.elecRatePerUnit, state.ratePerUnitInput, viewModel::setRatePerUnit, Modifier.weight(1f), testTag = "elec_rate_input")
                CalivDecimalField(util.elecFixedCharge, state.fixedChargeInput, viewModel::setFixedCharge, Modifier.weight(1f))
                CalivDecimalField(strings.vatTaxPercent, state.vatPctInput, viewModel::setVatPct, Modifier.weight(0.85f), suffix = "%")
            }

            if (state.mode == ElectricityMode.APPLIANCE) {
                ElectricityResultCards(
                    result = state.applianceResult,
                    isError = false,
                    errorMsg = "",
                    emptyPrompt = strings.financeEmptyPrompt,
                    onCopy = onCopy
                )
            } else {
                when (val eval = state.meterEvaluation) {
                    null -> ElectricityResultCards(null, false, "", strings.financeEmptyPrompt, onCopy)
                    ElectricityEvaluation.InvalidMeterRangeError -> ElectricityResultCards(null, true, util.elecInvalidMeterRange, util.elecInvalidMeterRange, onCopy)
                    is ElectricityEvaluation.Valid -> ElectricityResultCards(eval.result, false, "", strings.financeEmptyPrompt, onCopy)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ElectricityResultCards(
    result: ElectricityBillResult?,
    isError: Boolean,
    errorMsg: String,
    emptyPrompt: String,
    onCopy: (String) -> Unit
) {
    val util = LocalAppStrings.current.suite.util
    val strings = LocalAppStrings.current
    CalivHeroResultCard(
        title = util.elecEstimatedBill,
        value = result?.totalBillFormatted,
        subtitle = result?.let { "${util.elecTotalUnits}: ${it.totalUnitsKwhFormatted} kWh" },
        emptyPrompt = if (isError) errorMsg else emptyPrompt,
        isError = isError,
        onCopy = { result?.let { onCopy(it.totalBillFormatted) } },
        testTag = "elec_result"
    )
    result?.let { r ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CalivStatCard(util.elecEnergyCost, r.energyCostFormatted, Modifier.weight(1f), highlightAccent = true)
            CalivStatCard(strings.taxAmount, r.vatAmountFormatted, Modifier.weight(1f))
        }
        if (r.dailyKwhFormatted != null && r.monthlyEstKwhFormatted != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivStatCard("kWh / ${util.elecDaysLabel}", r.dailyKwhFormatted, Modifier.weight(1f))
                CalivStatCard(util.elecMonthlyEst, "${r.monthlyEstKwhFormatted} kWh", Modifier.weight(1f))
            }
        }
    }
}
