package com.example.feature.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CompoundFrequency
import com.example.domain.engine.InterestType
import com.example.domain.engine.SalaryBasis
import com.example.ui.components.CalivChipRow
import com.example.ui.components.CalivDecimalField
import com.example.ui.components.CalivHeroResultCard
import com.example.ui.components.CalivStatCard
import com.example.ui.components.CalivStepperCard
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuCard
import com.example.ui.theme.LocalNeuColors

@Composable
internal fun InterestExpandedSection(
    state: FinanceUiState,
    viewModel: FinanceCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.suite.fin
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Simple vs Compound Interest toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeuButton(
                onClick = { viewModel.setInterestType(InterestType.SIMPLE) },
                selected = state.interestType == InterestType.SIMPLE,
                cornerRadius = 15.dp,
                elevation = 3.dp,
                modifier = Modifier.weight(1f).height(48.dp)
            ) { color ->
                Text(
                    text = fin.simpleInterest,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = color
                )
            }
            NeuButton(
                onClick = { viewModel.setInterestType(InterestType.COMPOUND) },
                selected = state.interestType == InterestType.COMPOUND,
                cornerRadius = 15.dp,
                elevation = 3.dp,
                modifier = Modifier.weight(1f).height(48.dp)
            ) { color ->
                Text(
                    text = fin.compoundInterest,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = color
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = strings.principalAmount,
                value = state.compoundPrincipalInput,
                onValueChange = viewModel::setCompoundPrincipal,
                modifier = Modifier.weight(1.3f),
                testTag = "fin_compound_principal_input"
            )
            CalivDecimalField(
                label = strings.interestRate,
                value = state.compoundRateInput,
                onValueChange = viewModel::setCompoundRate,
                suffix = "%",
                modifier = Modifier.weight(0.9f),
                testTag = "fin_compound_rate_input"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivStepperCard(
                label = strings.yearsTenure,
                value = state.compoundYears,
                onDecrement = { viewModel.setCompoundYears(state.compoundYears - 1) },
                onIncrement = { viewModel.setCompoundYears(state.compoundYears + 1) },
                modifier = Modifier.weight(1f)
            )
            CalivStepperCard(
                label = fin.extraMonthsLabel,
                value = state.compoundExtraMonths,
                onDecrement = { viewModel.setCompoundExtraMonths(state.compoundExtraMonths - 1) },
                onIncrement = { viewModel.setCompoundExtraMonths(state.compoundExtraMonths + 1) },
                modifier = Modifier.weight(1f)
            )
        }

        if (state.interestType == InterestType.COMPOUND) {
            NeuCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                Text(
                    text = strings.compoundFrequency,
                    style = MaterialTheme.typography.labelMedium,
                    color = neu.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompoundFrequency.entries.forEach { freq ->
                        val freqLabel = when (freq) {
                            CompoundFrequency.MONTHLY -> strings.freqMonthly
                            CompoundFrequency.QUARTERLY -> strings.freqQuarterly
                            CompoundFrequency.HALF_YEARLY -> strings.freqHalfYearly
                            CompoundFrequency.YEARLY -> strings.freqYearly
                        }
                        NeuButton(
                            onClick = { viewModel.setCompoundFrequency(freq) },
                            selected = state.compoundFrequency == freq,
                            cornerRadius = 14.dp,
                            elevation = 2.dp,
                            modifier = Modifier.height(48.dp)
                        ) { color ->
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = color,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        CalivHeroResultCard(
            title = strings.maturityAmount,
            value = state.interestResult?.maturityAmount,
            emptyPrompt = strings.financeEmptyPrompt,
            onCopy = { state.interestResult?.let { onCopy(it.maturityAmount) } },
            testTag = "fin_compound_result"
        )

        state.interestResult?.let { cr ->
            PrincipalInterestSplitCard(
                principalLabel = strings.principalShare,
                principalValue = cr.totalPrincipal,
                interestLabel = strings.totalInterest,
                interestValue = cr.totalInterest,
                principalRatio = cr.principalRatio,
                useBanglaDigits = useBanglaDigits
            )
            CalivStatCard(
                label = fin.effectiveAnnualRate,
                value = "${cr.effectiveAnnualPct}%",
                highlightAccent = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun VatTaxSection(
    state: FinanceUiState,
    viewModel: FinanceCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.suite.fin

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeuButton(
                onClick = { viewModel.setVatInclusive(false) },
                selected = !state.vatInclusive,
                cornerRadius = 15.dp,
                elevation = 3.dp,
                modifier = Modifier.weight(1f).height(48.dp)
            ) { color ->
                Text(fin.vatExclusive, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
            }
            NeuButton(
                onClick = { viewModel.setVatInclusive(true) },
                selected = state.vatInclusive,
                cornerRadius = 15.dp,
                elevation = 3.dp,
                modifier = Modifier.weight(1f).height(48.dp)
            ) { color ->
                Text(fin.vatInclusive, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = fin.enterAmountLabel,
                value = state.vatAmountInput,
                onValueChange = viewModel::setVatAmount,
                modifier = Modifier.weight(1.3f),
                testTag = "fin_vat_amount_input"
            )
            CalivDecimalField(
                label = strings.vatTaxPercent,
                value = state.vatRateInput,
                onValueChange = viewModel::setVatRate,
                suffix = "%",
                modifier = Modifier.weight(0.9f),
                testTag = "fin_vat_rate_input"
            )
        }

        CalivHeroResultCard(
            title = if (state.vatInclusive) fin.basePriceExclVat else fin.totalInclVat,
            value = state.vatResult?.primaryAmount,
            emptyPrompt = strings.financeEmptyPrompt,
            onCopy = { state.vatResult?.let { onCopy(it.primaryAmount) } },
            testTag = "fin_vat_result"
        )

        state.vatResult?.let { vr ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CalivStatCard(
                    label = strings.taxAmount,
                    value = vr.taxAmount,
                    highlightAccent = true,
                    modifier = Modifier.weight(1f)
                )
                CalivStatCard(
                    label = if (state.vatInclusive) fin.totalInclVat else fin.basePriceExclVat,
                    value = if (state.vatInclusive) vr.grossAmount else vr.baseAmount,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun ProfitLossSection(
    state: FinanceUiState,
    viewModel: FinanceCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.suite.fin

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = fin.costPrice,
                value = state.costPriceInput,
                onValueChange = viewModel::setCostPrice,
                modifier = Modifier.weight(1f),
                testTag = "fin_pl_cost_input"
            )
            CalivDecimalField(
                label = fin.sellingPrice,
                value = state.sellingPriceInput,
                onValueChange = viewModel::setSellingPrice,
                modifier = Modifier.weight(1f),
                testTag = "fin_pl_sell_input"
            )
        }

        val pl = state.profitLossResult
        val heroTitle = when {
            pl == null -> fin.netProfit
            pl.isBreakEven -> fin.breakEven
            pl.isProfit -> fin.netProfit
            else -> fin.netLoss
        }
        CalivHeroResultCard(
            title = heroTitle,
            value = pl?.let { "${it.profitOrLossAmount} (${it.profitOrLossPct}%)" },
            emptyPrompt = strings.financeEmptyPrompt,
            isError = pl != null && !pl.isProfit && !pl.isBreakEven,
            onCopy = { pl?.let { onCopy(it.profitOrLossAmount) } },
            testTag = "fin_pl_result"
        )

        pl?.let {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CalivStatCard(
                    label = fin.profitMarginPct,
                    value = "${it.marginPct}%",
                    highlightAccent = it.isProfit,
                    modifier = Modifier.weight(1f)
                )
                CalivStatCard(
                    label = fin.markupPct,
                    value = "${it.markupPct}%",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun SavingsSection(
    state: FinanceUiState,
    viewModel: FinanceCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.suite.fin
    val useBanglaDigits = LocalUseBanglaDigits.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = fin.initialDeposit,
                value = state.savingsInitialInput,
                onValueChange = viewModel::setSavingsInitial,
                modifier = Modifier.weight(1f),
                testTag = "fin_sav_initial_input"
            )
            CalivDecimalField(
                label = fin.monthlyContribution,
                value = state.savingsMonthlyInput,
                onValueChange = viewModel::setSavingsMonthly,
                modifier = Modifier.weight(1f),
                testTag = "fin_sav_monthly_input"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = strings.interestRate,
                value = state.savingsRateInput,
                onValueChange = viewModel::setSavingsRate,
                suffix = "%",
                modifier = Modifier.weight(1f)
            )
            CalivStepperCard(
                label = strings.yearsTenure,
                value = state.savingsYears,
                onDecrement = { viewModel.setSavingsYears(state.savingsYears - 1) },
                onIncrement = { viewModel.setSavingsYears(state.savingsYears + 1) },
                modifier = Modifier.weight(1.2f)
            )
        }

        CalivHeroResultCard(
            title = fin.futureSavingsValue,
            value = state.savingsResult?.futureValue,
            emptyPrompt = strings.financeEmptyPrompt,
            onCopy = { state.savingsResult?.let { onCopy(it.futureValue) } },
            testTag = "fin_sav_result"
        )

        state.savingsResult?.let { sr ->
            PrincipalInterestSplitCard(
                principalLabel = fin.totalDeposited,
                principalValue = sr.totalDeposited,
                interestLabel = strings.totalInterest,
                interestValue = sr.totalInterest,
                principalRatio = sr.principalRatio,
                useBanglaDigits = useBanglaDigits
            )
        }
    }
}

@Composable
internal fun SalarySection(
    state: FinanceUiState,
    viewModel: FinanceCalculatorViewModel,
    onCopy: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.suite.fin

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CalivChipRow(
            items = SalaryBasis.entries,
            selected = state.salaryBasis,
            labelProvider = { basis ->
                when (basis) {
                    SalaryBasis.MONTHLY -> fin.salaryMonthly
                    SalaryBasis.WEEKLY -> fin.salaryWeekly
                    SalaryBasis.DAILY -> fin.salaryDaily
                    SalaryBasis.HOURLY -> fin.salaryHourly
                }
            },
            onSelect = viewModel::setSalaryBasis
        )

        CalivDecimalField(
            label = fin.enterAmountLabel,
            value = state.salaryAmountInput,
            onValueChange = viewModel::setSalaryAmount,
            testTag = "fin_salary_input"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = fin.workDaysPerWeek,
                value = state.salaryDaysPerWeek,
                onValueChange = viewModel::setSalaryDaysPerWeek,
                modifier = Modifier.weight(1f)
            )
            CalivDecimalField(
                label = fin.workHoursPerDay,
                value = state.salaryHoursPerDay,
                onValueChange = viewModel::setSalaryHoursPerDay,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalivDecimalField(
                label = fin.overtimeHours,
                value = state.salaryOtHours,
                onValueChange = viewModel::setSalaryOtHours,
                modifier = Modifier.weight(1f)
            )
            CalivDecimalField(
                label = fin.overtimeMultiplier,
                value = state.salaryOtMultiplier,
                onValueChange = viewModel::setSalaryOtMultiplier,
                suffix = "×",
                modifier = Modifier.weight(1f)
            )
        }

        CalivHeroResultCard(
            title = fin.totalWithOvertime,
            value = state.salaryResult?.totalWithOvertime,
            emptyPrompt = strings.financeEmptyPrompt,
            onCopy = { state.salaryResult?.let { onCopy(it.totalWithOvertime) } },
            testTag = "fin_salary_result"
        )

        state.salaryResult?.let { sr ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivStatCard(label = fin.salaryYearly, value = sr.yearly, modifier = Modifier.weight(1f))
                CalivStatCard(label = fin.salaryMonthly, value = sr.monthly, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivStatCard(label = fin.salaryWeekly, value = sr.weekly, modifier = Modifier.weight(1f))
                CalivStatCard(label = fin.salaryDaily, value = sr.daily, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivStatCard(label = fin.salaryHourly, value = sr.hourly, modifier = Modifier.weight(1f))
                CalivStatCard(label = fin.overtimePay, value = sr.overtimePay, highlightAccent = true, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun PrincipalInterestSplitCard(
    principalLabel: String,
    principalValue: String,
    interestLabel: String,
    interestValue: String,
    principalRatio: Float,
    useBanglaDigits: Boolean
) {
    val neu = LocalNeuColors.current
    val strings = LocalAppStrings.current
    NeuCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(principalLabel, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                Text(
                    text = principalValue.localizeDigits(useBanglaDigits),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = neu.accentSecondary
                )
            }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                Text(interestLabel, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                Text(
                    text = interestValue.localizeDigits(useBanglaDigits),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = neu.accent
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        val ratio = principalRatio.coerceIn(0.05f, 0.98f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(neu.accent.copy(alpha = 0.28f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(neu.accentSecondary)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val pPct = (principalRatio * 100f).toInt()
            val iPct = (100 - pPct).coerceAtLeast(0)
            Text(
                text = "${strings.principalShare} ($pPct%)".localizeDigits(useBanglaDigits),
                style = MaterialTheme.typography.labelSmall,
                color = neu.accentSecondary
            )
            Text(
                text = "${strings.interestShare} ($iPct%)".localizeDigits(useBanglaDigits),
                style = MaterialTheme.typography.labelSmall,
                color = neu.accent
            )
        }
    }
}
