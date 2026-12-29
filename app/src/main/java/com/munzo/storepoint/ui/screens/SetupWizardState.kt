package com.munzo.storepoint.ui.screens

import com.munzo.storepoint.util.SecurityHelper
import kotlin.math.roundToInt

/**
 * The 5 discrete stages of the StorePoint Initial Setup Wizard:
 * Store -> Tax -> Services -> Admin -> Security.
 */
enum class SetupStage(
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    STORE(
        shortLabel = "Store",
        title = "Store Identity",
        subtitle = "Name your business and preview your customer receipt header"
    ),
    TAX(
        shortLabel = "Tax",
        title = "Region, Currency & Tax",
        subtitle = "Choose your country, currency, tax label, and inclusive or exclusive pricing"
    ),
    SERVICES(
        shortLabel = "Services",
        title = "Digital Services",
        subtitle = "Enable e-wallet retailing, prepaid load wallets, and service fees"
    ),
    ADMIN(
        shortLabel = "Admin",
        title = "Admin Account",
        subtitle = "Set up the master administrator profile and 4-digit security PIN"
    ),
    SECURITY(
        shortLabel = "Security",
        title = "Terminal Security",
        subtitle = "Activate Device Administrator protection and review your setup"
    );

    val stepNumber: Int get() = ordinal + 1
    val progress: Float get() = (ordinal + 1).toFloat() / entries.size.toFloat()

    fun next(): SetupStage? = entries.getOrNull(ordinal + 1)
    fun previous(): SetupStage? = entries.getOrNull(ordinal - 1)
}

/**
 * Consolidated immutable state for all 5 stages of initial setup so stepping
 * forward or backward never drops user entries.
 */
data class SetupFormData(
    val storeName: String = "",
    val countryCode: String = "PH",
    val currencySymbol: String = "₱",
    val taxLabel: String = "VAT",
    val isTaxInclusive: Boolean = true,
    val taxPercentageStr: String = "12.0",
    val hasGCash: Boolean = true,
    val hasMaya: Boolean = true,
    val hasLoad: Boolean = true,
    val smartLoadBalStr: String = "0.00",
    val globeLoadBalStr: String = "0.00",
    val loadFeeStr: String = "2.00",
    val gcashFeeStr: String = "10.00",
    val mayaFeeStr: String = "10.00",
    val mayaBankFeeStr: String = "15.00",
    val adminName: String = "",
    val adminPhoneNumber: String = "",
    val adminUsername: String = "",
    val adminPassword: String = ""
) {
    val isPhilippines: Boolean
        get() = countryCode.equals(com.munzo.storepoint.data.RegionCatalog.COUNTRY_PH, ignoreCase = true)
}

data class InclusiveVatSample(
    val grossAmount: Double,
    val netAmount: Double,
    val vatAmount: Double
)

/**
 * Pure-Kotlin stage validation and inclusive VAT calculation for the 5-stage setup wizard.
 */
object SetupStageValidator {

    val supportedCurrencies: List<Pair<String, String>> =
        com.munzo.storepoint.data.RegionCatalog.CURRENCIES.map { it.symbol to it.code }

    fun parseNonNegativeDouble(raw: String): Double? {
        val parsed = raw.trim().toDoubleOrNull() ?: return null
        if (parsed.isNaN() || parsed.isInfinite() || parsed < 0.0) return null
        return parsed
    }

    fun isStageValid(
        stage: SetupStage,
        data: SetupFormData,
        isDeviceAdminActive: Boolean
    ): Boolean = when (stage) {
        SetupStage.STORE -> data.storeName.trim().isNotEmpty()
        SetupStage.TAX -> {
            val isNone = com.munzo.storepoint.data.RegionCatalog.isTaxNone(data.taxLabel)
            val tax = if (isNone) 0.0 else parseNonNegativeDouble(data.taxPercentageStr)
            data.currencySymbol.isNotBlank() && tax != null && tax <= 100.0
        }
        SetupStage.SERVICES -> {
            if (!data.isPhilippines) {
                true
            } else {
                val loadValid = !data.hasLoad || (
                    parseNonNegativeDouble(data.smartLoadBalStr) != null &&
                        parseNonNegativeDouble(data.globeLoadBalStr) != null &&
                        parseNonNegativeDouble(data.loadFeeStr) != null
                    )
                val gcashValid = !data.hasGCash || parseNonNegativeDouble(data.gcashFeeStr) != null
                val mayaValid = !data.hasMaya || (
                    parseNonNegativeDouble(data.mayaFeeStr) != null &&
                        parseNonNegativeDouble(data.mayaBankFeeStr) != null
                    )
                loadValid && gcashValid && mayaValid
            }
        }
        SetupStage.ADMIN -> {
            data.adminUsername.trim().isNotEmpty() &&
                SecurityHelper.isValidPin(data.adminPassword) &&
                !SecurityHelper.isWeakPin(data.adminPassword)
        }
        SetupStage.SECURITY -> {
            isDeviceAdminActive &&
                isStageValid(SetupStage.STORE, data, isDeviceAdminActive) &&
                isStageValid(SetupStage.TAX, data, isDeviceAdminActive) &&
                isStageValid(SetupStage.SERVICES, data, isDeviceAdminActive) &&
                isStageValid(SetupStage.ADMIN, data, isDeviceAdminActive)
        }
    }

