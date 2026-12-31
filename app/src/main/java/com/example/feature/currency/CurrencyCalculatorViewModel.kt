package com.example.feature.currency

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CurrencyRatesSnapshot
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.HistoryRepository
import com.example.data.repository.RefreshRatesOutcome
import com.example.data.repository.SettingsRepository
import com.example.domain.engine.CurrencyCalculatorEngine
import com.example.domain.engine.CurrencyCatalog
import com.example.domain.engine.CurrencyConversionResult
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

data class CurrencyUiState(
    val amountInput: String = "",
    val fromCode: String = "BDT",
    val toCode: String = "USD",
    val conversion: CurrencyConversionResult? = null,
    val unitRateText: String = "",
    val isCustomRate: Boolean = false,
    val lastUpdatedMs: Long? = null,
    val isOffline: Boolean = false,
    val isUsingBaseline: Boolean = true,
    val isRefreshing: Boolean = false,
    val networkNotice: String? = null,
    val favorites: Set<String> = setOf("BDT", "USD", "EUR", "GBP", "INR", "SAR"),
    val recents: List<String> = listOf("BDT", "USD")
)

@OptIn(FlowPreview::class)
@HiltViewModel
class CurrencyCalculatorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val engine: CurrencyCalculatorEngine,
    private val currencyRepository: CurrencyRepository,
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var latestSnapshot = CurrencyRatesSnapshot(
        usdRates = CurrencyCatalog.baselineUsdRates,
        lastUpdatedMs = null,
        isUsingFallbackBaseline = true
    )
    private var customPairRates: Map<String, Double> = emptyMap()

    private val _state = MutableStateFlow(restoreInitial())
    val state: StateFlow<CurrencyUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            currencyRepository.ratesFlow.collectLatest { snapshot ->
                latestSnapshot = snapshot
                recompute()
            }
        }
        viewModelScope.launch {
            settingsRepository.customCurrencyRates.collectLatest { customRates ->
                customPairRates = customRates
                recompute()
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                _state.value = _state.value.copy(
                    favorites = settings.favoriteCurrencies,
                    recents = settings.recentCurrencies
                )
            }
        }
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.CURRENCY) {
                    historyReuseBus.consume(CalculatorType.CURRENCY)?.let { consumed ->
                        val parts = consumed.expression.split(" ")
                        val amt = parts.firstOrNull()?.filter { it.isDigit() || it == '.' } ?: ""
                        val from = parts.getOrNull(1)?.takeIf { it.length == 3 } ?: _state.value.fromCode
                        val to = parts.lastOrNull()?.takeIf { it.length == 3 } ?: _state.value.toCode
                        _state.value = _state.value.copy(amountInput = amt, fromCode = from, toCode = to)
                        recompute()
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
        refreshRates(silentIfOffline = true)
    }

    fun onDigit(ch: Char) {
        val cur = _state.value.amountInput
        val next = when {
            cur.isEmpty() || cur == "0" -> ch.toString()
            cur.length < 15 -> cur + ch
            else -> cur
        }
        updateInput(next)
    }

    fun onDecimal() {
        val cur = _state.value.amountInput
        val next = when {
            cur.isEmpty() -> "0."
            !cur.contains('.') -> "$cur."
            else -> cur
        }
        updateInput(next)
    }

    fun onBackspace() {
        val cur = _state.value.amountInput
        updateInput(if (cur.length <= 1) "" else cur.dropLast(1))
    }

    fun onClear() {
        updateInput("")
    }

    fun swapCurrencies() {
        val cur = _state.value
        _state.value = cur.copy(fromCode = cur.toCode, toCode = cur.fromCode)
        savedStateHandle["cur_from"] = _state.value.fromCode
        savedStateHandle["cur_to"] = _state.value.toCode
        recompute(userEdited = cur.amountInput.isNotBlank())
    }

    fun selectFromCurrency(code: String) {
        _state.value = _state.value.copy(fromCode = code)
        savedStateHandle["cur_from"] = code
        viewModelScope.launch { settingsRepository.addRecentCurrency(code) }
        recompute(userEdited = _state.value.amountInput.isNotBlank())
    }

    fun selectToCurrency(code: String) {
        _state.value = _state.value.copy(toCode = code)
        savedStateHandle["cur_to"] = code
        viewModelScope.launch { settingsRepository.addRecentCurrency(code) }
        recompute(userEdited = _state.value.amountInput.isNotBlank())
    }

    fun toggleFavorite(code: String) {
        viewModelScope.launch { settingsRepository.toggleFavoriteCurrency(code) }
    }

    fun saveCustomRate(rawRate: String): Boolean {
        val clean = DigitFormatter.fromBanglaDigits(rawRate).trim().replace(",", "")
        val parsed = clean.toDoubleOrNull() ?: return false
        if (parsed <= 0.0 || parsed.isInfinite() || parsed.isNaN()) return false
        val cur = _state.value
        viewModelScope.launch {
            settingsRepository.setCustomCurrencyRate(cur.fromCode, cur.toCode, parsed)
        }
        return true
    }

    fun clearCustomRateForCurrentPair() {
        val cur = _state.value
        viewModelScope.launch {
            settingsRepository.clearCustomCurrencyRate(cur.fromCode, cur.toCode)
        }
    }

    fun currentPairNumericRateString(): String {
        val cur = _state.value
        val resolved = engine.resolveEffectivePairRate(
            fromCode = cur.fromCode,
            toCode = cur.toCode,
            usdRates = latestSnapshot.usdRates,
            customPairRates = customPairRates
        )?.first ?: return ""
        return DigitFormatter.formatBigDecimal(resolved, precision = 6, useGrouping = false)
    }

    fun refreshRates(silentIfOffline: Boolean = false) {
        viewModelScope.launch {
            val online = currencyRepository.isOnline()
            if (!online) {
                _state.value = _state.value.copy(
                    isRefreshing = false,
                    isOffline = true,
                    networkNotice = if (silentIfOffline) null else "offline"
                )
                return@launch
            }
            _state.value = _state.value.copy(isRefreshing = true, isOffline = false, networkNotice = null)
            when (val outcome = currencyRepository.refreshRates()) {
                is RefreshRatesOutcome.Success -> {
                    _state.value = _state.value.copy(
                        isRefreshing = false,
                        isOffline = false,
                        networkNotice = null
                    )
                }
                RefreshRatesOutcome.Offline -> {
                    _state.value = _state.value.copy(
                        isRefreshing = false,
                        isOffline = true,
                        networkNotice = if (silentIfOffline) null else "offline"
                    )
                }
                is RefreshRatesOutcome.Error -> {
                    _state.value = _state.value.copy(
                        isRefreshing = false,
                        isOffline = !currencyRepository.isOnline(),
                        networkNotice = outcome.message
                    )
                }
            }
        }
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.CURRENCY,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.CURRENCY,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val res = cur.conversion ?: return null
        val amtVal = cur.amountInput.toDoubleOrNull() ?: return null
        if (amtVal <= 0.0) return null
        return "${cur.amountInput} ${cur.fromCode} → ${cur.toCode}" to "${res.formattedConverted} ${cur.toCode}"
    }

    private fun updateInput(input: String) {
        _state.value = _state.value.copy(amountInput = input)
        savedStateHandle["cur_amt"] = input
        recompute(userEdited = input.isNotBlank())
    }

    private fun recompute(userEdited: Boolean = false) {
        val cur = _state.value
        val conv = engine.convert(
            rawAmount = cur.amountInput,
            fromCode = cur.fromCode,
            toCode = cur.toCode,
            usdRates = latestSnapshot.usdRates,
            customPairRates = customPairRates
        )
        val effectiveRate = engine.resolveEffectivePairRate(
            fromCode = cur.fromCode,
            toCode = cur.toCode,
            usdRates = latestSnapshot.usdRates,
            customPairRates = customPairRates
        )
        val unitRate = engine.unitRateText(
            fromCode = cur.fromCode,
            toCode = cur.toCode,
            usdRates = latestSnapshot.usdRates,
            customPairRates = customPairRates
        )
        _state.value = cur.copy(
            conversion = conv,
            unitRateText = unitRate,
            isCustomRate = effectiveRate?.second == true,
            lastUpdatedMs = latestSnapshot.lastUpdatedMs,
            isUsingBaseline = latestSnapshot.isUsingFallbackBaseline,
            isOffline = !currencyRepository.isOnline()
        )
        if (userEdited && conv != null) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }

    private fun restoreInitial(): CurrencyUiState {
        return CurrencyUiState(
            amountInput = savedStateHandle.get<String>("cur_amt") ?: "",
            fromCode = savedStateHandle.get<String>("cur_from") ?: "BDT",
            toCode = savedStateHandle.get<String>("cur_to") ?: "USD"
        )
    }
}
