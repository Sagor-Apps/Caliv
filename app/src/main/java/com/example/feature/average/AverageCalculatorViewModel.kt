package com.example.feature.average

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.ArithmeticAverageResult
import com.example.domain.engine.AverageCalculatorEngine
import com.example.domain.engine.AverageEval
import com.example.domain.engine.AverageMode
import com.example.domain.engine.WeightedAverageResult
import com.example.domain.engine.WeightedEntry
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

data class AverageUiState(
    val mode: AverageMode = AverageMode.ARITHMETIC,
    val arithmeticInput: String = "",
    val arithmeticResult: ArithmeticAverageResult? = null,
    val weightedEntries: List<WeightedEntry> = listOf(
        WeightedEntry(1, "", ""),
        WeightedEntry(2, "", "")
    ),
    val weightedEval: AverageEval<WeightedAverageResult>? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class AverageCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: AverageCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 6
    private var nextId = 3
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<AverageUiState> = _state.asStateFlow()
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
                if (item != null && item.calculatorType == CalculatorType.AVERAGE) {
                    historyReuseBus.consume(CalculatorType.AVERAGE)?.let { consumed ->
                        if (consumed.expression.startsWith("Avg:")) {
                            val listText = consumed.expression.removePrefix("Avg:").trim()
                            recompute(_state.value.copy(mode = AverageMode.ARITHMETIC, arithmeticInput = listText), false)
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

    fun selectMode(mode: AverageMode) = recompute(_state.value.copy(mode = mode), false)

    fun setArithmeticInput(raw: String) {
        val clean = DigitFormatter.fromBanglaDigits(raw).filter {
            it.isDigit() || it == '.' || it == '-' || it == ',' || it == ';' || it == ' ' || it == '\n'
        }
        recompute(_state.value.copy(arithmeticInput = clean), userEdited = clean.isNotBlank())
    }

    fun updateWeightedValue(id: Int, raw: String) {
        val clean = sanitizeDecimal(raw, allowNeg = true)
        val nextList = _state.value.weightedEntries.map { if (it.id == id) it.copy(value = clean) else it }
        recompute(_state.value.copy(weightedEntries = nextList), userEdited = true)
    }

    fun updateWeightedWeight(id: Int, raw: String) {
        val clean = sanitizeDecimal(raw, allowNeg = false)
        val nextList = _state.value.weightedEntries.map { if (it.id == id) it.copy(weight = clean) else it }
        recompute(_state.value.copy(weightedEntries = nextList), userEdited = true)
    }

    fun addWeightedRow() {
        val cur = _state.value
        if (cur.weightedEntries.size < 20) {
            val added = WeightedEntry(nextId++, "", "")
            recompute(cur.copy(weightedEntries = cur.weightedEntries + added), false)
        }
    }

    fun removeWeightedRow(id: Int) {
        val cur = _state.value
        if (cur.weightedEntries.size > 2) {
            recompute(cur.copy(weightedEntries = cur.weightedEntries.filterNot { it.id == id }), false)
        }
    }

    fun clearActiveTab() {
        val cur = _state.value
        val cleared = when (cur.mode) {
            AverageMode.ARITHMETIC -> cur.copy(arithmeticInput = "")
            AverageMode.WEIGHTED -> cur.copy(
                weightedEntries = listOf(WeightedEntry(nextId++, "", ""), WeightedEntry(nextId++, "", ""))
            )
        }
        recompute(cleared, userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.AVERAGE,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.AVERAGE,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        return when (cur.mode) {
            AverageMode.ARITHMETIC -> {
                val res = cur.arithmeticResult ?: return null
                "Avg: ${cur.arithmeticInput.trim()}" to res.meanFormatted
            }
            AverageMode.WEIGHTED -> {
                val res = (cur.weightedEval as? AverageEval.Valid)?.data ?: return null
                "WAvg (${res.count} items)" to res.weightedAverageFormatted
            }
        }
    }

    private fun sanitizeDecimal(raw: String, allowNeg: Boolean): String {
        val norm = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for ((idx, ch) in norm.withIndex()) {
                if (ch.isDigit()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                } else if (allowNeg && ch == '-' && idx == 0 && isEmpty()) {
                    append(ch)
                }
                if (length >= 12) break
            }
        }
    }

    private fun recompute(base: AverageUiState, userEdited: Boolean) {
        val arith = engine.calculateArithmetic(base.arithmeticInput, precision)
        val weighted = engine.calculateWeighted(base.weightedEntries, precision)
        val next = base.copy(arithmeticResult = arith, weightedEval = weighted)
        _state.value = next
        savedStateHandle["avg_mode"] = next.mode.name
        savedStateHandle["avg_list"] = next.arithmeticInput

        val hasValid = if (next.mode == AverageMode.ARITHMETIC) arith != null else weighted is AverageEval.Valid
        if (userEdited && hasValid) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): AverageUiState {
        val mode = savedStateHandle.get<String>("avg_mode")?.let { n -> AverageMode.entries.find { it.name == n } }
            ?: AverageMode.ARITHMETIC
        return AverageUiState(
            mode = mode,
            arithmeticInput = savedStateHandle.get<String>("avg_list") ?: ""
        )
    }
}
