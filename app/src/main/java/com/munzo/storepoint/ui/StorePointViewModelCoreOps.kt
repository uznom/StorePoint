package com.munzo.storepoint.ui

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import com.munzo.storepoint.data.AppDatabase
import com.munzo.storepoint.data.DatabaseRecoveryManager
import com.munzo.storepoint.data.StorePointRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Core startup, cart draft autosave/restore, audio feedback, and WAL maintenance logic
 * extracted from [StorePointViewModel] following the repository's `*Impl()` extension pattern.
 */
@OptIn(FlowPreview::class)
internal fun StorePointViewModel.coreObserveCartDraftAutosaveImpl() {
    launchSafe {
        combine(_cartMap, _selectedCartUoms, _cartItemDiscounts) { cart, uoms, discounts ->
            Triple(cart, uoms, discounts)
        }
            .drop(1)
            .debounce(150L)
            .flowOn(Dispatchers.Default)
            .collect { (cart, uoms, discounts) ->
                if (!isCartRestoreReady.value && cart.isEmpty()) return@collect
                withContext(Dispatchers.IO) {
                    runCatching { cartDraftCoordinator.persistDraft(cart, uoms, discounts) }
                }
            }
    }
}

internal fun StorePointViewModel.coreInitializeStoreOnStartupImpl() {
    launchSafe {
        try {
            repository.prePopulateData()
            val config = withTimeoutOrNull(3000L) {
                repository.storeConfig.filterNotNull().first()
            }
            if (config?.setupCompleted == true) {
                checkAndPerformDailyAutoBackup()
            }
        } catch (e: Throwable) {
            Log.e("StorePointViewModel", "Error initializing store configuration / database", e)
        } finally {
            isDatabaseReady.value = true
            // Skip duplicate PRAGMA quick_check(1) when MainActivity preflight just verified integrity.
            if (!DatabaseRecoveryManager.wasPreflightHealthyRecently()) {
                checkDatabaseHealth()
            }
        }
    }
    runCatching { refreshCrashLogs() }
    runCatching { refreshBackupSnapshots() }
}

internal fun StorePointViewModel.coreRestoreCartDraftImpl() {
    launchSafe {
        try {
            val restored = cartDraftCoordinator.restoreAgainstLiveCatalog()
            if (restored != null) {
                if (restored.cartMap.isNotEmpty()) {
                    _cartMap.value = restored.cartMap
                    _selectedCartUoms.value = restored.selectedUoms
                    _cartItemDiscounts.value = restored.itemDiscounts
                }
                if (restored.droppedLineCount > 0) {
                    Log.i(
                        "StorePointViewModel",
                        "Cart restore dropped ${restored.droppedLineCount} unavailable line(s)"
                    )
                }
                restoredCartLineCount = restored.cartMap.size
            }
        } catch (e: Exception) {
            Log.w("StorePointViewModel", "Cart draft restore failed: ${e.message}")
        } finally {
            isCartRestoreReady.value = true
        }
    }
}

internal fun StorePointViewModel.coreSetItemDiscountImpl(productId: Int, discountAmount: Double) {
    val current = _cartItemDiscounts.value.toMutableMap()
    if (discountAmount <= 0.0) {
        current.remove(productId)
    } else {
        current[productId] = StorePointRepository.roundMoney(discountAmount)
    }
    _cartItemDiscounts.value = current
}

internal fun StorePointViewModel.coreRunWalCheckpointImpl(onResult: (Boolean, String) -> Unit) {
    launchSafe {
        val ok = withContext(Dispatchers.IO) { AppDatabase.runWalCheckpoint(context) }
        val report = withContext(Dispatchers.IO) { AppDatabase.checkConnectionHealth(context) }
        databaseHealth.value = report
        val msg = if (ok) {
            "SQLite WAL compacted (${report.walSizeKb} KB remaining)."
        } else {
            "WAL checkpoint could not run right now."
        }
        emitUiMessage(msg, if (ok) UiMessageSeverity.SUCCESS else UiMessageSeverity.WARNING)
        onResult(ok, msg)
    }
}

internal fun StorePointViewModel.corePlayBeepImpl() {
    try {
        if (toneGenerator == null) {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        }
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
    } catch (e: Exception) {
        Log.e("StorePointViewModel", "Error playing beep tone", e)
        try {
            toneGenerator?.release()
        } catch (releaseErr: Exception) {
            Log.w("StorePointViewModel", "ToneGenerator release failed: ${releaseErr.message}")
        }
        toneGenerator = null
    }
}

internal fun StorePointViewModel.coreReleaseToneGeneratorImpl() {
    try {
        toneGenerator?.release()
    } catch (e: Exception) {
        Log.e("StorePointViewModel", "Error releasing ToneGenerator", e)
    } finally {
        toneGenerator = null
    }
}
