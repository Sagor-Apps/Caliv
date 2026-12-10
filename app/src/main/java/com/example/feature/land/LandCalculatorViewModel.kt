package com.example.feature.land

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.LandCalculatorEngine
import com.example.domain.engine.LandConversionResult
import com.example.domain.engine.LandStandardPreset
import com.example.domain.engine.LandUnit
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

data class LandUiState(
    val areaInput: String = "",
    val inputUnit: LandUnit = LandUnit.DECIMAL,
    val standardPreset: LandStandardPreset = LandStandardPreset.DHAKA_GOVT,
    val sqFtPerKatha: String = "720",
    val kathaPerBigha: String = "20",
    val priceInput: String = "",
    val priceUnit: LandUnit = LandUnit.DECIMAL,
    val result: LandConversionResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class LandCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: LandCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 4
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<LandUiState> = _state.asStateFlow()
    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            val (sqFtKatha, kathaBigha) = settingsRepository.loadLandStandard()
            val preset = LandStandardPreset.entries.find {
                it != LandStandardPreset.CUSTOM &&
                    it.defaultSqFtPerKatha == sqFtKatha &&
                    it.defaultKathaPerBigha == kathaBigha
            } ?: LandStandardPreset.CUSTOM
            recompute(
                _state.value.copy(
                    standardPreset = preset,
                    sqFtPerKatha = sqFtKatha,
                    kathaPerBigha = kathaBigha
                ),
                userEdited = false
            )
        }
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { s ->
                precision = s.decimalPrecision
                recompute(_state.value, userEdited = false)
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.LAND) {
                    historyReuseBus.consume(CalculatorType.LAND)?.let { consumed ->
                        val num = Regex("""\d+(?:\.\d+)?""").find(consumed.expression)?.value ?: ""
                        val unit = LandUnit.entries.find { consumed.expression.contains(it.name, ignoreCase = true) }
                            ?: _state.value.inputUnit
                        if (num.isNotEmpty()) {
                            recompute(_state.value.copy(areaInput = num, inputUnit = unit), false)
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
        viewModelScope.launch {
            settingsRepository.dataClearedSignal.collectLatest {
                recompute(LandUiState(), userEdited = false)
            }
        }
    }

    fun setArea(raw: String) = recompute(_state.value.copy(areaInput = sanitizeDecimal(raw)), true)
    fun selectInputUnit(u: LandUnit) = recompute(_state.value.copy(inputUnit = u), _state.value.areaInput.isNotBlank())
    fun setPrice(raw: String) = recompute(_state.value.copy(priceInput = sanitizeDecimal(raw)), _state.value.areaInput.isNotBlank())
    fun selectPriceUnit(u: LandUnit) = recompute(_state.value.copy(priceUnit = u), _state.value.areaInput.isNotBlank())

    fun selectPreset(preset: LandStandardPreset) {
        if (preset == LandStandardPreset.CUSTOM) {
            recompute(_state.value.copy(standardPreset = preset), false)
        } else {
            val next = _state.value.copy(
                standardPreset = preset,
                sqFtPerKatha = preset.defaultSqFtPerKatha,
                kathaPerBigha = preset.defaultKathaPerBigha
            )
            recompute(next, false)
            viewModelScope.launch {
                settingsRepository.saveLandStandard(preset.defaultSqFtPerKatha, preset.defaultKathaPerBigha)
            }
        }
    }

    fun setCustomSqFtPerKatha(raw: String) {
        val clean = sanitizeDecimal(raw, 8)
        val next = _state.value.copy(standardPreset = LandStandardPreset.CUSTOM, sqFtPerKatha = clean)
        recompute(next, false)
        if (clean.toDoubleOrNull()?.let { it > 0 } == true) {
            viewModelScope.launch { settingsRepository.saveLandStandard(clean, next.kathaPerBigha) }
        }
    }

    fun setCustomKathaPerBigha(raw: String) {
        val clean = sanitizeDecimal(raw, 6)
        val next = _state.value.copy(standardPreset = LandStandardPreset.CUSTOM, kathaPerBigha = clean)
        recompute(next, false)
        if (clean.toDoubleOrNull()?.let { it > 0 } == true) {
            viewModelScope.launch { settingsRepository.saveLandStandard(next.sqFtPerKatha, clean) }
        }
    }

    fun clearAll() {
        recompute(_state.value.copy(areaInput = "", priceInput = ""), userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.LAND,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.LAND,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val res = cur.result ?: return null
        if (cur.areaInput.isBlank()) return null
        val summary = res.totalValueFormatted
            ?: "${res.decimalFormatted} Dec • ${res.kathaFormatted} Katha"
        return "${cur.areaInput} ${cur.inputUnit.name}" to summary
    }

    private fun sanitizeDecimal(raw: String, maxLen: Int = 12): String {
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

    private fun recompute(base: LandUiState, userEdited: Boolean) {
        val res = engine.calculate(
            rawArea = base.areaInput,
            inputUnit = base.inputUnit,
            rawSqFtPerKatha = base.sqFtPerKatha,
            rawKathaPerBigha = base.kathaPerBigha,
            rawPricePerUnit = base.priceInput,
            priceUnit = base.priceUnit,
            precision = precision
        )
        val next = base.copy(result = res)
        _state.value = next
        savedStateHandle["land_area"] = next.areaInput
        savedStateHandle["land_unit"] = next.inputUnit.name
        savedStateHandle["land_price"] = next.priceInput
        savedStateHandle["land_punit"] = next.priceUnit.name

        if (userEdited && res != null) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): LandUiState {
        val u = savedStateHandle.get<String>("land_unit")?.let { n -> LandUnit.entries.find { it.name == n } }
            ?: LandUnit.DECIMAL
        val pu = savedStateHandle.get<String>("land_punit")?.let { n -> LandUnit.entries.find { it.name == n } }
            ?: LandUnit.DECIMAL
        return LandUiState(
            areaInput = savedStateHandle.get<String>("land_area") ?: "",
            inputUnit = u,
            priceInput = savedStateHandle.get<String>("land_price") ?: "",
            priceUnit = pu
        )
    }
}
