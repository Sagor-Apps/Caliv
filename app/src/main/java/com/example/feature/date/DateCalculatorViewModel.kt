package com.example.feature.date

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.DateAddSubResult
import com.example.domain.engine.DateCalculatorEngine
import com.example.domain.engine.DateDiffResult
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
import java.time.LocalDate
import javax.inject.Inject

enum class DateCalcTab { DIFFERENCE, ADD_SUB }

data class DateUiState(
    val activeTab: DateCalcTab = DateCalcTab.DIFFERENCE,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val diffResult: DateDiffResult? = null,
    val baseDate: LocalDate = LocalDate.now(),
    val isAdd: Boolean = true,
    val yearsInput: String = "",
    val monthsInput: String = "",
    val weeksInput: String = "",
    val daysInput: String = "",
    val addSubResult: DateAddSubResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class DateCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: DateCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<DateUiState> = _state.asStateFlow()
    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value, userEdited = false)
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.DATE) {
                    historyReuseBus.consume(CalculatorType.DATE)?.let { consumed ->
                        val dates = Regex("""\d{4}-\d{2}-\d{2}""").findAll(consumed.expression)
                            .mapNotNull { runCatching { LocalDate.parse(it.value) }.getOrNull() }
                            .toList()
                        if (dates.size >= 2) {
                            recompute(
                                _state.value.copy(
                                    activeTab = DateCalcTab.DIFFERENCE,
                                    startDate = dates[0],
                                    endDate = dates[1]
                                ),
                                userEdited = false
                            )
                        } else if (dates.size == 1) {
                            recompute(
                                _state.value.copy(
                                    activeTab = DateCalcTab.ADD_SUB,
                                    baseDate = dates[0]
                                ),
                                userEdited = false
                            )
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
    }

    fun selectTab(tab: DateCalcTab) = recompute(_state.value.copy(activeTab = tab), false)

    fun setStartDate(date: LocalDate) {
        val cur = _state.value
        recompute(cur.copy(startDate = date), userEdited = cur.endDate != null)
    }

    fun setEndDate(date: LocalDate) {
        val cur = _state.value
        recompute(cur.copy(endDate = date), userEdited = cur.startDate != null)
    }

    fun swapDiffDates() {
        val cur = _state.value
        recompute(cur.copy(startDate = cur.endDate, endDate = cur.startDate), userEdited = cur.startDate != null && cur.endDate != null)
    }

    fun setBaseDate(date: LocalDate) {
        val cur = _state.value
        val hasOffsets = cur.yearsInput.isNotBlank() || cur.monthsInput.isNotBlank() || cur.weeksInput.isNotBlank() || cur.daysInput.isNotBlank()
        recompute(cur.copy(baseDate = date), userEdited = hasOffsets)
    }

    fun setBaseToday() = setBaseDate(LocalDate.now())
    fun setIsAdd(isAdd: Boolean) {
        val cur = _state.value
        val hasOffsets = cur.yearsInput.isNotBlank() || cur.monthsInput.isNotBlank() || cur.weeksInput.isNotBlank() || cur.daysInput.isNotBlank()
        recompute(cur.copy(isAdd = isAdd), userEdited = hasOffsets)
    }

    fun setYears(raw: String) = recompute(_state.value.copy(yearsInput = sanitizeInt(raw)), userEdited = true)
    fun setMonths(raw: String) = recompute(_state.value.copy(monthsInput = sanitizeInt(raw)), userEdited = true)
    fun setWeeks(raw: String) = recompute(_state.value.copy(weeksInput = sanitizeInt(raw)), userEdited = true)
    fun setDays(raw: String) = recompute(_state.value.copy(daysInput = sanitizeInt(raw)), userEdited = true)

    fun clearActiveTab() {
        val cur = _state.value
        val cleared = when (cur.activeTab) {
            DateCalcTab.DIFFERENCE -> cur.copy(startDate = null, endDate = null)
            DateCalcTab.ADD_SUB -> cur.copy(baseDate = LocalDate.now(), yearsInput = "", monthsInput = "", weeksInput = "", daysInput = "")
        }
        recompute(cleared, userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.DATE,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.DATE,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        return when (cur.activeTab) {
            DateCalcTab.DIFFERENCE -> {
                val s = cur.startDate ?: return null
                val e = cur.endDate ?: return null
                val res = cur.diffResult ?: return null
                "$s ↔ $e" to "${res.years}y ${res.months}m ${res.days}d (${res.totalDays}d)"
            }
            DateCalcTab.ADD_SUB -> {
                val res = cur.addSubResult ?: return null
                val sign = if (cur.isAdd) "+" else "−"
                val y = cur.yearsInput.ifEmpty { "0" }
                val m = cur.monthsInput.ifEmpty { "0" }
                val w = cur.weeksInput.ifEmpty { "0" }
                val d = cur.daysInput.ifEmpty { "0" }
                "${cur.baseDate} $sign ${y}y ${m}m ${w}w ${d}d" to res.resultDate.toString()
            }
        }
    }

    private fun sanitizeInt(raw: String): String {
        val normalized = DigitFormatter.fromBanglaDigits(raw)
        return normalized.filter { it.isDigit() }.take(5)
    }

    private fun recompute(base: DateUiState, userEdited: Boolean) {
        val diff = if (base.startDate != null && base.endDate != null) {
            engine.calculateDifference(base.startDate, base.endDate)
        } else null

        val y = base.yearsInput.toIntOrNull() ?: 0
        val m = base.monthsInput.toIntOrNull() ?: 0
        val w = base.weeksInput.toIntOrNull() ?: 0
        val d = base.daysInput.toIntOrNull() ?: 0
        val hasOffset = base.yearsInput.isNotBlank() || base.monthsInput.isNotBlank() ||
            base.weeksInput.isNotBlank() || base.daysInput.isNotBlank()
        val addSub = if (hasOffset) {
            engine.addOrSubtract(base.baseDate, y, m, w, d, base.isAdd)
        } else null

        val next = base.copy(diffResult = diff, addSubResult = addSub)
        _state.value = next
        savedStateHandle[KEY_TAB] = next.activeTab.name
        if (next.startDate != null) savedStateHandle[KEY_START] = next.startDate.toEpochDay() else savedStateHandle.remove<Long>(KEY_START)
        if (next.endDate != null) savedStateHandle[KEY_END] = next.endDate.toEpochDay() else savedStateHandle.remove<Long>(KEY_END)
        savedStateHandle[KEY_BASE] = next.baseDate.toEpochDay()
        savedStateHandle[KEY_ADD] = next.isAdd
        savedStateHandle[KEY_Y] = next.yearsInput
        savedStateHandle[KEY_M] = next.monthsInput
        savedStateHandle[KEY_W] = next.weeksInput
        savedStateHandle[KEY_D] = next.daysInput

        val hasValid = if (next.activeTab == DateCalcTab.DIFFERENCE) diff != null else addSub != null
        if (userEdited && hasValid) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): DateUiState {
        val tab = savedStateHandle.get<String>(KEY_TAB)?.let { n -> DateCalcTab.entries.find { it.name == n } }
            ?: DateCalcTab.DIFFERENCE
        return DateUiState(
            activeTab = tab,
            startDate = savedStateHandle.get<Long>(KEY_START)?.let { LocalDate.ofEpochDay(it) },
            endDate = savedStateHandle.get<Long>(KEY_END)?.let { LocalDate.ofEpochDay(it) },
            baseDate = savedStateHandle.get<Long>(KEY_BASE)?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now(),
            isAdd = savedStateHandle.get<Boolean>(KEY_ADD) ?: true,
            yearsInput = savedStateHandle.get<String>(KEY_Y) ?: "",
            monthsInput = savedStateHandle.get<String>(KEY_M) ?: "",
            weeksInput = savedStateHandle.get<String>(KEY_W) ?: "",
            daysInput = savedStateHandle.get<String>(KEY_D) ?: ""
        )
    }

    companion object {
        private const val KEY_TAB = "date_tab"
        private const val KEY_START = "date_start"
        private const val KEY_END = "date_end"
        private const val KEY_BASE = "date_base"
        private const val KEY_ADD = "date_add"
        private const val KEY_Y = "date_y"
        private const val KEY_M = "date_m"
        private const val KEY_W = "date_w"
        private const val KEY_D = "date_d"
    }
}
