package com.example.feature.scientific

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.AngleUnit
import com.example.domain.engine.ScientificError
import com.example.domain.engine.ScientificEvalResult
import com.example.domain.engine.ScientificExpressionEngine
import com.example.domain.model.CalculatorType
import com.example.domain.model.HistoryItem
import com.example.domain.util.DigitFormatter
import com.example.ui.navigation.HistoryReuseBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScientificUiState(
    val expression: String = "",
    val result: String = "0",
    val livePreview: String = "",
    val error: ScientificError? = null,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val isSecondFunction: Boolean = false,
    val isHyperbolic: Boolean = false,
    val ansValue: Double = 0.0,
    val memoryValue: Double = 0.0,
    val hasMemory: Boolean = false,
    val isResultShown: Boolean = false
)

@HiltViewModel
class ScientificCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: ScientificExpressionEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision: Int = 8

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<ScientificUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                precision = settings.decimalPrecision.coerceAtLeast(6)
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.SCIENTIFIC) {
                    historyReuseBus.consume(CalculatorType.SCIENTIFIC)?.let { consumed ->
                        recallHistoryItem(consumed)
                    }
                }
            }
        }
    }

    fun recallHistoryItem(item: HistoryItem) {
        val next = _state.value.copy(
            expression = item.expression,
            result = item.result,
            livePreview = "",
            error = null,
            isResultShown = false
        )
        updateState(recomputePreview(next))
    }

    fun appendToken(token: String) {
        val current = _state.value
        val isContinuingOp = token in listOf("+", "−", "×", "÷", "^", "^2", "^3", "!", "%")
        val baseExpr = when {
            current.error != null -> if (isContinuingOp) "" else token
            current.isResultShown && isContinuingOp -> "Ans$token"
            current.isResultShown -> token
            else -> current.expression + token
        }
        val next = current.copy(
            expression = baseExpr,
            error = null,
            isResultShown = false
        )
        updateState(recomputePreview(next))
    }

    fun appendFunction(funcPrefix: String) {
        appendToken("$funcPrefix(")
    }

    fun appendExpNotation() {
        val current = _state.value
        val expr = current.expression
        if (current.isResultShown || current.error != null) {
            appendToken("1E")
            return
        }
        val trailingNum = expr.takeLastWhile { it.isDigit() || it == '.' || it == 'E' || it == 'e' }
        if (trailingNum.contains('E', ignoreCase = true)) return
        if (expr.isEmpty() || !expr.last().isDigit()) {
            appendToken("1E")
        } else {
            appendToken("E")
        }
    }

    fun toggleSign() {
        val current = _state.value
        if (current.isResultShown && current.error == null) {
            updateState(
                recomputePreview(
                    current.copy(expression = "−Ans", error = null, isResultShown = false)
                )
            )
            return
        }
        val expr = current.expression
        if (expr.isEmpty()) {
            appendToken("−")
            return
        }
        val toggled = when {
            expr.startsWith("−(") && expr.endsWith(")") -> expr.drop(2).dropLast(1)
            expr.startsWith("−") -> expr.removePrefix("−")
            else -> "−($expr)"
        }
        updateState(recomputePreview(current.copy(expression = toggled, error = null, isResultShown = false)))
    }

    fun backspace() {
        val current = _state.value
        if (current.error != null) {
            clearAll()
            return
        }
        if (current.expression.isEmpty()) return
        val expr = current.expression
        val trimmed = when {
            expr.endsWith("Ans") -> expr.dropLast(3)
            expr.endsWith("sinh(") || expr.endsWith("cosh(") || expr.endsWith("tanh(") -> expr.dropLast(5)
            expr.endsWith("asin(") || expr.endsWith("acos(") || expr.endsWith("atan(") -> expr.dropLast(5)
            expr.endsWith("sqrt(") || expr.endsWith("cbrt(") -> expr.dropLast(5)
            expr.endsWith("tenPow(") -> expr.dropLast(7)
            expr.endsWith("sin(") || expr.endsWith("cos(") || expr.endsWith("tan(") ||
                expr.endsWith("log(") || expr.endsWith("abs(") || expr.endsWith("exp(") ||
                expr.endsWith("inv(") -> expr.dropLast(4)
            expr.endsWith("ln(") -> expr.dropLast(3)
            else -> expr.dropLast(1)
        }
        val next = current.copy(
            expression = trimmed,
            result = if (trimmed.isEmpty()) "0" else current.result,
            error = null,
            isResultShown = false
        )
        updateState(recomputePreview(next))
    }

    fun clearAll() {
        val current = _state.value
        updateState(
            current.copy(
                expression = "",
                result = "0",
                livePreview = "",
                error = null,
                isResultShown = false
            )
        )
    }

    fun cycleAngleUnit() {
        val current = _state.value
        val units = AngleUnit.entries
        val nextUnit = units[(current.angleUnit.ordinal + 1) % units.size]
        val updated = current.copy(angleUnit = nextUnit)
        if (updated.isResultShown && updated.expression.isNotBlank()) {
            when (val res = engine.evaluate(updated.expression, nextUnit, updated.ansValue, precision)) {
                is ScientificEvalResult.Success -> {
                    updateState(
                        updated.copy(
                            result = res.formatted,
                            ansValue = res.value,
                            livePreview = "",
                            error = null
                        )
                    )
                }
                is ScientificEvalResult.Error -> {
                    updateState(updated.copy(error = res.messageKey, livePreview = ""))
                }
            }
        } else {
            updateState(recomputePreview(updated))
        }
    }

    fun toggleSecondFunction() {
        updateState(_state.value.copy(isSecondFunction = !_state.value.isSecondFunction))
    }

    fun toggleHyperbolic() {
        updateState(_state.value.copy(isHyperbolic = !_state.value.isHyperbolic))
    }

    fun memoryAdd() {
        val v = currentNumericValue() ?: return
        val newMem = _state.value.memoryValue + v
        updateState(_state.value.copy(memoryValue = newMem, hasMemory = newMem != 0.0))
    }

    fun memorySubtract() {
        val v = currentNumericValue() ?: return
        val newMem = _state.value.memoryValue - v
        updateState(_state.value.copy(memoryValue = newMem, hasMemory = newMem != 0.0))
    }

    fun memoryRecall() {
        if (!_state.value.hasMemory) return
        val formatted = DigitFormatter.formatDouble(_state.value.memoryValue, precision).replace(",", "")
        appendToken(formatted)
    }

    fun memoryClear() {
        updateState(_state.value.copy(memoryValue = 0.0, hasMemory = false))
    }

    fun evaluate() {
        val current = _state.value
        if (current.expression.isBlank()) return
        when (val res = engine.evaluate(current.expression, current.angleUnit, current.ansValue, precision)) {
            is ScientificEvalResult.Success -> {
                val next = current.copy(
                    result = res.formatted,
                    livePreview = "",
                    error = null,
                    ansValue = res.value,
                    isResultShown = true
                )
                updateState(next)
                viewModelScope.launch {
                    historyRepository.recordCalculation(
                        calculatorType = CalculatorType.SCIENTIFIC,
                        expression = current.expression,
                        result = res.formatted
                    )
                }
            }
            is ScientificEvalResult.Error -> {
                updateState(current.copy(error = res.messageKey, livePreview = "", isResultShown = true))
            }
        }
    }

    private fun currentNumericValue(): Double? {
        val current = _state.value
        if (current.expression.isNotBlank()) {
            val res = engine.evaluate(current.expression, current.angleUnit, current.ansValue, precision)
            if (res is ScientificEvalResult.Success) return res.value
        }
        return current.result.replace(",", "").replace("×10^", "E").toDoubleOrNull()
    }

    private fun recomputePreview(state: ScientificUiState): ScientificUiState {
        if (state.expression.isBlank()) {
            return state.copy(livePreview = "", result = "0")
        }
        val res = engine.evaluate(state.expression, state.angleUnit, state.ansValue, precision)
        val preview = if (res is ScientificEvalResult.Success) res.formatted else ""
        return state.copy(livePreview = preview)
    }

    private fun updateState(next: ScientificUiState) {
        applyStateToUiAndHandle(next)
    }

    private fun applyStateToUiAndHandle(next: ScientificUiState) {
        _state.value = next
        savedStateHandle[KEY_EXPR] = next.expression
        savedStateHandle[KEY_RESULT] = next.result
        savedStateHandle[KEY_ANS] = next.ansValue
        savedStateHandle[KEY_MEM] = next.memoryValue
        savedStateHandle[KEY_HAS_MEM] = next.hasMemory
        savedStateHandle[KEY_ANGLE] = next.angleUnit.name
        savedStateHandle[KEY_SECOND] = next.isSecondFunction
        savedStateHandle[KEY_HYP] = next.isHyperbolic
        savedStateHandle[KEY_SHOWN] = next.isResultShown
    }

    private fun restoreState(): ScientificUiState {
        val angleName = savedStateHandle.get<String>(KEY_ANGLE)
        val angle = AngleUnit.entries.find { it.name == angleName } ?: AngleUnit.DEG
        return ScientificUiState(
            expression = savedStateHandle.get<String>(KEY_EXPR) ?: "",
            result = savedStateHandle.get<String>(KEY_RESULT) ?: "0",
            ansValue = savedStateHandle.get<Double>(KEY_ANS) ?: 0.0,
            memoryValue = savedStateHandle.get<Double>(KEY_MEM) ?: 0.0,
            hasMemory = savedStateHandle.get<Boolean>(KEY_HAS_MEM) ?: false,
            angleUnit = angle,
            isSecondFunction = savedStateHandle.get<Boolean>(KEY_SECOND) ?: false,
            isHyperbolic = savedStateHandle.get<Boolean>(KEY_HYP) ?: false,
            isResultShown = savedStateHandle.get<Boolean>(KEY_SHOWN) ?: false
        )
    }

    companion object {
        private const val KEY_EXPR = "sci_expr"
        private const val KEY_RESULT = "sci_result"
        private const val KEY_ANS = "sci_ans"
        private const val KEY_MEM = "sci_mem"
        private const val KEY_HAS_MEM = "sci_has_mem"
        private const val KEY_ANGLE = "sci_angle"
        private const val KEY_SECOND = "sci_second"
        private const val KEY_HYP = "sci_hyp"
        private const val KEY_SHOWN = "sci_shown"
    }
}
