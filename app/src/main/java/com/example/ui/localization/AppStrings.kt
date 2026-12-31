package com.example.ui.localization

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.model.AppLanguage
import com.example.domain.model.CalculatorType
import com.example.domain.util.DigitFormatter
import java.time.DayOfWeek

@Immutable
data class PickerStrings(
    val enterDate: String,
    val calendar: String,
    val day: String,
    val month: String,
    val year: String,
    val invalidDate: String,
    val hour: String,
    val minute: String,
    val am: String,
    val pm: String,
    val now: String
)

@Immutable
data class PercentageStrings(
    val tabPercentOf: String,
    val tabWhatPercent: String,
    val tabChange: String,
    val tabFindWhole: String,
    val rateLabel: String,
    val baseLabel: String,
    val partLabel: String,
    val fromLabel: String,
    val toLabel: String,
    val resultLabel: String,
    val addedLabel: String,
    val subtractedLabel: String,
    val differenceLabel: String,
    val multiplierLabel: String,
    val remainderLabel: String,
    val emptyPrompt: String
)

@Immutable
data class GpaStrings(
    val scaleUniv: String,
    val scaleBoard: String,
    val courseLabel: String,
    val creditLabel: String,
    val gradeLabel: String,
    val addCourse: String,
    val cumulativeSection: String,
    val prevCgpa: String,
    val prevCredits: String,
    val termScore: String,
    val cumulativeScore: String,
    val totalCredits: String,
    val totalPoints: String,
    val emptyPrompt: String,
    val clearAll: String
)

@Immutable
data class ExtraFeatureStrings(
    val tabCompound: String,
    val principalAmount: String,
    val yearsTenure: String,
    val compoundFrequency: String,
    val freqMonthly: String,
    val freqQuarterly: String,
    val freqHalfYearly: String,
    val freqYearly: String,
    val maturityAmount: String,
    val bmiIdealWeight: String,
    val bmiBmrSectionTitle: String,
    val bmiAgeLabel: String,
    val bmiMale: String,
    val bmiFemale: String,
    val bmiBmrLabel: String,
    val bmiCaloriesSedentary: String,
    val bmiCaloriesModerate: String,
    val bmiCaloriesActive: String,
    val ageMilestoneDays: String
)

