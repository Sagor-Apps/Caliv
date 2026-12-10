package com.example.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.AsrMadhhab
import com.example.domain.engine.PrayerCalcMethod
import com.example.domain.engine.PrayerCityCatalog
import com.example.domain.engine.PrayerCityPreset
import com.example.domain.engine.PrayerQiblaEngine
import com.example.domain.engine.PrayerTimesResult
import com.example.domain.model.CalculatorType
import com.example.domain.util.DigitFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class PrayerQiblaUiState(
    val date: LocalDate = LocalDate.now(),
    val selectedCity: PrayerCityPreset? = PrayerCityCatalog.presets.first(),
    val useCustomCoords: Boolean = false,
    val latInput: String = "23.8103",
    val lngInput: String = "90.4125",
    val utcOffsetInput: String = "6",
    val method: PrayerCalcMethod = PrayerCalcMethod.KARACHI,
    val madhhab: AsrMadhhab = AsrMadhhab.HANAFI,
    val result: PrayerTimesResult? = null
)

@HiltViewModel
class PrayerQiblaViewModel @Inject constructor(
    private val engine: PrayerQiblaEngine,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PrayerQiblaUiState())
    val state: StateFlow<PrayerQiblaUiState> = _state.asStateFlow()

    init {
        recompute(_state.value)
    }

    fun selectToday() = recompute(_state.value.copy(date = LocalDate.now()))
    fun setDate(date: LocalDate) = recompute(_state.value.copy(date = date))

    fun selectCity(city: PrayerCityPreset) {
        recompute(
            _state.value.copy(
                selectedCity = city,
                useCustomCoords = false,
                latInput = city.latitude.toString(),
                lngInput = city.longitude.toString(),
                utcOffsetInput = city.utcOffsetHours.toString().removeSuffix(".0")
            )
        )
    }

    fun toggleCustomCoords(enabled: Boolean) {
        if (!enabled) {
            val city = _state.value.selectedCity ?: PrayerCityCatalog.presets.first()
            selectCity(city)
        } else {
            recompute(_state.value.copy(useCustomCoords = true))
        }
    }

    fun setLat(v: String) = recompute(_state.value.copy(latInput = sanitizeSignedDecimal(v)))
    fun setLng(v: String) = recompute(_state.value.copy(lngInput = sanitizeSignedDecimal(v)))
    fun setUtcOffset(v: String) = recompute(_state.value.copy(utcOffsetInput = sanitizeSignedDecimal(v)))
    fun selectMethod(m: PrayerCalcMethod) = recompute(_state.value.copy(method = m))
    fun selectMadhhab(m: AsrMadhhab) = recompute(_state.value.copy(madhhab = m))

    fun saveSnapshotToHistory(): Boolean {
        val cur = _state.value
        val res = cur.result ?: return false
        val cityName = if (cur.useCustomCoords) "${cur.latInput},${cur.lngInput}" else cur.selectedCity?.nameEn ?: "Location"
        viewModelScope.launch {
            historyRepository.recordCalculation(
                CalculatorType.PRAYER_QIBLA,
                "$cityName (${cur.date})",
                "Fajr ${res.fajr} • Dhuhr ${res.dhuhr} • Maghrib ${res.maghrib} • Qibla ${res.qiblaDegrees}°"
            )
        }
        return true
    }

    private fun recompute(base: PrayerQiblaUiState) {
        val lat = DigitFormatter.fromBanglaDigits(base.latInput).toDoubleOrNull()
        val lng = DigitFormatter.fromBanglaDigits(base.lngInput).toDoubleOrNull()
        val tz = DigitFormatter.fromBanglaDigits(base.utcOffsetInput).toDoubleOrNull()
        val res = if (lat != null && lng != null && tz != null) {
            engine.calculate(base.date, lat, lng, tz, base.method, base.madhhab)
        } else null
        _state.value = base.copy(result = res)
    }

    private fun sanitizeSignedDecimal(raw: String): String {
        val norm = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for (ch in norm) {
                if (ch.isDigit()) append(ch)
                else if (ch == '-' && isEmpty()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= 10) break
            }
        }
    }
}
