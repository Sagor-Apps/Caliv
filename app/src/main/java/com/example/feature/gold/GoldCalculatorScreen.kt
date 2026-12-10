package com.example.feature.gold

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
import com.example.domain.engine.GoldInputMode
import com.example.domain.engine.GoldPriceUnit
import com.example.domain.engine.GoldPurity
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
fun GoldCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: GoldCalculatorViewModel = hiltViewModel()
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
            title = strings.suite.nav.goldTitle,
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
                items = GoldInputMode.entries,
                selected = state.inputMode,
                labelProvider = { m ->
                    if (m == GoldInputMode.TRADITIONAL) util.goldTabTraditional else util.goldTabGrams
                },
                onSelect = viewModel::selectInputMode,
                tagPrefix = "gold_mode"
            )

            if (state.inputMode == GoldInputMode.TRADITIONAL) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalivDecimalField(util.goldBhori, state.bhoriInput, viewModel::setBhori, Modifier.weight(1f), testTag = "gold_bhori_input")
                    CalivDecimalField(util.goldAna, state.anaInput, viewModel::setAna, Modifier.weight(1f), testTag = "gold_ana_input")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalivDecimalField(util.goldRoti, state.rotiInput, viewModel::setRoti, Modifier.weight(1f), testTag = "gold_roti_input")
                    CalivDecimalField(util.goldPoint, state.pointInput, viewModel::setPoint, Modifier.weight(1f), testTag = "gold_point_input")
                }
            } else {
                CalivDecimalField(
                    label = util.goldGrams,
                    value = state.gramsInput,
                    onValueChange = viewModel::setGrams,
                    suffix = "g",
                    testTag = "gold_grams_input"
                )
            }

            Text(util.goldPurityLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = neu.textSecondary)
            CalivChipRow(
                items = GoldPurity.entries,
                selected = state.purity,
                labelProvider = { it.label },
                onSelect = viewModel::selectPurity
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivDecimalField(
                    label = if (state.priceUnit == GoldPriceUnit.PER_BHORI) util.goldPricePerBhori else util.goldPricePerGram,
                    value = state.priceInput,
                    onValueChange = viewModel::setPrice,
                    placeholder = util.goldPriceManualHint,
                    modifier = Modifier.weight(1f),
                    testTag = "gold_price_input"
                )
            }
            CalivChipRow(
                items = GoldPriceUnit.entries,
                selected = state.priceUnit,
                labelProvider = { if (it == GoldPriceUnit.PER_BHORI) util.goldPricePerBhori else util.goldPricePerGram },
                onSelect = viewModel::selectPriceUnit
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivDecimalField(util.goldMakingPerBhori, state.makingPerBhoriInput, viewModel::setMaking, Modifier.weight(1.2f))
                CalivDecimalField(strings.vatTaxPercent, state.vatPctInput, viewModel::setVatPct, Modifier.weight(0.8f), suffix = "%")
            }

            val res = state.result
            val heroTitle = if (res?.totalEstimatedValueFormatted != null) util.goldEstimatedValue else util.goldGrams
            val heroVal = res?.let { it.totalEstimatedValueFormatted ?: "${it.totalGramsFormatted} g" }
            val bd = res?.breakdown
            val traditionalSummary = bd?.let {
                "${it.bhori} ${util.goldBhori} • ${it.ana} ${util.goldAna} • ${it.roti} ${util.goldRoti} • ${it.point.toPlainString()} ${util.goldPoint}"
            }
            CalivHeroResultCard(
                title = heroTitle,
                value = heroVal,
                subtitle = traditionalSummary,
                emptyPrompt = util.goldPriceManualHint,
                onCopy = { heroVal?.let(onCopy) },
                testTag = "gold_result"
            )

            res?.let { r ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStatCard(util.goldBhori, r.totalBhoriFormatted, Modifier.weight(1f), highlightAccent = true)
                    CalivStatCard(util.goldGrams, "${r.totalGramsFormatted} g", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalivStatCard("${util.goldPureEquivalent} (g)", "${r.pureGramsFormatted} g", Modifier.weight(1f))
                    CalivStatCard("${util.goldPureEquivalent} (${util.goldBhori})", r.pureBhoriFormatted, Modifier.weight(1f))
                }
                if (r.baseGoldValueFormatted != null && r.makingChargeFormatted != null && r.vatAmountFormatted != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivStatCard(util.goldBaseValue, r.baseGoldValueFormatted, Modifier.weight(1f), highlightAccent = true)
                        CalivStatCard(util.goldMakingCharge, r.makingChargeFormatted, Modifier.weight(1f))
                    }
                    CalivStatCard(strings.taxAmount, r.vatAmountFormatted, Modifier.fillMaxWidth())
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