    fun stageValidationError(
        stage: SetupStage,
        data: SetupFormData,
        isDeviceAdminActive: Boolean
    ): String? = when (stage) {
        SetupStage.STORE -> if (data.storeName.trim().isEmpty()) {
            "Enter your store or business name to continue."
        } else null
        SetupStage.TAX -> {
            val tax = parseNonNegativeDouble(data.taxPercentageStr)
            when {
                data.currencySymbol.isBlank() -> "Select an operating currency."
                tax == null || tax > 100.0 -> "Enter a valid VAT percentage between 0 and 100."
                else -> null
            }
        }
        SetupStage.SERVICES -> {
            if (!isStageValid(SetupStage.SERVICES, data, isDeviceAdminActive)) {
                "Enter valid non-negative amounts for all enabled digital services."
            } else null
        }
        SetupStage.ADMIN -> when {
            data.adminUsername.trim().isEmpty() -> "Enter an admin username."
            !SecurityHelper.isValidPin(data.adminPassword) ->
                "Enter a ${SecurityHelper.PIN_LENGTH}-digit numeric master PIN."
            SecurityHelper.isWeakPin(data.adminPassword) ->
                "Choose a stronger PIN — ${SecurityHelper.pinPolicyHint()}"
            else -> null
        }
        SetupStage.SECURITY -> when {
            !isDeviceAdminActive -> "Activate Device Administrator to protect kiosk mode."
            !isStageValid(SetupStage.STORE, data, isDeviceAdminActive) -> "Complete Stage 1 (Store) first."
            !isStageValid(SetupStage.TAX, data, isDeviceAdminActive) -> "Complete Stage 2 (Tax) first."
            !isStageValid(SetupStage.SERVICES, data, isDeviceAdminActive) -> "Review Stage 3 (Services) amounts."
            !isStageValid(SetupStage.ADMIN, data, isDeviceAdminActive) -> "Complete Stage 4 (Admin) credentials."
            else -> null
        }
    }

    fun visibleStages(data: SetupFormData): List<SetupStage> =
        if (data.isPhilippines) SetupStage.entries
        else SetupStage.entries.filterNot { it == SetupStage.SERVICES }

    fun nextVisibleStage(current: SetupStage, data: SetupFormData): SetupStage? {
        val visible = visibleStages(data)
        val idx = visible.indexOf(current)
        return if (idx >= 0) visible.getOrNull(idx + 1) else visible.firstOrNull { it.ordinal > current.ordinal }
    }

    fun previousVisibleStage(current: SetupStage, data: SetupFormData): SetupStage? {
        val visible = visibleStages(data)
        val idx = visible.indexOf(current)
        return if (idx > 0) visible[idx - 1] else visible.lastOrNull { it.ordinal < current.ordinal }
    }

    fun canJumpToStage(
        target: SetupStage,
        current: SetupStage,
        data: SetupFormData,
        isDeviceAdminActive: Boolean
    ): Boolean {
        if (target == SetupStage.SERVICES && !data.isPhilippines) return false
        if (target.ordinal <= current.ordinal) return true
        for (idx in 0 until target.ordinal) {
            if (!isStageValid(SetupStage.entries[idx], data, isDeviceAdminActive)) {
                return false
            }
        }
        return true
    }

    /**
     * Computes a tax breakdown for a retail sample price (default 100.00):
     * - Inclusive: net = gross / (1 + rate), tax = gross - net
     * - Exclusive: net = base, tax = base * rate, total = base + tax
     */
    fun computeInclusiveVatSample(grossAmount: Double = 100.0, taxPercent: Double): InclusiveVatSample =
        computeTaxSample(amount = grossAmount, taxPercent = taxPercent, isTaxInclusive = true)

    fun computeTaxSample(
        amount: Double = 100.0,
        taxPercent: Double,
        isTaxInclusive: Boolean
    ): InclusiveVatSample {
        val safeRate = taxPercent.coerceIn(0.0, 100.0) / 100.0
        return if (safeRate == 0.0) {
            InclusiveVatSample(grossAmount = amount, netAmount = amount, vatAmount = 0.0)
        } else if (isTaxInclusive) {
            val rawNet = amount / (1.0 + safeRate)
            val roundedNet = (rawNet * 100.0).roundToInt() / 100.0
            val roundedVat = ((amount - roundedNet) * 100.0).roundToInt() / 100.0
            InclusiveVatSample(
                grossAmount = amount,
                netAmount = roundedNet,
                vatAmount = roundedVat
            )
        } else {
            val roundedTax = ((amount * safeRate) * 100.0).roundToInt() / 100.0
            val roundedTotal = ((amount + roundedTax) * 100.0).roundToInt() / 100.0
            InclusiveVatSample(
                grossAmount = roundedTotal,
                netAmount = amount,
                vatAmount = roundedTax
            )
        }
    }
}
