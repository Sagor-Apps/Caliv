package com.example.feature.finance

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
fun FinanceCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: FinanceCalculatorViewModel = hiltViewModel()
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val neu = LocalNeuColors.current

    val copyValue: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value.localizeDigits(useBanglaDigits)))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.finance,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.DeleteSweep,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = {
                        viewModel.clearActiveTab()
                        feedback?.tap()
                    },
                    tint = neu.textSecondary,
                    modifier = Modifier.testTag("fin_clear_tab")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val fin = strings.suite.fin
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FinanceTabButton(
                    label = strings.tabDiscount,
                    selected = state.activeTab == FinanceTab.DISCOUNT,
                    onClick = { viewModel.selectTab(FinanceTab.DISCOUNT) },
                    modifier = Modifier.testTag("fin_tab_discount")
                )
                FinanceTabButton(
                    label = strings.tabLoanEmi,
                    selected = state.activeTab == FinanceTab.LOAN_EMI,
                    onClick = { viewModel.selectTab(FinanceTab.LOAN_EMI) },
                    modifier = Modifier.testTag("fin_tab_emi")
                )
                FinanceTabButton(
                    label = fin.tabInterest,
                    selected = state.activeTab == FinanceTab.COMPOUND,
                    onClick = { viewModel.selectTab(FinanceTab.COMPOUND) },
                    modifier = Modifier.testTag("fin_tab_compound")
                )
                FinanceTabButton(
                    label = fin.tabVatTax,
                    selected = state.activeTab == FinanceTab.VAT_TAX,
                    onClick = { viewModel.selectTab(FinanceTab.VAT_TAX) },
                    modifier = Modifier.testTag("fin_tab_vat")
                )
                FinanceTabButton(
                    label = fin.tabProfitLoss,
                    selected = state.activeTab == FinanceTab.PROFIT_LOSS,
                    onClick = { viewModel.selectTab(FinanceTab.PROFIT_LOSS) },
                    modifier = Modifier.testTag("fin_tab_profit_loss")
                )
                FinanceTabButton(
                    label = fin.tabSavings,
                    selected = state.activeTab == FinanceTab.SAVINGS,
                    onClick = { viewModel.selectTab(FinanceTab.SAVINGS) },
                    modifier = Modifier.testTag("fin_tab_savings")
                )
                FinanceTabButton(
                    label = fin.tabSalary,
                    selected = state.activeTab == FinanceTab.SALARY,
                    onClick = { viewModel.selectTab(FinanceTab.SALARY) },
                    modifier = Modifier.testTag("fin_tab_salary")
                )
                FinanceTabButton(
                    label = strings.tabTip,
                    selected = state.activeTab == FinanceTab.TIP_SPLIT,
                    onClick = { viewModel.selectTab(FinanceTab.TIP_SPLIT) },
                    modifier = Modifier.testTag("fin_tab_tip")
                )
            }

            when (state.activeTab) {
                FinanceTab.DISCOUNT -> DiscountSection(state, viewModel, copyValue)
                FinanceTab.TIP_SPLIT -> TipSplitSection(state, viewModel, copyValue)
                FinanceTab.LOAN_EMI -> LoanEmiSection(state, viewModel, copyValue)
                FinanceTab.COMPOUND -> InterestExpandedSection(state, viewModel, copyValue)
                FinanceTab.VAT_TAX -> VatTaxSection(state, viewModel, copyValue)
                FinanceTab.PROFIT_LOSS -> ProfitLossSection(state, viewModel, copyValue)
                FinanceTab.SAVINGS -> SavingsSection(state, viewModel, copyValue)
                FinanceTab.SALARY -> SalarySection(state, viewModel, copyValue)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FinanceTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeuButton(
        onClick = onClick,
        selected = selected,
        cornerRadius = 16.dp,
        elevation = 4.dp,
        modifier = modifier.height(48.dp)
    ) { color ->
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
    }
}

