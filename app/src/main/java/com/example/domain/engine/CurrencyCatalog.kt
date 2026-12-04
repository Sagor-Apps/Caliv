package com.example.domain.engine

/**
 * Curated offline currency catalog and baseline USD-indexed rates used when no cached network rates exist.
 */
object CurrencyCatalog {

    private data class CatalogEntry(
        val info: CurrencyInfo,
        val usdRate: Double
    )

    private val entries: List<CatalogEntry> = listOf(
        CatalogEntry(CurrencyInfo("BDT", "Bangladeshi Taka", "🇧🇩", "৳", 2), 119.50),
        CatalogEntry(CurrencyInfo("USD", "US Dollar", "🇺🇸", "$", 2), 1.0),
        CatalogEntry(CurrencyInfo("EUR", "Euro", "🇪🇺", "€", 2), 0.92),
        CatalogEntry(CurrencyInfo("GBP", "British Pound", "🇬🇧", "£", 2), 0.79),
        CatalogEntry(CurrencyInfo("INR", "Indian Rupee", "🇮🇳", "₹", 2), 84.40),
        CatalogEntry(CurrencyInfo("SAR", "Saudi Riyal", "🇸🇦", "﷼", 2), 3.75),
        CatalogEntry(CurrencyInfo("AED", "UAE Dirham", "🇦🇪", "د.إ", 2), 3.6725),
        CatalogEntry(CurrencyInfo("QAR", "Qatari Riyal", "🇶🇦", "﷼", 2), 3.64),
        CatalogEntry(CurrencyInfo("KWD", "Kuwaiti Dinar", "🇰🇼", "د.ك", 3), 0.307),
        CatalogEntry(CurrencyInfo("OMR", "Omani Rial", "🇴🇲", "ر.ع.", 3), 0.385),
        CatalogEntry(CurrencyInfo("BHD", "Bahraini Dinar", "🇧🇭", "د.ب", 3), 0.376),
        CatalogEntry(CurrencyInfo("MYR", "Malaysian Ringgit", "🇲🇾", "RM", 2), 4.44),
        CatalogEntry(CurrencyInfo("SGD", "Singapore Dollar", "🇸🇬", "S$", 2), 1.34),
        CatalogEntry(CurrencyInfo("CAD", "Canadian Dollar", "🇨🇦", "C$", 2), 1.39),
        CatalogEntry(CurrencyInfo("AUD", "Australian Dollar", "🇦🇺", "A$", 2), 1.53),
        CatalogEntry(CurrencyInfo("NZD", "New Zealand Dollar", "🇳🇿", "NZ$", 2), 1.68),
        CatalogEntry(CurrencyInfo("JPY", "Japanese Yen", "🇯🇵", "¥", 0), 153.5),
        CatalogEntry(CurrencyInfo("CNY", "Chinese Yuan", "🇨🇳", "¥", 2), 7.23),
        CatalogEntry(CurrencyInfo("KRW", "South Korean Won", "🇰🇷", "₩", 0), 1395.0),
        CatalogEntry(CurrencyInfo("CHF", "Swiss Franc", "🇨🇭", "CHF", 2), 0.88),
        CatalogEntry(CurrencyInfo("HKD", "Hong Kong Dollar", "🇭🇰", "HK$", 2), 7.78),
        CatalogEntry(CurrencyInfo("TWD", "Taiwan Dollar", "🇹🇼", "NT$", 2), 32.4),
        CatalogEntry(CurrencyInfo("THB", "Thai Baht", "🇹🇭", "฿", 2), 34.6),
        CatalogEntry(CurrencyInfo("IDR", "Indonesian Rupiah", "🇮🇩", "Rp", 0), 15850.0),
        CatalogEntry(CurrencyInfo("PHP", "Philippine Peso", "🇵🇭", "₱", 2), 58.6),
        CatalogEntry(CurrencyInfo("VND", "Vietnamese Dong", "🇻🇳", "₫", 0), 25350.0),
        CatalogEntry(CurrencyInfo("PKR", "Pakistani Rupee", "🇵🇰", "₨", 2), 278.0),
        CatalogEntry(CurrencyInfo("LKR", "Sri Lankan Rupee", "🇱🇰", "Rs", 2), 292.0),
        CatalogEntry(CurrencyInfo("NPR", "Nepalese Rupee", "🇳🇵", "रू", 2), 135.0),
        CatalogEntry(CurrencyInfo("TRY", "Turkish Lira", "🇹🇷", "₺", 2), 34.5),
        CatalogEntry(CurrencyInfo("EGP", "Egyptian Pound", "🇪🇬", "E£", 2), 49.4),
        CatalogEntry(CurrencyInfo("ZAR", "South African Rand", "🇿🇦", "R", 2), 18.0),
        CatalogEntry(CurrencyInfo("BRL", "Brazilian Real", "🇧🇷", "R$", 2), 5.78),
        CatalogEntry(CurrencyInfo("MXN", "Mexican Peso", "🇲🇽", "MX$", 2), 20.3),
        CatalogEntry(CurrencyInfo("SEK", "Swedish Krona", "🇸🇪", "kr", 2), 10.9),
        CatalogEntry(CurrencyInfo("NOK", "Norwegian Krone", "🇳🇴", "kr", 2), 11.0),
        CatalogEntry(CurrencyInfo("DKK", "Danish Krone", "🇩🇰", "kr", 2), 6.86),
        CatalogEntry(CurrencyInfo("PLN", "Polish Zloty", "🇵🇱", "zł", 2), 4.06),
        CatalogEntry(CurrencyInfo("RUB", "Russian Ruble", "🇷🇺", "₽", 2), 99.5),
        CatalogEntry(CurrencyInfo("NGN", "Nigerian Naira", "🇳🇬", "₦", 2), 1650.0),
        CatalogEntry(CurrencyInfo("KES", "Kenyan Shilling", "🇰🇪", "KSh", 2), 129.0)
    )

    val currencies: List<CurrencyInfo> = entries.map { it.info }

    val baselineUsdRates: Map<String, Double> = entries.associate { it.info.code to it.usdRate }

    private val byCode: Map<String, CurrencyInfo> = currencies.associateBy { it.code }

    fun find(code: String): CurrencyInfo {
        val upper = code.uppercase()
        return byCode[upper] ?: CurrencyInfo(
            code = upper,
            name = upper,
            flag = "💱",
            symbol = upper,
            decimalDigits = 2
        )
    }
}
