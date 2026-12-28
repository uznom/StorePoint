package com.munzo.storepoint.data

/**
 * Multi-country regional, currency, tax label, and cash denomination definitions.
 *
 * Keeps the Philippines ("PH") as the default profile for seamless backward compatibility
 * with existing StorePoint installations while unlocking global POS operation.
 */
data class CurrencyOption(
    val code: String,
    val symbol: String,
    val displayName: String,
    val asciiFallback: String = symbol
)

data class RegionProfile(
    val countryCode: String,
    val displayName: String,
    val defaultCurrencyCode: String,
    val defaultCurrencySymbol: String,
    val defaultTaxLabel: String,
    val defaultTaxRate: Double,
    val defaultTaxInclusive: Boolean,
    val defaultTaxIdLabel: String,
    val defaultBillDenoms: List<Double>,
    val defaultCoinDenoms: List<Double>,
    val usesLocalDigitalWalletsByDefault: Boolean = false
) {
    val isPhilippines: Boolean get() = countryCode.equals(RegionCatalog.COUNTRY_PH, ignoreCase = true)
}

object RegionCatalog {
    const val COUNTRY_PH = "PH"
    const val COUNTRY_GLOBAL = "GLOBAL"

    const val TAX_LABEL_VAT = "VAT"
    const val TAX_LABEL_GST = "GST"
    const val TAX_LABEL_SALES_TAX = "Sales Tax"
    const val TAX_LABEL_NONE = "None"

    val TAX_LABELS: List<String> = listOf(
        TAX_LABEL_VAT,
        TAX_LABEL_GST,
        TAX_LABEL_SALES_TAX,
        TAX_LABEL_NONE
    )

    val CURRENCIES: List<CurrencyOption> = listOf(
        CurrencyOption("PHP", "₱", "Philippine Peso", "P"),
        CurrencyOption("USD", "$", "US Dollar", "$"),
        CurrencyOption("EUR", "€", "Euro", "EUR "),
        CurrencyOption("GBP", "£", "British Pound", "GBP "),
        CurrencyOption("SGD", "S$", "Singapore Dollar", "S$"),
        CurrencyOption("MYR", "RM", "Malaysian Ringgit", "RM"),
        CurrencyOption("AUD", "A$", "Australian Dollar", "A$"),
        CurrencyOption("CAD", "C$", "Canadian Dollar", "C$"),
        CurrencyOption("JPY", "¥", "Japanese Yen", "JPY "),
        CurrencyOption("KRW", "₩", "South Korean Won", "KRW "),
        CurrencyOption("INR", "₹", "Indian Rupee", "INR "),
        CurrencyOption("THB", "฿", "Thai Baht", "THB "),
        CurrencyOption("IDR", "Rp", "Indonesian Rupiah", "Rp"),
        CurrencyOption("VND", "₫", "Vietnamese Dong", "VND "),
        CurrencyOption("AED", "AED ", "UAE Dirham", "AED "),
        CurrencyOption("SAR", "SAR ", "Saudi Riyal", "SAR ")
    )