@Immutable
data class AppStrings(
    val language: AppLanguage,
    val appName: String,
    val calculatorsSection: String,
    val utilitiesSection: String,
    val basic: String,
    val scientific: String,
    val age: String,
    val mon: String,
    val time: String,
    val currency: String,
    val binary: String,
    val unit: String,
    val finance: String,
    val percentage: String,
    val gpa: String,
    val bmi: String,
    val history: String,
    val settings: String,
    val copiedToClipboard: String,
    val divideByZeroError: String,
    val syntaxError: String,
    val domainError: String,
    val overflowError: String,
    val invalidInputError: String,
    val negativeShiftError: String,
    // Age
    val dateOfBirth: String,
    val asOfDate: String,
    val exactAge: String,
    val years: String,
    val months: String,
    val days: String,
    val totalMonths: String,
    val totalWeeks: String,
    val totalDays: String,
    val totalHours: String,
    val totalMinutes: String,
    val totalSeconds: String,
    val nextBirthday: String,
    val bornOn: String,
    val happyBirthdayToday: String,
    val futureBirthDateError: String,
    val todayShortcut: String,
    val weeksShort: String,
    val saveToHistory: String,
    val savedToHistory: String,
    val nothingToSave: String,
    // Mon
    val kgToMon: String,
    val monToKg: String,
    val kilogramLabel: String,
    val monLabel: String,
    val serLabel: String,
    val chhatakLabel: String,
    val traditionalBreakdown: String,
    val totalSerLabel: String,
    val monFormulaNote: String,
    val setMonValueTitle: String,
    val monCustomKgLabel: String,
    val monStandardPreset: String,
    val monTraditionalPreset: String,
    val pricePerKgLabel: String,
    val pricePerMonLabel: String,
    val totalPriceLabel: String,
    val tapToTypeHint: String,
    // Time
    val tabAddSub: String,
    val tabDifference: String,
    val tabConvert: String,
    val addMode: String,
    val subtractMode: String,
    val firstDuration: String,
    val secondDuration: String,
    val hoursShort: String,
    val minutesShort: String,
    val secondsShort: String,
    val daysShort: String,
    val startTime: String,
    val endTime: String,
    val use24Hour: String,
    val readableDuration: String,
    val totalSecondsLabel: String,
    val fromUnit: String,
    val toUnit: String,
    val unitSeconds: String,
    val unitMinutes: String,
    val unitHours: String,
    val unitDays: String,
    val unitWeeks: String,
    val unitMonths: String,
    val unitYears: String,
    // Currency
    val fromCurrency: String,
    val toCurrency: String,
    val searchCurrencyHint: String,
    val favorites: String,
    val recents: String,
    val allCurrencies: String,
    val lastUpdatedLabel: String,
    val offlineBadge: String,
    val baselineBadge: String,
    val liveRatesBadge: String,
    val refreshingRates: String,
    val networkFallbackNotice: String,
    val tapToSelectCurrency: String,
    // Binary
    val signedMode: String,
    val unsignedMode: String,
    val binLabel: String,
    val octLabel: String,
    val decLabel: String,
    val hexLabel: String,
    // History
    val searchHistoryHint: String,
    val allFilter: String,
    val today: String,
    val yesterday: String,
    val earlier: String,
    val emptyHistoryTitle: String,
    val emptyHistorySubtitle: String,
    val clearAll: String,
    val clearHistoryConfirmTitle: String,
    val clearHistoryConfirmBody: String,
    val cancel: String,
    val confirm: String,
    val delete: String,
    val tapToReuseHint: String,
    val historySavingLabel: String,
    val historySavingPausedDesc: String,
    val historySavingActiveDesc: String,
    // Settings
    val appearanceSection: String,
    val themeModeLabel: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val languageLabel: String,
    val banglaDigitsLabel: String,
    val banglaDigitsDesc: String,
    val feedbackSection: String,
    val hapticsLabel: String,
    val soundLabel: String,
    val calculationSection: String,
    val decimalPrecisionLabel: String,
    val saveHistoryLabel: String,
    val dataSection: String,
    val clearAllDataLabel: String,
    val clearAllDataDesc: String,
    val clearDataConfirmTitle: String,
    val clearDataConfirmBody: String,
    val dataClearedToast: String,
    val aboutSection: String,
    val aboutTitle: String,
    val aboutDescription: String,
    val versionLabel: String,
    // Unit Converter
    val unitLength: String,
    val unitMass: String,
    val unitArea: String,
    val unitTemp: String,
    val unitVolume: String,
    val unitSpeed: String,
    val unitData: String,
    val allUnitsBreakdown: String,
    val selectUnit: String,
    // Finance
    val tabDiscount: String,
    val tabTip: String,
    val tabLoanEmi: String,
    val originalPrice: String,
    val discountPercent: String,
    val vatTaxPercent: String,
    val finalPrice: String,
    val youSave: String,
    val taxAmount: String,
    val billAmount: String,
    val tipPercent: String,
    val peopleCount: String,
    val perPerson: String,
    val totalTip: String,
    val grandTotal: String,
    val loanAmount: String,
    val interestRate: String,
    val tenureMonths: String,
    val monthlyEmi: String,
    val totalInterest: String,
    val totalPayment: String,
    val principalShare: String,
    val interestShare: String,
    // BMI
    val bmiWeightLabel: String,
    val bmiHeightLabel: String,
    val bmiFeetShort: String,
    val bmiInchesShort: String,
    val bmiScoreLabel: String,
    val bmiUnderweight: String,
    val bmiNormal: String,
    val bmiOverweight: String,
    val bmiObese: String,
    val bmiHealthyRange: String,
    val bmiPrimeLabel: String,
    val bmiGainToHealthy: String,
    val bmiLoseToHealthy: String,
    val bmiInHealthyRange: String,
    val bmiInvalidPrompt: String,
    // Empty state prompts
    val selectDateHint: String,
    val selectTimeHint: String,
    val ageEmptyPrompt: String,
    val timeEmptyPrompt: String,
    val timeDiffEmptyPrompt: String,
    val unitEmptyPrompt: String,
    val financeEmptyPrompt: String,
    val picker: PickerStrings,
    val pct: PercentageStrings,
    val gpaStrings: GpaStrings,
    val extra: ExtraFeatureStrings,
    val suite: ExpandedSuiteStrings
) {
    val pickerEnterDate: String get() = picker.enterDate
    val pickerCalendar: String get() = picker.calendar
    val pickerDay: String get() = picker.day
    val pickerMonth: String get() = picker.month
    val pickerYear: String get() = picker.year
    val pickerInvalidDate: String get() = picker.invalidDate
    val pickerHour: String get() = picker.hour
    val pickerMinute: String get() = picker.minute
    val pickerAm: String get() = picker.am
    val pickerPm: String get() = picker.pm
    val pickerNow: String get() = picker.now

    val pctTabPercentOf: String get() = pct.tabPercentOf
    val pctTabWhatPercent: String get() = pct.tabWhatPercent
    val pctTabChange: String get() = pct.tabChange
    val pctTabFindWhole: String get() = pct.tabFindWhole
    val pctRateLabel: String get() = pct.rateLabel
    val pctBaseLabel: String get() = pct.baseLabel
    val pctPartLabel: String get() = pct.partLabel
    val pctFromLabel: String get() = pct.fromLabel
    val pctToLabel: String get() = pct.toLabel
    val pctResultLabel: String get() = pct.resultLabel
    val pctAddedLabel: String get() = pct.addedLabel
    val pctSubtractedLabel: String get() = pct.subtractedLabel
    val pctDifferenceLabel: String get() = pct.differenceLabel
    val pctMultiplierLabel: String get() = pct.multiplierLabel
    val pctRemainderLabel: String get() = pct.remainderLabel
    val pctEmptyPrompt: String get() = pct.emptyPrompt

    val gpaScaleUniv: String get() = gpaStrings.scaleUniv
    val gpaScaleBoard: String get() = gpaStrings.scaleBoard
    val gpaCourseLabel: String get() = gpaStrings.courseLabel
    val gpaCreditLabel: String get() = gpaStrings.creditLabel
    val gpaGradeLabel: String get() = gpaStrings.gradeLabel
    val gpaAddCourse: String get() = gpaStrings.addCourse
    val gpaCumulativeSection: String get() = gpaStrings.cumulativeSection
    val gpaPrevCgpa: String get() = gpaStrings.prevCgpa
    val gpaPrevCredits: String get() = gpaStrings.prevCredits
    val gpaTermScore: String get() = gpaStrings.termScore
    val gpaCumulativeScore: String get() = gpaStrings.cumulativeScore
    val gpaTotalCredits: String get() = gpaStrings.totalCredits
    val gpaTotalPoints: String get() = gpaStrings.totalPoints
    val gpaEmptyPrompt: String get() = gpaStrings.emptyPrompt
    val gpaClearAll: String get() = gpaStrings.clearAll

    val tabCompound: String get() = extra.tabCompound
    val principalAmount: String get() = extra.principalAmount
    val yearsTenure: String get() = extra.yearsTenure
    val compoundFrequency: String get() = extra.compoundFrequency
    val freqMonthly: String get() = extra.freqMonthly
    val freqQuarterly: String get() = extra.freqQuarterly
    val freqHalfYearly: String get() = extra.freqHalfYearly
    val freqYearly: String get() = extra.freqYearly
    val maturityAmount: String get() = extra.maturityAmount
    val bmiIdealWeight: String get() = extra.bmiIdealWeight
    val bmiBmrSectionTitle: String get() = extra.bmiBmrSectionTitle
    val bmiAgeLabel: String get() = extra.bmiAgeLabel
    val bmiMale: String get() = extra.bmiMale
    val bmiFemale: String get() = extra.bmiFemale
    val bmiBmrLabel: String get() = extra.bmiBmrLabel
    val bmiCaloriesSedentary: String get() = extra.bmiCaloriesSedentary
    val bmiCaloriesModerate: String get() = extra.bmiCaloriesModerate
    val bmiCaloriesActive: String get() = extra.bmiCaloriesActive
    val ageMilestoneDays: String get() = extra.ageMilestoneDays

    fun calculatorTitle(type: CalculatorType): String = when (type) {
        CalculatorType.BASIC -> basic
        CalculatorType.SCIENTIFIC -> scientific
        CalculatorType.AGE -> age
        CalculatorType.DATE -> suite.nav.dateTitle
        CalculatorType.MON -> mon
        CalculatorType.TIME -> time
        CalculatorType.CURRENCY -> currency
        CalculatorType.BINARY -> binary
        CalculatorType.UNIT -> unit
        CalculatorType.FINANCE -> finance
        CalculatorType.PERCENTAGE -> percentage
        CalculatorType.FRACTION -> suite.nav.fractionTitle
        CalculatorType.RATIO -> suite.nav.ratioTitle
        CalculatorType.AVERAGE -> suite.nav.averageTitle
        CalculatorType.SPEED -> suite.nav.speedTitle
        CalculatorType.GEOMETRY -> suite.nav.geometryTitle
        CalculatorType.FUEL -> suite.nav.fuelTitle
        CalculatorType.ELECTRICITY -> suite.nav.electricityTitle
        CalculatorType.LAND -> suite.nav.landTitle
        CalculatorType.GOLD -> suite.nav.goldTitle
        CalculatorType.BENGALI_CALENDAR -> suite.nav.bengaliCalendarTitle
        CalculatorType.NUMBER_WORDS -> suite.nav.numberWordsTitle
        CalculatorType.GPA -> gpa
        CalculatorType.BMI -> bmi
        CalculatorType.ZAKAT -> suite.nav.zakatTitle
        CalculatorType.INHERITANCE -> suite.nav.inheritanceTitle
        CalculatorType.HIJRI_CALENDAR -> suite.nav.hijriCalendarTitle
        CalculatorType.PRAYER_QIBLA -> suite.nav.prayerQiblaTitle
        CalculatorType.TASBIH -> suite.nav.tasbihTitle
    }

    fun unitCategoryLabel(category: com.example.domain.engine.UnitCategory): String = when (category) {
        com.example.domain.engine.UnitCategory.LENGTH -> unitLength
        com.example.domain.engine.UnitCategory.MASS -> unitMass
        com.example.domain.engine.UnitCategory.AREA -> unitArea
        com.example.domain.engine.UnitCategory.TEMPERATURE -> unitTemp
        com.example.domain.engine.UnitCategory.VOLUME -> unitVolume
        com.example.domain.engine.UnitCategory.SPEED -> unitSpeed
        com.example.domain.engine.UnitCategory.DATA -> unitData
    }

    fun unitName(id: String): String = when (language) {
        AppLanguage.EN -> when (id) {
            "mm" -> "Millimeter"
            "cm" -> "Centimeter"
            "m" -> "Meter"
            "km" -> "Kilometer"
            "in" -> "Inch"
            "ft" -> "Foot"
            "yd" -> "Yard"
            "mi" -> "Mile"
            "mg" -> "Milligram"
            "g" -> "Gram"
            "kg" -> "Kilogram"
            "ton" -> "Metric Ton"
            "oz" -> "Ounce"
            "lb" -> "Pound"
            "bhori" -> "Bhori (ভরি)"
            "ser" -> "Ser (সের)"
            "mon" -> "Mon (মণ)"
            "sqm" -> "Square Meter"
            "sqft" -> "Square Foot"
            "sqyd" -> "Square Yard"
            "sqkm" -> "Square Kilometer"
            "decimal" -> "Decimal (শতাংশ)"
            "katha" -> "Katha (কাঠা)"
            "bigha" -> "Bigha (বিঘা)"
            "acre" -> "Acre"
            "hectare" -> "Hectare"
            "c" -> "Celsius"
            "f" -> "Fahrenheit"
            "k" -> "Kelvin"
            "ml" -> "Milliliter"
            "l" -> "Liter"
            "m3" -> "Cubic Meter"
            "floz" -> "Fluid Ounce"
            "cup" -> "Cup"
            "gal" -> "Gallon"
            "mps" -> "Meter / sec"
            "kmh" -> "Kilometer / hr"
            "mph" -> "Mile / hr"
            "knot" -> "Knot"
            "bit" -> "Bit"
            "nibble" -> "Nibble"
            "byte" -> "Byte"
            "kb" -> "Kilobyte"
            "mb" -> "Megabyte"
            "gb" -> "Gigabyte"
            "tb" -> "Terabyte"
            "pb" -> "Petabyte"
            else -> id
        }
        AppLanguage.BN -> when (id) {
            "mm" -> "মিলিমিটার"
            "cm" -> "সেন্টিমিটার"
            "m" -> "মিটার"
            "km" -> "কিলোমিটার"
            "in" -> "ইঞ্চি"
            "ft" -> "ফুট"
            "yd" -> "গজ"
            "mi" -> "মাইল"
            "mg" -> "মিলিগ্রাম"
            "g" -> "গ্রাম"
            "kg" -> "কিলোগ্রাম"
            "ton" -> "মেট্রিক টন"
            "oz" -> "আউন্স"
            "lb" -> "পাউন্ড"
            "bhori" -> "ভরি"
            "ser" -> "সের"
            "mon" -> "মণ"
            "sqm" -> "বর্গ মিটার"
            "sqft" -> "বর্গ ফুট"
            "sqyd" -> "বর্গ গজ"
            "sqkm" -> "বর্গ কিমি"
            "decimal" -> "শতাংশ (ডেসিমেল)"
            "katha" -> "কাঠা"
            "bigha" -> "বিঘা"
            "acre" -> "একর"
            "hectare" -> "হেক্টর"
            "c" -> "সেলসিয়াস"
            "f" -> "ফারেনহাইট"
            "k" -> "কেলভিন"
            "ml" -> "মিলিলিটার"
            "l" -> "লিটার"
            "m3" -> "ঘন মিটার"
            "floz" -> "ফ্লুইড আউন্স"
            "cup" -> "কাপ"
            "gal" -> "গ্যালন"
            "mps" -> "মিটার / সেকেন্ড"
            "kmh" -> "কিমি / ঘণ্টা"
            "mph" -> "মাইল / ঘণ্টা"
            "knot" -> "নট"
            "bit" -> "বিট"
            "nibble" -> "নিবল"
            "byte" -> "বাইট"
            "kb" -> "কিলোবাইট"
            "mb" -> "মেগাবাইট"
            "gb" -> "গিগাবাইট"
            "tb" -> "টেরাবাইট"
            "pb" -> "পেটাবাইট"
            else -> id
        }
    }

    fun weekdayName(day: DayOfWeek): String = when (language) {
        AppLanguage.EN -> when (day) {
            DayOfWeek.MONDAY -> "Monday"
            DayOfWeek.TUESDAY -> "Tuesday"
            DayOfWeek.WEDNESDAY -> "Wednesday"
            DayOfWeek.THURSDAY -> "Thursday"
            DayOfWeek.FRIDAY -> "Friday"
            DayOfWeek.SATURDAY -> "Saturday"
            DayOfWeek.SUNDAY -> "Sunday"
        }
        AppLanguage.BN -> when (day) {
            DayOfWeek.MONDAY -> "সোমবার"
            DayOfWeek.TUESDAY -> "মঙ্গলবার"
            DayOfWeek.WEDNESDAY -> "বুধবার"
            DayOfWeek.THURSDAY -> "বৃহস্পতিবার"
            DayOfWeek.FRIDAY -> "শুক্রবার"
            DayOfWeek.SATURDAY -> "শনিবার"
            DayOfWeek.SUNDAY -> "রবিবার"
        }
    }
    fun monthShortName(month: Int): String = when (language) {
        AppLanguage.EN -> listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )[(month - 1).coerceIn(0, 11)]
        AppLanguage.BN -> listOf(
            "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
            "জুলাই", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
        )[(month - 1).coerceIn(0, 11)]
    }

    fun weekdayShortNames(): List<String> = when (language) {
        AppLanguage.EN -> listOf("S", "M", "T", "W", "T", "F", "S")
        AppLanguage.BN -> listOf("র", "সো", "ম", "বু", "বৃ", "শু", "শ")
    }
}

