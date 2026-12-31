package com.example.feature.land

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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.LandStandardPreset
import com.example.domain.engine.LandUnit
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
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.theme.LocalNeuColors

@Composable
fun LandCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: LandCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val util = strings.suite.util
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

    val unitLabel: (LandUnit) -> String = { u ->
        when (u) {
            LandUnit.SQ_FT -> util.landSqFt
            LandUnit.DECIMAL -> util.landDecimal
            LandUnit.KATHA -> util.landKatha
            LandUnit.BIGHA -> util.landBigha
            LandUnit.ACRE -> util.landAcre
            LandUnit.HECTARE -> util.landHectare
            LandUnit.SQ_METER -> util.landSqMeter
        }
    }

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
            title = strings.suite.nav.landTitle,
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
            CalivDecimalField(
                label = "${util.landInputArea} (${unitLabel(state.inputUnit)})",
                value = state.areaInput,
                onValueChange = viewModel::setArea,
                testTag = "land_area_input"
            )

            CalivChipRow(
                items = LandUnit.entries,
                selected = state.inputUnit,
                labelProvider = unitLabel,
                onSelect = viewModel::selectInputUnit,
                tagPrefix = "land_unit"
            )

            // Regional Standard Presets + Custom fields
            NeuCard(cornerRadius = 20.dp, contentPadding = 12.dp) {
                Text(
                    text = util.landRegionalStandard,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                CalivChipRow(
                    items = LandStandardPreset.entries,
                    selected = state.standardPreset,
                    labelProvider = { p ->
                        when (p) {
                            LandStandardPreset.DHAKA_GOVT -> util.landStdDhaka
                            LandStandardPreset.BENGAL_33_DEC -> util.landStdBengal33
                            LandStandardPreset.RAJSHAHI_REGION -> util.landStdRajshahi
                            LandStandardPreset.CUSTOM -> util.landStdCustom
                        }
                    },
                    onSelect = viewModel::selectPreset
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivDecimalField(
                        label = util.landSqFtPerKatha,
                        value = state.sqFtPerKatha,
                        onValueChange = viewModel::setCustomSqFtPerKatha,
                        modifier = Modifier.weight(1f),
                        testTag = "land_sqft_katha_input"
                    )
                    CalivDecimalField(
                        label = util.landKathaPerBigha,
                        value = state.kathaPerBigha,
                        onValueChange = viewModel::setCustomKathaPerBigha,
                        modifier = Modifier.weight(1f),
                        testTag = "land_katha_bigha_input"
                    )
                }
            }

            // Optional price per unit
            CalivDecimalField(
                label = "${util.landPriceOptional} (${unitLabel(state.priceUnit)})",
                value = state.priceInput,
                onValueChange = viewModel::setPrice,
                testTag = "land_price_input"
            )
            CalivChipRow(
                items = listOf(LandUnit.DECIMAL, LandUnit.KATHA, LandUnit.BIGHA, LandUnit.SQ_FT, LandUnit.ACRE),
                selected = state.priceUnit,
                labelProvider = unitLabel,
                onSelect = viewModel::selectPriceUnit
            )

            val res = state.result
            val heroTitle = if (res?.totalValueFormatted != null) util.landTotalValue else util.landDecimal
            val heroValue = res?.let { it.totalValueFormatted ?: "${it.decimalFormatted} ${util.landDecimal}" }
            CalivHeroResultCard(
                title = heroTitle,
                value = heroValue,
                emptyPrompt = strings.financeEmptyPrompt,
                onCopy = { heroValue?.let(onCopy) },
                testTag = "land_result"
            )

            res?.let { r ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStatCard(util.landDecimal, r.decimalFormatted, Modifier.weight(1f), highlightAccent = true)
                    CalivStatCard(util.landKatha, r.kathaFormatted, Modifier.weight(1f), highlightAccent = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStatCard(util.landBigha, r.bighaFormatted, Modifier.weight(1f))
                    CalivStatCard(util.landSqFt, r.sqFtFormatted, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStatCard(util.landAcre, r.acreFormatted, Modifier.weight(1f))
                    CalivStatCard(util.landSqMeter, r.sqMeterFormatted, Modifier.weight(1f))
                }
                CalivStatCard(util.landHectare, r.hectareFormatted, Modifier.fillMaxWidth())

                if (r.pricePerDecimalFormatted != null && r.pricePerKathaFormatted != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivStatCard(util.landPricePerDecimal, r.pricePerDecimalFormatted, Modifier.weight(1f), highlightAccent = true)
                        CalivStatCard(util.landPricePerKatha, r.pricePerKathaFormatted, Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
