package com.example.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentColorOption
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class SavedBasicCalc(
    val tokens: List<String> = listOf("0"),
    val expressionDisplay: String = "",
    val resultDisplay: String = "0",
    val livePreview: String = "",
    val isResultShown: Boolean = false
)

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "caliv_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val LANGUAGE = stringPreferencesKey("language")
        val BANGLA_DIGITS = booleanPreferencesKey("bangla_digits")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DECIMAL_PRECISION = intPreferencesKey("decimal_precision")
        val HISTORY_ENABLED = booleanPreferencesKey("history_enabled")
        val FAVORITE_CURRENCIES = stringSetPreferencesKey("favorite_currencies")
        val RECENT_CURRENCIES = stringPreferencesKey("recent_currencies")

        // Remember previous calculation state ONLY for Basic calculator
        val LAST_BASIC_TOKENS = stringPreferencesKey("last_basic_tokens")
        val LAST_BASIC_EXPR = stringPreferencesKey("last_basic_expr")
        val LAST_BASIC_RESULT = stringPreferencesKey("last_basic_result")
        val LAST_BASIC_PREVIEW = stringPreferencesKey("last_basic_preview")
        val LAST_BASIC_SHOWN = booleanPreferencesKey("last_basic_shown")

        // Mon unit standard preference (e.g. 40 kg or 37.3242 kg)
        val MON_KG_PER_MON = stringPreferencesKey("mon_kg_per_mon")

        // Custom currency pair overrides (encoded as "FROM>TO=RATE;...")
        val CUSTOM_CURRENCY_RATES = stringPreferencesKey("custom_currency_rates")

        // Land standard preferences
        val LAND_SQFT_PER_KATHA = stringPreferencesKey("land_sqft_per_katha")
        val LAND_KATHA_PER_BIGHA = stringPreferencesKey("land_katha_per_bigha")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.find { it.name == name }
        } ?: ThemeMode.LIGHT

        val accent = prefs[Keys.ACCENT_COLOR]?.let { name ->
            AccentColorOption.entries.find { it.name == name }
        } ?: AccentColorOption.CORAL

        val lang = prefs[Keys.LANGUAGE]?.let { code ->
            AppLanguage.entries.find { it.code == code }
        } ?: AppLanguage.EN

        val recents = prefs[Keys.RECENT_CURRENCIES]
            ?.split(',')
            ?.filter { it.isNotBlank() }
            ?: listOf("BDT", "USD")

        AppSettings(
            themeMode = theme,
            accentColor = accent,
            language = lang,
            useBanglaDigits = prefs[Keys.BANGLA_DIGITS] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
            decimalPrecision = (prefs[Keys.DECIMAL_PRECISION] ?: 6).coerceIn(2, 10),
            historyEnabled = prefs[Keys.HISTORY_ENABLED] ?: true,
            favoriteCurrencies = prefs[Keys.FAVORITE_CURRENCIES]
                ?: setOf("BDT", "USD", "EUR", "GBP", "INR", "SAR"),
            recentCurrencies = recents
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(option: AccentColorOption) {
        context.settingsDataStore.edit { it[Keys.ACCENT_COLOR] = option.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setUseBanglaDigits(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BANGLA_DIGITS] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setDecimalPrecision(precision: Int) {
        context.settingsDataStore.edit { it[Keys.DECIMAL_PRECISION] = precision.coerceIn(2, 10) }
    }

    suspend fun setHistoryEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HISTORY_ENABLED] = enabled }
    }

    suspend fun toggleFavoriteCurrency(code: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_CURRENCIES]
                ?: setOf("BDT", "USD", "EUR", "GBP", "INR", "SAR")
            prefs[Keys.FAVORITE_CURRENCIES] = if (code in current) current - code else current + code
        }
    }

    suspend fun addRecentCurrency(code: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_CURRENCIES]
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?: listOf("BDT", "USD")
            val updated = (listOf(code) + current.filter { it != code }).take(6)
            prefs[Keys.RECENT_CURRENCIES] = updated.joinToString(",")
        }
    }

    suspend fun resetAll() {
        context.settingsDataStore.edit { it.clear() }
    }

    suspend fun loadLastBasicCalc(): SavedBasicCalc {
        val prefs = context.settingsDataStore.data.first()
        val rawTokens = prefs[Keys.LAST_BASIC_TOKENS]
        val tokens = if (rawTokens.isNullOrEmpty()) {
            listOf("0")
        } else {
            rawTokens.split("\u001F").filter { it.isNotEmpty() }.ifEmpty { listOf("0") }
        }
        return SavedBasicCalc(
            tokens = tokens,
            expressionDisplay = prefs[Keys.LAST_BASIC_EXPR] ?: "",
            resultDisplay = prefs[Keys.LAST_BASIC_RESULT] ?: "0",
            livePreview = prefs[Keys.LAST_BASIC_PREVIEW] ?: "",
            isResultShown = prefs[Keys.LAST_BASIC_SHOWN] ?: false
        )
    }

    suspend fun saveLastBasicCalc(saved: SavedBasicCalc) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_BASIC_TOKENS] = saved.tokens.joinToString("\u001F")
            prefs[Keys.LAST_BASIC_EXPR] = saved.expressionDisplay
            prefs[Keys.LAST_BASIC_RESULT] = saved.resultDisplay
            prefs[Keys.LAST_BASIC_PREVIEW] = saved.livePreview
            prefs[Keys.LAST_BASIC_SHOWN] = saved.isResultShown
        }
    }

    suspend fun loadMonKgPerMon(): String {
        val prefs = context.settingsDataStore.data.first()
        return prefs[Keys.MON_KG_PER_MON] ?: "40"
    }

    suspend fun saveMonKgPerMon(kgPerMon: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MON_KG_PER_MON] = kgPerMon
        }
    }

    val customCurrencyRatesFlow: Flow<Map<String, Double>> = context.settingsDataStore.data.map { prefs ->
        decodeRateMap(prefs[Keys.CUSTOM_CURRENCY_RATES])
    }

    suspend fun setCustomCurrencyRate(fromCode: String, toCode: String, rate: Double) {
        val f = fromCode.uppercase()
        val t = toCode.uppercase()
        if (rate <= 0.0 || f == t) return
        context.settingsDataStore.edit { prefs ->
            val map = decodeRateMap(prefs[Keys.CUSTOM_CURRENCY_RATES]).toMutableMap()
            map.remove("$t>$f")
            map["$f>$t"] = rate
            prefs[Keys.CUSTOM_CURRENCY_RATES] = encodeRateMap(map)
        }
    }

    suspend fun clearCustomCurrencyRate(fromCode: String, toCode: String) {
        val f = fromCode.uppercase()
        val t = toCode.uppercase()
        context.settingsDataStore.edit { prefs ->
            val map = decodeRateMap(prefs[Keys.CUSTOM_CURRENCY_RATES]).toMutableMap()
            map.remove("$f>$t")
            map.remove("$t>$f")
            prefs[Keys.CUSTOM_CURRENCY_RATES] = encodeRateMap(map)
        }
    }

    suspend fun loadLandStandard(): Pair<String, String> {
        val prefs = context.settingsDataStore.data.first()
        val kathaSqFt = prefs[Keys.LAND_SQFT_PER_KATHA] ?: "720"
        val bighaKatha = prefs[Keys.LAND_KATHA_PER_BIGHA] ?: "20"
        return kathaSqFt to bighaKatha
    }

    suspend fun saveLandStandard(sqFtPerKatha: String, kathaPerBigha: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAND_SQFT_PER_KATHA] = sqFtPerKatha
            prefs[Keys.LAND_KATHA_PER_BIGHA] = kathaPerBigha
        }
    }

    private fun decodeRateMap(raw: String?): Map<String, Double> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(';')
            .mapNotNull { entry ->
                val parts = entry.split('=')
                if (parts.size == 2) {
                    val v = parts[1].toDoubleOrNull()
                    if (v != null && v > 0.0) parts[0] to v else null
                } else null
            }
            .toMap()
    }

    private fun encodeRateMap(map: Map<String, Double>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value}" }
}
