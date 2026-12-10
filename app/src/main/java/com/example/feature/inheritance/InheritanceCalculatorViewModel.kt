package com.example.feature.inheritance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.FaraidEvaluation
import com.example.domain.engine.FaraidSpouse
import com.example.domain.engine.InheritanceCalculatorEngine
import com.example.domain.model.CalculatorType
import com.example.domain.util.DigitFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InheritanceUiState(
    val grossEstateInput: String = "",
    val deductionsInput: String = "",
    val spouse: FaraidSpouse = FaraidSpouse.NONE,
    val wivesCount: Int = 1,
    val hasFather: Boolean = false,
    val hasMother: Boolean = false,
    val sonsCount: Int = 0,
    val daughtersCount: Int = 0,
    val evaluation: FaraidEvaluation = FaraidEvaluation.Empty
)

@HiltViewModel
class InheritanceCalculatorViewModel @Inject constructor(
    private val engine: InheritanceCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private var precision = 2
    private val _state = MutableStateFlow(InheritanceUiState())
    val state: StateFlow<InheritanceUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { s ->
                precision = s.decimalPrecision.coerceIn(0, 4)
                recompute(_state.value)
            }
        }
    }

    fun setGrossEstate(v: String) = recompute(_state.value.copy(grossEstateInput = sanitizeDecimal(v, 14)))
    fun setDeductions(v: String) = recompute(_state.value.copy(deductionsInput = sanitizeDecimal(v, 14)))
    fun selectSpouse(sp: FaraidSpouse) = recompute(_state.value.copy(spouse = sp))
    fun stepWives(delta: Int) = recompute(
        _state.value.copy(wivesCount = (_state.value.wivesCount + delta).coerceIn(1, 4))
    )
    fun toggleFather(has: Boolean) = recompute(_state.value.copy(hasFather = has))
    fun toggleMother(has: Boolean) = recompute(_state.value.copy(hasMother = has))
    fun stepSons(delta: Int) = recompute(
        _state.value.copy(sonsCount = (_state.value.sonsCount + delta).coerceIn(0, 20))
    )
    fun stepDaughters(delta: Int) = recompute(
        _state.value.copy(daughtersCount = (_state.value.daughtersCount + delta).coerceIn(0, 20))
    )

    fun clearAll() {
        recompute(InheritanceUiState())
    }

    fun saveSnapshotToHistory(): Boolean {
        val valid = _state.value.evaluation as? FaraidEvaluation.Valid ?: return false
        val summary = valid.shares.joinToString(", ") { "${it.role.name.lowercase()}:${it.groupFraction}" }
        viewModelScope.launch {
            historyRepository.recordCalculation(
                CalculatorType.INHERITANCE,
                "Estate ${valid.netEstateFormatted}",
                summary
            )
        }
        return true
    }

    private fun recompute(base: InheritanceUiState) {
        val eval = engine.calculate(
            rawGrossEstate = base.grossEstateInput,
            rawDeductions = base.deductionsInput,
            spouse = base.spouse,
            wivesCount = base.wivesCount,
            hasFather = base.hasFather,
            hasMother = base.hasMother,
            sonsCount = base.sonsCount,
            daughtersCount = base.daughtersCount,
            precision = precision
        )
        _state.value = base.copy(evaluation = eval)
    }

    private fun sanitizeDecimal(raw: String, maxLen: Int): String {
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
}
