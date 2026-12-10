package com.example.feature.numberwords

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.NumberSystemStandard
import com.example.domain.engine.NumberWordsEngine
import com.example.domain.engine.NumberWordsResult
import com.example.domain.model.CalculatorType
import com.example.domain.util.DigitFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NumberWordsUiState(
    val inputText: String = "",
    val standard: NumberSystemStandard = NumberSystemStandard.SOUTH_ASIAN,
    val currencyMode: Boolean = true,
    val result: NumberWordsResult? = null
)

@HiltViewModel
class NumberWordsViewModel @Inject constructor(
    private val engine: NumberWordsEngine,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(NumberWordsUiState())
    val state: StateFlow<NumberWordsUiState> = _state.asStateFlow()

    fun setInput(raw: String) {
        val normalized = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        val cleaned = buildString {
            for (ch in normalized) {
                if (ch.isDigit()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= 18) break
            }
        }
        _state.value = _state.value.copy(inputText = cleaned)
        recompute()
    }

    fun selectStandard(standard: NumberSystemStandard) {
        _state.value = _state.value.copy(standard = standard)
        recompute()
    }

    fun setCurrencyMode(enabled: Boolean) {
        _state.value = _state.value.copy(currencyMode = enabled)
        recompute()
    }

    fun clear() {
        _state.value = _state.value.copy(inputText = "", result = null)
    }

    fun saveSnapshotToHistory(): Boolean {
        val res = _state.value.result ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.NUMBER_WORDS,
                expression = res.southAsianGrouped,
                result = res.englishWords
            )
        }
        return true
    }

    private fun recompute() {
        val s = _state.value
        _state.value = s.copy(
            result = engine.convert(
                rawInput = s.inputText,
                standard = s.standard,
                currencyMode = s.currencyMode
            )
        )
    }
}
