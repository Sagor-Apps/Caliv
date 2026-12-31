package com.example.feature.percentage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.PercentageCalculatorEngine
import com.example.domain.engine.PercentageEvaluation
import com.example.domain.engine.PercentageMode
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

data class PercentageUiState(
    val mode: PercentageMode = PercentageMode.PERCENT_OF,
    val inputA: String = "",
    val inputB: String = "",
    val evaluation: PercentageEvaluation? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class PercentageCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: PercentageCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 6
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<PercentageUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value, userEdited = false)
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                precision = settings.decimalPrecision
                recompute(_state.value, userEdited = false)
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.PERCENTAGE) {
                    historyReuseBus.consume(CalculatorType.PERCENTAGE)?.let { consumed ->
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
        val nums = Regex("""-?\d+(?:\.\d+)?""").findAll(expr).map { it.value }.toList()
        val mode = when {
            expr.contains("% diff", ignoreCase = true) || expr.contains("↔") -> PercentageMode.PERCENT_DIFF
            expr.contains("change:", ignoreCase = true) || expr.contains("→") -> PercentageMode.PERCENT_CHANGE
            expr.contains("what %", ignoreCase = true) || expr.contains("/") -> PercentageMode.WHAT_PERCENT
            expr.contains("whole", ignoreCase = true) || expr.contains("= 100%") -> PercentageMode.FIND_WHOLE
            else -> PercentageMode.PERCENT_OF
        }
        if (nums.size >= 2) {
            recompute(
                PercentageUiState(
                    mode = mode,
                    inputA = nums[0],
                    inputB = nums[1]
                ),
                userEdited = false
            )
        }
    }

    fun selectMode(mode: PercentageMode) {
        val cur = _state.value
        recompute(cur.copy(mode = mode), userEdited = cur.inputA.isNotBlank() && cur.inputB.isNotBlank())
    }

    fun setInputA(raw: String) {
        val clean = sanitizeDecimal(raw)
        val cur = _state.value
        recompute(cur.copy(inputA = clean), userEdited = clean.isNotBlank() && cur.inputB.isNotBlank())
    }

    fun setInputB(raw: String) {
        val clean = sanitizeDecimal(raw)
        val cur = _state.value
        recompute(cur.copy(inputB = clean), userEdited = cur.inputA.isNotBlank() && clean.isNotBlank())
    }

    fun swapInputs() {
        val cur = _state.value
        recompute(
            cur.copy(inputA = cur.inputB, inputB = cur.inputA),
            userEdited = cur.inputA.isNotBlank() && cur.inputB.isNotBlank()
        )
    }

    fun clearAll() {
        recompute(_state.value.copy(inputA = "", inputB = ""), userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.PERCENTAGE,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.PERCENTAGE,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val valid = cur.evaluation as? PercentageEvaluation.Valid ?: return null
        val expr = when (cur.mode) {
            PercentageMode.PERCENT_OF -> "${cur.inputA}% of ${cur.inputB}"
            PercentageMode.WHAT_PERCENT -> "${cur.inputA} / ${cur.inputB} (what %)"
            PercentageMode.PERCENT_CHANGE -> "${cur.inputA} → ${cur.inputB}"
            PercentageMode.PERCENT_DIFF -> "${cur.inputA} ↔ ${cur.inputB} (% diff)"
            PercentageMode.FIND_WHOLE -> "${cur.inputA} is ${cur.inputB}% (whole)"
        }
        val resText = "${valid.result.primaryFormatted}${valid.result.primarySuffix}"
        return expr to resText
    }

    private fun sanitizeDecimal(raw: String): String {
        val normalized = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for ((idx, ch) in normalized.withIndex()) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                } else if (ch == '-' && idx == 0 && isEmpty()) {
                    append(ch)
                }
                if (length >= 14) break
            }
        }
    }

    private fun recompute(base: PercentageUiState, userEdited: Boolean) {
        val eval = engine.evaluate(base.mode, base.inputA, base.inputB, precision)
        val next = base.copy(evaluation = eval)
        _state.value = next
        savedStateHandle[KEY_MODE] = next.mode.name
        savedStateHandle[KEY_A] = next.inputA
        savedStateHandle[KEY_B] = next.inputB
        if (userEdited && eval is PercentageEvaluation.Valid) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): PercentageUiState {
        val mode = savedStateHandle.get<String>(KEY_MODE)?.let { n ->
            PercentageMode.entries.find { it.name == n }
        } ?: PercentageMode.PERCENT_OF
        return PercentageUiState(
            mode = mode,
            inputA = savedStateHandle.get<String>(KEY_A) ?: "",
            inputB = savedStateHandle.get<String>(KEY_B) ?: ""
        )
    }

    companion object {
        private const val KEY_MODE = "pct_mode"
        private const val KEY_A = "pct_a"
        private const val KEY_B = "pct_b"
    }
}
