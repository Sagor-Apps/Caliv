package com.example.feature.basic

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.preferences.SavedBasicCalc
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.BasicCalcState
import com.example.domain.engine.BasicCalculatorEngine
import com.example.domain.engine.BasicOperator
import com.example.domain.model.CalculatorType
import com.example.domain.model.HistoryItem
import com.example.ui.navigation.HistoryReuseBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BasicCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: BasicCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision: Int = 6
    private val hasSavedHandleState = savedStateHandle.contains(KEY_TOKENS)

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<BasicCalcState> = _state.asStateFlow()

    val recentHistory: StateFlow<List<HistoryItem>> =
        historyRepository.observeRecentForType(CalculatorType.BASIC, 2)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    init {
        if (!hasSavedHandleState) {
            viewModelScope.launch {
                val saved = settingsRepository.loadLastBasicCalc()
                if (_state.value == BasicCalcState() &&
                    (saved.expressionDisplay.isNotBlank() || saved.resultDisplay != "0" || saved.tokens != listOf("0"))
                ) {
                    val restored = BasicCalcState(
                        tokens = saved.tokens,
                        expressionDisplay = saved.expressionDisplay,
                        resultDisplay = saved.resultDisplay,
                        livePreview = saved.livePreview,
                        isResultShown = saved.isResultShown
                    )
                    applyStateToUiAndHandle(restored)
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                precision = settings.decimalPrecision
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.BASIC) {
                    historyReuseBus.consume(CalculatorType.BASIC)?.let { consumed ->
                        updateState(engine.loadFromHistory(consumed.expression, consumed.result, precision))
                    }
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.dataClearedSignal.collectLatest {
                applyStateToUiAndHandle(BasicCalcState())
            }
        }
    }

    fun onDigit(digit: Char) {
        updateState(engine.inputDigit(_state.value, digit, precision))
    }

    fun onDecimal() {
        updateState(engine.inputDecimal(_state.value, precision))
    }

    fun onOperator(op: BasicOperator) {
        updateState(engine.inputOperator(_state.value, op, precision))
    }

    fun onToggleSign() {
        updateState(engine.toggleSign(_state.value, precision))
    }

    fun onPercent() {
        updateState(engine.applyPercent(_state.value, precision))
    }

    fun onBackspace() {
        updateState(engine.backspace(_state.value, precision))
    }

    fun onClearAll() {
        updateState(engine.clearAll(_state.value))
    }

    fun onMemoryClear() {
        _state.value = engine.memoryClear(_state.value)
    }

    fun onMemoryRecall() {
        updateState(engine.memoryRecall(_state.value, precision))
    }

    fun onMemoryAdd() {
        _state.value = engine.memoryAdd(_state.value, precision)
    }

    fun onMemorySubtract() {
        _state.value = engine.memorySubtract(_state.value, precision)
    }

    fun recallHistoryItem(item: HistoryItem) {
        updateState(engine.loadFromHistory(item.expression, item.result, precision).copy(memoryValue = _state.value.memoryValue))
    }

    fun onEquals() {
        val (nextState, shouldSave) = engine.evaluateEquals(_state.value, precision)
        updateState(nextState)
        if (shouldSave && nextState.expressionDisplay.isNotBlank()) {
            viewModelScope.launch {
                historyRepository.recordCalculation(
                    calculatorType = CalculatorType.BASIC,
                    expression = nextState.expressionDisplay,
                    result = nextState.resultDisplay
                )
            }
        }
    }

    private fun updateState(next: BasicCalcState) {
        applyStateToUiAndHandle(next)
        if (next.error == null) {
            viewModelScope.launch {
                settingsRepository.saveLastBasicCalc(
                    SavedBasicCalc(
                        tokens = next.tokens,
                        expressionDisplay = next.expressionDisplay,
                        resultDisplay = next.resultDisplay,
                        livePreview = next.livePreview,
                        isResultShown = next.isResultShown
                    )
                )
            }
        }
    }

    private fun applyStateToUiAndHandle(next: BasicCalcState) {
        _state.value = next
        savedStateHandle[KEY_TOKENS] = ArrayList(next.tokens)
        savedStateHandle[KEY_EXPR] = next.expressionDisplay
        savedStateHandle[KEY_RESULT] = next.resultDisplay
        savedStateHandle[KEY_PREVIEW] = next.livePreview
        savedStateHandle[KEY_SHOWN] = next.isResultShown
    }

    private fun restoreState(): BasicCalcState {
        val tokens = savedStateHandle.get<ArrayList<String>>(KEY_TOKENS) ?: return BasicCalcState()
        return BasicCalcState(
            tokens = tokens,
            expressionDisplay = savedStateHandle.get<String>(KEY_EXPR) ?: "",
            resultDisplay = savedStateHandle.get<String>(KEY_RESULT) ?: "0",
            livePreview = savedStateHandle.get<String>(KEY_PREVIEW) ?: "",
            isResultShown = savedStateHandle.get<Boolean>(KEY_SHOWN) ?: false
        )
    }

    companion object {
        private const val KEY_TOKENS = "basic_tokens"
        private const val KEY_EXPR = "basic_expr"
        private const val KEY_RESULT = "basic_result"
        private const val KEY_PREVIEW = "basic_preview"
        private const val KEY_SHOWN = "basic_shown"
    }
}
