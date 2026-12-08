package com.example.feature.hijri

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.HijriCalDirection
import com.example.domain.engine.HijriCalendarEngine
import com.example.domain.engine.HijriDateResult
import com.example.domain.engine.IslamicOccasionItem
import com.example.domain.model.CalculatorType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HijriUiState(
    val direction: HijriCalDirection = HijriCalDirection.GREGORIAN_TO_HIJRI,
    val gregorianDate: LocalDate = LocalDate.now(),
    val adjustmentDays: Int = 0,
    val hijriResult: HijriDateResult = HijriDateResult(1, 1, 1446, 30, LocalDate.now().dayOfWeek),
    val hDay: Int = 1,
    val hMonth: Int = 1,
    val hYear: Int = 1447,
    val gregorianResult: LocalDate? = LocalDate.now(),
    val occasions: List<IslamicOccasionItem> = emptyList()
)

@HiltViewModel
class HijriCalendarViewModel @Inject constructor(
    private val engine: HijriCalendarEngine,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HijriUiState())
    val state: StateFlow<HijriUiState> = _state.asStateFlow()

    init {
        setToday()
    }

    fun setToday() {
        val today = LocalDate.now()
        val hijri = engine.gregorianToHijri(today, _state.value.adjustmentDays)
        recompute(
            _state.value.copy(
                gregorianDate = today,
                hDay = hijri.day,
                hMonth = hijri.month,
                hYear = hijri.year
            )
        )
    }

    fun setDirection(dir: HijriCalDirection) = recompute(_state.value.copy(direction = dir))

    fun setGregorianDate(date: LocalDate) = recompute(_state.value.copy(gregorianDate = date))

    fun stepAdjustment(delta: Int) {
        val nextAdj = (_state.value.adjustmentDays + delta).coerceIn(-2, 2)
        recompute(_state.value.copy(adjustmentDays = nextAdj))
    }

    fun stepHijriDay(delta: Int) {
        val maxD = engine.daysInHijriMonth(_state.value.hYear, _state.value.hMonth)
        val nextDay = (_state.value.hDay + delta).coerceIn(1, maxD)
        recompute(_state.value.copy(hDay = nextDay))
    }

    fun selectHijriMonth(month: Int) {
        val m = month.coerceIn(1, 12)
        val maxD = engine.daysInHijriMonth(_state.value.hYear, m)
        recompute(_state.value.copy(hMonth = m, hDay = _state.value.hDay.coerceIn(1, maxD)))
    }

    fun stepHijriYear(delta: Int) {
        val nextYear = (_state.value.hYear + delta).coerceIn(1, 2500)
        val maxD = engine.daysInHijriMonth(nextYear, _state.value.hMonth)
        recompute(_state.value.copy(hYear = nextYear, hDay = _state.value.hDay.coerceIn(1, maxD)))
    }

    fun saveSnapshotToHistory() {
        val s = _state.value
        viewModelScope.launch {
            if (s.direction == HijriCalDirection.GREGORIAN_TO_HIJRI) {
                val h = s.hijriResult
                historyRepository.recordCalculation(
                    CalculatorType.HIJRI_CALENDAR,
                    "${s.gregorianDate}",
                    "${h.day}-${h.month}-${h.year} AH"
                )
            } else {
                val g = s.gregorianResult ?: return@launch
                historyRepository.recordCalculation(
                    CalculatorType.HIJRI_CALENDAR,
                    "${s.hDay}-${s.hMonth}-${s.hYear} AH",
                    "$g"
                )
            }
        }
    }

    private fun recompute(base: HijriUiState) {
        val hijriRes = engine.gregorianToHijri(base.gregorianDate, base.adjustmentDays)
        val gregRes = engine.hijriToGregorian(base.hYear, base.hMonth, base.hDay, base.adjustmentDays)
        val activeHijriYear = if (base.direction == HijriCalDirection.GREGORIAN_TO_HIJRI) hijriRes.year else base.hYear
        val events = engine.occasionsForHijriYear(activeHijriYear, base.adjustmentDays)
        _state.value = base.copy(
            hijriResult = hijriRes,
            gregorianResult = gregRes,
            occasions = events
        )
    }
}
