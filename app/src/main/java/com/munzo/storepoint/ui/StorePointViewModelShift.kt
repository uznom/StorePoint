package com.munzo.storepoint.ui

import androidx.lifecycle.viewModelScope
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.WalletLedgerEntry
import kotlinx.coroutines.launch

// --- Shift & Wallet Float Extensions ---

internal fun StorePointViewModel.shiftStartCashierShiftImpl(
    startingCash: Double,
    startingSmartLoad: Double? = null,
    startingGlobeLoad: Double? = null,
    startingGCash: Double? = null,
    startingMaya: Double? = null
) {
    viewModelScope.launch {
        if (!startingCash.isFinite() || startingCash < 0.0) {
            emitUiMessage("Starting cash must be zero or greater.", UiMessageSeverity.WARNING)
            return@launch
        }
        val username = activeUser.value?.username ?: "system_user"
        val normCash = StorePointRepository.roundMoney(startingCash)
        val started = shiftWalletCoordinator.startShiftWithWallets(
            username = username,
            startingCash = normCash,
            startingGCash = startingGCash,
            startingMaya = startingMaya,
            startingSmartLoad = startingSmartLoad,
            startingGlobeLoad = startingGlobeLoad
        )
        if (started) {
            emitUiMessage(
                "Shift session started with ${storeConfig.value?.currencySymbol ?: ""}$normCash starting cash drawer.",
                UiMessageSeverity.SUCCESS
            )
        } else {
            emitUiMessage(
                "Cannot start shift: an active session is already running. End it first.",
                UiMessageSeverity.WARNING,
                longDuration = true
            )
        }
    }
}

internal fun StorePointViewModel.shiftCloseCashierShiftImpl(
    endingCash: Double,
    endingGCash: Double? = null,
    endingSmartLoad: Double? = null,
    endingGlobeLoad: Double? = null,
    endingMaya: Double? = null
) {
    viewModelScope.launch {
        if (!endingCash.isFinite() || endingCash < 0.0) {
            emitUiMessage("Ending cash must be zero or greater.", UiMessageSeverity.WARNING)
            return@launch
        }
        val actor = activeUser.value?.username ?: "shift-close"
        shiftWalletCoordinator.closeShiftWithWallets(
            actorUsername = actor,
            endingCash = endingCash,
            endingGCash = endingGCash,
            endingMaya = endingMaya,
            endingSmartLoad = endingSmartLoad,
            endingGlobeLoad = endingGlobeLoad
        )
        clearCart()
        emitUiMessage("Shift session closed. Drawer and wallet totals updated offline.", UiMessageSeverity.SUCCESS)
    }
}

internal fun StorePointViewModel.shiftGetDrawerPayoutsInActiveSessionImpl(): Double {
    val session = activeSession.value ?: return 0.0
    return allDrawerTransactions.value.filter {
        it.sessionId == session.id
    }.sumOf { it.amount }
}

internal fun StorePointViewModel.shiftGetCurrentDrawerCashImpl(): Double {
    val session = activeSession.value ?: return 0.0
    val sales = allTransactions.value.filter {
        it.timestamp >= session.startTime && it.paymentMethod == "CASH" && it.status != "VOIDED" && it.status != "CANCELLED"
    }.sumOf { it.totalAmount }

    val payouts = allDrawerTransactions.value.filter {
        it.sessionId == session.id
    }.sumOf { it.amount }

    return StorePointRepository.roundMoney(session.startingCash + sales + payouts)
}

internal fun StorePointViewModel.shiftIsAdminActorImpl(): Boolean =
    activeUser.value?.role?.equals("ADMIN", ignoreCase = true) == true

internal fun StorePointViewModel.shiftReloadWalletImpl(
    walletLabel: String,
    amount: Double,
    reference: String = "",
    notes: String = "",
    onSuccess: (Double) -> Unit = {},
    onFailure: (String) -> Unit = {}
) {
    viewModelScope.launch {
        if (!shiftIsAdminActorImpl()) {
            onFailure("Only an Admin can reload a wallet float.")
            return@launch
        }
        if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) {
            onFailure("Enter an amount greater than zero.")
            return@launch
        }
        val actor = activeUser.value?.username ?: "admin"
        val newBalance = repository.reloadWallet(
            walletType = StorePointRepository.canonicalWalletType(walletLabel),
            amount = amount,
            actorUsername = actor,
            reference = reference,
            notes = notes
        )
        if (newBalance == null) {
            onFailure("Could not reload the wallet. Check the amount and try again.")
        } else {
            emitUiMessage(
                "${StorePointRepository.canonicalWalletType(walletLabel)} reloaded: ${StorePointRepository.roundMoney(newBalance)}",
                UiMessageSeverity.SUCCESS
            )
            onSuccess(newBalance)
        }
    }
}

