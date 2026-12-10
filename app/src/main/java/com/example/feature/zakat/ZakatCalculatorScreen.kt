package com.example.feature.zakat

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.FitrahMeasure
import com.example.domain.engine.FitrahSubMode
import com.example.domain.engine.NisabRateUnit
import com.example.domain.engine.NisabStandard
import com.example.domain.engine.UshrMethod
import com.example.domain.engine.ZakatTab
import com.example.ui.components.CalivChipRow
import com.example.ui.components.CalivDecimalField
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
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.theme.LocalNeuColors

@Composable
fun ZakatCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ZakatCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isl = strings.suite.islamic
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
            title = strings.suite.nav.zakatTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.Clear,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = { viewModel.clearAll(); feedback?.tap() }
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
                items = ZakatTab.entries,
                selected = state.activeTab,
                labelProvider = { tab ->
                    when (tab) {
                        ZakatTab.WEALTH -> isl.zakatTabWealth
                        ZakatTab.FITRAH -> isl.zakatTabFitrah
                        ZakatTab.USHR -> isl.zakatTabUshr
                    }
                },
                onSelect = viewModel::selectTab,
                tagPrefix = "zakat_tab"
            )

            when (state.activeTab) {
                ZakatTab.WEALTH -> {
                    val res = state.wealthResult
                    val heroSubtitle = when (res?.isEligible) {
                        true -> "${isl.zakatEligibleBadge} • ${isl.zakatNisabThreshold}: ${res.nisabThresholdFormatted}"
                        false -> "${isl.zakatBelowNisabBadge} • ${isl.zakatNisabThreshold}: ${res.nisabThresholdFormatted}"
                        null -> if (res != null && res.hasNetPositive) isl.zakatEnterNisabPrompt else null
                    }
                    CalivHeroResultCard(
                        title = if (res?.isEligible == null && res?.hasNetPositive == true) {
                            isl.zakatEstimatedRefLabel
                        } else {
                            isl.zakatPayableLabel
                        },
                        value = res?.zakatPayableFormatted,
                        subtitle = heroSubtitle,
                        emptyPrompt = isl.zakatEmptyPrompt,
                        onCopy = { res?.let { onCopy(it.zakatPayableFormatted) } },
                        testTag = "zakat_wealth_result"
                    )

                    if (res != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CalivStatCard(isl.zakatNetWealth, res.netWealthFormatted, Modifier.weight(1f), highlightAccent = true)
                            CalivStatCard(isl.zakatDebtsDue, res.totalDebtsFormatted, Modifier.weight(1f))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivDecimalField(isl.zakatCashSavings, state.cashInput, viewModel::setCash, Modifier.weight(1f), testTag = "zakat_cash_input")
                        CalivDecimalField(isl.zakatGoldValue, state.goldInput, viewModel::setGold, Modifier.weight(1f), testTag = "zakat_gold_input")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivDecimalField(isl.zakatSilverValue, state.silverInput, viewModel::setSilver, Modifier.weight(1f))
                        CalivDecimalField(isl.zakatBusinessStock, state.businessInput, viewModel::setBusiness, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalivDecimalField(isl.zakatInvestments, state.investmentsInput, viewModel::setInvestments, Modifier.weight(1f))
                        CalivDecimalField(isl.zakatDebtsDue, state.debtsInput, viewModel::setDebts, Modifier.weight(1f), testTag = "zakat_debts_input")
                    }

                    Text(isl.zakatNisabStandard, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = neu.textSecondary)
                    CalivChipRow(
                        items = NisabStandard.entries,
                        selected = state.nisabStandard,
                        labelProvider = { std ->
                            when (std) {
                                NisabStandard.SILVER -> isl.zakatNisabSilver
                                NisabStandard.GOLD -> isl.zakatNisabGold
                                NisabStandard.CUSTOM -> isl.zakatNisabCustom
                            }
                        },
                        onSelect = viewModel::selectNisabStandard,
                        tagPrefix = "zakat_nisab_std"
                    )

                    if (state.nisabStandard != NisabStandard.CUSTOM) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NisabRateUnit.entries.forEach { u ->
                                NeuButton(
                                    onClick = { viewModel.selectNisabRateUnit(u) },
                                    selected = state.nisabRateUnit == u,
                                    cornerRadius = 15.dp,
                                    elevation = 2.dp,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { color ->
                                    Text(
                                        text = if (u == NisabRateUnit.PER_BHORI) isl.zakatPricePerBhori else isl.zakatPricePerGram,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = color
                                    )
                                }
                            }
                        }
                    }

                    val nisabLabel = when {
                        state.nisabStandard == NisabStandard.CUSTOM -> isl.zakatCustomNisabLabel
                        state.nisabRateUnit == NisabRateUnit.PER_BHORI -> isl.zakatPricePerBhori
                        else -> isl.zakatPricePerGram
                    }
                    CalivDecimalField(
                        label = nisabLabel,
                        value = state.nisabRateInput,
                        onValueChange = viewModel::setNisabRate,
                        showClearWhenFilled = true,
                        testTag = "zakat_nisab_input"
                    )
                }

                ZakatTab.FITRAH -> {
                    val res = state.fitrahResult
                    CalivHeroResultCard(
                        title = isl.fitrahTotalAmount,
                        value = res?.totalAmountFormatted,
                        subtitle = res?.let { "${isl.fitrahTotalFoodKg}: ${it.totalFoodKgFormatted} kg" },
                        emptyPrompt = isl.zakatEmptyPrompt,
                        onCopy = { res?.let { onCopy(it.totalAmountFormatted) } },
                        testTag = "fitrah_result"
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FitrahSubMode.entries.forEach { m ->
                            NeuButton(
                                onClick = { viewModel.selectFitrahSubMode(m) },
                                selected = state.fitrahSubMode == m,
                                cornerRadius = 15.dp,
                                elevation = 2.dp,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("fitrah_sub_$m")
                            ) { color ->
                                Text(
                                    text = if (m == FitrahSubMode.FITRAH) isl.fitrahSubModeFitr else isl.fitrahSubModeFidyah,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = color
                                )
                            }
                        }
                    }

                    if (state.fitrahSubMode == FitrahSubMode.FITRAH) {
                        CalivStepperCard(
                            label = isl.fitrahMembersLabel,
                            value = state.fitrahCount,
                            onDecrement = { viewModel.stepFitrahMembers(-1) },
                            onIncrement = { viewModel.stepFitrahMembers(1) }
                        )
                    } else {
                        CalivDecimalField(
                            label = isl.fitrahMissedDaysLabel,
                            value = state.fidyahDaysInput,
                            onValueChange = viewModel::setFidyahDays,
                            keyboardType = KeyboardType.Number,
                            testTag = "fidyah_days_input"
                        )
                    }

                    CalivChipRow(
                        items = FitrahMeasure.entries,
                        selected = state.fitrahMeasure,
                        labelProvider = { m ->
                            if (m == FitrahMeasure.HALF_SAA) isl.fitrahHalfSaa else isl.fitrahFullSaa
                        },
                        onSelect = viewModel::selectFitrahMeasure
                    )

                    CalivDecimalField(
                        label = isl.fitrahPricePerKg,
                        value = state.fitrahPricePerKgInput,
                        onValueChange = viewModel::setFitrahPricePerKg,
                        testTag = "fitrah_price_input"
                    )

                    res?.let {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CalivStatCard(isl.fitrahPerPerson, it.perUnitAmountFormatted, Modifier.weight(1f), highlightAccent = true)
                            CalivStatCard(isl.fitrahTotalFoodKg, "${it.totalFoodKgFormatted} kg", Modifier.weight(1f))
                        }
                    }
                }

                ZakatTab.USHR -> {
                    val res = state.ushrResult
                    CalivHeroResultCard(
                        title = res?.dueValueFormatted?.let { isl.ushrDueValue } ?: isl.ushrDueQuantity,
                        value = res?.dueValueFormatted ?: res?.dueQuantityFormatted,
                        subtitle = res?.let { "${isl.ushrDueQuantity}: ${it.dueQuantityFormatted} (${it.ratePercentFormatted})" },
                        emptyPrompt = isl.zakatEmptyPrompt,
                        onCopy = { res?.let { onCopy(it.dueValueFormatted ?: it.dueQuantityFormatted) } },
                        testTag = "ushr_result"
                    )

                    CalivChipRow(
                        items = UshrMethod.entries,
                        selected = state.ushrMethod,
                        labelProvider = { m ->
                            when (m) {
                                UshrMethod.RAIN_FED -> isl.ushrRainFed
                                UshrMethod.IRRIGATED -> isl.ushrIrrigated
                                UshrMethod.MIXED -> isl.ushrMixed
                            }
                        },
                        onSelect = viewModel::selectUshrMethod
                    )

                    CalivDecimalField(
                        label = isl.ushrHarvestQty,
                        value = state.ushrHarvestInput,
                        onValueChange = viewModel::setUshrHarvest,
                        testTag = "ushr_qty_input"
                    )
                    CalivDecimalField(
                        label = isl.ushrUnitPriceOptional,
                        value = state.ushrPriceInput,
                        onValueChange = viewModel::setUshrPrice,
                        showClearWhenFilled = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
