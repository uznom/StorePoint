package com.munzo.storepoint.ui

import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem

/**
 * Visual severity for reactive Material 3 snackbar feedback emitted by ViewModels
 * and domain coordinators, replacing imperative Android `Toast.makeText` calls.
 */
enum class UiMessageSeverity {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

/**
 * One-shot reactive UI events emitted by [StorePointViewModel] and consumed once
 * by the root Compose UI event host.
 */
sealed interface StorePointUiEvent {
    data class ShowMessage(
        val message: String,
        val severity: UiMessageSeverity = UiMessageSeverity.INFO,
        val longDuration: Boolean = false
    ) : StorePointUiEvent

    data class OpenSystemPrintFallback(
        val transaction: Transaction,
        val items: List<TransactionItem>,
        val storeConfig: StoreConfig
    ) : StorePointUiEvent
}
