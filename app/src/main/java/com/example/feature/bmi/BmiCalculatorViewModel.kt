package com.example.feature.bmi

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.BmiCalculatorEngine
import com.example.domain.engine.BmiHeightUnit
import com.example.domain.engine.BmiResult
import com.example.domain.engine.BmiSex
import com.example.domain.engine.BmiWeightUnit
import com.example.domain.engine.BmrResult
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
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

data class BmiUiState(
    val weightText: String = "",
    val weightUnit: BmiWeightUnit = BmiWeightUnit.KG,
    val heightCmText: String = "",
    val feetText: String = "",
    val inchesText: String = "",
    val heightUnit: BmiHeightUnit = BmiHeightUnit.CM,
    val ageText: String = "",
    val sex: BmiSex = BmiSex.MALE,
    val result: BmiResult? = null,
    val bmrResult: BmrResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class BmiCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: BmiCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<BmiUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value, userEdited = false)
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.BMI) {
                    historyReuseBus.consume(CalculatorType.BMI)?.let { consumed ->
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
        val wMatch = Regex("""(\d+(?:\.\d+)?)\s*(kg|lb)""", RegexOption.IGNORE_CASE).find(expr)
        val cmMatch = Regex("""(\d+(?:\.\d+)?)\s*cm""", RegexOption.IGNORE_CASE).find(expr)
        val ftInMatch = Regex("""(\d+)\s*ft\s*(\d+(?:\.\d+)?)\s*in""", RegexOption.IGNORE_CASE).find(expr)

        var next = _state.value
        if (wMatch != null) {
            val unit = if (wMatch.groupValues[2].equals("lb", true)) BmiWeightUnit.LB else BmiWeightUnit.KG
            next = next.copy(weightText = wMatch.groupValues[1], weightUnit = unit)
        }
        if (cmMatch != null) {
            next = next.copy(heightUnit = BmiHeightUnit.CM, heightCmText = cmMatch.groupValues[1])
        } else if (ftInMatch != null) {
            next = next.copy(
                heightUnit = BmiHeightUnit.FT_IN,
                feetText = ftInMatch.groupValues[1],
                inchesText = ftInMatch.groupValues[2]
            )
        }
        recompute(next, userEdited = false)
    }

    fun setWeight(raw: String) {
        recompute(_state.value.copy(weightText = sanitizeDecimal(raw, 6)), userEdited = true)
    }

    fun adjustWeight(delta: Double) {
        val fallback = if (_state.value.weightUnit == BmiWeightUnit.KG) 60.0 else 130.0
        val current = _state.value.weightText.toDoubleOrNull()
        val updated = ((current ?: (fallback - delta)) + delta).coerceIn(1.0, 500.0)
        val formatted = BigDecimal.valueOf(updated).setScale(1, RoundingMode.HALF_UP)
            .stripTrailingZeros().toPlainString()
        recompute(_state.value.copy(weightText = formatted), userEdited = true)
    }

    fun setWeightUnit(unit: BmiWeightUnit) {
        val cur = _state.value
        if (cur.weightUnit == unit) return
        val currentVal = cur.weightText.toDoubleOrNull()
        val converted = if (currentVal != null && currentVal > 0) {
            val v = if (unit == BmiWeightUnit.LB) currentVal / 0.45359237 else currentVal * 0.45359237
            BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        } else {
            cur.weightText
        }
        recompute(cur.copy(weightUnit = unit, weightText = converted), userEdited = true)
    }

    fun setHeightUnit(unit: BmiHeightUnit) {
        val cur = _state.value
        if (cur.heightUnit == unit) return
        val updated = if (unit == BmiHeightUnit.FT_IN) {
            val cm = cur.heightCmText.toDoubleOrNull()
            if (cm != null && cm > 0.0) {
                val totalInches = (cm / 2.54).coerceIn(12.0, 118.0)
                val ft = (totalInches / 12.0).toInt()
                val inch = kotlin.math.round(totalInches - ft * 12).toInt().let { if (it >= 12) 11 else it }
                cur.copy(heightUnit = unit, feetText = ft.toString(), inchesText = inch.toString())
            } else {
                cur.copy(heightUnit = unit, feetText = "", inchesText = "")
            }
        } else {
            val ft = cur.feetText.toDoubleOrNull()
            val inch = cur.inchesText.toDoubleOrNull() ?: 0.0
            if (ft != null && (ft > 0.0 || inch > 0.0)) {
                val cm = kotlin.math.round((ft * 12.0 + inch) * 2.54).toInt().coerceIn(50, 260)
                cur.copy(heightUnit = unit, heightCmText = cm.toString())
            } else {
                cur.copy(heightUnit = unit, heightCmText = "")
            }
        }
        recompute(updated, userEdited = true)
    }

    fun setHeightCm(raw: String) {
        recompute(_state.value.copy(heightCmText = sanitizeDecimal(raw, 5)), userEdited = true)
    }

    fun adjustHeightCm(delta: Double) {
        val current = _state.value.heightCmText.toDoubleOrNull()
        val updated = ((current ?: (165.0 - delta)) + delta).coerceIn(30.0, 280.0)
        val formatted = BigDecimal.valueOf(updated).setScale(1, RoundingMode.HALF_UP)
            .stripTrailingZeros().toPlainString()
        recompute(_state.value.copy(heightCmText = formatted), userEdited = true)
    }

    fun setFeet(raw: String) {
        val digits = DigitFormatter.fromBanglaDigits(raw).filter { it.isDigit() }.take(1)
        recompute(_state.value.copy(feetText = digits), userEdited = true)
    }

    fun setInches(raw: String) {
        recompute(_state.value.copy(inchesText = sanitizeDecimal(raw, 4)), userEdited = true)
    }

    fun setAgeYears(raw: String) {
        val digits = DigitFormatter.fromBanglaDigits(raw).filter { it.isDigit() }.take(3)
        recompute(_state.value.copy(ageText = digits), userEdited = false)
    }

    fun setSex(sex: BmiSex) {
        recompute(_state.value.copy(sex = sex), userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.BMI,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.BMI,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val res = cur.result ?: return null
        val wStr = "${cur.weightText.ifEmpty { "0" }} ${if (cur.weightUnit == BmiWeightUnit.KG) "kg" else "lb"}"
        val hStr = if (cur.heightUnit == BmiHeightUnit.CM) {
            "${cur.heightCmText.ifEmpty { "0" }} cm"
        } else {
            "${cur.feetText.ifEmpty { "0" }} ft ${cur.inchesText.ifEmpty { "0" }} in"
        }
        return "$wStr / $hStr" to "BMI ${res.bmiFormatted} (${res.category.name.lowercase().replaceFirstChar { it.uppercase() }})"
    }

    private fun sanitizeDecimal(raw: String, maxLen: Int): String {
        val normalized = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for (ch in normalized) {
                if (ch.isDigit()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= maxLen) break
            }
        }
    }

    private fun recompute(base: BmiUiState, userEdited: Boolean) {
        val res = engine.calculate(
            rawWeight = base.weightText,
            weightUnit = base.weightUnit,
            rawHeightCm = base.heightCmText,
            rawFeet = base.feetText,
            rawInches = base.inchesText,
            heightUnit = base.heightUnit
        )
        val bmr = res?.let { r ->
            engine.calculateBmr(r.weightKg, r.heightCm, base.ageText, base.sex)
        }
        val updated = base.copy(result = res, bmrResult = bmr)
        _state.value = updated
        savedStateHandle[KEY_WEIGHT] = updated.weightText
        savedStateHandle[KEY_W_UNIT] = updated.weightUnit.name
        savedStateHandle[KEY_H_CM] = updated.heightCmText
        savedStateHandle[KEY_FEET] = updated.feetText
        savedStateHandle[KEY_INCHES] = updated.inchesText
        savedStateHandle[KEY_H_UNIT] = updated.heightUnit.name

        if (userEdited && res != null) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): BmiUiState {
        val wUnit = savedStateHandle.get<String>(KEY_W_UNIT)?.let { n ->
            BmiWeightUnit.entries.find { it.name == n }
        } ?: BmiWeightUnit.KG
        val hUnit = savedStateHandle.get<String>(KEY_H_UNIT)?.let { n ->
            BmiHeightUnit.entries.find { it.name == n }
        } ?: BmiHeightUnit.CM
        return BmiUiState(
            weightText = savedStateHandle.get<String>(KEY_WEIGHT) ?: "",
            weightUnit = wUnit,
            heightCmText = savedStateHandle.get<String>(KEY_H_CM) ?: "",
            feetText = savedStateHandle.get<String>(KEY_FEET) ?: "",
            inchesText = savedStateHandle.get<String>(KEY_INCHES) ?: "",
            heightUnit = hUnit
        )
    }

    companion object {
        private const val KEY_WEIGHT = "bmi_weight"
        private const val KEY_W_UNIT = "bmi_w_unit"
        private const val KEY_H_CM = "bmi_h_cm"
        private const val KEY_FEET = "bmi_feet"
        private const val KEY_INCHES = "bmi_inches"
        private const val KEY_H_UNIT = "bmi_h_unit"
    }
}
