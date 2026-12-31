package com.example.feature.time

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.HmsDuration
import com.example.domain.engine.TimeBreakdown
import com.example.domain.engine.TimeCalculatorEngine
import com.example.domain.engine.TimeUnitOption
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
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject

enum class TimeCalcTab {
    ADD_SUB,
    DIFFERENCE,
    CONVERT
}

data class TimeUiState(
    val activeTab: TimeCalcTab = TimeCalcTab.ADD_SUB,
    // Add/Sub HMS
    val isAddMode: Boolean = true,
    val h1: String = "",
    val m1: String = "",
    val s1: String = "",
    val h2: String = "",
    val m2: String = "",
    val s2: String = "",
    val hmsResult: TimeBreakdown? = null,
    // Difference
    val startDateTime: LocalDateTime? = null,
    val endDateTime: LocalDateTime? = null,
    val is24Hour: Boolean = true,
    val diffResult: TimeBreakdown? = null,
    // Unit convert
    val convertInput: String = "",
    val fromUnit: TimeUnitOption = TimeUnitOption.SECONDS,
    val toUnit: TimeUnitOption = TimeUnitOption.HOURS,
    val convertedOutput: String = "",
    val allConversions: Map<TimeUnitOption, String> = emptyMap()
)

@OptIn(FlowPreview::class)
@HiltViewModel
class TimeCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: TimeCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 6
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<TimeUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recomputeAll()
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                precision = settings.decimalPrecision
                recomputeAll()
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.TIME) {
                    historyReuseBus.consume(CalculatorType.TIME)?.let { consumed ->
                        restoreFromHistoryExpression(consumed.expression)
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

    private fun restoreFromHistoryExpression(expr: String) {
        val hmsMatch = Regex("""^\s*(\d+)h\s+(\d+)m\s+(\d+)s\s*([+−-])\s*(\d+)h\s+(\d+)m\s+(\d+)s\s*$""").find(expr)
        if (hmsMatch != null) {
            updateState(
                _state.value.copy(
                    activeTab = TimeCalcTab.ADD_SUB,
                    isAddMode = hmsMatch.groupValues[4] == "+",
                    h1 = hmsMatch.groupValues[1],
                    m1 = hmsMatch.groupValues[2],
                    s1 = hmsMatch.groupValues[3],
                    h2 = hmsMatch.groupValues[5],
                    m2 = hmsMatch.groupValues[6],
                    s2 = hmsMatch.groupValues[7]
                ),
                recompute = true
            )
            return
        }

        val diffMatch = Regex("""^\s*(\d{4}-\d{2}-\d{2})\s+(\d{2}:\d{2}(?::\d{2})?)\s*→\s*(\d{4}-\d{2}-\d{2})\s+(\d{2}:\d{2}(?::\d{2})?)\s*$""").find(expr)
        if (diffMatch != null) {
            val start = runCatching { LocalDateTime.parse("${diffMatch.groupValues[1]}T${diffMatch.groupValues[2]}") }.getOrNull()
            val end = runCatching { LocalDateTime.parse("${diffMatch.groupValues[3]}T${diffMatch.groupValues[4]}") }.getOrNull()
            if (start != null && end != null) {
                updateState(
                    _state.value.copy(
                        activeTab = TimeCalcTab.DIFFERENCE,
                        startDateTime = start,
                        endDateTime = end
                    ),
                    recompute = true
                )
                return
            }
        }

        val convMatch = Regex("""^\s*(\d+(?:\.\d+)?)\s+(\S+)\s*→\s*(\S+)\s*$""").find(expr)
        if (convMatch != null) {
            val fromU = TimeUnitOption.entries.find { it.name.equals(convMatch.groupValues[2], true) }
            val toU = TimeUnitOption.entries.find { it.name.equals(convMatch.groupValues[3], true) }
            if (fromU != null && toU != null) {
                updateState(
                    _state.value.copy(
                        activeTab = TimeCalcTab.CONVERT,
                        convertInput = convMatch.groupValues[1],
                        fromUnit = fromU,
                        toUnit = toU
                    ),
                    recompute = true
                )
            }
        }
    }

    fun selectTab(tab: TimeCalcTab) {
        updateState(_state.value.copy(activeTab = tab))
    }

    fun setAddMode(isAdd: Boolean) {
        val cur = _state.value
        val hasHmsInput = cur.h1.isNotEmpty() || cur.m1.isNotEmpty() || cur.s1.isNotEmpty() ||
            cur.h2.isNotEmpty() || cur.m2.isNotEmpty() || cur.s2.isNotEmpty()
        updateState(cur.copy(isAddMode = isAdd), recompute = true, userEdited = hasHmsInput)
    }

    fun updateHms1(h: String? = null, m: String? = null, s: String? = null) {
        val cur = _state.value
        updateState(
            cur.copy(
                h1 = h?.let { com.example.domain.util.DigitFormatter.fromBanglaDigits(it).filter { c -> c.isDigit() }.take(4) } ?: cur.h1,
                m1 = m?.let { com.example.domain.util.DigitFormatter.fromBanglaDigits(it).filter { c -> c.isDigit() }.take(3) } ?: cur.m1,
                s1 = s?.let { com.example.domain.util.DigitFormatter.fromBanglaDigits(it).filter { c -> c.isDigit() }.take(3) } ?: cur.s1
            ),
            recompute = true,
            userEdited = true
        )
    }

    fun updateHms2(h: String? = null, m: String? = null, s: String? = null) {
        val cur = _state.value
        updateState(
            cur.copy(
                h2 = h?.let { com.example.domain.util.DigitFormatter.fromBanglaDigits(it).filter { c -> c.isDigit() }.take(4) } ?: cur.h2,
                m2 = m?.let { com.example.domain.util.DigitFormatter.fromBanglaDigits(it).filter { c -> c.isDigit() }.take(3) } ?: cur.m2,
                s2 = s?.let { com.example.domain.util.DigitFormatter.fromBanglaDigits(it).filter { c -> c.isDigit() }.take(3) } ?: cur.s2
            ),
            recompute = true,
            userEdited = true
        )
    }

    fun setStartDateTime(dt: LocalDateTime) {
        val cur = _state.value
        updateState(cur.copy(startDateTime = dt), recompute = true, userEdited = cur.endDateTime != null)
    }

    fun setEndDateTime(dt: LocalDateTime) {
        val cur = _state.value
        updateState(cur.copy(endDateTime = dt), recompute = true, userEdited = cur.startDateTime != null)
    }

    fun toggle24Hour() {
        updateState(_state.value.copy(is24Hour = !_state.value.is24Hour))
    }

    fun setConvertInput(raw: String) {
        val normalized = com.example.domain.util.DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        val filtered = buildString {
            for (ch in normalized) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= 16) break
            }
        }
        updateState(_state.value.copy(convertInput = filtered), recompute = true, userEdited = filtered.isNotEmpty())
    }

    fun setFromUnit(unit: TimeUnitOption) {
        val cur = _state.value
        updateState(cur.copy(fromUnit = unit), recompute = true, userEdited = cur.convertInput.isNotBlank())
    }

    fun setToUnit(unit: TimeUnitOption) {
        val cur = _state.value
        updateState(cur.copy(toUnit = unit), recompute = true, userEdited = cur.convertInput.isNotBlank())
    }

    fun swapConvertUnits() {
        val cur = _state.value
        updateState(
            cur.copy(fromUnit = cur.toUnit, toUnit = cur.fromUnit),
            recompute = true,
            userEdited = cur.convertInput.isNotBlank()
        )
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(CalculatorType.TIME, payload.first, payload.second)
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(CalculatorType.TIME, payload.first, payload.second)
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        return when (cur.activeTab) {
            TimeCalcTab.ADD_SUB -> {
                val b = cur.hmsResult ?: return null
                val op = if (cur.isAddMode) "+" else "−"
                val e = "${cur.h1.ifEmpty { "0" }}h ${cur.m1.ifEmpty { "0" }}m ${cur.s1.ifEmpty { "0" }}s $op ${cur.h2.ifEmpty { "0" }}h ${cur.m2.ifEmpty { "0" }}m ${cur.s2.ifEmpty { "0" }}s"
                val sign = if (b.isNegative) "-" else ""
                val r = "${sign}${b.totalHours}h ${b.minutes}m ${b.seconds}s (${b.totalSeconds}s)"
                e to r
            }
            TimeCalcTab.DIFFERENCE -> {
                val start = cur.startDateTime ?: return null
                val end = cur.endDateTime ?: return null
                val b = cur.diffResult ?: return null
                val e = "${start.toLocalDate()} ${start.toLocalTime()} → ${end.toLocalDate()} ${end.toLocalTime()}"
                val sign = if (b.isNegative) "-" else ""
                val r = "${sign}${b.days}d ${b.hours}h ${b.minutes}m ${b.seconds}s (${b.totalSeconds}s)"
                e to r
            }
            TimeCalcTab.CONVERT -> {
                if (cur.convertInput.isBlank() || cur.convertedOutput.isBlank()) return null
                val e = "${cur.convertInput} ${cur.fromUnit.name} → ${cur.toUnit.name}"
                val r = "${cur.convertedOutput} ${cur.toUnit.name}"
                e to r
            }
        }
    }

    private fun recomputeAll() {
        updateState(_state.value, recompute = true)
    }

    private fun updateState(next: TimeUiState, recompute: Boolean = false, userEdited: Boolean = false) {
        val computed = if (recompute) {
            val hasHmsInput = next.h1.isNotEmpty() || next.m1.isNotEmpty() || next.s1.isNotEmpty() ||
                next.h2.isNotEmpty() || next.m2.isNotEmpty() || next.s2.isNotEmpty()
            val hmsRes = if (hasHmsInput) {
                val d1 = HmsDuration(
                    next.h1.toLongOrNull() ?: 0L,
                    next.m1.toLongOrNull() ?: 0L,
                    next.s1.toLongOrNull() ?: 0L
                )
                val d2 = HmsDuration(
                    next.h2.toLongOrNull() ?: 0L,
                    next.m2.toLongOrNull() ?: 0L,
                    next.s2.toLongOrNull() ?: 0L
                )
                engine.addOrSubtractHms(d1, d2, next.isAddMode)
            } else {
                null
            }
            val diffRes = if (next.startDateTime != null && next.endDateTime != null) {
                engine.differenceBetween(next.startDateTime, next.endDateTime)
            } else {
                null
            }
            val validConvert = next.convertInput.isNotBlank() && next.convertInput != "."
            val convOut = if (validConvert) {
                engine.convertUnit(next.convertInput, next.fromUnit, next.toUnit, precision) ?: ""
            } else {
                ""
            }
            val allConv = if (validConvert) {
                engine.convertAllUnits(next.convertInput, next.fromUnit, precision.coerceAtMost(6))
            } else {
                emptyMap()
            }
            next.copy(
                hmsResult = hmsRes,
                diffResult = diffRes,
                convertedOutput = convOut,
                allConversions = allConv
            )
        } else {
            next
        }
        _state.value = computed
        if (userEdited) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
        savedStateHandle["time_tab"] = computed.activeTab.name
        savedStateHandle["time_add"] = computed.isAddMode
        savedStateHandle["time_h1"] = computed.h1
        savedStateHandle["time_m1"] = computed.m1
        savedStateHandle["time_s1"] = computed.s1
        savedStateHandle["time_h2"] = computed.h2
        savedStateHandle["time_m2"] = computed.m2
        savedStateHandle["time_s2"] = computed.s2
        if (computed.startDateTime != null) {
            savedStateHandle["time_start"] = computed.startDateTime.toEpochSecond(ZoneOffset.UTC)
        } else {
            savedStateHandle.remove<Long>("time_start")
        }
        if (computed.endDateTime != null) {
            savedStateHandle["time_end"] = computed.endDateTime.toEpochSecond(ZoneOffset.UTC)
        } else {
            savedStateHandle.remove<Long>("time_end")
        }
        savedStateHandle["time_24h"] = computed.is24Hour
        savedStateHandle["time_conv_in"] = computed.convertInput
        savedStateHandle["time_from_u"] = computed.fromUnit.name
        savedStateHandle["time_to_u"] = computed.toUnit.name
    }

    private fun restoreState(): TimeUiState {
        val tab = savedStateHandle.get<String>("time_tab")?.let { n -> TimeCalcTab.entries.find { it.name == n } }
            ?: TimeCalcTab.ADD_SUB
        val startEpoch = savedStateHandle.get<Long>("time_start")
        val endEpoch = savedStateHandle.get<Long>("time_end")
        return TimeUiState(
            activeTab = tab,
            isAddMode = savedStateHandle.get<Boolean>("time_add") ?: true,
            h1 = savedStateHandle.get<String>("time_h1") ?: "",
            m1 = savedStateHandle.get<String>("time_m1") ?: "",
            s1 = savedStateHandle.get<String>("time_s1") ?: "",
            h2 = savedStateHandle.get<String>("time_h2") ?: "",
            m2 = savedStateHandle.get<String>("time_m2") ?: "",
            s2 = savedStateHandle.get<String>("time_s2") ?: "",
            startDateTime = startEpoch?.let { LocalDateTime.ofEpochSecond(it, 0, ZoneOffset.UTC) },
            endDateTime = endEpoch?.let { LocalDateTime.ofEpochSecond(it, 0, ZoneOffset.UTC) },
            is24Hour = savedStateHandle.get<Boolean>("time_24h") ?: true,
            convertInput = savedStateHandle.get<String>("time_conv_in") ?: "",
            fromUnit = savedStateHandle.get<String>("time_from_u")?.let { n -> TimeUnitOption.entries.find { it.name == n } }
                ?: TimeUnitOption.SECONDS,
            toUnit = savedStateHandle.get<String>("time_to_u")?.let { n -> TimeUnitOption.entries.find { it.name == n } }
                ?: TimeUnitOption.HOURS
        )
    }
}
