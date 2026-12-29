package com.munzo.storepoint.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Atomic return/refund processor extracted from [SalesCheckoutRepository] so
 * anti-over-refund validation, variant/product restocking, drawer payouts,
 * digital wallet refunds, and credit reversals stay isolated and auditable.
 */
internal suspend fun AppDatabase.processReturnAtomicImpl(
    returnTx: ReturnTransaction,
    items: List<ReturnItem>,
    cashRefund: Boolean,
    sessionId: Int?,
    newOriginalStatus: String
): ReturnTransaction = withContext(Dispatchers.IO) {
    require(items.isNotEmpty()) { "At least one item is required to process a return." }
    require(
        !returnTx.totalRefundAmount.isNaN() &&
            !returnTx.totalRefundAmount.isInfinite() &&
            returnTx.totalRefundAmount > 0.0
    ) {
        "Refund amount must be greater than zero."
    }
    for (item in items) {
        require(item.quantity > 0) { "Return quantity for ${item.productName} must be greater than zero." }
        require(!item.unitPrice.isNaN() && !item.unitPrice.isInfinite() && item.unitPrice >= 0.0) {
            "Invalid unit refund price for ${item.productName}."
        }
        require(!item.refundAmount.isNaN() && !item.refundAmount.isInfinite() && item.refundAmount >= 0.0) {
            "Invalid refund line amount for ${item.productName}."
        }
    }

    var createdReturnId = 0
    val normTotalRefund = StorePointRepository.roundMoney(returnTx.totalRefundAmount)
    withTransaction {
        val origTx = transactionDao.getTransactionById(returnTx.originalTransactionId)
            ?: throw IllegalArgumentException("Original transaction #${returnTx.originalTransactionId} not found.")
        if (origTx.status.equals("VOIDED", ignoreCase = true) ||
            origTx.status.equals("CANCELLED", ignoreCase = true)
        ) {
            throw IllegalStateException("Cannot refund a voided or cancelled transaction (#${origTx.id}).")
        }

        // Enforce strict atomic anti-over-refund bounds against original lines & prior returns.
        val origItems = transactionDao.getTransactionItemsSync(origTx.id)
        val boughtQtyByProduct = mutableMapOf<Int, Int>()
        for (oi in origItems) {
            boughtQtyByProduct[oi.productId] = (boughtQtyByProduct[oi.productId] ?: 0) + oi.quantity
        }
        val priorReturnedQtyByProduct = queryPriorReturnedQtyByProduct(origTx.id)
        val priorRefundedTotal = queryPriorRefundedTotal(origTx.id)

        if (StorePointRepository.roundMoney(priorRefundedTotal + normTotalRefund) >
            StorePointRepository.roundMoney(origTx.totalAmount) + 0.01
        ) {
            val remainingRefundable = StorePointRepository.roundMoney(
                (origTx.totalAmount - priorRefundedTotal).coerceAtLeast(0.0)
            )
            throw IllegalStateException(
                "Refund exceeds original sale amount: remaining refundable is $remainingRefundable, requested $normTotalRefund."
            )
        }

        val requestedQtyByProduct = mutableMapOf<Int, Int>()
        for (item in items) {
            requestedQtyByProduct[item.productId] = (requestedQtyByProduct[item.productId] ?: 0) + item.quantity
        }
        for ((prodId, reqQty) in requestedQtyByProduct) {
            val boughtQty = boughtQtyByProduct[prodId] ?: 0
            val priorQty = priorReturnedQtyByProduct[prodId] ?: 0
            if (boughtQty <= 0) {
                throw IllegalArgumentException("Product #$prodId was not part of transaction #${origTx.id}.")
            }
            if (priorQty + reqQty > boughtQty) {
                val remaining = (boughtQty - priorQty).coerceAtLeast(0)
                throw IllegalStateException(
                    "Cannot return $reqQty unit(s) of product #$prodId: only $remaining returnable unit(s) remain."
                )
            }
        }

        val totalOrigQty = boughtQtyByProduct.values.sum()
        val totalReturnedAfter = priorReturnedQtyByProduct.values.sum() + requestedQtyByProduct.values.sum()
        val authoritativeStatus = when {
            totalOrigQty > 0 && totalReturnedAfter >= totalOrigQty -> "REFUNDED"
            totalReturnedAfter > 0 -> "PARTIALLY_REFUNDED"
            else -> newOriginalStatus
        }

        openHelper.writableDatabase.execSQL(
            "INSERT INTO return_transactions (originalTransactionId, timestamp, cashierUsername, totalRefundAmount, refundMethod, returnReason, customerName, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            arrayOf<Any?>(
                returnTx.originalTransactionId, returnTx.timestamp, returnTx.cashierUsername,
                normTotalRefund, returnTx.refundMethod, returnTx.returnReason,
                returnTx.customerName, returnTx.notes
            )
        )
        createdReturnId = lastInsertRowId()

        for (item in items) {
            val normUnitPrice = StorePointRepository.roundMoney(item.unitPrice)
            val normRefundAmt = StorePointRepository.roundMoney(item.refundAmount)
            val resolvedVariantId = item.variantId
                ?: origItems.firstOrNull {
                    it.productId == item.productId && it.uomName.equals(item.uomName, ignoreCase = true)
                }?.variantId
            openHelper.writableDatabase.execSQL(
                "INSERT INTO return_items (returnTransactionId, productId, productName, quantity, unitPrice, refundAmount, uomName, restockToInventory, variantId) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    createdReturnId, item.productId, item.productName, item.quantity,
                    normUnitPrice, normRefundAmt, item.uomName,
                    if (item.restockToInventory) 1 else 0,
                    resolvedVariantId
                )
            )
            if (item.restockToInventory && item.productId > 0) {
                restockReturnedItem(origTx.id, createdReturnId, returnTx, item, resolvedVariantId)
            }
        }

        if (cashRefund && sessionId != null) {
            openHelper.writableDatabase.execSQL(
                "INSERT INTO drawer_transactions (sessionId, timestamp, cashierUsername, amount, type, reason) VALUES (?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    sessionId, System.currentTimeMillis(), returnTx.cashierUsername,
                    -normTotalRefund, "PAYOUT",
                    "Refund Return #$createdReturnId (Tx #${returnTx.originalTransactionId})"
                )
            )
        }

        applyDigitalWalletRefundIfNeeded(origTx.id, createdReturnId, returnTx, normTotalRefund)
        applySukiCreditReversalIfNeeded(origTx, createdReturnId, returnTx, normTotalRefund)

        openHelper.writableDatabase.execSQL(
            "UPDATE transactions SET status = ? WHERE id = ?",
            arrayOf<Any?>(authoritativeStatus, returnTx.originalTransactionId)
        )
    }
    returnTx.copy(id = createdReturnId, totalRefundAmount = normTotalRefund)
}

