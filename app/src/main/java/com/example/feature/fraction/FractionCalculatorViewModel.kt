package com.example.feature.fraction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.FractionCalculatorEngine
import com.example.domain.engine.FractionEvaluation
import com.example.domain.engine.FractionOp
import com.example.domain.engine.FractionTermInput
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

data class FractionUiState(
    val leftWhole: String = "",
    val leftNum: String = "",
    val leftDen: String = "",
    val op: FractionOp = FractionOp.ADD,
    val rightWhole: String = "",
    val rightNum: String = "",
    val rightDen: String = "",
    val evaluation: FractionEvaluation? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class FractionCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: FractionCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 6
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<FractionUiState> = _state.asStateFlow()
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
                if (item != null && item.calculatorType == CalculatorType.FRACTION) {
                    historyReuseBus.consume(CalculatorType.FRACTION)?.let { consumed ->
                        val parts = Regex("""(-?\d+)/(\d+)""").findAll(consumed.expression).toList()
                        val op = FractionOp.entries.find { consumed.expression.contains(" ${it.symbol} ") }
                            ?: FractionOp.ADD
                        if (parts.size >= 2) {
                            recompute(
                                FractionUiState(
                                    leftNum = parts[0].groupValues[1],
                                    leftDen = parts[0].groupValues[2],
                                    op = op,
                                    rightNum = parts[1].groupValues[1],
                                    rightDen = parts[1].groupValues[2]
                                ),
                                userEdited = false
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

    fun setLeftWhole(raw: String) = recompute(_state.value.copy(leftWhole = sanitizeSignedInt(raw)), true)
    fun setLeftNum(raw: String) = recompute(_state.value.copy(leftNum = sanitizeSignedInt(raw)), true)
    fun setLeftDen(raw: String) = recompute(_state.value.copy(leftDen = sanitizeSignedInt(raw)), true)
    fun setRightWhole(raw: String) = recompute(_state.value.copy(rightWhole = sanitizeSignedInt(raw)), true)
    fun setRightNum(raw: String) = recompute(_state.value.copy(rightNum = sanitizeSignedInt(raw)), true)
    fun setRightDen(raw: String) = recompute(_state.value.copy(rightDen = sanitizeSignedInt(raw)), true)
    fun setOp(op: FractionOp) = recompute(_state.value.copy(op = op), true)

    fun swapSides() {
        val cur = _state.value
        recompute(
            cur.copy(
                leftWhole = cur.rightWhole,
                leftNum = cur.rightNum,
                leftDen = cur.rightDen,
                rightWhole = cur.leftWhole,
                rightNum = cur.leftNum,
                rightDen = cur.leftDen
            ),
            userEdited = true
        )
    }

    fun clearAll() {
        recompute(FractionUiState(op = _state.value.op), userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.FRACTION,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.FRACTION,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val valid = cur.evaluation as? FractionEvaluation.Valid ?: return null
        val leftStr = formatTerm(cur.leftWhole, cur.leftNum, cur.leftDen)
        val rightStr = formatTerm(cur.rightWhole, cur.rightNum, cur.rightDen)
        return "$leftStr ${cur.op.symbol} $rightStr" to (valid.result.mixedFormatted ?: valid.result.improperFormatted)
    }

    private fun formatTerm(w: String, n: String, d: String): String {
        val frac = if (n.isNotBlank() && d.isNotBlank()) "$n/$d" else ""
        return when {
            w.isNotBlank() && frac.isNotBlank() -> "$w $frac"
            frac.isNotBlank() -> frac
            else -> w.ifBlank { "0" }
        }
    }

    private fun sanitizeSignedInt(raw: String): String {
        val norm = DigitFormatter.fromBanglaDigits(raw)
        return buildString {
            for ((idx, ch) in norm.withIndex()) {
                if (ch.isDigit()) append(ch)
                else if (ch == '-' && idx == 0 && isEmpty()) append(ch)
                if (length >= 9) break
            }
        }
    }

    private fun recompute(base: FractionUiState, userEdited: Boolean) {
        val eval = engine.evaluate(
            left = FractionTermInput(base.leftWhole, base.leftNum, base.leftDen),
            op = base.op,
            right = FractionTermInput(base.rightWhole, base.rightNum, base.rightDen),
            precision = precision
        )
        val next = base.copy(evaluation = eval)
        _state.value = next
        savedStateHandle["frac_lw"] = next.leftWhole
        savedStateHandle["frac_ln"] = next.leftNum
        savedStateHandle["frac_ld"] = next.leftDen
        savedStateHandle["frac_op"] = next.op.name
        savedStateHandle["frac_rw"] = next.rightWhole
        savedStateHandle["frac_rn"] = next.rightNum
        savedStateHandle["frac_rd"] = next.rightDen

        if (userEdited && eval is FractionEvaluation.Valid) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): FractionUiState {
        val op = savedStateHandle.get<String>("frac_op")?.let { n -> FractionOp.entries.find { it.name == n } }
            ?: FractionOp.ADD
        return FractionUiState(
            leftWhole = savedStateHandle.get<String>("frac_lw") ?: "",
            leftNum = savedStateHandle.get<String>("frac_ln") ?: "",
            leftDen = savedStateHandle.get<String>("frac_ld") ?: "",
            op = op,
            rightWhole = savedStateHandle.get<String>("frac_rw") ?: "",
            rightNum = savedStateHandle.get<String>("frac_rn") ?: "",
            rightDen = savedStateHandle.get<String>("frac_rd") ?: ""
        )
    }
}
