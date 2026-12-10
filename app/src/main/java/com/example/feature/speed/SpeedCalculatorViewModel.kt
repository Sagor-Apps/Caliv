package com.example.feature.speed

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.DistanceUnitOption
import com.example.domain.engine.SpeedCalculationResult
import com.example.domain.engine.SpeedCalculatorEngine
import com.example.domain.engine.SpeedSolveTarget
import com.example.domain.engine.SpeedUnitOption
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

data class SpeedUiState(
    val target: SpeedSolveTarget = SpeedSolveTarget.SPEED,
    val speedInput: String = "",
    val speedUnit: SpeedUnitOption = SpeedUnitOption.KMH,
    val distanceInput: String = "",
    val distanceUnit: DistanceUnitOption = DistanceUnitOption.KM,
    val hoursInput: String = "",
    val minutesInput: String = "",
    val secondsInput: String = "",
    val result: SpeedCalculationResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SpeedCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: SpeedCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 4
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<SpeedUiState> = _state.asStateFlow()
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
                if (item != null && item.calculatorType == CalculatorType.SPEED) {
                    historyReuseBus.consume(CalculatorType.SPEED)?.let { consumed ->
                        val nums = Regex("""\d+(?:\.\d+)?""").findAll(consumed.expression).map { it.value }.toList()
                        if (nums.size >= 2) {
                            recompute(
                                _state.value.copy(
                                    target = SpeedSolveTarget.SPEED,
                                    distanceInput = nums[0],
                                    hoursInput = nums[1]
                                ),
                                false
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

    fun selectTarget(t: SpeedSolveTarget) = recompute(_state.value.copy(target = t), false)
    fun selectSpeedUnit(u: SpeedUnitOption) = recompute(_state.value.copy(speedUnit = u), false)
    fun selectDistanceUnit(u: DistanceUnitOption) = recompute(_state.value.copy(distanceUnit = u), false)

    fun setSpeedInput(raw: String) = recompute(_state.value.copy(speedInput = sanitizeDecimal(raw)), true)
    fun setDistanceInput(raw: String) = recompute(_state.value.copy(distanceInput = sanitizeDecimal(raw)), true)
    fun setHoursInput(raw: String) = recompute(_state.value.copy(hoursInput = sanitizeInt(raw)), true)
    fun setMinutesInput(raw: String) = recompute(_state.value.copy(minutesInput = sanitizeInt(raw)), true)
    fun setSecondsInput(raw: String) = recompute(_state.value.copy(secondsInput = sanitizeInt(raw)), true)

    fun clearAll() {
        recompute(
            _state.value.copy(
                speedInput = "",
                distanceInput = "",
                hoursInput = "",
                minutesInput = "",
                secondsInput = ""
            ),
            userEdited = false
        )
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(CalculatorType.SPEED, payload.first, payload.second)
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(CalculatorType.SPEED, payload.first, payload.second)
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val res = cur.result ?: return null
        val expr = when (cur.target) {
            SpeedSolveTarget.SPEED -> "Dist ${cur.distanceInput} ${cur.distanceUnit.symbol} in ${res.hmsFormatted}"
            SpeedSolveTarget.DISTANCE -> "${cur.speedInput} ${cur.speedUnit.symbol} × ${res.hmsFormatted}"
            SpeedSolveTarget.TIME -> "${cur.distanceInput} ${cur.distanceUnit.symbol} @ ${cur.speedInput} ${cur.speedUnit.symbol}"
        }
        val out = if (res.primaryUnitLabel.isNotBlank()) "${res.primaryFormatted} ${res.primaryUnitLabel}" else res.primaryFormatted
        return expr to out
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

    private fun sanitizeInt(raw: String): String =
        DigitFormatter.fromBanglaDigits(raw).filter { it.isDigit() }.take(5)

    private fun recompute(base: SpeedUiState, userEdited: Boolean) {
        val res = engine.calculate(
            target = base.target,
            rawSpeed = base.speedInput,
            speedUnit = base.speedUnit,
            rawDistance = base.distanceInput,
            distanceUnit = base.distanceUnit,
            rawHours = base.hoursInput,
            rawMinutes = base.minutesInput,
            rawSeconds = base.secondsInput,
            precision = precision
        )
        val next = base.copy(result = res)
        _state.value = next
        savedStateHandle["spd_target"] = next.target.name
        savedStateHandle["spd_sunit"] = next.speedUnit.name
        savedStateHandle["spd_dunit"] = next.distanceUnit.name
        savedStateHandle["spd_s"] = next.speedInput
        savedStateHandle["spd_d"] = next.distanceInput
        savedStateHandle["spd_h"] = next.hoursInput
        savedStateHandle["spd_m"] = next.minutesInput
        savedStateHandle["spd_sec"] = next.secondsInput

        if (userEdited && res != null) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): SpeedUiState {
        val t = savedStateHandle.get<String>("spd_target")?.let { n -> SpeedSolveTarget.entries.find { it.name == n } }
            ?: SpeedSolveTarget.SPEED
        val su = savedStateHandle.get<String>("spd_sunit")?.let { n -> SpeedUnitOption.entries.find { it.name == n } }
            ?: SpeedUnitOption.KMH
        val du = savedStateHandle.get<String>("spd_dunit")?.let { n -> DistanceUnitOption.entries.find { it.name == n } }
            ?: DistanceUnitOption.KM
        return SpeedUiState(
            target = t,
            speedInput = savedStateHandle.get<String>("spd_s") ?: "",
            speedUnit = su,
            distanceInput = savedStateHandle.get<String>("spd_d") ?: "",
            distanceUnit = du,
            hoursInput = savedStateHandle.get<String>("spd_h") ?: "",
            minutesInput = savedStateHandle.get<String>("spd_m") ?: "",
            secondsInput = savedStateHandle.get<String>("spd_sec") ?: ""
        )
    }
}
