package com.example.feature.binary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.BaseRepresentations
import com.example.domain.engine.BinaryCalculatorEngine
import com.example.domain.engine.BinaryError
import com.example.domain.engine.BinaryEvalResult
import com.example.domain.engine.BinaryOperation
import com.example.domain.engine.NumberBase
import com.example.domain.engine.WordSize
import com.example.domain.model.CalculatorType
import com.example.ui.navigation.HistoryReuseBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.math.BigInteger
import javax.inject.Inject

data class BinaryUiState(
    val activeBase: NumberBase = NumberBase.DEC,
    val wordSize: WordSize = WordSize.BIT_32,
    val isSigned: Boolean = true,
    val currentInput: String = "0",
    val currentValue: BigInteger = BigInteger.ZERO,
    val representations: BaseRepresentations = BaseRepresentations("0", "0", "0", "0"),
    val pendingLeft: BigInteger? = null,
    val pendingOp: BinaryOperation? = null,
    val expressionPreview: String = "",
    val resetInputOnNextDigit: Boolean = false,
    val error: BinaryError? = null
)

@HiltViewModel
class BinaryCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: BinaryCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<BinaryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.BINARY) {
                    historyReuseBus.consume(CalculatorType.BINARY)?.let { consumed ->
                        val decMatch = Regex("""DEC\s+(-?\d+)""").find(consumed.result)
                        val base = when {
                            consumed.expression.contains("(HEX)") -> NumberBase.HEX
                            consumed.expression.contains("(BIN)") -> NumberBase.BIN
                            consumed.expression.contains("(OCT)") -> NumberBase.OCT
                            else -> NumberBase.DEC
                        }
                        val valueStr = decMatch?.groupValues?.getOrNull(1)
                        val parsedDec = valueStr?.toBigIntegerOrNull()
                        val cur = _state.value
                        if (parsedDec != null) {
                            val masked = engine.maskToWordSize(parsedDec, cur.wordSize)
                            val reps = engine.formatAllBases(masked, cur.wordSize, cur.isSigned)
                            val raw = engine.toRawStringForBase(masked, base, cur.wordSize, cur.isSigned)
                            updateState(
                                cur.copy(
                                    activeBase = base,
                                    currentValue = masked,
                                    currentInput = raw,
                                    representations = reps,
                                    expressionPreview = consumed.expression,
                                    pendingLeft = null,
                                    pendingOp = null,
                                    resetInputOnNextDigit = true,
                                    error = null
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun selectBase(base: NumberBase) {
        val cur = _state.value
        if (cur.activeBase == base) return
        val newInput = engine.toRawStringForBase(cur.currentValue, base, cur.wordSize, cur.isSigned)
        updateState(cur.copy(activeBase = base, currentInput = newInput, error = null))
    }

    fun selectWordSize(wordSize: WordSize) {
        val cur = _state.value
        val masked = engine.maskToWordSize(cur.currentValue, wordSize)
        val reps = engine.formatAllBases(masked, wordSize, cur.isSigned)
        val newInput = engine.toRawStringForBase(masked, cur.activeBase, wordSize, cur.isSigned)
        updateState(
            cur.copy(
                wordSize = wordSize,
                currentValue = masked,
                currentInput = newInput,
                representations = reps,
                error = null
            )
        )
    }

    fun toggleSigned() {
        val cur = _state.value
        val nextSigned = !cur.isSigned
        val reps = engine.formatAllBases(cur.currentValue, cur.wordSize, nextSigned)
        val newInput = engine.toRawStringForBase(cur.currentValue, cur.activeBase, cur.wordSize, nextSigned)
        updateState(
            cur.copy(
                isSigned = nextSigned,
                currentInput = newInput,
                representations = reps,
                error = null
            )
        )
    }

    fun inputSymbol(symbol: Char) {
        val cur = _state.value
        val upper = symbol.uppercaseChar()
        val allowed = when (cur.activeBase) {
            NumberBase.BIN -> upper in '0'..'1'
            NumberBase.OCT -> upper in '0'..'7'
            NumberBase.DEC -> upper in '0'..'9'
            NumberBase.HEX -> upper in '0'..'9' || upper in 'A'..'F'
        }
        if (!allowed) return

        val baseInput = if (cur.resetInputOnNextDigit || cur.error != null || cur.currentInput == "0") {
            upper.toString()
        } else {
            cur.currentInput + upper
        }

        when (val res = engine.parseInput(baseInput, cur.activeBase, cur.wordSize, cur.isSigned)) {
            is BinaryEvalResult.Success -> {
                updateState(
                    cur.copy(
                        currentInput = baseInput,
                        currentValue = res.maskedValue,
                        representations = res.representations,
                        resetInputOnNextDigit = false,
                        error = null
                    )
                )
            }
            is BinaryEvalResult.Failure -> {
                updateState(cur.copy(error = res.error))
            }
        }
    }

    fun toggleSign() {
        val cur = _state.value
        when (val res = engine.toggleSign(cur.currentValue, cur.wordSize, cur.isSigned)) {
            is BinaryEvalResult.Success -> {
                val raw = engine.toRawStringForBase(res.maskedValue, cur.activeBase, cur.wordSize, cur.isSigned)
                updateState(
                    cur.copy(
                        currentValue = res.maskedValue,
                        currentInput = raw,
                        representations = res.representations,
                        error = null
                    )
                )
            }
            is BinaryEvalResult.Failure -> updateState(cur.copy(error = res.error))
        }
    }

    fun applyNot() {
        val cur = _state.value
        when (val res = engine.applyNot(cur.currentValue, cur.wordSize, cur.isSigned)) {
            is BinaryEvalResult.Success -> {
                val raw = engine.toRawStringForBase(res.maskedValue, cur.activeBase, cur.wordSize, cur.isSigned)
                updateState(
                    cur.copy(
                        currentValue = res.maskedValue,
                        currentInput = raw,
                        representations = res.representations,
                        resetInputOnNextDigit = true,
                        error = null
                    )
                )
            }
            is BinaryEvalResult.Failure -> updateState(cur.copy(error = res.error))
        }
    }

    fun applyOperation(op: BinaryOperation) {
        val cur = _state.value
        if (cur.pendingLeft != null && cur.pendingOp != null && !cur.resetInputOnNextDigit) {
            when (val chained = engine.evaluateBinaryOp(cur.pendingLeft, cur.currentValue, cur.pendingOp, cur.wordSize, cur.isSigned)) {
                is BinaryEvalResult.Success -> {
                    val leftLabel = engine.toRawStringForBase(chained.maskedValue, cur.activeBase, cur.wordSize, cur.isSigned)
                    updateState(
                        cur.copy(
                            currentValue = chained.maskedValue,
                            currentInput = leftLabel,
                            representations = chained.representations,
                            pendingLeft = chained.maskedValue,
                            pendingOp = op,
                            expressionPreview = "$leftLabel ${op.symbol}",
                            resetInputOnNextDigit = true,
                            error = null
                        )
                    )
                }
                is BinaryEvalResult.Failure -> updateState(cur.copy(error = chained.error))
            }
        } else {
            val leftLabel = engine.toRawStringForBase(cur.currentValue, cur.activeBase, cur.wordSize, cur.isSigned)
            updateState(
                cur.copy(
                    pendingLeft = cur.currentValue,
                    pendingOp = op,
                    expressionPreview = "$leftLabel ${op.symbol}",
                    resetInputOnNextDigit = true,
                    error = null
                )
            )
        }
    }

    fun evaluate() {
        val cur = _state.value
        val left = cur.pendingLeft ?: return
        val op = cur.pendingOp ?: return
        val leftStr = engine.toRawStringForBase(left, cur.activeBase, cur.wordSize, cur.isSigned)
        val rightStr = engine.toRawStringForBase(cur.currentValue, cur.activeBase, cur.wordSize, cur.isSigned)

        when (val res = engine.evaluateBinaryOp(left, cur.currentValue, op, cur.wordSize, cur.isSigned)) {
            is BinaryEvalResult.Success -> {
                val outRaw = engine.toRawStringForBase(res.maskedValue, cur.activeBase, cur.wordSize, cur.isSigned)
                val fullExpr = "$leftStr ${op.symbol} $rightStr (${cur.activeBase.label})"
                updateState(
                    cur.copy(
                        currentValue = res.maskedValue,
                        currentInput = outRaw,
                        representations = res.representations,
                        pendingLeft = null,
                        pendingOp = null,
                        expressionPreview = "$leftStr ${op.symbol} $rightStr =",
                        resetInputOnNextDigit = true,
                        error = null
                    )
                )
                viewModelScope.launch {
                    historyRepository.recordCalculation(
                        calculatorType = CalculatorType.BINARY,
                        expression = fullExpr,
                        result = "$outRaw (DEC ${res.representations.dec})"
                    )
                }
            }
            is BinaryEvalResult.Failure -> updateState(cur.copy(error = res.error))
        }
    }

    fun backspace() {
        val cur = _state.value
        if (cur.error != null) {
            clearAll()
            return
        }
        val nextInput = if (cur.currentInput.length <= 1 || (cur.currentInput.startsWith("-") && cur.currentInput.length == 2)) {
            "0"
        } else {
            cur.currentInput.dropLast(1)
        }
        when (val res = engine.parseInput(nextInput, cur.activeBase, cur.wordSize, cur.isSigned)) {
            is BinaryEvalResult.Success -> {
                updateState(
                    cur.copy(
                        currentInput = nextInput,
                        currentValue = res.maskedValue,
                        representations = res.representations,
                        resetInputOnNextDigit = false,
                        error = null
                    )
                )
            }
            is BinaryEvalResult.Failure -> updateState(cur.copy(error = res.error))
        }
    }

    fun saveSnapshotToHistory(): Boolean {
        val cur = _state.value
        val raw = engine.toRawStringForBase(cur.currentValue, cur.activeBase, cur.wordSize, cur.isSigned)
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.BINARY,
                expression = "${cur.wordSize.label} (${cur.activeBase.label}): $raw",
                result = "$raw (DEC ${cur.representations.dec})"
            )
        }
        return true
    }

    fun clearAll() {
        val cur = _state.value
        updateState(
            BinaryUiState(
                activeBase = cur.activeBase,
                wordSize = cur.wordSize,
                isSigned = cur.isSigned
            )
        )
    }

    private fun updateState(next: BinaryUiState) {
        _state.value = next
        savedStateHandle["bin_base"] = next.activeBase.name
        savedStateHandle["bin_word"] = next.wordSize.name
        savedStateHandle["bin_signed"] = next.isSigned
        savedStateHandle["bin_val"] = next.currentValue.toString()
        savedStateHandle["bin_input"] = next.currentInput
    }

    private fun restoreState(): BinaryUiState {
        val base = savedStateHandle.get<String>("bin_base")?.let { n -> NumberBase.entries.find { it.name == n } }
            ?: NumberBase.DEC
        val word = savedStateHandle.get<String>("bin_word")?.let { n -> WordSize.entries.find { it.name == n } }
            ?: WordSize.BIT_32
        val signed = savedStateHandle.get<Boolean>("bin_signed") ?: true
        val value = savedStateHandle.get<String>("bin_val")?.toBigIntegerOrNull() ?: BigInteger.ZERO
        val input = savedStateHandle.get<String>("bin_input") ?: "0"
        val reps = engine.formatAllBases(value, word, signed)
        return BinaryUiState(
            activeBase = base,
            wordSize = word,
            isSigned = signed,
            currentInput = input,
            currentValue = value,
            representations = reps
        )
    }
}
