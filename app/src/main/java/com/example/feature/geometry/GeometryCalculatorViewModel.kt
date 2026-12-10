package com.example.feature.geometry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.GeometryCalculatorEngine
import com.example.domain.engine.GeometryDimension
import com.example.domain.engine.GeometryResult
import com.example.domain.engine.GeometryShape
import com.example.domain.model.CalculatorType
import com.example.domain.util.DigitFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GeometryUiState(
    val dimension: GeometryDimension = GeometryDimension.SHAPE_2D,
    val shape: GeometryShape = GeometryShape.RECTANGLE,
    val inputA: String = "",
    val inputB: String = "",
    val inputC: String = "",
    val result: GeometryResult? = null
)

@HiltViewModel
class GeometryCalculatorViewModel @Inject constructor(
    private val engine: GeometryCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private var precision: Int = 4
    private val _state = MutableStateFlow(GeometryUiState())
    val state: StateFlow<GeometryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                precision = settings.decimalPrecision.coerceIn(2, 6)
                recompute()
            }
        }
    }

    fun selectDimension(dim: GeometryDimension) {
        val defaultShape = GeometryShape.entries.first { it.dimension == dim }
        _state.value = GeometryUiState(dimension = dim, shape = defaultShape)
    }

    fun selectShape(shape: GeometryShape) {
        _state.value = GeometryUiState(dimension = shape.dimension, shape = shape)
    }

    fun setInputA(raw: String) = updateInputs(a = sanitizePositiveDecimal(raw))
    fun setInputB(raw: String) = updateInputs(b = sanitizePositiveDecimal(raw))
    fun setInputC(raw: String) = updateInputs(c = sanitizePositiveDecimal(raw))

    fun clearInputs() {
        _state.value = _state.value.copy(inputA = "", inputB = "", inputC = "", result = null)
    }

    fun saveSnapshotToHistory(): Boolean {
        val s = _state.value
        val valid = s.result as? GeometryResult.Valid ?: return false
        val inputs = listOf(s.inputA, s.inputB, s.inputC).filter { it.isNotBlank() }.joinToString(", ")
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.GEOMETRY,
                expression = "${s.shape.name}: $inputs",
                result = valid.primary.valueFormatted
            )
        }
        return true
    }

    private fun updateInputs(
        a: String = _state.value.inputA,
        b: String = _state.value.inputB,
        c: String = _state.value.inputC
    ) {
        _state.value = _state.value.copy(inputA = a, inputB = b, inputC = c)
        recompute()
    }

    private fun recompute() {
        val s = _state.value
        val result = engine.calculate(
            shape = s.shape,
            a = s.inputA.toDoubleOrNull(),
            b = s.inputB.toDoubleOrNull(),
            c = s.inputC.toDoubleOrNull(),
            precision = precision
        )
        _state.value = s.copy(result = result)
    }

    private fun sanitizePositiveDecimal(raw: String): String {
        val normalized = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for (ch in normalized) {
                if (ch.isDigit()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= 12) break
            }
        }
    }
}