val EnglishStrings = AppStrings(
    language = AppLanguage.EN,
    appName = "Caliv",
    calculatorsSection = "CALCULATORS",
    utilitiesSection = "UTILITIES",
    basic = "Basic",
    scientific = "Scientific",
    age = "Age",
    mon = "Mon (মণ)",
    time = "Time",
    currency = "Currency",
    binary = "Binary",
    unit = "Unit",
    finance = "Finance",
    percentage = "Percentage",
    gpa = "GPA / CGPA",
    bmi = "BMI",
    history = "History",
    settings = "Settings",
    copiedToClipboard = "Copied to clipboard",
    divideByZeroError = "Cannot divide by zero",
    syntaxError = "Syntax error",
    domainError = "Math domain error",
    overflowError = "Value overflow",
    invalidInputError = "Invalid input",
    negativeShiftError = "Negative shift count",
    dateOfBirth = "Date of Birth",
    asOfDate = "As of Date",
    exactAge = "Exact Age",
    years = "Years",
    months = "Months",
    days = "Days",
    totalMonths = "Total Months",
    totalWeeks = "Total Weeks",
    totalDays = "Total Days",
    totalHours = "Total Hours",
    totalMinutes = "Total Minutes",
    totalSeconds = "Total Seconds",
    nextBirthday = "Next Birthday",
    bornOn = "Born on",
    happyBirthdayToday = "Birthday Today!",
    futureBirthDateError = "Date of birth cannot be after the target date",
    todayShortcut = "Today",
    weeksShort = "w",
    saveToHistory = "Save Snapshot",
    savedToHistory = "Saved to history",
    nothingToSave = "Nothing to save yet",
    kgToMon = "kg → Mon",
    monToKg = "Mon → kg",
    kilogramLabel = "Kilograms (kg)",
    monLabel = "Mon (মণ)",
    serLabel = "Ser (সের)",
    chhatakLabel = "Chhatak (ছটাক)",
    traditionalBreakdown = "Traditional Breakdown",
    totalSerLabel = "Total in Ser",
    monFormulaNote = "1 Mon = 40 Ser • 1 Ser = 16 Chhatak",
    setMonValueTitle = "Set 1 Mon Weight (kg)",
    monCustomKgLabel = "kg per Mon",
    monStandardPreset = "40 kg (Standard)",
    monTraditionalPreset = "37.3242 kg (Traditional)",
    pricePerKgLabel = "Price / kg",
    pricePerMonLabel = "Price / Mon",
    totalPriceLabel = "Total Price",
    tapToTypeHint = "Tap to edit",
    tabAddSub = "Add / Sub",
    tabDifference = "Difference",
    tabConvert = "Convert",
    addMode = "Add (+)",
    subtractMode = "Subtract (−)",
    firstDuration = "First Duration",
    secondDuration = "Second Duration",
    hoursShort = "h",
    minutesShort = "m",
    secondsShort = "s",
    daysShort = "d",
    startTime = "Start Date & Time",
    endTime = "End Date & Time",
    use24Hour = "24-hour",
    readableDuration = "Readable Duration",
    totalSecondsLabel = "Total Seconds",
    fromUnit = "From",
    toUnit = "To",
    unitSeconds = "Seconds",
    unitMinutes = "Minutes",
    unitHours = "Hours",
    unitDays = "Days",
    unitWeeks = "Weeks",
    unitMonths = "Months",
    unitYears = "Years",
    fromCurrency = "From",
    toCurrency = "To",
    searchCurrencyHint = "Search code or currency name...",
    favorites = "Favorites",
    recents = "Recent",
    allCurrencies = "All Currencies",
    lastUpdatedLabel = "Last updated",
    offlineBadge = "Offline",
    baselineBadge = "Baseline rates",
    liveRatesBadge = "Cached live",
    refreshingRates = "Updating rates...",
    networkFallbackNotice = "Using cached rates (offline or rate service unreachable)",
    tapToSelectCurrency = "Change",
    signedMode = "Signed",
    unsignedMode = "Unsigned",
    binLabel = "BIN",
    octLabel = "OCT",
    decLabel = "DEC",
    hexLabel = "HEX",
    searchHistoryHint = "Search calculations...",
    allFilter = "All",
    today = "Today",
    yesterday = "Yesterday",
    earlier = "Earlier",
    emptyHistoryTitle = "No calculations yet",
    emptyHistorySubtitle = "Your solved expressions and saved conversions will appear here.",
    clearAll = "Clear All",
    clearHistoryConfirmTitle = "Clear all history?",
    clearHistoryConfirmBody = "This will permanently remove every saved calculation entry.",
    cancel = "Cancel",
    confirm = "Confirm",
    delete = "Delete",
    tapToReuseHint = "Tap to reuse • Swipe to delete",
    historySavingLabel = "Save History",
    historySavingPausedDesc = "Paused — new calculations won't be recorded",
    historySavingActiveDesc = "Automatically recording all calculations",
    appearanceSection = "APPEARANCE",
    themeModeLabel = "Theme",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    languageLabel = "Language",
    banglaDigitsLabel = "Bangla Digits (০-৯)",
    banglaDigitsDesc = "Display numeric results with Bengali numerals",
    feedbackSection = "TACTILE FEEDBACK",
    hapticsLabel = "Haptic Feedback",
    soundLabel = "Key Click Sound",
    calculationSection = "CALCULATION",
    decimalPrecisionLabel = "Decimal Precision",
    saveHistoryLabel = "Save History",
    dataSection = "DATA",
    clearAllDataLabel = "Clear All App Data",
    clearAllDataDesc = "Delete saved history, cached rates, and reset preferences",
    clearDataConfirmTitle = "Reset all app data?",
    clearDataConfirmBody = "History, cached exchange rates, and preferences will be reset.",
    dataClearedToast = "All data cleared",
    aboutSection = "ABOUT CALIV",
    aboutTitle = "Caliv Calculator Suite",
    aboutDescription = "A precision neumorphic calculator built with exact BigDecimal arithmetic, custom safe expression parsing, Bengali Mon & traditional unit conversions, finance & EMI tools, time math, live-cached currency exchange, and multi-base programmer logic.",
    versionLabel = "Version 1.0.2",
    unitLength = "Length",
    unitMass = "Mass",
    unitArea = "Area",
    unitTemp = "Temp",
    unitVolume = "Volume",
    unitSpeed = "Speed",
    unitData = "Data",
    allUnitsBreakdown = "All Units",
    selectUnit = "Tap unit to change",
    tabDiscount = "Discount",
    tabTip = "Tip / Split",
    tabLoanEmi = "Loan EMI",
    originalPrice = "Original Price",
    discountPercent = "Discount (%)",
    vatTaxPercent = "VAT / Tax (%)",
    finalPrice = "Final Price",
    youSave = "You Save",
    taxAmount = "Tax Amount",
    billAmount = "Bill Amount",
    tipPercent = "Tip (%)",
    peopleCount = "Split Between",
    perPerson = "Per Person",
    totalTip = "Total Tip",
    grandTotal = "Grand Total",
    loanAmount = "Loan Principal",
    interestRate = "Annual Rate (%)",
    tenureMonths = "Tenure (Months)",
    monthlyEmi = "Monthly EMI",
    totalInterest = "Total Interest",
    totalPayment = "Total Payable",
    principalShare = "Principal",
    interestShare = "Interest",
    bmiWeightLabel = "Weight",
    bmiHeightLabel = "Height",
    bmiFeetShort = "ft",
    bmiInchesShort = "in",
    bmiScoreLabel = "Body Mass Index",
    bmiUnderweight = "Underweight",
    bmiNormal = "Normal",
    bmiOverweight = "Overweight",
    bmiObese = "Obese",
    bmiHealthyRange = "Healthy Weight Range",
    bmiPrimeLabel = "BMI Prime",
    bmiGainToHealthy = "Gain to reach healthy",
    bmiLoseToHealthy = "Lose to reach healthy",
    bmiInHealthyRange = "Within healthy range",
    bmiInvalidPrompt = "Enter a valid weight and height",
    selectDateHint = "Select date",
    selectTimeHint = "Select time",
    ageEmptyPrompt = "Choose your date of birth above to calculate exact age and milestones.",
    timeEmptyPrompt = "Enter durations above to calculate",
    timeDiffEmptyPrompt = "Select both start and end date & time",
    unitEmptyPrompt = "Enter a value above to see all unit conversions",
    financeEmptyPrompt = "Enter an amount above to calculate",
    picker = PickerStrings(
        enterDate = "Enter date",
        calendar = "Calendar",
        day = "Day",
        month = "Month",
        year = "Year",
        invalidDate = "Invalid date",
        hour = "Hour",
        minute = "Min",
        am = "AM",
        pm = "PM",
        now = "Now"
    ),
    pct = PercentageStrings(
        tabPercentOf = "% of",
        tabWhatPercent = "What %",
        tabChange = "% Change",
        tabFindWhole = "Find 100%",
        rateLabel = "Percentage (%)",
        baseLabel = "Total Value",
        partLabel = "Part Value",
        fromLabel = "Initial Value",
        toLabel = "New Value",
        resultLabel = "Calculated Result",
        addedLabel = "Added (+%)",
        subtractedLabel = "Subtracted (-%)",
        differenceLabel = "Difference",
        multiplierLabel = "Multiplier",
        remainderLabel = "Remaining %",
        emptyPrompt = "Enter numbers above to compute percentages"
    ),
    gpaStrings = GpaStrings(
        scaleUniv = "4.0 Scale (Univ)",
        scaleBoard = "5.0 Scale (SSC/HSC)",
        courseLabel = "Course",
        creditLabel = "Credits",
        gradeLabel = "Point",
        addCourse = "Add Course",
        cumulativeSection = "Include Previous CGPA",
        prevCgpa = "Previous CGPA",
        prevCredits = "Completed Credits",
        termScore = "Current GPA",
        cumulativeScore = "Cumulative CGPA",
        totalCredits = "Total Credits",
        totalPoints = "Quality Points",
        emptyPrompt = "Add credits & grade points above to compute GPA",
        clearAll = "Reset"
    ),
    extra = ExtraFeatureStrings(
        tabCompound = "Compound",
        principalAmount = "Principal Deposit",
        yearsTenure = "Duration (Years)",
        compoundFrequency = "Compounding",
        freqMonthly = "Monthly",
        freqQuarterly = "Quarterly",
        freqHalfYearly = "Half-Yearly",
        freqYearly = "Yearly",
        maturityAmount = "Maturity Value",
        bmiIdealWeight = "Ideal Weight",
        bmiBmrSectionTitle = "Daily Calories (BMR)",
        bmiAgeLabel = "Age",
        bmiMale = "Male",
        bmiFemale = "Female",
        bmiBmrLabel = "Basal Metabolic Rate",
        bmiCaloriesSedentary = "Sedentary",
        bmiCaloriesModerate = "Moderate",
        bmiCaloriesActive = "Active",
        ageMilestoneDays = "10,000-Day Milestone"
    ),
    suite = EnglishExpandedSuite
)

