package com.example.feature.electricity

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.ElectricityBillResult
import com.example.domain.engine.ElectricityCalculatorEngine
import com.example.domain.engine.ElectricityEvaluation
import com.example.domain.engine.ElectricityMode
import com.example.domain.engine.PowerUnit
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

data class ElectricityUiState(
    val mode: ElectricityMode = ElectricityMode.METER_BILL,
    // Appliance
    val powerInput: String = "",
    val powerUnit: PowerUnit = PowerUnit.WATTS,
    val quantityInput: String = "1",
    val hoursPerDayInput: String = "",
    val daysInput: String = "30",
    // Meter / Direct Units
    val useMeterReadings: Boolean = false,
    val prevReadingInput: String = "",
    val currReadingInput: String = "",
    val directUnitsInput: String = "",
    // Shared Tariff
    val ratePerUnitInput: String = "",
    val fixedChargeInput: String = "",
    val vatPctInput: String = "",
    // Result
    val applianceResult: ElectricityBillResult? = null,
    val meterEvaluation: ElectricityEvaluation? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class ElectricityCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: ElectricityCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var precision = 2
    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<ElectricityUiState> = _state.asStateFlow()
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
                if (item != null && item.calculatorType == CalculatorType.ELECTRICITY) {
                    historyReuseBus.consume(CalculatorType.ELECTRICITY)?.let { consumed ->
                        val nums = Regex("""\d+(?:\.\d+)?""").findAll(consumed.expression).map { it.value }.toList()
                        if (nums.size >= 2) {
                            recompute(
                                _state.value.copy(
                                    mode = ElectricityMode.METER_BILL,
                                    useMeterReadings = false,
                                    directUnitsInput = nums[0],
                                    ratePerUnitInput = nums[1]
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

    fun selectMode(m: ElectricityMode) = recompute(_state.value.copy(mode = m), false)
    fun selectPowerUnit(u: PowerUnit) = recompute(_state.value.copy(powerUnit = u), false)
    fun setUseMeterReadings(use: Boolean) = recompute(_state.value.copy(useMeterReadings = use), false)

    fun applyWattPreset(watts: Int) {
        recompute(
            _state.value.copy(powerInput = watts.toString(), powerUnit = PowerUnit.WATTS),
            userEdited = _state.value.hoursPerDayInput.isNotBlank()
        )
    }

    fun setPower(raw: String) = recompute(_state.value.copy(powerInput = sanitizeDecimal(raw)), true)
    fun setQuantity(raw: String) = recompute(_state.value.copy(quantityInput = sanitizeDecimal(raw, 4)), true)
    fun setHoursPerDay(raw: String) = recompute(_state.value.copy(hoursPerDayInput = sanitizeDecimal(raw, 5)), true)
    fun setDays(raw: String) = recompute(_state.value.copy(daysInput = sanitizeDecimal(raw, 5)), true)
    fun setPrevReading(raw: String) = recompute(_state.value.copy(prevReadingInput = sanitizeDecimal(raw)), true)
    fun setCurrReading(raw: String) = recompute(_state.value.copy(currReadingInput = sanitizeDecimal(raw)), true)
    fun setDirectUnits(raw: String) = recompute(_state.value.copy(directUnitsInput = sanitizeDecimal(raw)), true)
    fun setRatePerUnit(raw: String) = recompute(_state.value.copy(ratePerUnitInput = sanitizeDecimal(raw, 8)), true)
    fun setFixedCharge(raw: String) = recompute(_state.value.copy(fixedChargeInput = sanitizeDecimal(raw, 8)), true)
    fun setVatPct(raw: String) = recompute(_state.value.copy(vatPctInput = sanitizeDecimal(raw, 6)), true)

    fun clearActiveTab() {
        val cur = _state.value
        val cleared = when (cur.mode) {
            ElectricityMode.APPLIANCE -> cur.copy(
                powerInput = "", quantityInput = "1", hoursPerDayInput = "", daysInput = "30",
                ratePerUnitInput = "", fixedChargeInput = "", vatPctInput = ""
            )
            ElectricityMode.METER_BILL -> cur.copy(
                prevReadingInput = "", currReadingInput = "", directUnitsInput = "",
                ratePerUnitInput = "", fixedChargeInput = "", vatPctInput = ""
            )
        }
        recompute(cleared, userEdited = false)
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.ELECTRICITY,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.ELECTRICITY,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val rate = cur.ratePerUnitInput.ifEmpty { "0" }
        return when (cur.mode) {
            ElectricityMode.APPLIANCE -> {
                val res = cur.applianceResult ?: return null
                "${res.totalUnitsKwhFormatted} kWh @ $rate/unit" to res.totalBillFormatted
            }
            ElectricityMode.METER_BILL -> {
                val valid = cur.meterEvaluation as? ElectricityEvaluation.Valid ?: return null
                val res = valid.result
                "${res.totalUnitsKwhFormatted} kWh @ $rate/unit" to res.totalBillFormatted
            }
        }
    }

    private fun sanitizeDecimal(raw: String, maxLen: Int = 12): String {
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

    private fun recompute(base: ElectricityUiState, userEdited: Boolean) {
        val appRes = engine.calculateAppliance(
            rawPower = base.powerInput,
            powerUnit = base.powerUnit,
            rawQuantity = base.quantityInput,
            rawHoursPerDay = base.hoursPerDayInput,
            rawDays = base.daysInput,
            rawRatePerKwh = base.ratePerUnitInput,
            rawFixedCharge = base.fixedChargeInput,
            rawVatPct = base.vatPctInput,
            precision = precision
        )
        val meterEval = engine.calculateMeterBill(
            useMeterReadings = base.useMeterReadings,
            rawPrevReading = base.prevReadingInput,
            rawCurrReading = base.currReadingInput,
            rawDirectUnits = base.directUnitsInput,
            rawRatePerKwh = base.ratePerUnitInput,
            rawFixedCharge = base.fixedChargeInput,
            rawVatPct = base.vatPctInput,
            precision = precision
        )
        val next = base.copy(applianceResult = appRes, meterEvaluation = meterEval)
        _state.value = next

        savedStateHandle["el_mode"] = next.mode.name
        savedStateHandle["el_power"] = next.powerInput
        savedStateHandle["el_hrs"] = next.hoursPerDayInput
        savedStateHandle["el_units"] = next.directUnitsInput
        savedStateHandle["el_prev"] = next.prevReadingInput
        savedStateHandle["el_curr"] = next.currReadingInput
        savedStateHandle["el_rate"] = next.ratePerUnitInput
        savedStateHandle["el_fixed"] = next.fixedChargeInput
        savedStateHandle["el_vat"] = next.vatPctInput

        val valid = when (next.mode) {
            ElectricityMode.APPLIANCE -> appRes != null
            ElectricityMode.METER_BILL -> meterEval is ElectricityEvaluation.Valid
        }
        if (userEdited && valid) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreState(): ElectricityUiState {
        val mode = savedStateHandle.get<String>("el_mode")?.let { n -> ElectricityMode.entries.find { it.name == n } }
            ?: ElectricityMode.METER_BILL
        return ElectricityUiState(
            mode = mode,
            powerInput = savedStateHandle.get<String>("el_power") ?: "",
            hoursPerDayInput = savedStateHandle.get<String>("el_hrs") ?: "",
            directUnitsInput = savedStateHandle.get<String>("el_units") ?: "",
            prevReadingInput = savedStateHandle.get<String>("el_prev") ?: "",
            currReadingInput = savedStateHandle.get<String>("el_curr") ?: "",
            ratePerUnitInput = savedStateHandle.get<String>("el_rate") ?: "",
            fixedChargeInput = savedStateHandle.get<String>("el_fixed") ?: "",
            vatPctInput = savedStateHandle.get<String>("el_vat") ?: ""
        )
    }
}