internal fun StorePointViewModel.shiftReconcileWalletBalanceImpl(
    walletLabel: String,
    countedBalance: Double,
    notes: String = "",
    onSuccess: (Double) -> Unit = {},
    onFailure: (String) -> Unit = {}
) {
    viewModelScope.launch {
        if (countedBalance.isNaN() || countedBalance.isInfinite() || countedBalance < 0.0) {
            onFailure("Enter a valid counted balance (zero or greater).")
            return@launch
        }
        val actor = activeUser.value?.username ?: "shift-close"
        val newBalance = repository.reconcileWallet(
            walletType = StorePointRepository.canonicalWalletType(walletLabel),
            countedBalance = countedBalance,
            actorUsername = actor,
            notes = notes
        )
        if (newBalance == null) {
            onFailure("Could not reconcile the wallet balance.")
        } else {
            onSuccess(newBalance)
        }
    }
}

internal suspend fun StorePointViewModel.shiftGetSystemDerivedWalletBalanceImpl(walletLabel: String): Double =
    repository.getSystemDerivedBalanceSync(StorePointRepository.canonicalWalletType(walletLabel))

internal suspend fun StorePointViewModel.shiftGetRecentWalletHistoryImpl(walletLabel: String, limit: Int = 50): List<WalletLedgerEntry> =
    repository.getRecentWalletEntriesSync(StorePointRepository.canonicalWalletType(walletLabel), limit)

internal suspend fun StorePointViewModel.shiftRecordWalletConsumptionImpl(walletLabel: String, amount: Double, reference: String = "") {
    val actor = activeUser.value?.username ?: "cashier"
    repository.recordWalletConsumption(
        walletType = StorePointRepository.canonicalWalletType(walletLabel),
        amount = amount,
        actorUsername = actor,
        reference = reference
    )
}

internal fun StorePointViewModel.shiftUpdateDigitalServiceFeesImpl(
    loadFee: Double,
    gcashFee: Double,
    mayaFee: Double,
    mayaBankFee: Double
) {
    viewModelScope.launch {
        val currentConfig = repository.getStoreConfigSync()
        if (currentConfig != null) {
            val updated = currentConfig.copy(
                loadServiceFee = StorePointRepository.roundMoney(loadFee),
                gcashServiceFee = StorePointRepository.roundMoney(gcashFee),
                mayaServiceFee = StorePointRepository.roundMoney(mayaFee),
                mayaBankFee = StorePointRepository.roundMoney(mayaBankFee)
            )
            repository.saveStoreConfig(updated)
            emitUiMessage("Digital services service charges updated!", UiMessageSeverity.SUCCESS)
        }
    }
}

internal fun StorePointViewModel.shiftUpdateStoreProfileAndModulesImpl(
    storeName: String,
    currencySymbol: String,
    taxPercentage: Double,
    hasGCash: Boolean,
    hasMaya: Boolean,
    hasLoad: Boolean,
    onResult: (Boolean, String) -> Unit = { _, _ -> }
) {
    viewModelScope.launch {
        val cleanName = storeName.trim()
        val cleanCurrency = currencySymbol.trim()
        if (cleanName.isEmpty()) {
            onResult(false, "Store name cannot be empty.")
            return@launch
        }
        if (cleanCurrency.isEmpty()) {
            onResult(false, "Currency symbol cannot be empty.")
            return@launch
        }
        if (!taxPercentage.isFinite() || taxPercentage < 0.0 || taxPercentage > 100.0) {
            onResult(false, "Tax rate must be between 0% and 100%.")
            return@launch
        }
        val currentConfig = repository.getStoreConfigSync()
        if (currentConfig == null) {
            onResult(false, "Store configuration not initialized yet.")
            return@launch
        }
        val updated = currentConfig.copy(
            storeName = cleanName,
            currencySymbol = cleanCurrency,
            taxPercentage = StorePointRepository.roundMoney(taxPercentage),
            hasGCash = hasGCash,
            hasMaya = hasMaya,
            hasLoad = hasLoad
        )
        repository.saveStoreConfig(updated)
        emitUiMessage("Store profile and module settings saved.", UiMessageSeverity.SUCCESS)
        onResult(true, "Store profile updated successfully.")
    }
}
