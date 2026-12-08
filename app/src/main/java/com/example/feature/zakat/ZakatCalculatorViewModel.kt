package com.example.feature.zakat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.FitrahMeasure
import com.example.domain.engine.FitrahResult
import com.example.domain.engine.FitrahSubMode
import com.example.domain.engine.NisabRateUnit
import com.example.domain.engine.NisabStandard
import com.example.domain.engine.UshrMethod
import com.example.domain.engine.UshrResult
import com.example.domain.engine.ZakatCalculatorEngine
import com.example.domain.engine.ZakatTab
import com.example.domain.engine.ZakatWealthResult
import com.example.domain.model.CalculatorType
import com.example.domain.util.DigitFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ZakatUiState(
    val activeTab: ZakatTab = ZakatTab.WEALTH,
    val cashInput: String = "",
    val goldInput: String = "",
    val silverInput: String = "",
    val businessInput: String = "",
    val investmentsInput: String = "",
    val debtsInput: String = "",
    val nisabStandard: NisabStandard = NisabStandard.SILVER,
    val nisabRateUnit: NisabRateUnit = NisabRateUnit.PER_BHORI,
    val nisabRateInput: String = "",
    val wealthResult: ZakatWealthResult? = null,

    val fitrahSubMode: FitrahSubMode = FitrahSubMode.FITRAH,
    val fitrahCount: Int = 1,
    val fidyahDaysInput: String = "",
    val fitrahMeasure: FitrahMeasure = FitrahMeasure.HALF_SAA,
    val fitrahPricePerKgInput: String = "",
    val fitrahResult: FitrahResult? = null,

    val ushrHarvestInput: String = "",
    val ushrMethod: UshrMethod = UshrMethod.RAIN_FED,
    val ushrPriceInput: String = "",
    val ushrResult: UshrResult? = null
)