    val REGIONS: List<RegionProfile> = listOf(
        RegionProfile(
            countryCode = "PH",
            displayName = "Philippines",
            defaultCurrencyCode = "PHP",
            defaultCurrencySymbol = "₱",
            defaultTaxLabel = TAX_LABEL_VAT,
            defaultTaxRate = 12.0,
            defaultTaxInclusive = true,
            defaultTaxIdLabel = "VAT Reg. TIN",
            defaultBillDenoms = listOf(1000.0, 500.0, 200.0, 100.0, 50.0, 20.0),
            defaultCoinDenoms = listOf(10.0, 5.0, 1.0, 0.25),
            usesLocalDigitalWalletsByDefault = true
        ),
        RegionProfile(
            countryCode = "US",
            displayName = "United States",
            defaultCurrencyCode = "USD",
            defaultCurrencySymbol = "$",
            defaultTaxLabel = TAX_LABEL_SALES_TAX,
            defaultTaxRate = 8.0,
            defaultTaxInclusive = false,
            defaultTaxIdLabel = "Tax ID / EIN",
            defaultBillDenoms = listOf(100.0, 50.0, 20.0, 10.0, 5.0, 1.0),
            defaultCoinDenoms = listOf(0.50, 0.25, 0.10, 0.05)
        ),
        RegionProfile(
            countryCode = "CA",
            displayName = "Canada",
            defaultCurrencyCode = "CAD",
            defaultCurrencySymbol = "C$",
            defaultTaxLabel = TAX_LABEL_GST,
            defaultTaxRate = 5.0,
            defaultTaxInclusive = false,
            defaultTaxIdLabel = "GST/HST #",
            defaultBillDenoms = listOf(100.0, 50.0, 20.0, 10.0, 5.0, 2.0),
            defaultCoinDenoms = listOf(1.0, 0.25, 0.10, 0.05)
        ),
        RegionProfile(
            countryCode = "UK",
            displayName = "United Kingdom",
            defaultCurrencyCode = "GBP",
            defaultCurrencySymbol = "£",
            defaultTaxLabel = TAX_LABEL_VAT,
            defaultTaxRate = 20.0,
            defaultTaxInclusive = true,
            defaultTaxIdLabel = "VAT No.",
            defaultBillDenoms = listOf(50.0, 20.0, 10.0, 5.0, 2.0, 1.0),
            defaultCoinDenoms = listOf(0.50, 0.20, 0.10, 0.05)
        ),
        RegionProfile(
            countryCode = "EU",
            displayName = "European Union",
            defaultCurrencyCode = "EUR",
            defaultCurrencySymbol = "€",
            defaultTaxLabel = TAX_LABEL_VAT,
            defaultTaxRate = 21.0,
            defaultTaxInclusive = true,
            defaultTaxIdLabel = "VAT ID",
            defaultBillDenoms = listOf(100.0, 50.0, 20.0, 10.0, 5.0, 2.0),
            defaultCoinDenoms = listOf(1.0, 0.50, 0.20, 0.10)
        ),
        RegionProfile(
            countryCode = "AU",
            displayName = "Australia",
            defaultCurrencyCode = "AUD",
            defaultCurrencySymbol = "A$",
            defaultTaxLabel = TAX_LABEL_GST,
            defaultTaxRate = 10.0,
            defaultTaxInclusive = true,
            defaultTaxIdLabel = "ABN",
            defaultBillDenoms = listOf(100.0, 50.0, 20.0, 10.0, 5.0, 2.0),
            defaultCoinDenoms = listOf(1.0, 0.50, 0.20, 0.10)
        ),
        RegionProfile(
            countryCode = "SG",
            displayName = "Singapore",
            defaultCurrencyCode = "SGD",
            defaultCurrencySymbol = "S$",
            defaultTaxLabel = TAX_LABEL_GST,
            defaultTaxRate = 9.0,
            defaultTaxInclusive = true,
            defaultTaxIdLabel = "GST Reg. No.",
            defaultBillDenoms = listOf(100.0, 50.0, 10.0, 5.0, 2.0, 1.0),
            defaultCoinDenoms = listOf(0.50, 0.20, 0.10, 0.05)
        ),
        RegionProfile(
            countryCode = "MY",
            displayName = "Malaysia",
            defaultCurrencyCode = "MYR",
            defaultCurrencySymbol = "RM",
            defaultTaxLabel = TAX_LABEL_SALES_TAX,
            defaultTaxRate = 6.0,
            defaultTaxInclusive = false,
            defaultTaxIdLabel = "SST No.",
            defaultBillDenoms = listOf(100.0, 50.0, 20.0, 10.0, 5.0, 1.0),
            defaultCoinDenoms = listOf(0.50, 0.20, 0.10, 0.05)
        ),
        RegionProfile(
            countryCode = "IN",
            displayName = "India",
            defaultCurrencyCode = "INR",
            defaultCurrencySymbol = "₹",
            defaultTaxLabel = TAX_LABEL_GST,
            defaultTaxRate = 18.0,
            defaultTaxInclusive = true,
            defaultTaxIdLabel = "GSTIN",
            defaultBillDenoms = listOf(500.0, 200.0, 100.0, 50.0, 20.0, 10.0),
            defaultCoinDenoms = listOf(10.0, 5.0, 2.0, 1.0)
        ),
        RegionProfile(
            countryCode = "JP",
            displayName = "Japan",
            defaultCurrencyCode = "JPY",
            defaultCurrencySymbol = "¥",
            defaultTaxLabel = TAX_LABEL_SALES_TAX,
            defaultTaxRate = 10.0,
            defaultTaxInclusive = true,
            defaultTaxIdLabel = "Invoice Reg. No.",
            defaultBillDenoms = listOf(10000.0, 5000.0, 1000.0, 500.0, 100.0, 50.0),
            defaultCoinDenoms = listOf(10.0, 5.0, 1.0, 0.0)
        ),
        RegionProfile(
            countryCode = COUNTRY_GLOBAL,
            displayName = "Other / Tax-Exempt",
            defaultCurrencyCode = "USD",
            defaultCurrencySymbol = "$",
            defaultTaxLabel = TAX_LABEL_NONE,
            defaultTaxRate = 0.0,
            defaultTaxInclusive = true,
            defaultTaxIdLabel = "Tax ID",
            defaultBillDenoms = listOf(100.0, 50.0, 20.0, 10.0, 5.0, 1.0),
            defaultCoinDenoms = listOf(0.50, 0.25, 0.10, 0.05)
        )
    )

