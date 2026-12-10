package com.example.feature.ratio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.ProportionResult
import com.example.domain.engine.RatioCalculatorEngine
import com.example.domain.engine.RatioEval
import com.example.domain.engine.RatioMode
import com.example.domain.engine.RatioSimplifiedResult
import com.example.domain.engine.RatioSplitResult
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

data class RatioUiState(
    val mode: RatioMode = RatioMode.SIMPLIFY,
    val terms: List<String> = listOf("", ""),
    val simplifyEval: RatioEval<RatioSimplifiedResult>? = null,
    val propA: String = "",
    val propB: String = "",
    val propC: String = "",
    val propD: String = "",
    val propEval: RatioEval<ProportionResult>? = null,
    val splitTotalInput: String = "",
    val splitEval: RatioEval<RatioSplitResult>? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class RatioCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: RatioCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 4
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<RatioUiState> = _state.asStateFlow()
    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value, userEdited = false)
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { s ->
                precision = s.decimalPrecision
                recompute(_state.value, userEdited = false)
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.RATIO) {
                    historyReuseBus.consume(CalculatorType.RATIO)?.let { consumed ->
                        val nums = Regex("""\d+(?:\.\d+)?""").findAll(consumed.expression).map { it.value }.toList()
                        if (consumed.expression.startsWith("Split:") && nums.size >= 3) {
                            recompute(_state.value.copy(mode = RatioMode.SPLIT_TOTAL, splitTotalInput = nums[0], terms = nums.drop(1)), false)
                        } else if (nums.size >= 2) {
                            recompute(_state.value.copy(mode = RatioMode.SIMPLIFY, terms = nums.take(4)), false)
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

    fun selectMode(mode: RatioMode) = recompute(_state.value.copy(mode = mode), false)

    fun updateTerm(index: Int, raw: String) {
        val clean = sanitizeDecimal(raw)
        val updated = _state.value.terms.toMutableList()
        if (index in updated.indices) updated[index] = clean
        recompute(_state.value.copy(terms = updated), true)
    }

    fun addTerm() {
        val cur = _state.value
        if (cur.terms.size < 4) recompute(cur.copy(terms = cur.terms + ""), false)
    }

    fun removeTerm(index: Int) {
        val cur = _state.value
        if (cur.terms.size > 2 && index in cur.terms.indices) {
            recompute(cur.copy(terms = cur.terms.toMutableList().apply { removeAt(index) }), false)
        }
    }

    fun setPropA(raw: String) = recompute(_state.value.copy(propA = sanitizeDecimal(raw)), true)
    fun setPropB(raw: String) = recompute(_state.value.copy(propB = sanitizeDecimal(raw)), true)
    fun setPropC(raw: String) = recompute(_state.value.copy(propC = sanitizeDecimal(raw)), true)
    fun setPropD(raw: String) = recompute(_state.value.copy(propD = sanitizeDecimal(raw)), true)
    fun setSplitTotal(raw: String) = recompute(_state.value.copy(splitTotalInput = sanitizeDecimal(raw)), true)

    fun clearActiveTab() {
        val cur = _state.value
        val cleared = when (cur.mode) {
            RatioMode.SIMPLIFY -> cur.copy(terms = listOf("", ""))
            RatioMode.PROPORTION -> cur.copy(propA = "", propB = "", propC = "", propD = "")
            RatioMode.SPLIT_TOTAL -> cur.copy(splitTotalInput = "", terms = listOf("", ""))
        }
        recompute(cleared, userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(CalculatorType.RATIO, payload.first, payload.second)
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(CalculatorType.RATIO, payload.first, payload.second)
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        return when (cur.mode) {
            RatioMode.SIMPLIFY -> {
                val valid = (cur.simplifyEval as? RatioEval.Valid)?.data ?: return null
                cur.terms.filter { it.isNotBlank() }.joinToString(" : ") to valid.simplifiedDisplay
            }
            RatioMode.PROPORTION -> {
                val valid = (cur.propEval as? RatioEval.Valid)?.data ?: return null
                val parts = listOf(cur.propA, cur.propB, cur.propC, cur.propD).map { it.ifBlank { "?" } }
                "${parts[0]}:${parts[1]} = ${parts[2]}:${parts[3]}" to valid.solvedFormatted
            }
            RatioMode.SPLIT_TOTAL -> {
                val valid = (cur.splitEval as? RatioEval.Valid)?.data ?: return null
                "Split: ${cur.splitTotalInput} @ ${cur.terms.filter { it.isNotBlank() }.joinToString(":")}" to valid.amounts.joinToString(" | ")
            }
        }
    }

    private fun sanitizeDecimal(raw: String): String {
        val norm = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for (ch in norm) {
                if (ch.isDigit()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= 12) break
            }
        }
    }

    private fun recompute(base: RatioUiState, userEdited: Boolean) {
        val simp = engine.simplify(base.terms, precision)
        val prop = engine.solveProportion(base.propA, base.propB, base.propC, base.propD, precision)
        val split = engine.splitTotal(base.splitTotalInput, base.terms, precision.coerceAtLeast(2))
        val next = base.copy(simplifyEval = simp, propEval = prop, splitEval = split)
        _state.value = next

        savedStateHandle["ratio_mode"] = next.mode.name
        savedStateHandle["ratio_terms"] = next.terms.joinToString("|")
        savedStateHandle["ratio_pa"] = next.propA
        savedStateHandle["ratio_pb"] = next.propB
        savedStateHandle["ratio_pc"] = next.propC
        savedStateHandle["ratio_pd"] = next.propD
        savedStateHandle["ratio_split"] = next.splitTotalInput

        val hasValid = when (next.mode) {
            RatioMode.SIMPLIFY -> simp is RatioEval.Valid
            RatioMode.PROPORTION -> prop is RatioEval.Valid
            RatioMode.SPLIT_TOTAL -> split is RatioEval.Valid
        }
        if (userEdited && hasValid) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): RatioUiState {
        val mode = savedStateHandle.get<String>("ratio_mode")?.let { n -> RatioMode.entries.find { it.name == n } }
            ?: RatioMode.SIMPLIFY
        val terms = savedStateHandle.get<String>("ratio_terms")?.split("|")?.takeIf { it.size >= 2 }
            ?: listOf("", "")
        return RatioUiState(
            mode = mode,
            terms = terms,
            propA = savedStateHandle.get<String>("ratio_pa") ?: "",
            propB = savedStateHandle.get<String>("ratio_pb") ?: "",
            propC = savedStateHandle.get<String>("ratio_pc") ?: "",
            propD = savedStateHandle.get<String>("ratio_pd") ?: "",
            splitTotalInput = savedStateHandle.get<String>("ratio_split") ?: ""
        )
    }
}