private fun AppDatabase.restockReturnedItem(
    origTxId: Int,
    createdReturnId: Int,
    returnTx: ReturnTransaction,
    item: ReturnItem,
    resolvedVariantId: Int?
) {
    val shouldRestockVariant = resolvedVariantId != null && (
        wasVariantStockDeductedInTx(origTxId, resolvedVariantId) ||
            queryVariantStock(resolvedVariantId) > 0
        )
    if (shouldRestockVariant) {
        val variantStockBefore = queryVariantStock(resolvedVariantId)
        openHelper.writableDatabase.execSQL(
            "UPDATE product_variants SET stockCount = stockCount + ? WHERE id = ?",
            arrayOf<Any?>(item.quantity, resolvedVariantId)
        )
        if (queryChanges() > 0) {
            val variantStockAfter = queryVariantStock(resolvedVariantId)
            inventoryMovementDao.insertMovementBlocking(
                InventoryMovementEntity(
                    productId = item.productId,
                    productName = item.productName,
                    timestamp = returnTx.timestamp,
                    actorUsername = returnTx.cashierUsername,
                    movementType = "RETURN_VARIANT_RESTOCK",
                    quantityDelta = item.quantity.toDouble(),
                    stockBefore = variantStockBefore,
                    stockAfter = variantStockAfter,
                    reference = "RET-$createdReturnId",
                    notes = "Variant #$resolvedVariantId return restock from Tx #$origTxId"
                )
            )
        }
    } else {
        val uomMultiplier = resolveUomMultiplier(item.productId, item.uomName)
        val baseUnitsToRestock = item.quantity * uomMultiplier
        val stockBefore = queryStock(item.productId)
        openHelper.writableDatabase.execSQL(
            "UPDATE products SET stockCount = stockCount + ? WHERE id = ?",
            arrayOf<Any?>(baseUnitsToRestock, item.productId)
        )
        if (queryChanges() > 0) {
            val stockAfter = queryStock(item.productId)
            inventoryMovementDao.insertMovementBlocking(
                InventoryMovementEntity(
                    productId = item.productId,
                    productName = item.productName,
                    timestamp = returnTx.timestamp,
                    actorUsername = returnTx.cashierUsername,
                    movementType = "RETURN_RESTOCK",
                    quantityDelta = baseUnitsToRestock.toDouble(),
                    stockBefore = stockBefore,
                    stockAfter = stockAfter,
                    reference = "RET-$createdReturnId",
                    notes = "Customer return restock from Tx #$origTxId"
                )
            )
        }
    }
}

