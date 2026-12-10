package com.example.feature.unit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.UnitCategory
import com.example.domain.engine.UnitConversionItem
import com.example.domain.engine.UnitConverterEngine
import com.example.domain.engine.UnitDefinition
import com.example.domain.model.CalculatorType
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

data class UnitUiState(
    val category: UnitCategory = UnitCategory.LENGTH,
    val fromUnit: UnitDefinition,
    val toUnit: UnitDefinition,
    val inputText: String = "",
    val convertedOutput: String = "",
    val allConversions: List<UnitConversionItem> = emptyList()
)

@OptIn(FlowPreview::class)
@HiltViewModel
class UnitConverterViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: UnitConverterEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 6
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<UnitUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value)
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                precision = settings.decimalPrecision
                recompute(_state.value)
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.UNIT) {
                    historyReuseBus.consume(CalculatorType.UNIT)?.let { consumed ->
                        // Format: "<val> <fromSymbol> → <toSymbol>"
                        val regex = Regex("""^\s*(-?\d+(?:\.\d+)?)\s+(.+?)\s*→\s*(.+?)\s*$""")
                        val match = regex.find(consumed.expression)
                        if (match != null) {
                            val num = match.groupValues[1]
                            val fromSym = match.groupValues[2].trim()
                            val toSym = match.groupValues[3].trim()
                            val fromDef = UnitConverterEngine.allUnits.find {
                                it.id.equals(fromSym, true) || it.symbol.equals(fromSym, true)
                            }
                            val toDef = fromDef?.let { f ->
                                engine.unitsFor(f.category).find {
                                    it.id.equals(toSym, true) || it.symbol.equals(toSym, true)
                                }
                            }
                            if (fromDef != null && toDef != null) {
                                recompute(
                                    UnitUiState(
                                        category = fromDef.category,
                                        fromUnit = fromDef,
                                        toUnit = toDef,
                                        inputText = num
                                    )
                                )
                            }
                        }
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

    fun applyInitialCategory(categoryName: String?) {
        if (categoryName.isNullOrBlank()) return
        val cat = UnitCategory.entries.find { it.name == categoryName } ?: return
        if (_state.value.category != cat) {
            selectCategory(cat)
        }
    }

    fun selectCategory(category: UnitCategory) {
        val units = engine.unitsFor(category)
        if (units.size < 2) return
        val from = defaultFromFor(category, units)
        val to = defaultToFor(category, units, from)
        val cur = _state.value
        recompute(
            cur.copy(
                category = category,
                fromUnit = from,
                toUnit = to
            ),
            userEdited = cur.inputText.isNotBlank()
        )
    }

    fun selectFromUnit(unit: UnitDefinition) {
        val cur = _state.value
        val nextTo = if (unit.id == cur.toUnit.id) cur.fromUnit else cur.toUnit
        recompute(cur.copy(fromUnit = unit, toUnit = nextTo), userEdited = cur.inputText.isNotBlank())
    }

    fun selectToUnit(unit: UnitDefinition) {
        val cur = _state.value
        val nextFrom = if (unit.id == cur.fromUnit.id) cur.toUnit else cur.fromUnit
        recompute(cur.copy(fromUnit = nextFrom, toUnit = unit), userEdited = cur.inputText.isNotBlank())
    }

    fun swapUnits() {
        val cur = _state.value
        recompute(cur.copy(fromUnit = cur.toUnit, toUnit = cur.fromUnit), userEdited = cur.inputText.isNotBlank())
    }

    fun onDigit(ch: Char) {
        val current = _state.value.inputText
        val next = when {
            current.isEmpty() || current == "0" -> ch.toString()
            current == "-0" -> "-$ch"
            current.length < 18 -> current + ch
            else -> current
        }
        recompute(_state.value.copy(inputText = next), userEdited = true)
    }

    fun onDecimal() {
        val current = _state.value.inputText
        val next = when {
            current.isEmpty() || current == "-" -> "${current}0."
            !current.contains('.') -> "$current."
            else -> current
        }
        recompute(_state.value.copy(inputText = next), userEdited = true)
    }

    fun toggleSign() {
        val cur = _state.value
        if (cur.category != UnitCategory.TEMPERATURE) return
        val next = when {
            cur.inputText.startsWith("-") -> cur.inputText.drop(1)
            cur.inputText.isEmpty() || cur.inputText == "0" -> "-"
            else -> "-${cur.inputText}"
        }
        recompute(cur.copy(inputText = next), userEdited = next.isNotBlank() && next != "-")
    }

    fun onBackspace() {
        val current = _state.value.inputText
        val next = if (current.length <= 1 || (current.startsWith("-") && current.length == 2)) {
            ""
        } else {
            current.dropLast(1)
        }
        recompute(_state.value.copy(inputText = next), userEdited = next.isNotBlank())
    }

    fun onClear() {
        recompute(_state.value.copy(inputText = ""), userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.UNIT,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.UNIT,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val cleanInput = cur.inputText
        if (cleanInput.isBlank() || cleanInput == "-" || cleanInput == "." || cur.convertedOutput.isBlank()) return null
        val expr = "$cleanInput ${cur.fromUnit.symbol} → ${cur.toUnit.symbol}"
        val res = "${cur.convertedOutput} ${cur.toUnit.symbol}"
        return expr to res
    }

    private fun recompute(base: UnitUiState, userEdited: Boolean = false) {
        val sanitized = if (base.category != UnitCategory.TEMPERATURE && base.inputText.startsWith("-")) {
            base.inputText.removePrefix("-")
        } else {
            base.inputText
        }
        val valid = sanitized.isNotBlank() && sanitized != "-" && sanitized != "."
        val output = if (valid) engine.convert(sanitized, base.fromUnit, base.toUnit, precision) ?: "" else ""
        val breakdown = if (valid) engine.convertAll(sanitized, base.fromUnit, precision.coerceAtMost(4)) else emptyList()
        val updated = base.copy(
            inputText = sanitized,
            convertedOutput = output,
            allConversions = breakdown
        )
        _state.value = updated
        savedStateHandle[KEY_CAT] = updated.category.name
        savedStateHandle[KEY_FROM] = updated.fromUnit.id
        savedStateHandle[KEY_TO] = updated.toUnit.id
        savedStateHandle[KEY_INPUT] = updated.inputText
        if (userEdited && valid) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): UnitUiState {
        val cat = savedStateHandle.get<String>(KEY_CAT)?.let { n ->
            UnitCategory.entries.find { it.name == n }
        } ?: UnitCategory.LENGTH
        val units = engine.unitsFor(cat)
        val from = savedStateHandle.get<String>(KEY_FROM)?.let { id -> units.find { it.id == id } }
            ?: defaultFromFor(cat, units)
        val to = savedStateHandle.get<String>(KEY_TO)?.let { id -> units.find { it.id == id } }
            ?: defaultToFor(cat, units, from)
        val input = savedStateHandle.get<String>(KEY_INPUT) ?: ""
        return UnitUiState(
            category = cat,
            fromUnit = from,
            toUnit = to,
            inputText = input
        )
    }

    private fun defaultFromFor(category: UnitCategory, units: List<UnitDefinition>): UnitDefinition =
        when (category) {
            UnitCategory.LENGTH -> units.find { it.id == "m" } ?: units.first()
            UnitCategory.MASS -> units.find { it.id == "kg" } ?: units.first()
            UnitCategory.AREA -> units.find { it.id == "katha" } ?: units.first()
            UnitCategory.TEMPERATURE -> units.find { it.id == "c" } ?: units.first()
            UnitCategory.VOLUME -> units.find { it.id == "l" } ?: units.first()
            UnitCategory.SPEED -> units.find { it.id == "kmh" } ?: units.first()
            UnitCategory.DATA -> units.find { it.id == "gb" } ?: units.first()
        }

    private fun defaultToFor(
        category: UnitCategory,
        units: List<UnitDefinition>,
        from: UnitDefinition
    ): UnitDefinition {
        val preferredId = when (category) {
            UnitCategory.LENGTH -> "ft"
            UnitCategory.MASS -> "lb"
            UnitCategory.AREA -> "sqft"
            UnitCategory.TEMPERATURE -> "f"
            UnitCategory.VOLUME -> "ml"
            UnitCategory.SPEED -> "mph"
            UnitCategory.DATA -> "mb"
        }
        return units.find { it.id == preferredId && it.id != from.id }
            ?: units.first { it.id != from.id }
    }

    companion object {
        private const val KEY_CAT = "unit_cat"
        private const val KEY_FROM = "unit_from"
        private const val KEY_TO = "unit_to"
        private const val KEY_INPUT = "unit_input"
    }
}