val BanglaStrings = AppStrings(
    language = AppLanguage.BN,
    appName = "ক্যালিভ",
    calculatorsSection = "ক্যালকুলেটর",
    utilitiesSection = "টুলস",
    basic = "সাধারণ",
    scientific = "সায়েন্টিফিক",
    age = "বয়স",
    mon = "মণ",
    time = "সময়",
    currency = "মুদ্রা",
    binary = "বাইনারি",
    unit = "একক",
    finance = "আর্থিক",
    percentage = "শতাংশ",
    gpa = "জিপিএ / সিজিপিএ",
    bmi = "বিএমআই",
    history = "ইতিহাস",
    settings = "সেটিংস",
    copiedToClipboard = "ক্লিপবোর্ডে কপি হয়েছে",
    divideByZeroError = "শূন্য দিয়ে ভাগ করা যায় না",
    syntaxError = "সিনট্যাক্স ত্রুটি",
    domainError = "গাণিতিক ডোমেইন ত্রুটি",
    overflowError = "মান সীমা অতিক্রম করেছে",
    invalidInputError = "অবৈধ ইনপুট",
    negativeShiftError = "ঋণাত্মক শিফট মান",
    dateOfBirth = "জন্ম তারিখ",
    asOfDate = "হিসাবের তারিখ",
    exactAge = "সঠিক বয়স",
    years = "বছর",
    months = "মাস",
    days = "দিন",
    totalMonths = "মোট মাস",
    totalWeeks = "মোট সপ্তাহ",
    totalDays = "মোট দিন",
    totalHours = "মোট ঘণ্টা",
    totalMinutes = "মোট মিনিট",
    totalSeconds = "মোট সেকেন্ড",
    nextBirthday = "পরবর্তী জন্মদিন",
    bornOn = "জন্মবার",
    happyBirthdayToday = "আজ জন্মদিন!",
    futureBirthDateError = "জন্ম তারিখ হিসাবের তারিখের পর হতে পারে না",
    todayShortcut = "আজ",
    weeksShort = "স",
    saveToHistory = "ইতিহাসে সংরক্ষণ",
    savedToHistory = "ইতিহাসে সংরক্ষিত",
    nothingToSave = "সংরক্ষণ করার মতো হিসাব নেই",
    kgToMon = "কেজি → মণ",
    monToKg = "মণ → কেজি",
    kilogramLabel = "কিলোগ্রাম (কেজি)",
    monLabel = "মণ",
    serLabel = "সের",
    chhatakLabel = "ছটাক",
    traditionalBreakdown = "ঐতিহ্যবাহী বিভাজন",
    totalSerLabel = "মোট সের",
    monFormulaNote = "১ মণ = ৪০ সের • ১ সের = ১৬ ছটাক",
    setMonValueTitle = "১ মণের মান নির্ধারণ (কেজি)",
    monCustomKgLabel = "প্রতি মণ কেজি",
    monStandardPreset = "৪০ কেজি (প্রচলিত)",
    monTraditionalPreset = "৩৭.৩২৪২ কেজি (সনাতন)",
    pricePerKgLabel = "কেজি প্রতি দর",
    pricePerMonLabel = "মণ প্রতি দর",
    totalPriceLabel = "মোট দাম",
    tapToTypeHint = "লিখতে ট্যাপ করুন",
    tabAddSub = "যোগ / বিয়োগ",
    tabDifference = "পার্থক্য",
    tabConvert = "রূপান্তর",
    addMode = "যোগ (+)",
    subtractMode = "বিয়োগ (−)",
    firstDuration = "প্রথম সময়",
    secondDuration = "দ্বিতীয় সময়",
    hoursShort = "ঘ",
    minutesShort = "মি",
    secondsShort = "সে",
    daysShort = "দি",
    startTime = "শুরুর তারিখ ও সময়",
    endTime = "শেষের তারিখ ও সময়",
    use24Hour = "২৪-ঘণ্টা",
    readableDuration = "সময়ের পরিমাণ",
    totalSecondsLabel = "মোট সেকেন্ড",
    fromUnit = "থেকে",
    toUnit = "পর্যন্ত",
    unitSeconds = "সেকেন্ড",
    unitMinutes = "মিনিট",
    unitHours = "ঘণ্টা",
    unitDays = "দিন",
    unitWeeks = "সপ্তাহ",
    unitMonths = "মাস",
    unitYears = "বছর",
    fromCurrency = "থেকে",
    toCurrency = "পর্যন্ত",
    searchCurrencyHint = "মুদ্রার কোড বা নাম খুঁজুন...",
    favorites = "পছন্দের",
    recents = "সাম্প্রতিক",
    allCurrencies = "সব মুদ্রা",
    lastUpdatedLabel = "সর্বশেষ হালনাগাদ",
    offlineBadge = "অফলাইন",
    baselineBadge = "বেসলাইন হার",
    liveRatesBadge = "ক্যাশড হার",
    refreshingRates = "হার হালনাগাদ হচ্ছে...",
    networkFallbackNotice = "ক্যাশড হার ব্যবহৃত হচ্ছে (অফলাইন বা সার্ভার সংযোগ নেই)",
    tapToSelectCurrency = "পরিবর্তন",
    signedMode = "সাইন্ড",
    unsignedMode = "আনসাইন্ড",
    binLabel = "বাইনারি",
    octLabel = "অক্টাল",
    decLabel = "ডেসিমাল",
    hexLabel = "হেক্স",
    searchHistoryHint = "হিসাব খুঁজুন...",
    allFilter = "সব",
    today = "আজ",
    yesterday = "গতকাল",
    earlier = "আগের",
    emptyHistoryTitle = "এখনো কোনো হিসাব নেই",
    emptyHistorySubtitle = "আপনার সমাধান করা হিসাব ও রূপান্তর এখানে দেখা যাবে।",
    clearAll = "সব মুছুন",
    clearHistoryConfirmTitle = "সব ইতিহাস মুছবেন?",
    clearHistoryConfirmBody = "সংরক্ষিত সব হিসাব স্থায়ীভাবে মুছে যাবে।",
    cancel = "বাতিল",
    confirm = "নিশ্চিত",
    delete = "মুছুন",
    tapToReuseHint = "পুনরায় ব্যবহারে ট্যাপ করুন • মুছতে সোয়াইপ করুন",
    historySavingLabel = "ইতিহাস সংরক্ষণ",
    historySavingPausedDesc = "বন্ধ আছে — নতুন হিসাব সংরক্ষিত হবে না",
    historySavingActiveDesc = "সব হিসাব স্বয়ংক্রিয়ভাবে সংরক্ষিত হচ্ছে",
    appearanceSection = "দৃশ্যপট",
    themeModeLabel = "থিম",
    themeSystem = "সিস্টেম",
    themeLight = "লাইট",
    themeDark = "ডার্ক",
    languageLabel = "ভাষা",
    banglaDigitsLabel = "বাংলা সংখ্যা (০-৯)",
    banglaDigitsDesc = "ফলাফল বাংলা অঙ্কে দেখান",
    feedbackSection = "স্পর্শ ও শব্দ",
    hapticsLabel = "ভাইব্রেশন ফিডব্যাক",
    soundLabel = "বোতামের শব্দ",
    calculationSection = "হিসাব",
    decimalPrecisionLabel = "দশমিক নির্ভুলতা",
    saveHistoryLabel = "ইতিহাস সংরক্ষণ",
    dataSection = "ডেটা",
    clearAllDataLabel = "সব অ্যাপ ডেটা মুছুন",
    clearAllDataDesc = "ইতিহাস, মুদ্রার ক্যাশ ও সেটিংস রিসেট করুন",
    clearDataConfirmTitle = "সব ডেটা রিসেট করবেন?",
    clearDataConfirmBody = "ইতিহাস, ক্যাশড হার ও সেটিংস মুছে যাবে।",
    dataClearedToast = "সব ডেটা মুছে ফেলা হয়েছে",
    aboutSection = "ক্যালিভ সম্পর্কে",
    aboutTitle = "ক্যালিভ ক্যালকুলেটর স্যুট",
    aboutDescription = "সঠিক BigDecimal গণনা, নিরাপদ সায়েন্টিফিক পার্সার, মণ ও দেশীয় একক রূপান্তর, আর্থিক ও ইএমআই হিসাব, সময় গণনা, অফলাইন-সক্ষম মুদ্রা বিনিময় এবং বাইনারি/হেক্স প্রোগ্রামার ক্যালকুলেটর।",
    versionLabel = "সংস্করণ ১.০.২",
    unitLength = "দৈর্ঘ্য",
    unitMass = "ভর",
    unitArea = "ক্ষেত্রফল",
    unitTemp = "তাপমাত্রা",
    unitVolume = "আয়তন",
    unitSpeed = "গতি",
    unitData = "ডেটা",
    allUnitsBreakdown = "সব এককে মান",
    selectUnit = "পরিবর্তন করতে ট্যাপ করুন",
    tabDiscount = "ছাড় / ভ্যাট",
    tabTip = "টিপ ও ভাগ",
    tabLoanEmi = "লোন ইএমআই",
    originalPrice = "মূল দাম",
    discountPercent = "ছাড় (%)",
    vatTaxPercent = "ভ্যাট / কর (%)",
    finalPrice = "সর্বশেষ মূল্য",
    youSave = "সাশ্রয়",
    taxAmount = "ভ্যাট পরিমাণ",
    billAmount = "মোট বিল",
    tipPercent = "টিপ (%)",
    peopleCount = "জনসংখ্যা",
    perPerson = "জনপ্রতি",
    totalTip = "মোট টিপ",
    grandTotal = "সর্বমোট বিল",
    loanAmount = "ঋণের পরিমাণ",
    interestRate = "বার্ষিক সুদ (%)",
    tenureMonths = "মেয়াদ (মাস)",
    monthlyEmi = "মাসিক কিস্তি (EMI)",
    totalInterest = "মোট সুদ",
    totalPayment = "মোট পরিশোধ",
    principalShare = "আসল",
    interestShare = "সুদ",
    bmiWeightLabel = "ওজন",
    bmiHeightLabel = "উচ্চতা",
    bmiFeetShort = "ফুট",
    bmiInchesShort = "ইঞ্চি",
    bmiScoreLabel = "বডি মাস ইনডেক্স (BMI)",
    bmiUnderweight = "কম ওজন",
    bmiNormal = "স্বাভাবিক",
    bmiOverweight = "অতিরিক্ত ওজন",
    bmiObese = "স্থূলতা",
    bmiHealthyRange = "স্বাস্থ্যকর ওজন সীমা",
    bmiPrimeLabel = "BMI প্রাইম",
    bmiGainToHealthy = "স্বাভাবিক হতে বাড়াতে হবে",
    bmiLoseToHealthy = "স্বাভাবিক হতে কমাতে হবে",
    bmiInHealthyRange = "স্বাভাবিক সীমার মধ্যে আছেন",
    bmiInvalidPrompt = "সঠিক ওজন ও উচ্চতা লিখুন",
    selectDateHint = "তারিখ বেছে নিন",
    selectTimeHint = "সময় বেছে নিন",
    ageEmptyPrompt = "সঠিক বয়স ও তথ্য জানতে উপরে জন্ম তারিখ নির্বাচন করুন।",
    timeEmptyPrompt = "হিসাব দেখতে উপরে সময় লিখুন",
    timeDiffEmptyPrompt = "শুরু ও শেষের তারিখ এবং সময় নির্বাচন করুন",
    unitEmptyPrompt = "সব এককে রূপান্তর দেখতে উপরে একটি মান লিখুন",
    financeEmptyPrompt = "হিসাব দেখতে উপরে পরিমাণ লিখুন",
    picker = PickerStrings(
        enterDate = "তারিখ লিখুন",
        calendar = "ক্যালেন্ডার",
        day = "দিন",
        month = "মাস",
        year = "বছর",
        invalidDate = "সঠিক তারিখ নয়",
        hour = "ঘণ্টা",
        minute = "মিনিট",
        am = "পূর্বাহ্ণ",
        pm = "অপরাহ্ণ",
        now = "এখন"
    ),
    pct = PercentageStrings(
        tabPercentOf = "কত শতাংশ",
        tabWhatPercent = "শতকরা হার",
        tabChange = "হ্রাস / বৃদ্ধি",
        tabFindWhole = "মূল মান",
        rateLabel = "শতকরা হার (%)",
        baseLabel = "মোট মান",
        partLabel = "আংশিক মান",
        fromLabel = "আগের মান",
        toLabel = "নতুন মান",
        resultLabel = "ফলাফল",
        addedLabel = "যোগ (+%)",
        subtractedLabel = "বিয়োগ (-%)",
        differenceLabel = "পার্থক্য",
        multiplierLabel = "গুণক",
        remainderLabel = "বাকি শতাংশ",
        emptyPrompt = "শতাংশ হিসাব করতে উপরে সংখ্যা লিখুন"
    ),
    gpaStrings = GpaStrings(
        scaleUniv = "৪.০ স্কেল (বিশ্ববিদ্যালয়)",
        scaleBoard = "৫.০ স্কেল (বোর্ড)",
        courseLabel = "বিষয়",
        creditLabel = "ক্রেডিট",
        gradeLabel = "পয়েন্ট",
        addCourse = "বিষয় যোগ করুন",
        cumulativeSection = "আগের সিজিপিএ যোগ করুন",
        prevCgpa = "পূর্বের সিজিপিএ",
        prevCredits = "সম্পন্ন ক্রেডিট",
        termScore = "বর্তমান জিপিএ",
        cumulativeScore = "মোট সিজিপিএ",
        totalCredits = "মোট ক্রেডিট",
        totalPoints = "মোট পয়েন্ট",
        emptyPrompt = "জিপিএ দেখতে ক্রেডিট ও পয়েন্ট লিখুন",
        clearAll = "রিসেট"
    ),
    extra = ExtraFeatureStrings(
        tabCompound = "চক্রবৃদ্ধি",
        principalAmount = "মূলধন",
        yearsTenure = "মেয়াদ (বছর)",
        compoundFrequency = "মুনাফা হিসাব",
        freqMonthly = "মাসিক",
        freqQuarterly = "ত্রৈমাসিক",
        freqHalfYearly = "ষান্মাসিক",
        freqYearly = "বার্ষিক",
        maturityAmount = "মোট প্রাপ্য",
        bmiIdealWeight = "আদর্শ ওজন",
        bmiBmrSectionTitle = "দৈনিক ক্যালোরি (BMR)",
        bmiAgeLabel = "বয়স",
        bmiMale = "পুরুষ",
        bmiFemale = "নারী",
        bmiBmrLabel = "বেসাল মেটাবলিক রেট",
        bmiCaloriesSedentary = "স্বল্প শ্রম",
        bmiCaloriesModerate = "মাঝারি শ্রম",
        bmiCaloriesActive = "বেশি শ্রম",
        ageMilestoneDays = "১০,০০০ দিন পূর্তি"
    ),
    suite = BanglaExpandedSuite
)

val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }
val LocalUseBanglaDigits = staticCompositionLocalOf { false }

fun String.localizeDigits(useBangla: Boolean): String =
    DigitFormatter.formatDisplay(this, useBangla)
