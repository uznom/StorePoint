package com.munzo.storepoint.ui

import androidx.lifecycle.viewModelScope
import com.munzo.storepoint.data.ReturnItem
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

internal fun StorePointViewModel.returnsGetTransactionWithItemsImpl(txId: Int, onResult: (Transaction?, List<TransactionItem>) -> Unit) {
    launchSafe {
        val tx = repository.getTransactionById(txId)
        val items = repository.getTransactionItemsSync(txId)
        onResult(tx, items)
    }
}

internal fun StorePointViewModel.returnsGetReturnItemsForReturnTxImpl(returnTxId: Int, onResult: (List<ReturnItem>) -> Unit) {
    launchSafe {
        val items = repository.getReturnItemsSync(returnTxId)
        onResult(items)
    }
}

internal fun StorePointViewModel.returnsProcessReturnImpl(
    originalTransactionId: Int,
    returnedItems: List<StorePointViewModel.ReturnItemDraft>,
    refundMethod: String, // "CASH", "GCASH", "MAYA", "STORE_CREDIT", "EXCHANGE"
    returnReason: String,
    customerName: String,
    notes: String,
    onSuccess: (ReturnTransaction) -> Unit,
    onFailure: (String) -> Unit
) {
    launchSafe {
        try {
            if (returnedItems.isEmpty()) {
                onFailure("No items selected for return.")
                return@launchSafe
            }
            val originalTx = repository.getTransactionById(originalTransactionId)
            val originalItems = repository.getTransactionItemsSync(originalTransactionId)
            val totalOriginalQty = originalItems.sumOf { it.quantity }
            val pastReturns = repository.getReturnsForTransaction(originalTransactionId).firstOrNull() ?: emptyList()
            val previouslyReturnedQty = pastReturns.sumOf { pastReturn ->
                repository.getReturnItemsSync(pastReturn.id).sumOf { it.quantity }
            }
            val previouslyRefundedTotal = com.munzo.storepoint.data.StorePointRepository.roundMoney(
                pastReturns.sumOf { it.totalRefundAmount }
            )
            val rawRequestedRefund = com.munzo.storepoint.data.StorePointRepository.roundMoney(
                returnedItems.sumOf { it.returnQuantity * it.unitRefundPrice }
            )
            val maxRemainingRefund = if (originalTx != null) {
                com.munzo.storepoint.data.StorePointRepository.roundMoney(
                    (originalTx.totalAmount - previouslyRefundedTotal).coerceAtLeast(0.0)
                )
            } else {
                rawRequestedRefund
            }
            val totalRefund = rawRequestedRefund.coerceAtMost(maxRemainingRefund)
            val cashier = activeUser.value?.username ?: "system_user"

            val scaleRatio = if (rawRequestedRefund > 0.0 && totalRefund < rawRequestedRefund) {
                totalRefund / rawRequestedRefund
            } else 1.0
            val returnItems = returnedItems.map { draft ->
                val adjustedUnit = com.munzo.storepoint.data.StorePointRepository.roundMoney(draft.unitRefundPrice * scaleRatio)
                val adjustedLine = com.munzo.storepoint.data.StorePointRepository.roundMoney(draft.returnQuantity * adjustedUnit)
                ReturnItem(
                    returnTransactionId = 0, // Overridden by processReturnAtomic's raw SQL insert
                    productId = draft.originalItem.productId,
                    productName = draft.originalItem.productName,
                    quantity = draft.returnQuantity,
                    unitPrice = adjustedUnit,
                    refundAmount = adjustedLine,
                    uomName = draft.originalItem.uomName,
                    restockToInventory = draft.restockToInventory,
                    variantId = draft.originalItem.variantId
                )
            }

            val totalReturnedQty = previouslyReturnedQty + returnedItems.sumOf { it.returnQuantity }
            val newStatus = if (totalReturnedQty >= totalOriginalQty) "REFUNDED" else "PARTIALLY_REFUNDED"

            // H1: the whole return (header + items + restock + drawer payout + status) is one transaction.
            val returnTx = repository.processReturnAtomic(
                returnTx = ReturnTransaction(
                    originalTransactionId = originalTransactionId,
                    timestamp = System.currentTimeMillis(),
                    cashierUsername = cashier,
                    totalRefundAmount = totalRefund,
                    refundMethod = refundMethod,
                    returnReason = returnReason,
                    customerName = customerName,
                    notes = notes
                ),
                items = returnItems,
                cashRefund = refundMethod == "CASH",
                sessionId = activeSession.value?.id,
                newOriginalStatus = newStatus
            )

            playBeep()
            onSuccess(returnTx)
        } catch (e: Exception) {
            onFailure(e.localizedMessage ?: "Return processing failed.")
        }
    }
}
