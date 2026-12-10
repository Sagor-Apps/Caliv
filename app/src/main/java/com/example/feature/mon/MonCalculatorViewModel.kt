package com.example.feature.mon

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.MonCalculatorEngine
import com.example.domain.engine.MonConversionMode
import com.example.domain.engine.MonConversionResult
import com.example.domain.engine.MonPriceUnit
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

data class MonUiState(
    val inputText: String = "",
    val mode: MonConversionMode = MonConversionMode.KG_TO_MON,
    val kgPerMonText: String = "40",
    val priceText: String = "",
    val priceUnit: MonPriceUnit = MonPriceUnit.PER_MON,
    val result: MonConversionResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class MonCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: MonCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 6
    private val hasSavedHandleState = savedStateHandle.contains(KEY_INPUT)
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<MonUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(
            input = _state.value.inputText,
            mode = _state.value.mode,
            kgPerMon = _state.value.kgPerMonText,
            priceText = _state.value.priceText,
            priceUnit = _state.value.priceUnit,
            userEdited = false
        )
        if (!hasSavedHandleState) {
            viewModelScope.launch {
                val kgPerMon = settingsRepository.loadMonKgPerMon()
                val cur = _state.value
                recompute(
                    input = cur.inputText,
                    mode = cur.mode,
                    kgPerMon = kgPerMon,
                    priceText = cur.priceText,
                    priceUnit = cur.priceUnit,
                    userEdited = false
                )
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                precision = settings.decimalPrecision
                val cur = _state.value
                recompute(
                    input = cur.inputText,
                    mode = cur.mode,
                    kgPerMon = cur.kgPerMonText,
                    priceText = cur.priceText,
                    priceUnit = cur.priceUnit,
                    userEdited = false
                )
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.MON) {
                    historyReuseBus.consume(CalculatorType.MON)?.let { consumed ->
                        val nums = Regex("""\d+(?:\.\d+)?""").findAll(consumed.expression)
                            .map { it.value }.toList()
                        val numeric = nums.firstOrNull() ?: ""
                        val mode = if (consumed.expression.contains("Mon", ignoreCase = true) &&
                            consumed.expression.indexOf("Mon") < consumed.expression.indexOf("kg")
                                .let { if (it == -1) Int.MAX_VALUE else it }
                        ) {
                            MonConversionMode.MON_TO_KG
                        } else {
                            MonConversionMode.KG_TO_MON
                        }
                        val priceMatch = Regex("""@\s*(\d+(?:\.\d+)?)/(kg|Mon)""", RegexOption.IGNORE_CASE)
                            .find(consumed.expression)
                        val parsedPrice = priceMatch?.groupValues?.getOrNull(1) ?: _state.value.priceText
                        val parsedUnit = when (priceMatch?.groupValues?.getOrNull(2)?.lowercase()) {
                            "kg" -> MonPriceUnit.PER_KG
                            "mon" -> MonPriceUnit.PER_MON
                            else -> _state.value.priceUnit
                        }
                        recompute(
                            input = numeric,
                            mode = mode,
                            kgPerMon = _state.value.kgPerMonText,
                            priceText = parsedPrice,
                            priceUnit = parsedUnit,
                            userEdited = false
                        )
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
        viewModelScope.launch {
            settingsRepository.dataClearedSignal.collectLatest {
                recompute(
                    input = "",
                    mode = MonConversionMode.KG_TO_MON,
                    kgPerMon = "40",
                    priceText = "",
                    priceUnit = MonPriceUnit.PER_MON,
                    userEdited = false
                )
            }
        }
    }

    fun setWeightText(raw: String) {
        val clean = sanitizeDecimal(raw, maxLen = 18)
        val cur = _state.value
        recompute(
            input = clean,
            mode = cur.mode,
            kgPerMon = cur.kgPerMonText,
            priceText = cur.priceText,
            priceUnit = cur.priceUnit,
            userEdited = clean.isNotBlank() && clean != "."
        )
    }

    fun setPriceText(raw: String) {
        val clean = sanitizeDecimal(raw, maxLen = 12)
        val cur = _state.value
        recompute(
            input = cur.inputText,
            mode = cur.mode,
            kgPerMon = cur.kgPerMonText,
            priceText = clean,
            priceUnit = cur.priceUnit,
            userEdited = cur.inputText.isNotBlank() && cur.inputText != "."
        )
    }

    fun swapMode() {
        val cur = _state.value
        val nextMode = if (cur.mode == MonConversionMode.KG_TO_MON) {
            MonConversionMode.MON_TO_KG
        } else {
            MonConversionMode.KG_TO_MON
        }
        recompute(
            input = cur.inputText,
            mode = nextMode,
            kgPerMon = cur.kgPerMonText,
            priceText = cur.priceText,
            priceUnit = cur.priceUnit,
            userEdited = cur.inputText.isNotBlank()
        )
    }

    fun setMode(mode: MonConversionMode) {
        val cur = _state.value
        recompute(
            input = cur.inputText,
            mode = mode,
            kgPerMon = cur.kgPerMonText,
            priceText = cur.priceText,
            priceUnit = cur.priceUnit,
            userEdited = cur.inputText.isNotBlank()
        )
    }

    fun setKgPerMon(raw: String) {
        val sanitized = sanitizeDecimal(raw, maxLen = 10)
        val parsed = sanitized.toDoubleOrNull()
        val effective = if (parsed != null && parsed > 0.0) sanitized else "40"
        val cur = _state.value
        viewModelScope.launch {
            settingsRepository.saveMonKgPerMon(effective)
        }
        recompute(
            input = cur.inputText,
            mode = cur.mode,
            kgPerMon = effective,
            priceText = cur.priceText,
            priceUnit = cur.priceUnit,
            userEdited = cur.inputText.isNotBlank()
        )
    }

    fun setPriceUnit(unit: MonPriceUnit) {
        val cur = _state.value
        recompute(
            input = cur.inputText,
            mode = cur.mode,
            kgPerMon = cur.kgPerMonText,
            priceText = cur.priceText,
            priceUnit = unit,
            userEdited = cur.inputText.isNotBlank()
        )
    }

    fun saveToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.MON,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.MON,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val res = cur.result ?: return null
        if (res.inputValue.compareTo(java.math.BigDecimal.ZERO) <= 0) return null
        val baseExpr = if (cur.mode == MonConversionMode.KG_TO_MON) {
            "${cur.inputText} kg → Mon"
        } else {
            "${cur.inputText} Mon → kg"
        }
        val priceSuffix = if (cur.priceText.isNotBlank() && res.totalPriceFormatted != null) {
            val unitStr = if (cur.priceUnit == MonPriceUnit.PER_KG) "kg" else "Mon"
            " @ ${cur.priceText}/$unitStr"
        } else {
            ""
        }
        val expr = "$baseExpr$priceSuffix"
        val outBase = if (cur.mode == MonConversionMode.KG_TO_MON) {
            "${res.primaryFormatted} Mon (${res.breakdown.mon}m ${res.breakdown.ser}s ${res.breakdown.chhatak}ch)"
        } else {
            "${res.primaryFormatted} kg"
        }
        val out = if (res.totalPriceFormatted != null) {
            "$outBase • ${res.totalPriceFormatted}"
        } else {
            outBase
        }
        return expr to out
    }

    private fun sanitizeDecimal(raw: String, maxLen: Int): String {
        val normalized = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for (ch in normalized) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= maxLen) break
            }
        }
    }

    private fun recompute(
        input: String,
        mode: MonConversionMode,
        kgPerMon: String,
        priceText: String,
        priceUnit: MonPriceUnit,
        userEdited: Boolean
    ) {
        val res = engine.convert(
            rawInput = input,
            mode = mode,
            precision = precision,
            kgPerMonRaw = kgPerMon,
            priceRaw = priceText,
            priceUnit = priceUnit
        )
        _state.value = MonUiState(
            inputText = input,
            mode = mode,
            kgPerMonText = kgPerMon,
            priceText = priceText,
            priceUnit = priceUnit,
            result = res
        )
        savedStateHandle[KEY_INPUT] = input
        savedStateHandle[KEY_MODE] = mode.name
        savedStateHandle[KEY_KG_PER_MON] = kgPerMon
        savedStateHandle[KEY_PRICE] = priceText
        savedStateHandle[KEY_PRICE_UNIT] = priceUnit.name

        if (userEdited && res != null && res.inputValue.compareTo(java.math.BigDecimal.ZERO) > 0) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): MonUiState {
        val input = savedStateHandle.get<String>(KEY_INPUT) ?: ""
        val modeName = savedStateHandle.get<String>(KEY_MODE)
        val mode = MonConversionMode.entries.find { it.name == modeName } ?: MonConversionMode.KG_TO_MON
        val kgPerMon = savedStateHandle.get<String>(KEY_KG_PER_MON) ?: "40"
        val priceText = savedStateHandle.get<String>(KEY_PRICE) ?: ""
        val priceUnitName = savedStateHandle.get<String>(KEY_PRICE_UNIT)
        val priceUnit = MonPriceUnit.entries.find { it.name == priceUnitName } ?: MonPriceUnit.PER_MON
        return MonUiState(
            inputText = input,
            mode = mode,
            kgPerMonText = kgPerMon,
            priceText = priceText,
            priceUnit = priceUnit
        )
    }

    companion object {
        private const val KEY_INPUT = "mon_input"
        private const val KEY_MODE = "mon_mode"
        private const val KEY_KG_PER_MON = "mon_kg_per_mon"
        private const val KEY_PRICE = "mon_price"
        private const val KEY_PRICE_UNIT = "mon_price_unit"
    }
}