@HiltViewModel
class ZakatCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: ZakatCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private var precision = 2
    private val _state = MutableStateFlow(ZakatUiState())
    val state: StateFlow<ZakatUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { s ->
                precision = s.decimalPrecision.coerceIn(0, 4)
                recompute(_state.value)
            }
        }
    }

    fun selectTab(tab: ZakatTab) = recompute(_state.value.copy(activeTab = tab))

    fun setCash(v: String) = recompute(_state.value.copy(cashInput = sanitizeDecimal(v, 14)))
    fun setGold(v: String) = recompute(_state.value.copy(goldInput = sanitizeDecimal(v, 14)))
    fun setSilver(v: String) = recompute(_state.value.copy(silverInput = sanitizeDecimal(v, 14)))
    fun setBusiness(v: String) = recompute(_state.value.copy(businessInput = sanitizeDecimal(v, 14)))
    fun setInvestments(v: String) = recompute(_state.value.copy(investmentsInput = sanitizeDecimal(v, 14)))
    fun setDebts(v: String) = recompute(_state.value.copy(debtsInput = sanitizeDecimal(v, 14)))
    fun selectNisabStandard(std: NisabStandard) = recompute(_state.value.copy(nisabStandard = std))
    fun selectNisabRateUnit(unit: NisabRateUnit) = recompute(_state.value.copy(nisabRateUnit = unit))
    fun setNisabRate(v: String) = recompute(_state.value.copy(nisabRateInput = sanitizeDecimal(v, 14)))

    fun selectFitrahSubMode(mode: FitrahSubMode) = recompute(_state.value.copy(fitrahSubMode = mode))
    fun stepFitrahMembers(delta: Int) = recompute(
        _state.value.copy(fitrahCount = (_state.value.fitrahCount + delta).coerceIn(1, 50))
    )
    fun setFidyahDays(v: String) {
        val norm = DigitFormatter.fromBanglaDigits(v).filter { it.isDigit() }.take(4)
        recompute(_state.value.copy(fidyahDaysInput = norm))
    }
    fun selectFitrahMeasure(m: FitrahMeasure) = recompute(_state.value.copy(fitrahMeasure = m))
    fun setFitrahPricePerKg(v: String) = recompute(_state.value.copy(fitrahPricePerKgInput = sanitizeDecimal(v, 10)))

    fun setUshrHarvest(v: String) = recompute(_state.value.copy(ushrHarvestInput = sanitizeDecimal(v, 12)))
    fun selectUshrMethod(m: UshrMethod) = recompute(_state.value.copy(ushrMethod = m))
    fun setUshrPrice(v: String) = recompute(_state.value.copy(ushrPriceInput = sanitizeDecimal(v, 12)))

    fun clearAll() {
        val cur = _state.value
        recompute(
            when (cur.activeTab) {
                ZakatTab.WEALTH -> cur.copy(
                    cashInput = "", goldInput = "", silverInput = "",
                    businessInput = "", investmentsInput = "", debtsInput = "", nisabRateInput = ""
                )
                ZakatTab.FITRAH -> cur.copy(fitrahCount = 1, fidyahDaysInput = "", fitrahPricePerKgInput = "")
                ZakatTab.USHR -> cur.copy(ushrHarvestInput = "", ushrPriceInput = "")
            }
        )
    }

    fun saveSnapshotToHistory() {
        val cur = _state.value
        viewModelScope.launch {
            when (cur.activeTab) {
                ZakatTab.WEALTH -> {
                    val res = cur.wealthResult ?: return@launch
                    historyRepository.recordCalculation(
                        CalculatorType.ZAKAT,
                        "Zakat Net: ${res.netWealthFormatted}",
                        res.zakatPayableFormatted
                    )
                }
                ZakatTab.FITRAH -> {
                    val res = cur.fitrahResult ?: return@launch
                    val label = if (cur.fitrahSubMode == FitrahSubMode.FITRAH) {
                        "Fitrah (${cur.fitrahCount})"
                    } else {
                        "Fidyah (${cur.fidyahDaysInput}d)"
                    }
                    historyRepository.recordCalculation(CalculatorType.ZAKAT, label, res.totalAmountFormatted)
                }
                ZakatTab.USHR -> {
                    val res = cur.ushrResult ?: return@launch
                    historyRepository.recordCalculation(
                        CalculatorType.ZAKAT,
                        "Ushr ${cur.ushrHarvestInput} × ${res.ratePercentFormatted}",
                        res.dueValueFormatted ?: res.dueQuantityFormatted
                    )
                }
            }
        }
    }

    private fun recompute(base: ZakatUiState) {
        val wealth = engine.calculateWealth(
            rawCash = base.cashInput,
            rawGold = base.goldInput,
            rawSilver = base.silverInput,
            rawBusiness = base.businessInput,
            rawInvestments = base.investmentsInput,
            rawDebts = base.debtsInput,
            nisabStandard = base.nisabStandard,
            nisabRateUnit = base.nisabRateUnit,
            rawNisabRateOrCustom = base.nisabRateInput,
            precision = precision
        )
        val effectiveCount = if (base.fitrahSubMode == FitrahSubMode.FITRAH) {
            base.fitrahCount
        } else {
            base.fidyahDaysInput.toIntOrNull() ?: 0
        }
        val fitrah = engine.calculateFitrahOrFidyah(
            count = effectiveCount,
            measure = base.fitrahMeasure,
            rawPricePerKg = base.fitrahPricePerKgInput,
            precision = precision
        )
        val ushr = engine.calculateUshr(
            rawHarvestQty = base.ushrHarvestInput,
            method = base.ushrMethod,
            rawUnitPrice = base.ushrPriceInput,
            precision = precision
        )
        _state.value = base.copy(
            wealthResult = wealth,
            fitrahResult = fitrah,
            ushrResult = ushr
        )
        savedStateHandle["z_tab"] = base.activeTab.name
    }

    private fun sanitizeDecimal(raw: String, maxLen: Int): String {
        val norm = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for (ch in norm) {
                if (ch.isDigit()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= maxLen) break
            }
        }
    }
}
