package com.munzo.storepoint.ui.theme

/**
 * In-app appearance theme preference persisted in local system preferences.
 */
enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromPreference(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

/**
 * Configurable front-end motion energy preference persisted in local system preferences.
 * Always yields to Android's system "Remove animations" setting ([LocalReduceMotion]).
 */
enum class MotionIntensity(val label: String, val description: String) {
    SUBTLE("Subtle", "Ultra-fast, minimal bounce for peak-hour scanning"),
    EXPRESSIVE("Expressive", "Crisp Material 3 spring physics and tactile pops"),
    PLAYFUL("Playful", "Livelier overshoot, richer morphs, and bold bursts");

    companion object {
        fun fromPreference(raw: String?): MotionIntensity =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: EXPRESSIVE
    }
}

/**
 * Shared validation and clamping bounds for configurable inventory alert thresholds.
 */
object StoreAlertPreferences {
    const val DEFAULT_LOW_STOCK_THRESHOLD = 5
    const val MIN_LOW_STOCK_THRESHOLD = 1
    const val MAX_LOW_STOCK_THRESHOLD = 100

    const val DEFAULT_EXPIRY_WARNING_DAYS = 30
    const val MIN_EXPIRY_WARNING_DAYS = 1
    const val MAX_EXPIRY_WARNING_DAYS = 365

    val lowStockPresets: List<Int> = listOf(3, 5, 10, 15, 20)
    val expiryWindowPresets: List<Int> = listOf(7, 14, 30, 60)

    fun clampLowStockThreshold(value: Int): Int =
        value.coerceIn(MIN_LOW_STOCK_THRESHOLD, MAX_LOW_STOCK_THRESHOLD)

    fun clampExpiryWarningDays(value: Int): Int =
        value.coerceIn(MIN_EXPIRY_WARNING_DAYS, MAX_EXPIRY_WARNING_DAYS)
}
