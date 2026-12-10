package com.example.feature.age

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.AgeCalculatorEngine
import com.example.domain.engine.AgeDifferenceResult
import com.example.domain.engine.AgeEvaluation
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
import java.time.LocalDate
import javax.inject.Inject

enum class AgeTab {
    MY_AGE,
    DIFFERENCE
}

data class AgeUiState(
    val activeTab: AgeTab = AgeTab.MY_AGE,
    val birthDate: LocalDate? = null,
    val asOfDate: LocalDate = LocalDate.now(),
    val evaluation: AgeEvaluation? = null,
    val person1BirthDate: LocalDate? = null,
    val person2BirthDate: LocalDate? = null,
    val differenceResult: AgeDifferenceResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class AgeCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: AgeCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<AgeUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value, userEdited = false)
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.AGE) {
                    historyReuseBus.consume(CalculatorType.AGE)?.let { consumed ->
                        val dates = Regex("""\d{4}-\d{2}-\d{2}""").findAll(consumed.expression)
                            .mapNotNull { runCatching { LocalDate.parse(it.value) }.getOrNull() }
                            .toList()
                        if (consumed.expression.startsWith("AgeDiff:") && dates.size >= 2) {
                            recompute(
                                _state.value.copy(
                                    activeTab = AgeTab.DIFFERENCE,
                                    person1BirthDate = dates[0],
                                    person2BirthDate = dates[1]
                                ),
                                userEdited = false
                            )
                        } else if (dates.size >= 2) {
                            recompute(
                                _state.value.copy(
                                    activeTab = AgeTab.MY_AGE,
                                    birthDate = dates[0],
                                    asOfDate = dates[1]
                                ),
                                userEdited = false
                            )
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

    fun selectTab(tab: AgeTab) {
        recompute(_state.value.copy(activeTab = tab), userEdited = false)
    }

    fun setBirthDate(date: LocalDate) {
        recompute(_state.value.copy(birthDate = date), userEdited = true)
    }

    fun setAsOfDate(date: LocalDate) {
        recompute(_state.value.copy(asOfDate = date), userEdited = true)
    }

    fun setAsOfToday() {
        recompute(_state.value.copy(asOfDate = LocalDate.now()), userEdited = true)
    }

    fun setPerson1BirthDate(date: LocalDate) {
        val cur = _state.value
        recompute(cur.copy(person1BirthDate = date), userEdited = cur.person2BirthDate != null)
    }

    fun setPerson2BirthDate(date: LocalDate) {
        val cur = _state.value
        recompute(cur.copy(person2BirthDate = date), userEdited = cur.person1BirthDate != null)
    }

    fun clearActiveTab() {
        val cur = _state.value
        val cleared = when (cur.activeTab) {
            AgeTab.MY_AGE -> cur.copy(birthDate = null, asOfDate = LocalDate.now())
            AgeTab.DIFFERENCE -> cur.copy(person1BirthDate = null, person2BirthDate = null)
        }
        recompute(cleared, userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.AGE,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.AGE,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val current = _state.value
        return when (current.activeTab) {
            AgeTab.MY_AGE -> {
                val birth = current.birthDate ?: return null
                val valid = current.evaluation as? AgeEvaluation.Valid ?: return null
                val r = valid.result
                "$birth → ${current.asOfDate}" to "${r.years}y ${r.months}m ${r.days}d"
            }
            AgeTab.DIFFERENCE -> {
                val d1 = current.person1BirthDate ?: return null
                val d2 = current.person2BirthDate ?: return null
                val diff = current.differenceResult ?: return null
                "AgeDiff: $d1 ↔ $d2" to "${diff.years}y ${diff.months}m ${diff.days}d"
            }
        }
    }

    private fun recompute(base: AgeUiState, userEdited: Boolean) {
        val eval = base.birthDate?.let { engine.calculate(it, base.asOfDate) }
        val diff = if (base.person1BirthDate != null && base.person2BirthDate != null) {
            engine.calculateAgeDifference(base.person1BirthDate, base.person2BirthDate)
        } else {
            null
        }
        val next = base.copy(
            evaluation = eval,
            differenceResult = diff
        )
        _state.value = next
        savedStateHandle[KEY_TAB] = next.activeTab.name
        if (next.birthDate != null) savedStateHandle[KEY_BIRTH] = next.birthDate.toEpochDay()
        else savedStateHandle.remove<Long>(KEY_BIRTH)
        savedStateHandle[KEY_AS_OF] = next.asOfDate.toEpochDay()
        if (next.person1BirthDate != null) savedStateHandle[KEY_P1] = next.person1BirthDate.toEpochDay()
        else savedStateHandle.remove<Long>(KEY_P1)
        if (next.person2BirthDate != null) savedStateHandle[KEY_P2] = next.person2BirthDate.toEpochDay()
        else savedStateHandle.remove<Long>(KEY_P2)

        val validResult = when (next.activeTab) {
            AgeTab.MY_AGE -> eval is AgeEvaluation.Valid
            AgeTab.DIFFERENCE -> diff != null
        }
        if (userEdited && validResult) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): AgeUiState {
        val tab = savedStateHandle.get<String>(KEY_TAB)?.let { n -> AgeTab.entries.find { it.name == n } }
            ?: AgeTab.MY_AGE
        val birth = savedStateHandle.get<Long>(KEY_BIRTH)?.let { LocalDate.ofEpochDay(it) }
        val asOf = savedStateHandle.get<Long>(KEY_AS_OF)?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
        val p1 = savedStateHandle.get<Long>(KEY_P1)?.let { LocalDate.ofEpochDay(it) }
        val p2 = savedStateHandle.get<Long>(KEY_P2)?.let { LocalDate.ofEpochDay(it) }
        return AgeUiState(
            activeTab = tab,
            birthDate = birth,
            asOfDate = asOf,
            person1BirthDate = p1,
            person2BirthDate = p2
        )
    }

    companion object {
        private const val KEY_TAB = "age_tab"
        private const val KEY_BIRTH = "age_birth_epoch"
        private const val KEY_AS_OF = "age_asof_epoch"
        private const val KEY_P1 = "age_p1_epoch"
        private const val KEY_P2 = "age_p2_epoch"
    }
}
