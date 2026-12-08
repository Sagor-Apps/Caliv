package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CalculatorType(val routeKey: String) {
    BASIC("basic"),
    SCIENTIFIC("scientific"),
    AGE("age"),
    DATE("date"),
    MON("mon"),
    TIME("time"),
    CURRENCY("currency"),
    BINARY("binary"),
    UNIT("unit"),
    FINANCE("finance"),
    PERCENTAGE("percentage"),
    FRACTION("fraction"),
    RATIO("ratio"),
    AVERAGE("average"),
    SPEED("speed"),
    GEOMETRY("geometry"),
    FUEL("fuel"),
    ELECTRICITY("electricity"),
    LAND("land"),
    GOLD("gold"),
    BENGALI_CALENDAR("bengali_calendar"),
    NUMBER_WORDS("number_words"),
    GPA("gpa"),
    BMI("bmi"),
    ZAKAT("zakat"),
    INHERITANCE("inheritance"),
    HIJRI_CALENDAR("hijri_calendar"),
    PRAYER_QIBLA("prayer_qibla"),
    TASBIH("tasbih")
}

@Serializable
enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

@Serializable
enum class AccentColorOption {
    CORAL,
    BLUE,
    EMERALD,
    INDIGO,
    ROSE,
    AMBER
}

@Serializable
enum class AppLanguage(val code: String) {
    EN("en"),
    BN("bn")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentColor: AccentColorOption = AccentColorOption.CORAL,
    val language: AppLanguage = AppLanguage.EN,
    val useBanglaDigits: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val decimalPrecision: Int = 6,
    val historyEnabled: Boolean = true,
    val favoriteCurrencies: Set<String> = setOf("BDT", "USD", "EUR", "GBP", "INR", "SAR"),
    val recentCurrencies: List<String> = listOf("BDT", "USD")
)

data class HistoryItem(
    val id: Long = 0,
    val calculatorType: CalculatorType,
    val expression: String,
    val result: String,
    val timestampMs: Long
)
