package com.example.data.repository

import com.example.data.local.preferences.SavedBasicCalc
import com.example.data.local.preferences.SettingsDataStore
import com.example.domain.model.AccentColorOption
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: SettingsDataStore
) {
    val settings: Flow<AppSettings> = dataStore.settingsFlow

    private val _dataClearedSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val dataClearedSignal: SharedFlow<Unit> = _dataClearedSignal.asSharedFlow()

    suspend fun setThemeMode(mode: ThemeMode) = dataStore.setThemeMode(mode)
    suspend fun setAccentColor(option: AccentColorOption) = dataStore.setAccentColor(option)
    suspend fun setLanguage(language: AppLanguage) = dataStore.setLanguage(language)
    suspend fun setUseBanglaDigits(enabled: Boolean) = dataStore.setUseBanglaDigits(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = dataStore.setHapticsEnabled(enabled)
    suspend fun setSoundEnabled(enabled: Boolean) = dataStore.setSoundEnabled(enabled)
    suspend fun setDecimalPrecision(precision: Int) = dataStore.setDecimalPrecision(precision)
    suspend fun setHistoryEnabled(enabled: Boolean) = dataStore.setHistoryEnabled(enabled)
    suspend fun toggleFavoriteCurrency(code: String) = dataStore.toggleFavoriteCurrency(code)
    suspend fun addRecentCurrency(code: String) = dataStore.addRecentCurrency(code)
    suspend fun resetAll() {
        dataStore.resetAll()
        _dataClearedSignal.tryEmit(Unit)
    }

    suspend fun loadLastBasicCalc() = dataStore.loadLastBasicCalc()
    suspend fun saveLastBasicCalc(saved: SavedBasicCalc) = dataStore.saveLastBasicCalc(saved)
    suspend fun loadMonKgPerMon() = dataStore.loadMonKgPerMon()
    suspend fun saveMonKgPerMon(kgPerMon: String) = dataStore.saveMonKgPerMon(kgPerMon)
    val customCurrencyRates: Flow<Map<String, Double>> = dataStore.customCurrencyRatesFlow
    suspend fun setCustomCurrencyRate(fromCode: String, toCode: String, rate: Double) =
        dataStore.setCustomCurrencyRate(fromCode, toCode, rate)
    suspend fun clearCustomCurrencyRate(fromCode: String, toCode: String) =
        dataStore.clearCustomCurrencyRate(fromCode, toCode)
    suspend fun loadLandStandard() = dataStore.loadLandStandard()
    suspend fun saveLandStandard(sqFtPerKatha: String, kathaPerBigha: String) =
        dataStore.saveLandStandard(sqFtPerKatha, kathaPerBigha)
}
