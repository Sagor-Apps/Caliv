package com.example.feature.fuel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.FuelCalcMode
import com.example.domain.engine.FuelCalculatorEngine
import com.example.domain.engine.FuelDistanceUnit
import com.example.domain.engine.FuelEfficiencyUnit
import com.example.domain.engine.FuelMileageResult
import com.example.domain.engine.FuelTripCostResult
import com.example.domain.engine.FuelVolumeUnit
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

data class FuelUiState(
    val mode: FuelCalcMode = FuelCalcMode.TRIP_COST,
    val distanceInput: String = "",
    val distanceUnit: FuelDistanceUnit = FuelDistanceUnit.KM,
    val efficiencyInput: String = "",
    val efficiencyUnit: FuelEfficiencyUnit = FuelEfficiencyUnit.KM_PER_LITER,
    val fuelUsedInput: String = "",
    val volumeUnit: FuelVolumeUnit = FuelVolumeUnit.LITERS,
    val priceInput: String = "",
    val tripCostResult: FuelTripCostResult? = null,
    val mileageResult: FuelMileageResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class FuelCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: FuelCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 2
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<FuelUiState> = _state.asStateFlow()
    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        recompute(_state.value, userEdited = false)
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { s ->
                precision = s.decimalPrecision.coerceIn(2, 4)
                recompute(_state.value, userEdited = false)
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.FUEL) {
                    historyReuseBus.consume(CalculatorType.FUEL)?.let { consumed ->
                        val nums = Regex("""\d+(?:\.\d+)?""").findAll(consumed.expression).map { it.value }.toList()
                        if (nums.size >= 2) {
                            recompute(
                                _state.value.copy(
                                    mode = FuelCalcMode.TRIP_COST,
                                    distanceInput = nums[0],
                                    efficiencyInput = nums[1],
                                    priceInput = nums.getOrNull(2) ?: ""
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

    fun selectMode(m: FuelCalcMode) = recompute(_state.value.copy(mode = m), false)
    fun selectDistanceUnit(u: FuelDistanceUnit) = recompute(_state.value.copy(distanceUnit = u), false)
    fun selectEfficiencyUnit(u: FuelEfficiencyUnit) = recompute(_state.value.copy(efficiencyUnit = u), false)
    fun selectVolumeUnit(u: FuelVolumeUnit) = recompute(_state.value.copy(volumeUnit = u), false)

    fun setDistance(raw: String) = recompute(_state.value.copy(distanceInput = sanitizeDecimal(raw)), true)
    fun setEfficiency(raw: String) = recompute(_state.value.copy(efficiencyInput = sanitizeDecimal(raw)), true)
    fun setFuelUsed(raw: String) = recompute(_state.value.copy(fuelUsedInput = sanitizeDecimal(raw)), true)
    fun setPrice(raw: String) = recompute(_state.value.copy(priceInput = sanitizeDecimal(raw)), true)

    fun clearAll() {
        recompute(
            _state.value.copy(distanceInput = "", efficiencyInput = "", fuelUsedInput = "", priceInput = ""),
            userEdited = false
        )
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.FUEL,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.FUEL,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        return when (cur.mode) {
            FuelCalcMode.TRIP_COST -> {
                val res = cur.tripCostResult ?: return null
                val pricePart = if (cur.priceInput.isNotBlank()) " @ ${cur.priceInput}" else ""
                "${cur.distanceInput} (${cur.efficiencyInput})$pricePart" to (res.totalCostFormatted ?: "${res.fuelNeededLitersFormatted} L")
            }
            FuelCalcMode.MILEAGE -> {
                val res = cur.mileageResult ?: return null
                "${cur.distanceInput} / ${cur.fuelUsedInput}" to "${res.kmPerLiterFormatted} km/L"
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

    private fun recompute(base: FuelUiState, userEdited: Boolean) {
        val trip = engine.calculateTripCost(
            rawDistance = base.distanceInput,
            distanceUnit = base.distanceUnit,
            rawEfficiency = base.efficiencyInput,
            efficiencyUnit = base.efficiencyUnit,
            rawPricePerUnit = base.priceInput,
            pricePerVolumeUnit = base.volumeUnit,
            precision = precision
        )
        val mileage = engine.calculateMileage(
            rawDistance = base.distanceInput,
            distanceUnit = base.distanceUnit,
            rawFuelUsed = base.fuelUsedInput,
            fuelUnit = base.volumeUnit,
            rawPricePerUnit = base.priceInput,
            precision = precision
        )
        val next = base.copy(tripCostResult = trip, mileageResult = mileage)
        _state.value = next
        savedStateHandle["fuel_mode"] = next.mode.name
        savedStateHandle["fuel_dist"] = next.distanceInput
        savedStateHandle["fuel_eff"] = next.efficiencyInput
        savedStateHandle["fuel_used"] = next.fuelUsedInput
        savedStateHandle["fuel_price"] = next.priceInput

        val hasValid = if (next.mode == FuelCalcMode.TRIP_COST) trip != null else mileage != null
        if (userEdited && hasValid) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): FuelUiState {
        val m = savedStateHandle.get<String>("fuel_mode")?.let { n -> FuelCalcMode.entries.find { it.name == n } }
            ?: FuelCalcMode.TRIP_COST
        return FuelUiState(
            mode = m,
            distanceInput = savedStateHandle.get<String>("fuel_dist") ?: "",
            efficiencyInput = savedStateHandle.get<String>("fuel_eff") ?: "",
            fuelUsedInput = savedStateHandle.get<String>("fuel_used") ?: "",
            priceInput = savedStateHandle.get<String>("fuel_price") ?: ""
        )
    }
}
