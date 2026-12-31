package com.example.feature.finance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.CompoundFrequency
import com.example.domain.engine.DiscountResult
import com.example.domain.engine.FinanceCalculatorEngine
import com.example.domain.engine.FinanceExtendedEngine
import com.example.domain.engine.InterestCalculationResult
import com.example.domain.engine.InterestType
import com.example.domain.engine.LoanEmiResult
import com.example.domain.engine.ProfitLossResult
import com.example.domain.engine.SalaryBasis
import com.example.domain.engine.SalaryResult
import com.example.domain.engine.SavingsResult
import com.example.domain.engine.TipSplitResult
import com.example.domain.engine.VatTaxResult
import com.example.domain.model.CalculatorType
import com.example.domain.util.DigitFormatter
import com.example.ui.navigation.HistoryReuseBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FinanceTab {
    LOAN_EMI,
    COMPOUND,
    DISCOUNT,
    VAT_TAX,
    PROFIT_LOSS,
    SAVINGS,
    SALARY,
    TIP_SPLIT
}

data class FinanceUiState(
    val activeTab: FinanceTab = FinanceTab.DISCOUNT,
    // Discount
    val priceInput: String = "",
    val discountPctInput: String = "",
    val taxPctInput: String = "",
    val discountResult: DiscountResult? = null,
    // Tip & Split
    val billInput: String = "",
    val tipPctInput: String = "",
    val peopleCount: Int = 1,
    val tipResult: TipSplitResult? = null,
    // Loan EMI
    val loanPrincipalInput: String = "",
    val interestRateInput: String = "",
    val tenureMonths: Int = 12,
    val emiResult: LoanEmiResult? = null,
    // Interest (Simple & Compound)
    val interestType: InterestType = InterestType.COMPOUND,
    val compoundPrincipalInput: String = "",
    val compoundRateInput: String = "",
    val compoundYears: Int = 5,
    val compoundExtraMonths: Int = 0,
    val compoundFrequency: CompoundFrequency = CompoundFrequency.MONTHLY,
    val interestResult: InterestCalculationResult? = null,
    // VAT / Tax
    val vatAmountInput: String = "",
    val vatRateInput: String = "",
    val vatInclusive: Boolean = false,
    val vatResult: VatTaxResult? = null,
    // Profit & Loss
    val costPriceInput: String = "",
    val sellingPriceInput: String = "",
    val profitLossResult: ProfitLossResult? = null,
    // Savings
    val savingsInitialInput: String = "",
    val savingsMonthlyInput: String = "",
    val savingsRateInput: String = "",
    val savingsYears: Int = 5,
    val savingsResult: SavingsResult? = null,
    // Salary
    val salaryAmountInput: String = "",
    val salaryBasis: SalaryBasis = SalaryBasis.MONTHLY,
    val salaryDaysPerWeek: String = "5",
    val salaryHoursPerDay: String = "8",
    val salaryOtHours: String = "",
    val salaryOtMultiplier: String = "1.5",
    val salaryResult: SalaryResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class FinanceCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: FinanceCalculatorEngine,
    private val extendedEngine: FinanceExtendedEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 2
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<FinanceUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value)
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                precision = settings.decimalPrecision.coerceIn(2, 4)
                recompute(_state.value)
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.FINANCE) {
                    historyReuseBus.consume(CalculatorType.FINANCE)?.let { consumed ->
                        restoreFromHistory(consumed.expression)
                    }
                }
            }
        }
        viewModelScope.launch {
            autoSaveTrigger
                .drop(1)
                .debounce(1200L)
                .collectLatest {
                    recordCurrentToHistory()
                }
        }
    }

    private fun restoreFromHistory(expr: String) {
        val nums = Regex("""\d+(?:\.\d+)?""").findAll(expr).map { it.value }.toList()
        when {
            expr.startsWith("Comp:") || expr.startsWith("Simp:") -> {
                if (nums.size >= 3) {
                    val iType = if (expr.startsWith("Simp:")) InterestType.SIMPLE else InterestType.COMPOUND
                    recompute(
                        _state.value.copy(
                            activeTab = FinanceTab.COMPOUND,
                            interestType = iType,
                            compoundPrincipalInput = nums[0],
                            compoundRateInput = nums[1],
                            compoundYears = nums[2].toDoubleOrNull()?.toInt()?.coerceIn(0, 50) ?: 5,
                            compoundExtraMonths = nums.getOrNull(3)?.toDoubleOrNull()?.toInt()?.coerceIn(0, 11) ?: 0
                        )
                    )
                }
            }
            expr.startsWith("EMI:") -> {
                if (nums.size >= 3) {
                    recompute(
                        _state.value.copy(
                            activeTab = FinanceTab.LOAN_EMI,
                            loanPrincipalInput = nums[0],
                            interestRateInput = nums[1],
                            tenureMonths = nums[2].toDoubleOrNull()?.toInt()?.coerceIn(1, 360) ?: 12
                        )
                    )
                }
            }
            expr.startsWith("Tip:") -> {
                if (nums.size >= 3) {
                    recompute(
                        _state.value.copy(
                            activeTab = FinanceTab.TIP_SPLIT,
                            billInput = nums[0],
                            tipPctInput = nums[1],
                            peopleCount = nums[2].toDoubleOrNull()?.toInt()?.coerceIn(1, 50) ?: 1
                        )
                    )
                }
            }
            expr.startsWith("VAT:") -> {
                if (nums.size >= 2) {
                    recompute(
                        _state.value.copy(
                            activeTab = FinanceTab.VAT_TAX,
                            vatAmountInput = nums[0],
                            vatRateInput = nums[1],
                            vatInclusive = expr.contains("Incl", ignoreCase = true)
                        )
                    )
                }
            }
            expr.startsWith("PL:") -> {
                if (nums.size >= 2) {
                    recompute(
                        _state.value.copy(
                            activeTab = FinanceTab.PROFIT_LOSS,
                            costPriceInput = nums[0],
                            sellingPriceInput = nums[1]
                        )
                    )
                }
            }
            expr.startsWith("Sav:") -> {
                if (nums.size >= 4) {
                    recompute(
                        _state.value.copy(
                            activeTab = FinanceTab.SAVINGS,
                            savingsInitialInput = nums[0],
                            savingsMonthlyInput = nums[1],
                            savingsRateInput = nums[2],
                            savingsYears = nums[3].toDoubleOrNull()?.toInt()?.coerceIn(1, 50) ?: 5
                        )
                    )
                }
            }
            expr.startsWith("Sal:") -> {
                if (nums.isNotEmpty()) {
                    val basis = SalaryBasis.entries.find { expr.contains(it.name, ignoreCase = true) }
                        ?: SalaryBasis.MONTHLY
                    recompute(
                        _state.value.copy(
                            activeTab = FinanceTab.SALARY,
                            salaryAmountInput = nums[0],
                            salaryBasis = basis,
                            salaryOtHours = nums.getOrNull(1) ?: ""
                        )
                    )
                }
            }
            else -> {
                if (nums.size >= 3) {
                    recompute(
                        _state.value.copy(
                            activeTab = FinanceTab.DISCOUNT,
                            priceInput = nums[0],
                            discountPctInput = nums[1],
                            taxPctInput = nums[2]
                        )
                    )
                }
            }
        }
    }

    fun selectTab(tab: FinanceTab) {
        recompute(_state.value.copy(activeTab = tab))
    }

    fun clearActiveTab() {
        val cur = _state.value
        val cleared = when (cur.activeTab) {
            FinanceTab.DISCOUNT -> cur.copy(priceInput = "", discountPctInput = "", taxPctInput = "")
            FinanceTab.TIP_SPLIT -> cur.copy(billInput = "", tipPctInput = "", peopleCount = 1)
            FinanceTab.LOAN_EMI -> cur.copy(loanPrincipalInput = "", interestRateInput = "", tenureMonths = 12)
            FinanceTab.COMPOUND -> cur.copy(
                compoundPrincipalInput = "",
                compoundRateInput = "",
                compoundYears = 5,
                compoundExtraMonths = 0
            )
            FinanceTab.VAT_TAX -> cur.copy(vatAmountInput = "", vatRateInput = "")
            FinanceTab.PROFIT_LOSS -> cur.copy(costPriceInput = "", sellingPriceInput = "")
            FinanceTab.SAVINGS -> cur.copy(savingsInitialInput = "", savingsMonthlyInput = "", savingsRateInput = "", savingsYears = 5)
            FinanceTab.SALARY -> cur.copy(salaryAmountInput = "", salaryOtHours = "")
        }
        recompute(cleared, userEdited = false)
    }

    // Discount
    fun setPrice(raw: String) {
        val clean = sanitizeDecimal(raw)
        recompute(_state.value.copy(priceInput = clean), userEdited = clean.isNotBlank())
    }

    fun setDiscountPct(raw: String) {
        val cur = _state.value
        recompute(cur.copy(discountPctInput = sanitizeDecimal(raw, maxLen = 6)), userEdited = cur.priceInput.isNotBlank())
    }

    fun setTaxPct(raw: String) {
        val cur = _state.value
        recompute(cur.copy(taxPctInput = sanitizeDecimal(raw, maxLen = 6)), userEdited = cur.priceInput.isNotBlank())
    }

    // Tip
    fun setBill(raw: String) {
        val clean = sanitizeDecimal(raw)
        recompute(_state.value.copy(billInput = clean), userEdited = clean.isNotBlank())
    }

    fun setTipPct(raw: String) {
        val cur = _state.value
        recompute(cur.copy(tipPctInput = sanitizeDecimal(raw, maxLen = 6)), userEdited = cur.billInput.isNotBlank())
    }

    fun setPeopleCount(count: Int) {
        val cur = _state.value
        recompute(cur.copy(peopleCount = count.coerceIn(1, 50)), userEdited = cur.billInput.isNotBlank())
    }

    // Loan EMI
    fun setLoanPrincipal(raw: String) {
        val clean = sanitizeDecimal(raw)
        recompute(_state.value.copy(loanPrincipalInput = clean), userEdited = clean.isNotBlank())
    }

    fun setInterestRate(raw: String) {
        val cur = _state.value
        recompute(cur.copy(interestRateInput = sanitizeDecimal(raw, maxLen = 6)), userEdited = cur.loanPrincipalInput.isNotBlank())
    }

    fun setTenureMonths(months: Int) {
        val cur = _state.value
        recompute(cur.copy(tenureMonths = months.coerceIn(1, 360)), userEdited = cur.loanPrincipalInput.isNotBlank())
    }

    // Interest (Simple & Compound)
    fun setInterestType(type: InterestType) {
        val cur = _state.value
        recompute(cur.copy(interestType = type), userEdited = cur.compoundPrincipalInput.isNotBlank())
    }

    fun setCompoundPrincipal(raw: String) {
        val clean = sanitizeDecimal(raw)
        recompute(_state.value.copy(compoundPrincipalInput = clean), userEdited = clean.isNotBlank())
    }

    fun setCompoundRate(raw: String) {
        val cur = _state.value
        recompute(cur.copy(compoundRateInput = sanitizeDecimal(raw, maxLen = 6)), userEdited = cur.compoundPrincipalInput.isNotBlank())
    }

    fun setCompoundYears(years: Int) {
        val cur = _state.value
        val clamped = years.coerceIn(0, 50)
        val extra = if (clamped == 0 && cur.compoundExtraMonths == 0) 1 else cur.compoundExtraMonths
        recompute(cur.copy(compoundYears = clamped, compoundExtraMonths = extra), userEdited = cur.compoundPrincipalInput.isNotBlank())
    }

    fun setCompoundExtraMonths(months: Int) {
        val cur = _state.value
        val clamped = months.coerceIn(0, 11)
        val y = if (clamped == 0 && cur.compoundYears == 0) 1 else cur.compoundYears
        recompute(cur.copy(compoundYears = y, compoundExtraMonths = clamped), userEdited = cur.compoundPrincipalInput.isNotBlank())
    }

    fun setCompoundFrequency(frequency: CompoundFrequency) {
        val cur = _state.value
        recompute(cur.copy(compoundFrequency = frequency), userEdited = cur.compoundPrincipalInput.isNotBlank())
    }

    // VAT / Tax
    fun setVatAmount(raw: String) {
        val clean = sanitizeDecimal(raw)
        recompute(_state.value.copy(vatAmountInput = clean), userEdited = clean.isNotBlank())
    }

    fun setVatRate(raw: String) {
        val cur = _state.value
        recompute(cur.copy(vatRateInput = sanitizeDecimal(raw, maxLen = 6)), userEdited = cur.vatAmountInput.isNotBlank())
    }

    fun setVatInclusive(inclusive: Boolean) {
        val cur = _state.value
        recompute(cur.copy(vatInclusive = inclusive), userEdited = cur.vatAmountInput.isNotBlank())
    }

    // Profit & Loss
    fun setCostPrice(raw: String) {
        val clean = sanitizeDecimal(raw)
        val cur = _state.value
        recompute(cur.copy(costPriceInput = clean), userEdited = clean.isNotBlank() && cur.sellingPriceInput.isNotBlank())
    }

    fun setSellingPrice(raw: String) {
        val clean = sanitizeDecimal(raw)
        val cur = _state.value
        recompute(cur.copy(sellingPriceInput = clean), userEdited = cur.costPriceInput.isNotBlank() && clean.isNotBlank())
    }

    // Savings
    fun setSavingsInitial(raw: String) {
        val clean = sanitizeDecimal(raw)
        val cur = _state.value
        recompute(cur.copy(savingsInitialInput = clean), userEdited = clean.isNotBlank() || cur.savingsMonthlyInput.isNotBlank())
    }

    fun setSavingsMonthly(raw: String) {
        val clean = sanitizeDecimal(raw)
        val cur = _state.value
        recompute(cur.copy(savingsMonthlyInput = clean), userEdited = cur.savingsInitialInput.isNotBlank() || clean.isNotBlank())
    }

    fun setSavingsRate(raw: String) {
        val cur = _state.value
        recompute(
            cur.copy(savingsRateInput = sanitizeDecimal(raw, maxLen = 6)),
            userEdited = cur.savingsInitialInput.isNotBlank() || cur.savingsMonthlyInput.isNotBlank()
        )
    }

    fun setSavingsYears(years: Int) {
        val cur = _state.value
        recompute(
            cur.copy(savingsYears = years.coerceIn(1, 50)),
            userEdited = cur.savingsInitialInput.isNotBlank() || cur.savingsMonthlyInput.isNotBlank()
        )
    }

    // Salary
    fun setSalaryAmount(raw: String) {
        val clean = sanitizeDecimal(raw)
        recompute(_state.value.copy(salaryAmountInput = clean), userEdited = clean.isNotBlank())
    }

    fun setSalaryBasis(basis: SalaryBasis) {
        val cur = _state.value
        recompute(cur.copy(salaryBasis = basis), userEdited = cur.salaryAmountInput.isNotBlank())
    }

    fun setSalaryDaysPerWeek(raw: String) {
        val cur = _state.value
        recompute(cur.copy(salaryDaysPerWeek = sanitizeDecimal(raw, maxLen = 4)), userEdited = cur.salaryAmountInput.isNotBlank())
    }

    fun setSalaryHoursPerDay(raw: String) {
        val cur = _state.value
        recompute(cur.copy(salaryHoursPerDay = sanitizeDecimal(raw, maxLen = 4)), userEdited = cur.salaryAmountInput.isNotBlank())
    }

    fun setSalaryOtHours(raw: String) {
        val cur = _state.value
        recompute(cur.copy(salaryOtHours = sanitizeDecimal(raw, maxLen = 6)), userEdited = cur.salaryAmountInput.isNotBlank())
    }

    fun setSalaryOtMultiplier(raw: String) {
        val cur = _state.value
        recompute(cur.copy(salaryOtMultiplier = sanitizeDecimal(raw, maxLen = 4)), userEdited = cur.salaryAmountInput.isNotBlank())
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.FINANCE,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.FINANCE,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        return when (cur.activeTab) {
            FinanceTab.DISCOUNT -> {
                val dr = cur.discountResult ?: return null
                val p = cur.priceInput
                val d = cur.discountPctInput.ifEmpty { "0" }
                val t = cur.taxPctInput.ifEmpty { "0" }
                "Disc: $p - ${d}% + ${t}% VAT" to dr.finalPrice
            }
            FinanceTab.TIP_SPLIT -> {
                val tr = cur.tipResult ?: return null
                val b = cur.billInput
                val t = cur.tipPctInput.ifEmpty { "0" }
                "Tip: $b + ${t}% ÷ ${cur.peopleCount}" to "${tr.perPerson} / person"
            }
            FinanceTab.LOAN_EMI -> {
                val er = cur.emiResult ?: return null
                val p = cur.loanPrincipalInput
                val r = cur.interestRateInput.ifEmpty { "0" }
                "EMI: $p @ ${r}% × ${cur.tenureMonths}m" to "${er.monthlyEmi} / mo"
            }
            FinanceTab.COMPOUND -> {
                val cr = cur.interestResult ?: return null
                val p = cur.compoundPrincipalInput
                val r = cur.compoundRateInput.ifEmpty { "0" }
                val prefix = if (cur.interestType == InterestType.SIMPLE) "Simp:" else "Comp:"
                "$prefix $p @ ${r}% × ${cur.compoundYears}y ${cur.compoundExtraMonths}m" to cr.maturityAmount
            }
            FinanceTab.VAT_TAX -> {
                val vr = cur.vatResult ?: return null
                val modeStr = if (cur.vatInclusive) "Incl" else "Excl"
                val r = cur.vatRateInput.ifEmpty { "0" }
                "VAT: ${cur.vatAmountInput} @ ${r}% ($modeStr)" to vr.primaryAmount
            }
            FinanceTab.PROFIT_LOSS -> {
                val pl = cur.profitLossResult ?: return null
                val tag = if (pl.isProfit) "+" else if (pl.isBreakEven) "" else "-"
                "PL: ${cur.costPriceInput} → ${cur.sellingPriceInput}" to "$tag${pl.profitOrLossAmount} (${pl.profitOrLossPct}%)"
            }
            FinanceTab.SAVINGS -> {
                val sr = cur.savingsResult ?: return null
                val init = cur.savingsInitialInput.ifEmpty { "0" }
                val mon = cur.savingsMonthlyInput.ifEmpty { "0" }
                val r = cur.savingsRateInput.ifEmpty { "0" }
                "Sav: $init + $mon/mo @ ${r}% × ${cur.savingsYears}y" to sr.futureValue
            }
            FinanceTab.SALARY -> {
                val sr = cur.salaryResult ?: return null
                val ot = cur.salaryOtHours.ifEmpty { "0" }
                "Sal: ${cur.salaryAmountInput} (${cur.salaryBasis.name}) + ${ot}h OT" to sr.totalWithOvertime
            }
        }
    }

    private fun sanitizeDecimal(raw: String, maxLen: Int = 14): String {
        val normalized = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for (ch in normalized) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= maxLen) break
            }
        }
    }

    private fun recompute(base: FinanceUiState, userEdited: Boolean = false) {
        val discRes = if (base.priceInput.isNotBlank() && base.priceInput != ".") {
            engine.calculateDiscount(base.priceInput, base.discountPctInput, base.taxPctInput, precision)
        } else null

        val tipRes = if (base.billInput.isNotBlank() && base.billInput != ".") {
            engine.calculateTipSplit(base.billInput, base.tipPctInput, base.peopleCount, precision)
        } else null

        val emiRes = if (base.loanPrincipalInput.isNotBlank() && base.loanPrincipalInput != ".") {
            engine.calculateLoanEmi(base.loanPrincipalInput, base.interestRateInput, base.tenureMonths, precision)
        } else null

        val intRes = if (base.compoundPrincipalInput.isNotBlank() && base.compoundPrincipalInput != ".") {
            extendedEngine.calculateInterest(
                rawPrincipal = base.compoundPrincipalInput,
                rawAnnualRatePct = base.compoundRateInput,
                years = base.compoundYears,
                extraMonths = base.compoundExtraMonths,
                interestType = base.interestType,
                frequency = base.compoundFrequency,
                precision = precision
            )
        } else null

        val vatRes = extendedEngine.calculateVatTax(
            rawAmount = base.vatAmountInput,
            rawTaxRatePct = base.vatRateInput,
            isInclusive = base.vatInclusive,
            precision = precision
        )

        val plRes = extendedEngine.calculateProfitLoss(
            rawCostPrice = base.costPriceInput,
            rawSellingPrice = base.sellingPriceInput,
            precision = precision
        )

        val savRes = extendedEngine.calculateSavings(
            rawInitialDeposit = base.savingsInitialInput,
            rawMonthlyContribution = base.savingsMonthlyInput,
            rawAnnualRatePct = base.savingsRateInput,
            years = base.savingsYears,
            extraMonths = 0,
            precision = precision
        )

        val salRes = extendedEngine.calculateSalary(
            rawAmount = base.salaryAmountInput,
            basis = base.salaryBasis,
            rawDaysPerWeek = base.salaryDaysPerWeek,
            rawHoursPerDay = base.salaryHoursPerDay,
            rawOvertimeHours = base.salaryOtHours,
            rawOvertimeMultiplier = base.salaryOtMultiplier,
            precision = precision
        )

        val next = base.copy(
            discountResult = discRes,
            tipResult = tipRes,
            emiResult = emiRes,
            interestResult = intRes,
            vatResult = vatRes,
            profitLossResult = plRes,
            savingsResult = savRes,
            salaryResult = salRes
        )
        _state.value = next
        if (userEdited) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
        persistState(next)
    }

    private fun persistState(s: FinanceUiState) {
        savedStateHandle[KEY_TAB] = s.activeTab.name
        savedStateHandle[KEY_PRICE] = s.priceInput
        savedStateHandle[KEY_DISC] = s.discountPctInput
        savedStateHandle[KEY_TAX] = s.taxPctInput
        savedStateHandle[KEY_BILL] = s.billInput
        savedStateHandle[KEY_TIP] = s.tipPctInput
        savedStateHandle[KEY_PEOPLE] = s.peopleCount
        savedStateHandle[KEY_LOAN] = s.loanPrincipalInput
        savedStateHandle[KEY_RATE] = s.interestRateInput
        savedStateHandle[KEY_MONTHS] = s.tenureMonths
        savedStateHandle[KEY_INT_TYPE] = s.interestType.name
        savedStateHandle[KEY_COMP_P] = s.compoundPrincipalInput
        savedStateHandle[KEY_COMP_R] = s.compoundRateInput
        savedStateHandle[KEY_COMP_Y] = s.compoundYears
        savedStateHandle[KEY_COMP_EM] = s.compoundExtraMonths
        savedStateHandle[KEY_COMP_F] = s.compoundFrequency.name
        savedStateHandle[KEY_VAT_AMT] = s.vatAmountInput
        savedStateHandle[KEY_VAT_RATE] = s.vatRateInput
        savedStateHandle[KEY_VAT_INC] = s.vatInclusive
        savedStateHandle[KEY_PL_CP] = s.costPriceInput
        savedStateHandle[KEY_PL_SP] = s.sellingPriceInput
        savedStateHandle[KEY_SAV_INIT] = s.savingsInitialInput
        savedStateHandle[KEY_SAV_MO] = s.savingsMonthlyInput
        savedStateHandle[KEY_SAV_RATE] = s.savingsRateInput
        savedStateHandle[KEY_SAV_YRS] = s.savingsYears
        savedStateHandle[KEY_SAL_AMT] = s.salaryAmountInput
        savedStateHandle[KEY_SAL_BASIS] = s.salaryBasis.name
        savedStateHandle[KEY_SAL_OT] = s.salaryOtHours
    }

    private fun restoreState(): FinanceUiState {
        val tab = savedStateHandle.get<String>(KEY_TAB)?.let { n -> FinanceTab.entries.find { it.name == n } }
            ?: FinanceTab.DISCOUNT
        val intType = savedStateHandle.get<String>(KEY_INT_TYPE)?.let { n -> InterestType.entries.find { it.name == n } }
            ?: InterestType.COMPOUND
        val freq = savedStateHandle.get<String>(KEY_COMP_F)?.let { n -> CompoundFrequency.entries.find { it.name == n } }
            ?: CompoundFrequency.MONTHLY
        val basis = savedStateHandle.get<String>(KEY_SAL_BASIS)?.let { n -> SalaryBasis.entries.find { it.name == n } }
            ?: SalaryBasis.MONTHLY
        return FinanceUiState(
            activeTab = tab,
            priceInput = savedStateHandle.get<String>(KEY_PRICE) ?: "",
            discountPctInput = savedStateHandle.get<String>(KEY_DISC) ?: "",
            taxPctInput = savedStateHandle.get<String>(KEY_TAX) ?: "",
            billInput = savedStateHandle.get<String>(KEY_BILL) ?: "",
            tipPctInput = savedStateHandle.get<String>(KEY_TIP) ?: "",
            peopleCount = savedStateHandle.get<Int>(KEY_PEOPLE) ?: 1,
            loanPrincipalInput = savedStateHandle.get<String>(KEY_LOAN) ?: "",
            interestRateInput = savedStateHandle.get<String>(KEY_RATE) ?: "",
            tenureMonths = savedStateHandle.get<Int>(KEY_MONTHS) ?: 12,
            interestType = intType,
            compoundPrincipalInput = savedStateHandle.get<String>(KEY_COMP_P) ?: "",
            compoundRateInput = savedStateHandle.get<String>(KEY_COMP_R) ?: "",
            compoundYears = savedStateHandle.get<Int>(KEY_COMP_Y) ?: 5,
            compoundExtraMonths = savedStateHandle.get<Int>(KEY_COMP_EM) ?: 0,
            compoundFrequency = freq,
            vatAmountInput = savedStateHandle.get<String>(KEY_VAT_AMT) ?: "",
            vatRateInput = savedStateHandle.get<String>(KEY_VAT_RATE) ?: "",
            vatInclusive = savedStateHandle.get<Boolean>(KEY_VAT_INC) ?: false,
            costPriceInput = savedStateHandle.get<String>(KEY_PL_CP) ?: "",
            sellingPriceInput = savedStateHandle.get<String>(KEY_PL_SP) ?: "",
            savingsInitialInput = savedStateHandle.get<String>(KEY_SAV_INIT) ?: "",
            savingsMonthlyInput = savedStateHandle.get<String>(KEY_SAV_MO) ?: "",
            savingsRateInput = savedStateHandle.get<String>(KEY_SAV_RATE) ?: "",
            savingsYears = savedStateHandle.get<Int>(KEY_SAV_YRS) ?: 5,
            salaryAmountInput = savedStateHandle.get<String>(KEY_SAL_AMT) ?: "",
            salaryBasis = basis,
            salaryOtHours = savedStateHandle.get<String>(KEY_SAL_OT) ?: ""
        )
    }

    companion object {
        private const val KEY_TAB = "fin_tab"
        private const val KEY_PRICE = "fin_price"
        private const val KEY_DISC = "fin_disc"
        private const val KEY_TAX = "fin_tax"
        private const val KEY_BILL = "fin_bill"
        private const val KEY_TIP = "fin_tip"
        private const val KEY_PEOPLE = "fin_people"
        private const val KEY_LOAN = "fin_loan"
        private const val KEY_RATE = "fin_rate"
        private const val KEY_MONTHS = "fin_months"
        private const val KEY_INT_TYPE = "fin_int_type"
        private const val KEY_COMP_P = "fin_comp_p"
        private const val KEY_COMP_R = "fin_comp_r"
        private const val KEY_COMP_Y = "fin_comp_y"
        private const val KEY_COMP_EM = "fin_comp_em"
        private const val KEY_COMP_F = "fin_comp_f"
        private const val KEY_VAT_AMT = "fin_vat_amt"
        private const val KEY_VAT_RATE = "fin_vat_rate"
        private const val KEY_VAT_INC = "fin_vat_inc"
        private const val KEY_PL_CP = "fin_pl_cp"
        private const val KEY_PL_SP = "fin_pl_sp"
        private const val KEY_SAV_INIT = "fin_sav_init"
        private const val KEY_SAV_MO = "fin_sav_mo"
        private const val KEY_SAV_RATE = "fin_sav_rate"
        private const val KEY_SAV_YRS = "fin_sav_yrs"
        private const val KEY_SAL_AMT = "fin_sal_amt"
        private const val KEY_SAL_BASIS = "fin_sal_basis"
        private const val KEY_SAL_OT = "fin_sal_ot"
    }
}
