package com.example.feature.fuel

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.FuelCalcMode
import com.example.domain.engine.FuelDistanceUnit
import com.example.domain.engine.FuelEfficiencyUnit
import com.example.domain.engine.FuelVolumeUnit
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
fun FuelCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: FuelCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val util = strings.suite.util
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
            title = strings.suite.nav.fuelTitle,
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
                items = FuelCalcMode.entries,
                selected = state.mode,
                labelProvider = { m ->
                    if (m == FuelCalcMode.TRIP_COST) util.fuelTabTripCost else util.fuelTabMileage
                },
                onSelect = viewModel::selectMode,
                tagPrefix = "fuel_mode"
            )

            CalivDecimalField(
                label = math.distanceLabel,
                value = state.distanceInput,
                onValueChange = viewModel::setDistance,
                suffix = if (state.distanceUnit == FuelDistanceUnit.KM) "km" else "mi",
                testTag = "fuel_distance_input"
            )
            CalivChipRow(
                items = FuelDistanceUnit.entries,
                selected = state.distanceUnit,
                labelProvider = { if (it == FuelDistanceUnit.KM) "km" else "miles" },
                onSelect = viewModel::selectDistanceUnit
            )

            if (state.mode == FuelCalcMode.TRIP_COST) {
                CalivDecimalField(
                    label = util.fuelEfficiencyLabel,
                    value = state.efficiencyInput,
                    onValueChange = viewModel::setEfficiency,
                    testTag = "fuel_eff_input"
                )
                CalivChipRow(
                    items = FuelEfficiencyUnit.entries,
                    selected = state.efficiencyUnit,
                    labelProvider = { u ->
                        when (u) {
                            FuelEfficiencyUnit.KM_PER_LITER -> "km/L"
                            FuelEfficiencyUnit.LITERS_PER_100KM -> "L/100km"
                            FuelEfficiencyUnit.MPG_US -> "mpg (US)"
                        }
                    },
                    onSelect = viewModel::selectEfficiencyUnit
                )
            } else {
                CalivDecimalField(
                    label = util.fuelUsedLabel,
                    value = state.fuelUsedInput,
                    onValueChange = viewModel::setFuelUsed,
                    suffix = if (state.volumeUnit == FuelVolumeUnit.LITERS) "L" else "gal",
                    testTag = "fuel_used_input"
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivDecimalField(
                    label = "${util.fuelPriceLabel} / ${if (state.volumeUnit == FuelVolumeUnit.LITERS) "L" else "gal"}",
                    value = state.priceInput,
                    onValueChange = viewModel::setPrice,
                    modifier = Modifier.weight(1.3f),
                    testTag = "fuel_price_input"
                )
            }
            CalivChipRow(
                items = FuelVolumeUnit.entries,
                selected = state.volumeUnit,
                labelProvider = { if (it == FuelVolumeUnit.LITERS) "Liter (L)" else "Gallon (US)" },
                onSelect = viewModel::selectVolumeUnit
            )

            if (state.mode == FuelCalcMode.TRIP_COST) {
                val res = state.tripCostResult
                val heroTitle = if (res?.totalCostFormatted != null) util.tripCostLabel else util.fuelNeededLabel
                val heroVal = res?.let { it.totalCostFormatted ?: "${it.fuelNeededLitersFormatted} L" }
                CalivHeroResultCard(
                    title = heroTitle,
                    value = heroVal,
                    emptyPrompt = strings.financeEmptyPrompt,
                    onCopy = { heroVal?.let(onCopy) },
                    testTag = "fuel_result"
                )
                res?.let { r ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivStatCard("${util.fuelNeededLabel} (L)", "${r.fuelNeededLitersFormatted} L", Modifier.weight(1f), highlightAccent = true)
                        CalivStatCard("${util.fuelNeededLabel} (gal)", "${r.fuelNeededGallonsFormatted} gal", Modifier.weight(1f))
                    }
                    if (r.costPerKmFormatted != null && r.costPer100KmFormatted != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CalivStatCard(util.costPerKmLabel, r.costPerKmFormatted, Modifier.weight(1f))
                            CalivStatCard(util.costPer100KmLabel, r.costPer100KmFormatted, Modifier.weight(1f))
                        }
                    }
                }
            } else {
                val res = state.mileageResult
                CalivHeroResultCard(
                    title = util.fuelEfficiencyLabel,
                    value = res?.let { "${it.kmPerLiterFormatted} km/L" },
                    emptyPrompt = strings.financeEmptyPrompt,
                    onCopy = { res?.let { onCopy("${it.kmPerLiterFormatted} km/L") } },
                    testTag = "fuel_mileage_result"
                )
                res?.let { r ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivStatCard("L/100km", r.litersPer100KmFormatted, Modifier.weight(1f), highlightAccent = true)
                        CalivStatCard("mpg (US)", r.mpgUsFormatted, Modifier.weight(1f))
                    }
                    if (r.totalCostFormatted != null && r.costPerKmFormatted != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CalivStatCard(util.tripCostLabel, r.totalCostFormatted, Modifier.weight(1f))
                            CalivStatCard(util.costPerKmLabel, r.costPerKmFormatted, Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
