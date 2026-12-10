package com.example.feature.gold

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.GoldCalculationResult
import com.example.domain.engine.GoldCalculatorEngine
import com.example.domain.engine.GoldInputMode
import com.example.domain.engine.GoldPriceUnit
import com.example.domain.engine.GoldPurity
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

data class GoldUiState(
    val inputMode: GoldInputMode = GoldInputMode.TRADITIONAL,
    val bhoriInput: String = "",
    val anaInput: String = "",
    val rotiInput: String = "",
    val pointInput: String = "",
    val gramsInput: String = "",
    val purity: GoldPurity = GoldPurity.K22,
    val priceInput: String = "",
    val priceUnit: GoldPriceUnit = GoldPriceUnit.PER_BHORI,
    val makingPerBhoriInput: String = "",
    val vatPctInput: String = "",
    val result: GoldCalculationResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class GoldCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: GoldCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 4
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<GoldUiState> = _state.asStateFlow()
    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value, userEdited = false)
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { s ->
                precision = s.decimalPrecision
                recompute(_state.value, userEdited = false)
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.GOLD) {
                    historyReuseBus.consume(CalculatorType.GOLD)?.let { consumed ->
                        val nums = Regex("""\d+(?:\.\d+)?""").findAll(consumed.expression).map { it.value }.toList()
                        if (consumed.expression.contains("g", ignoreCase = true) && nums.isNotEmpty()) {
                            recompute(_state.value.copy(inputMode = GoldInputMode.GRAMS, gramsInput = nums[0]), false)
                        } else if (nums.isNotEmpty()) {
                            recompute(
                                _state.value.copy(
                                    inputMode = GoldInputMode.TRADITIONAL,
                                    bhoriInput = nums.getOrElse(0) { "" },
                                    anaInput = nums.getOrElse(1) { "" },
                                    rotiInput = nums.getOrElse(2) { "" }
                                ),
                                false
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            autoSaveTrigger.drop(1).debounce(1200L).collectLatest {
                recordCurrentToHistory()
            }
        }
    }

    fun selectInputMode(m: GoldInputMode) = recompute(_state.value.copy(inputMode = m), false)
    fun selectPurity(p: GoldPurity) = recompute(_state.value.copy(purity = p), hasWeight(_state.value))
    fun selectPriceUnit(u: GoldPriceUnit) = recompute(_state.value.copy(priceUnit = u), hasWeight(_state.value))

    fun setBhori(raw: String) = recompute(_state.value.copy(bhoriInput = sanitizeDecimal(raw, 8)), true)
    fun setAna(raw: String) = recompute(_state.value.copy(anaInput = sanitizeDecimal(raw, 5)), true)
    fun setRoti(raw: String) = recompute(_state.value.copy(rotiInput = sanitizeDecimal(raw, 5)), true)
    fun setPoint(raw: String) = recompute(_state.value.copy(pointInput = sanitizeDecimal(raw, 5)), true)
    fun setGrams(raw: String) = recompute(_state.value.copy(gramsInput = sanitizeDecimal(raw, 10)), true)
    fun setPrice(raw: String) = recompute(_state.value.copy(priceInput = sanitizeDecimal(raw, 12)), hasWeight(_state.value))
    fun setMaking(raw: String) = recompute(_state.value.copy(makingPerBhoriInput = sanitizeDecimal(raw, 10)), hasWeight(_state.value))
    fun setVatPct(raw: String) = recompute(_state.value.copy(vatPctInput = sanitizeDecimal(raw, 6)), hasWeight(_state.value))

    fun clearAll() {
        recompute(
            _state.value.copy(
                bhoriInput = "", anaInput = "", rotiInput = "", pointInput = "",
                gramsInput = "", priceInput = "", makingPerBhoriInput = "", vatPctInput = ""
            ),
            userEdited = false
        )
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(CalculatorType.GOLD, payload.first, payload.second)
        }
        return true
    }

    private fun hasWeight(s: GoldUiState): Boolean = when (s.inputMode) {
        GoldInputMode.TRADITIONAL -> s.bhoriInput.isNotBlank() || s.anaInput.isNotBlank() || s.rotiInput.isNotBlank() || s.pointInput.isNotBlank()
        GoldInputMode.GRAMS -> s.gramsInput.isNotBlank()
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(CalculatorType.GOLD, payload.first, payload.second)
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val res = cur.result ?: return null
        val expr = if (cur.inputMode == GoldInputMode.GRAMS) {
            "${cur.gramsInput}g (${cur.purity.label})"
        } else {
            "${cur.bhoriInput.ifEmpty { "0" }}B ${cur.anaInput.ifEmpty { "0" }}A ${cur.rotiInput.ifEmpty { "0" }}R (${cur.purity.label})"
        }
        val out = res.totalEstimatedValueFormatted ?: "${res.totalGramsFormatted} g"
        return expr to out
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

    private fun recompute(base: GoldUiState, userEdited: Boolean) {
        val res = engine.calculate(
            inputMode = base.inputMode,
            rawBhori = base.bhoriInput,
            rawAna = base.anaInput,
            rawRoti = base.rotiInput,
            rawPoint = base.pointInput,
            rawGrams = base.gramsInput,
            purity = base.purity,
            rawPricePerUnit = base.priceInput,
            priceUnit = base.priceUnit,
            rawMakingChargePerBhori = base.makingPerBhoriInput,
            rawVatPct = base.vatPctInput,
            precision = precision
        )
        val next = base.copy(result = res)
        _state.value = next
        savedStateHandle["g_mode"] = next.inputMode.name
        savedStateHandle["g_b"] = next.bhoriInput
        savedStateHandle["g_a"] = next.anaInput
        savedStateHandle["g_r"] = next.rotiInput
        savedStateHandle["g_pt"] = next.pointInput
        savedStateHandle["g_gr"] = next.gramsInput
        savedStateHandle["g_pur"] = next.purity.name
        savedStateHandle["g_pr"] = next.priceInput
        savedStateHandle["g_pu"] = next.priceUnit.name
        savedStateHandle["g_mk"] = next.makingPerBhoriInput
        savedStateHandle["g_vat"] = next.vatPctInput

        if (userEdited && res != null) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): GoldUiState {
        val mode = savedStateHandle.get<String>("g_mode")?.let { n -> GoldInputMode.entries.find { it.name == n } }
            ?: GoldInputMode.TRADITIONAL
        val pur = savedStateHandle.get<String>("g_pur")?.let { n -> GoldPurity.entries.find { it.name == n } }
            ?: GoldPurity.K22
        val pu = savedStateHandle.get<String>("g_pu")?.let { n -> GoldPriceUnit.entries.find { it.name == n } }
            ?: GoldPriceUnit.PER_BHORI
        return GoldUiState(
            inputMode = mode,
            bhoriInput = savedStateHandle.get<String>("g_b") ?: "",
            anaInput = savedStateHandle.get<String>("g_a") ?: "",
            rotiInput = savedStateHandle.get<String>("g_r") ?: "",
            pointInput = savedStateHandle.get<String>("g_pt") ?: "",
            gramsInput = savedStateHandle.get<String>("g_gr") ?: "",
            purity = pur,
            priceInput = savedStateHandle.get<String>("g_pr") ?: "",
            priceUnit = pu,
            makingPerBhoriInput = savedStateHandle.get<String>("g_mk") ?: "",
            vatPctInput = savedStateHandle.get<String>("g_vat") ?: ""
        )
    }
}