private fun AppDatabase.applyDigitalWalletRefundIfNeeded(
    origTxId: Int,
    createdReturnId: Int,
    returnTx: ReturnTransaction,
    normTotalRefund: Double
) {
    // Digital Wallet Refunds (GCash / Maya): validate float balance & record atomic REFUND ledger entry
    when {
        returnTx.refundMethod.equals("GCASH", ignoreCase = true) -> {
            val balance = queryGcashBalance()
            if (StorePointRepository.roundMoney(balance - normTotalRefund) < 0.0) {
                throw IllegalStateException(
                    "Insufficient GCash wallet balance for refund (available: $balance, required: $normTotalRefund)."
                )
            }
            openHelper.writableDatabase.execSQL(
                "UPDATE store_config SET gcashBalance = ROUND(gcashBalance - ?, 2) WHERE id = 1",
                arrayOf<Any?>(normTotalRefund)
            )
            logWalletConsumptionSync(
                walletType = StorePointRepository.WalletType.GCASH,
                delta = -normTotalRefund,
                cashierUsername = returnTx.cashierUsername,
                transactionId = origTxId,
                customNotes = "Refund Return #$createdReturnId (Tx #$origTxId)",
                customType = StorePointRepository.WalletEntryType.REFUND,
                customReference = "RET-$createdReturnId"
            )
        }
        returnTx.refundMethod.equals("MAYA", ignoreCase = true) -> {
            val balance = queryMayaBalance()
            if (StorePointRepository.roundMoney(balance - normTotalRefund) < 0.0) {
                throw IllegalStateException(
                    "Insufficient Maya wallet balance for refund (available: $balance, required: $normTotalRefund)."
                )
            }
            openHelper.writableDatabase.execSQL(
                "UPDATE store_config SET mayaBalance = ROUND(mayaBalance - ?, 2) WHERE id = 1",
                arrayOf<Any?>(normTotalRefund)
            )
            logWalletConsumptionSync(
                walletType = StorePointRepository.WalletType.MAYA,
                delta = -normTotalRefund,
                cashierUsername = returnTx.cashierUsername,
                transactionId = origTxId,
                customNotes = "Refund Return #$createdReturnId (Tx #$origTxId)",
                customType = StorePointRepository.WalletEntryType.REFUND,
                customReference = "RET-$createdReturnId"
            )
        }
    }
}

private suspend fun AppDatabase.applySukiCreditReversalIfNeeded(
    origTx: Transaction,
    createdReturnId: Int,
    returnTx: ReturnTransaction,
    normTotalRefund: Double
) {
    // Suki Tab Credit Reversal: if the original sale was charged to Suki Tab (or refunded
    // back to Suki credit), credit back the customer's balance and record an auditable REFUND entry.
    if (!origTx.paymentMethod.equals("SUKI_CREDIT", ignoreCase = true) &&
        !returnTx.refundMethod.equals("SUKI_CREDIT", ignoreCase = true)
    ) {
        return
    }
    val sukiCustomerId = querySukiCustomerIdForTransaction(origTx.id) ?: return
    val customer = customerCreditDao.getCustomerByIdSync(sukiCustomerId) ?: return
    if (customer.currentBalance <= 0.0) return

    val creditReduction = StorePointRepository.roundMoney(
        normTotalRefund.coerceAtMost(customer.currentBalance)
    )
    val newBalance = StorePointRepository.roundMoney(
        (customer.currentBalance - creditReduction).coerceAtLeast(0.0)
    )
    val now = System.currentTimeMillis()
    openHelper.writableDatabase.execSQL(
        "UPDATE customer_accounts SET currentBalance = ?, updatedAt = ? WHERE id = ?",
        arrayOf<Any?>(newBalance, now, sukiCustomerId)
    )
    openHelper.writableDatabase.execSQL(
        "INSERT INTO customer_credit_ledger (customerId, timestamp, actorUsername, type, amount, balanceAfter, paymentMethod, transactionId, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        arrayOf<Any?>(
            sukiCustomerId, now, returnTx.cashierUsername, "REFUND",
            creditReduction, newBalance, "SUKI_CREDIT", origTx.id,
            "Refund Return #$createdReturnId (Tx #${origTx.id})"
        )
    )
}
