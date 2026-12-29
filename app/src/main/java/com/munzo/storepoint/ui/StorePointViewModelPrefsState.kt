package com.munzo.storepoint.ui

import android.content.Context
import android.content.SharedPreferences
import com.munzo.storepoint.ui.theme.AppThemeMode
import com.munzo.storepoint.ui.theme.MotionIntensity
import com.munzo.storepoint.ui.theme.StoreAlertPreferences
import com.munzo.storepoint.util.DigitalServicesHelper
import com.munzo.storepoint.util.EscPosHelper
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * SharedPreferences-backed terminal, printer, receipt branding, appearance, and alert threshold
 * state extracted from [StorePointViewModel] to keep the ViewModel focused on orchestration.
 */
internal class TerminalPreferencesState(
    context: Context,
    private val prefs: SharedPreferences
) {
    // --- System & Onboarding ---
    val isAlwaysOnEnabled = MutableStateFlow(runCatching { prefs.getBoolean("always_on_screen", false) }.getOrDefault(false))
    val kioskPin = MutableStateFlow(runCatching { prefs.getString("system_kiosk_pin", "") }.getOrDefault(""))
    val isOnboardingCompleted = MutableStateFlow(runCatching { prefs.getBoolean("onboarding_completed", false) }.getOrDefault(false))

    // --- Hardware & Thermal Printer ---
    val printerType = MutableStateFlow(
        runCatching { prefs.getString("printer_type", EscPosHelper.PrinterType.SYSTEM_SPOOLER.name) }.getOrNull()
            ?: EscPosHelper.PrinterType.SYSTEM_SPOOLER.name
    )
    val printerIpAddress = MutableStateFlow(runCatching { prefs.getString("printer_ip", "192.168.1.100") }.getOrNull() ?: "192.168.1.100")
    val printerPort = MutableStateFlow(runCatching { prefs.getInt("printer_port", 9100) }.getOrDefault(9100))
    val printerBtMac = MutableStateFlow(runCatching { prefs.getString("printer_bt_mac", "") }.getOrNull() ?: "")
    val printerDeviceName = MutableStateFlow(runCatching { prefs.getString("printer_device_name", "") }.getOrNull() ?: "")
    val printerUsbIdentifier = MutableStateFlow(runCatching { prefs.getString("printer_usb_id", "") }.getOrNull() ?: "")
    val isAutoKickDrawerEnabled = MutableStateFlow(runCatching { prefs.getBoolean("auto_kick_drawer", true) }.getOrDefault(true))
    val is80mmThermal = MutableStateFlow(runCatching { prefs.getBoolean("is_80mm_thermal", false) }.getOrDefault(false))
    val printerHasAutoCutter = MutableStateFlow(runCatching { prefs.getBoolean("printer_has_cutter", false) }.getOrDefault(false))

    // --- Receipt Branding ---
    val storeTin = MutableStateFlow(
        runCatching { prefs.getString("store_tin", "VAT Reg. TIN: 000-123-456-000") }.getOrNull()
            ?: "VAT Reg. TIN: 000-123-456-000"
    )
    val storeAddress = MutableStateFlow(runCatching { prefs.getString("store_address", "") }.getOrNull() ?: "")
    val receiptHeader = MutableStateFlow(runCatching { prefs.getString("receipt_header", "") }.getOrNull() ?: "")
    val receiptFooter = MutableStateFlow(
        runCatching { prefs.getString("receipt_footer", "Thank you for your business! Please come again.") }.getOrNull()
            ?: "Thank you for your business! Please come again."
    )
    val printReceiptBarcode = MutableStateFlow(runCatching { prefs.getBoolean("print_receipt_barcode", true) }.getOrDefault(true))

    // --- Appearance & Alert Thresholds ---
    val appThemeMode = MutableStateFlow(
        AppThemeMode.fromPreference(runCatching { prefs.getString("app_theme_mode", AppThemeMode.SYSTEM.name) }.getOrNull())
    )
    val motionIntensity = MutableStateFlow(
        MotionIntensity.fromPreference(
            runCatching { prefs.getString("motion_intensity", MotionIntensity.EXPRESSIVE.name) }.getOrNull()
        )
    )
    val hapticsEnabled = MutableStateFlow(runCatching { prefs.getBoolean("haptics_enabled", true) }.getOrDefault(true))
    val lowStockThreshold = MutableStateFlow(
        StoreAlertPreferences.clampLowStockThreshold(
            runCatching { prefs.getInt("low_stock_threshold", StoreAlertPreferences.DEFAULT_LOW_STOCK_THRESHOLD) }
                .getOrDefault(StoreAlertPreferences.DEFAULT_LOW_STOCK_THRESHOLD)
        )
    )
    val expiryWarningDays = MutableStateFlow(
        StoreAlertPreferences.clampExpiryWarningDays(
            runCatching { prefs.getInt("expiry_warning_days", StoreAlertPreferences.DEFAULT_EXPIRY_WARNING_DAYS) }
                .getOrDefault(StoreAlertPreferences.DEFAULT_EXPIRY_WARNING_DAYS)
        )
    )

    // --- Kiosk, Biometrics & Terminal Apps ---
    val isKioskModeActive = MutableStateFlow(runCatching { prefs.getBoolean("is_kiosk_mode_active", false) }.getOrDefault(false))
    val isBiometricEnabled = MutableStateFlow(runCatching { prefs.getBoolean("is_biometric_enabled", true) }.getOrDefault(true))
    val lastLoggedInUser = MutableStateFlow(runCatching { prefs.getString("last_logged_in_user", null) }.getOrNull())
    val allowedTerminalApps = MutableStateFlow<Set<String>>(
        runCatching {
            DigitalServicesHelper.getAllowedApps(
                context.getSharedPreferences(DigitalServicesHelper.PREFS_NAME, Context.MODE_PRIVATE)
            )
        }.getOrDefault(DigitalServicesHelper.DEFAULT_ALLOWED_APPS)
    )

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("onboarding_completed", completed).apply()
        isOnboardingCompleted.value = completed
    }

    fun setAlwaysOnEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("always_on_screen", enabled).apply()
        isAlwaysOnEnabled.value = enabled
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("is_biometric_enabled", enabled).apply()
        isBiometricEnabled.value = enabled
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("app_theme_mode", mode.name).apply()
        appThemeMode.value = mode
    }

    fun setMotionIntensity(intensity: MotionIntensity) {
        prefs.edit().putString("motion_intensity", intensity.name).apply()
        motionIntensity.value = intensity
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("haptics_enabled", enabled).apply()
        hapticsEnabled.value = enabled
    }

    fun setLowStockThreshold(threshold: Int) {
        val clamped = StoreAlertPreferences.clampLowStockThreshold(threshold)
        prefs.edit().putInt("low_stock_threshold", clamped).apply()
        lowStockThreshold.value = clamped
    }

    fun setExpiryWarningDays(days: Int) {
        val clamped = StoreAlertPreferences.clampExpiryWarningDays(days)
        prefs.edit().putInt("expiry_warning_days", clamped).apply()
        expiryWarningDays.value = clamped
    }

    fun updateReceiptBranding(tin: String, address: String, header: String, footer: String, printBarcode: Boolean = true) {
        prefs.edit()
            .putString("store_tin", tin)
            .putString("store_address", address)
            .putString("receipt_header", header)
            .putString("receipt_footer", footer)
            .putBoolean("print_receipt_barcode", printBarcode)
            .apply()
        storeTin.value = tin
        storeAddress.value = address
        receiptHeader.value = header
        receiptFooter.value = footer
        printReceiptBarcode.value = printBarcode
    }
}