    fun regionByCode(code: String?): RegionProfile {
        val normalized = code?.trim()?.uppercase().orEmpty()
        return REGIONS.firstOrNull { it.countryCode == normalized }
            ?: REGIONS.first() // Default to PH for backward compatibility
    }

    fun normalizeTaxLabel(label: String?): String {
        val raw = label?.trim().orEmpty()
        return TAX_LABELS.firstOrNull { it.equals(raw, ignoreCase = true) }
            ?: if (raw.isBlank()) TAX_LABEL_VAT else raw
    }

    fun isTaxNone(taxLabel: String?): Boolean =
        taxLabel?.trim().equals(TAX_LABEL_NONE, ignoreCase = true)

    fun effectiveTaxRate(taxPercentage: Double, taxLabel: String?): Double =
        if (isTaxNone(taxLabel) || !taxPercentage.isFinite() || taxPercentage <= 0.0) 0.0
        else taxPercentage.coerceIn(0.0, 100.0)

    fun asciiCurrencyFallback(symbol: String): String {
        val trimmed = symbol.trim()
        if (trimmed.isEmpty()) return "P"
        CURRENCIES.firstOrNull { it.symbol.trim().equals(trimmed, ignoreCase = true) }?.let {
            return it.asciiFallback
        }
        return trimmed
            .replace("₱", "P")
            .replace("€", "EUR ")
            .replace("£", "GBP ")
            .replace("¥", "JPY ")
            .replace("₹", "INR ")
            .replace("₩", "KRW ")
            .replace("฿", "THB ")
            .replace("₫", "VND ")
            .ifBlank { "P" }
    }

    fun formatTaxIdHeader(storeTin: String, config: StoreConfig): String {
        val clean = storeTin.trim()
        if (clean.isEmpty()) return ""
        val lower = clean.lowercase()
        if (lower.contains("tin") || lower.contains("tax") || lower.contains("vat") ||
            lower.contains("gst") || lower.contains("abn") || lower.contains("ein") || lower.contains("sst")
        ) {
            return clean
        }
        val prefix = when {
            config.isTaxExemptStore -> "Tax ID"
            config.isPhilippinesRegion && config.effectiveTaxLabel.equals(TAX_LABEL_VAT, ignoreCase = true) -> "VAT Reg. TIN"
            else -> regionByCode(config.countryCode).defaultTaxIdLabel
        }
        return "$prefix: $clean"
    }

    fun formatDenomLabel(currencySymbol: String, value: Double): String {
        return if (value >= 1.0 && value == value.toLong().toDouble()) {
            val whole = value.toLong()
            if (whole >= 1000L) {
                "$currencySymbol${String.format(java.util.Locale.US, "%,d", whole)}"
            } else {
                "$currencySymbol$whole"
            }
        } else {
            val cents = Math.round(value * 100.0)
            if (cents > 0 && cents < 100) {
                "${cents}¢ ($currencySymbol${String.format(java.util.Locale.US, "%.2f", value)})"
            } else {
                "$currencySymbol${String.format(java.util.Locale.US, "%.2f", value)}"
            }
        }
    }
}

val StoreConfig.isPhilippinesRegion: Boolean
    get() = countryCode.equals(RegionCatalog.COUNTRY_PH, ignoreCase = true)

val StoreConfig.effectiveTaxLabel: String
    get() = RegionCatalog.normalizeTaxLabel(taxLabel)

val StoreConfig.effectiveTaxRate: Double
    get() = RegionCatalog.effectiveTaxRate(taxPercentage, taxLabel)

val StoreConfig.isTaxExemptStore: Boolean
    get() = RegionCatalog.isTaxNone(taxLabel) || effectiveTaxRate <= 0.0

val StoreConfig.taxableSalesLabel: String
    get() = when {
        isTaxExemptStore -> "Non-Taxable Sales"
        effectiveTaxLabel.equals(RegionCatalog.TAX_LABEL_VAT, ignoreCase = true) -> "VATable Sales"
        else -> "Taxable Sales"
    }

val StoreConfig.taxExemptSalesLabel: String
    get() = if (effectiveTaxLabel.equals(RegionCatalog.TAX_LABEL_VAT, ignoreCase = true)) {
        "VAT-Exempt Sales"
    } else {
        "Tax-Exempt Sales"
    }

val StoreConfig.taxModeShortLabel: String
    get() = if (isTaxInclusive) "Inc." else "Excl."
