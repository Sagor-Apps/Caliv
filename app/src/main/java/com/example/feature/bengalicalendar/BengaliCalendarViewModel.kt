package com.example.feature.bengalicalendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.BengaliCalendarEngine
import com.example.domain.engine.BengaliDate
import com.example.domain.model.CalculatorType
import com.example.ui.navigation.HistoryReuseBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class BengaliCalDirection {
    GREGORIAN_TO_BENGALI,
    BENGALI_TO_GREGORIAN
}

data class BengaliCalendarUiState(
    val direction: BengaliCalDirection = BengaliCalDirection.GREGORIAN_TO_BENGALI,
    val gregorianDate: LocalDate = LocalDate.now(),
    val bengaliResult: BengaliDate,
    val bnYear: Int = 1433,
    val bnMonth: Int = 1,
    val bnDay: Int = 1,
    val bnMaxDay: Int = 31,
    val gregorianResult: LocalDate? = null,
    val isBnLeapYear: Boolean = false
)

@HiltViewModel
class BengaliCalendarViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: BengaliCalendarEngine,
    private val historyRepository: HistoryRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private val _state = MutableStateFlow(buildInitialState())
    val state: StateFlow<BengaliCalendarUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.BENGALI_CALENDAR) {
                    historyReuseBus.consume(CalculatorType.BENGALI_CALENDAR)?.let { consumed ->
                        val date = Regex("""\d{4}-\d{2}-\d{2}""").find(consumed.expression)
                            ?.value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                        if (date != null) {
                            setGregorianDate(date)
                        }
                    }
                }
            }
        }
    }

    fun setDirection(dir: BengaliCalDirection) {
        val cur = _state.value
        _state.value = cur.copy(direction = dir)
        savedStateHandle[KEY_DIR] = dir.name
    }

    fun setGregorianDate(date: LocalDate) {
        val bn = engine.toBengaliDate(date)
        updateState(
            _state.value.copy(
                gregorianDate = date,
                bengaliResult = bn,
                bnYear = bn.year,
                bnMonth = bn.monthIndex,
                bnDay = bn.day
            )
        )
    }

    fun setToday() {
        setGregorianDate(LocalDate.now())
    }

    fun stepBengaliYear(delta: Int) {
        val cur = _state.value
        val nextYear = (cur.bnYear + delta).coerceIn(1, 5000)
        val maxDay = engine.daysInMonth(nextYear, cur.bnMonth)
        val clampedDay = cur.bnDay.coerceAtMost(maxDay)
        updateState(cur.copy(bnYear = nextYear, bnDay = clampedDay))
    }

    fun selectBengaliMonth(monthIndex: Int) {
        val cur = _state.value
        val m = monthIndex.coerceIn(1, 12)
        val maxDay = engine.daysInMonth(cur.bnYear, m)
        updateState(cur.copy(bnMonth = m, bnDay = cur.bnDay.coerceAtMost(maxDay)))
    }

    fun stepBengaliDay(delta: Int) {
        val cur = _state.value
        val maxDay = engine.daysInMonth(cur.bnYear, cur.bnMonth)
        val next = (cur.bnDay + delta).coerceIn(1, maxDay)
        updateState(cur.copy(bnDay = next))
    }

    fun saveSnapshotToHistory() {
        val cur = _state.value
        viewModelScope.launch {
            if (cur.direction == BengaliCalDirection.GREGORIAN_TO_BENGALI) {
                val bn = cur.bengaliResult
                historyRepository.recordCalculation(
                    calculatorType = CalculatorType.BENGALI_CALENDAR,
                    expression = cur.gregorianDate.toString(),
                    result = "${bn.day}/${bn.monthIndex}/${bn.year} BS"
                )
            } else {
                val greg = cur.gregorianResult ?: return@launch
                historyRepository.recordCalculation(
                    calculatorType = CalculatorType.BENGALI_CALENDAR,
                    expression = "${cur.bnDay}/${cur.bnMonth}/${cur.bnYear} BS",
                    result = greg.toString()
                )
            }
        }
    }

    private fun updateState(base: BengaliCalendarUiState) {
        val bnFromGreg = engine.toBengaliDate(base.gregorianDate)
        val maxDay = engine.daysInMonth(base.bnYear, base.bnMonth)
        val clampedDay = base.bnDay.coerceIn(1, maxDay)
        val gregFromBn = engine.toGregorianDate(base.bnYear, base.bnMonth, clampedDay)
        val next = base.copy(
            bengaliResult = bnFromGreg,
            bnDay = clampedDay,
            bnMaxDay = maxDay,
            gregorianResult = gregFromBn,
            isBnLeapYear = engine.isBengaliLeapYear(base.bnYear)
        )
        _state.value = next
        savedStateHandle[KEY_DIR] = next.direction.name
        savedStateHandle[KEY_GREG] = next.gregorianDate.toEpochDay()
        savedStateHandle[KEY_BN_Y] = next.bnYear
        savedStateHandle[KEY_BN_M] = next.bnMonth
        savedStateHandle[KEY_BN_D] = next.bnDay
    }

    private fun buildInitialState(): BengaliCalendarUiState {
        val dir = savedStateHandle.get<String>(KEY_DIR)?.let { n -> BengaliCalDirection.entries.find { it.name == n } }
            ?: BengaliCalDirection.GREGORIAN_TO_BENGALI
        val greg = savedStateHandle.get<Long>(KEY_GREG)?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
        val bn = engine.toBengaliDate(greg)
        val bnY = savedStateHandle.get<Int>(KEY_BN_Y) ?: bn.year
        val bnM = savedStateHandle.get<Int>(KEY_BN_M) ?: bn.monthIndex
        val maxDay = engine.daysInMonth(bnY, bnM)
        val bnD = (savedStateHandle.get<Int>(KEY_BN_D) ?: bn.day).coerceIn(1, maxDay)
        return BengaliCalendarUiState(
            direction = dir,
            gregorianDate = greg,
            bengaliResult = bn,
            bnYear = bnY,
            bnMonth = bnM,
            bnDay = bnD,
            bnMaxDay = maxDay,
            gregorianResult = engine.toGregorianDate(bnY, bnM, bnD),
            isBnLeapYear = engine.isBengaliLeapYear(bnY)
        )
    }

    companion object {
        private const val KEY_DIR = "bn_dir"
        private const val KEY_GREG = "bn_greg"
        private const val KEY_BN_Y = "bn_y"
        private const val KEY_BN_M = "bn_m"
        private const val KEY_BN_D = "bn_d"
    }
}