@Composable
private fun DiscountSection(
    state: FinanceUiState,
    viewModel: FinanceCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalivDecimalField(
            label = strings.originalPrice,
            value = state.priceInput,
            onValueChange = viewModel::setPrice,
            testTag = "fin_price_input"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = strings.discountPercent,
                value = state.discountPctInput,
                onValueChange = viewModel::setDiscountPct,
                suffix = "%",
                modifier = Modifier.weight(1f),
                testTag = "fin_discount_input"
            )
            CalivDecimalField(
                label = strings.vatTaxPercent,
                value = state.taxPctInput,
                onValueChange = viewModel::setTaxPct,
                suffix = "%",
                modifier = Modifier.weight(1f),
                testTag = "fin_tax_input"
            )
        }
        CalivHeroResultCard(
            title = strings.finalPrice,
            value = state.discountResult?.finalPrice,
            emptyPrompt = strings.financeEmptyPrompt,
            onCopy = { state.discountResult?.let { onCopy(it.finalPrice) } },
            testTag = "fin_discount_result"
        )
        state.discountResult?.let { dr ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CalivStatCard(label = strings.youSave, value = dr.discountSaved, highlightAccent = true, modifier = Modifier.weight(1f))
                CalivStatCard(label = strings.taxAmount, value = dr.taxAmount, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TipSplitSection(
    state: FinanceUiState,
    viewModel: FinanceCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = strings.billAmount,
                value = state.billInput,
                onValueChange = viewModel::setBill,
                modifier = Modifier.weight(1.3f),
                testTag = "fin_bill_input"
            )
            CalivDecimalField(
                label = strings.tipPercent,
                value = state.tipPctInput,
                onValueChange = viewModel::setTipPct,
                suffix = "%",
                modifier = Modifier.weight(0.9f),
                testTag = "fin_tip_input"
            )
        }
        CalivStepperCard(
            label = strings.peopleCount,
            value = state.peopleCount,
            onDecrement = { viewModel.setPeopleCount(state.peopleCount - 1) },
            onIncrement = { viewModel.setPeopleCount(state.peopleCount + 1) }
        )
        CalivHeroResultCard(
            title = strings.perPerson,
            value = state.tipResult?.perPerson,
            emptyPrompt = strings.financeEmptyPrompt,
            onCopy = { state.tipResult?.let { onCopy(it.perPerson) } },
            testTag = "fin_tip_result"
        )
        state.tipResult?.let { tr ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CalivStatCard(label = strings.totalTip, value = tr.totalTip, highlightAccent = true, modifier = Modifier.weight(1f))
                CalivStatCard(label = strings.grandTotal, value = tr.grandTotal, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LoanEmiSection(
    state: FinanceUiState,
    viewModel: FinanceCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalivDecimalField(
            label = strings.loanAmount,
            value = state.loanPrincipalInput,
            onValueChange = viewModel::setLoanPrincipal,
            testTag = "fin_loan_input"
        )
        CalivDecimalField(
            label = strings.interestRate,
            value = state.interestRateInput,
            onValueChange = viewModel::setInterestRate,
            suffix = "%",
            testTag = "fin_rate_input"
        )
        CalivStepperCard(
            label = strings.tenureMonths,
            value = state.tenureMonths,
            onDecrement = { viewModel.setTenureMonths(state.tenureMonths - 6) },
            onIncrement = { viewModel.setTenureMonths(state.tenureMonths + 6) }
        )
        CalivHeroResultCard(
            title = strings.monthlyEmi,
            value = state.emiResult?.monthlyEmi,
            emptyPrompt = strings.financeEmptyPrompt,
            onCopy = { state.emiResult?.let { onCopy(it.monthlyEmi) } },
            testTag = "fin_emi_result"
        )
        state.emiResult?.let { emi ->
            PrincipalInterestSplitCard(
                principalLabel = strings.totalPayment,
                principalValue = emi.totalPayment,
                interestLabel = strings.totalInterest,
                interestValue = emi.totalInterest,
                principalRatio = emi.principalRatio,
                useBanglaDigits = useBanglaDigits
            )
        }
    }
}
