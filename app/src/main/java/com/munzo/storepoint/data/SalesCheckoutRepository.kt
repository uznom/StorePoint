package com.munzo.storepoint.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Domain delegate handling checkout, transactions, parked orders, and return/refund delegation.
 *
 * Raw transactional SQL helpers live in [SalesCheckoutSqlHelpers.kt] and atomic return/refund
 * processing lives in [SalesReturnsProcessor.kt].
 */
internal class SalesCheckoutRepository(private val db: AppDatabase) {

    private val transactionDao = db.transactionDao
    private val parkedTransactionDao = db.parkedTransactionDao
    private val returnDao = db.returnDao

    // --- Transactions ---
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val allTransactionItems: Flow<List<TransactionItem>> = transactionDao.getAllTransactionItems()
    val allTransactionsWithItems: Flow<List<TransactionWithItems>> = transactionDao.getAllTransactionsWithItems()
    val latestTransaction: Flow<Transaction?> = transactionDao.getLatestTransaction()

    fun getTransactionsByCashier(cashier: String): Flow<List<Transaction>> =
        transactionDao.getTransactionsByCashier(cashier)

    fun getTransactionsSince(startTime: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsSince(startTime)

    suspend fun getTransactionsSinceSync(startTime: Long): List<Transaction> =
        transactionDao.getTransactionsSinceSync(startTime)

    suspend fun getLatestTransactionSync(): Transaction? =
        transactionDao.getLatestTransactionSync()

    fun getTransactionItems(transactionId: Int): Flow<List<TransactionItem>> =
        transactionDao.getTransactionItems(transactionId)

    suspend fun updateTransactionStatus(txId: Int, status: String) {
        transactionDao.updateTransactionStatus(txId, status)
    }

    suspend fun getTransactionById(txId: Int): Transaction? =
        transactionDao.getTransactionById(txId)

    suspend fun getTransactionItemsSync(txId: Int): List<TransactionItem> =
        transactionDao.getTransactionItemsSync(txId)

    suspend fun getTransactionWithItems(id: Int): TransactionWithItems? =
        transactionDao.getTransactionWithItems(id)

    suspend fun checkout(
        cashierUsername: String,
        cartItems: List<CartItemDetails>,
        paymentMethod: String,
        cashPaid: Double,
        subtotal: Double,
        taxAmount: Double,
        totalAmount: Double,
        gcashDelta: Double = 0.0,
        smartLoadDelta: Double = 0.0,
        globeLoadDelta: Double = 0.0,
        customerName: String = "",
        gcashNotes: String? = null,
        smartLoadNotes: String? = null,
        globeLoadNotes: String? = null,
        customerId: Int? = null,
        mayaDelta: Double = 0.0,
        mayaNotes: String? = null,
        nonCashPaid: Double = 0.0,
        discountType: String = "NONE",
        discountAmount: Double = 0.0,
        vatExemptSales: Double = 0.0,
        seniorPwdName: String = "",
        seniorPwdId: String = ""
    ): Transaction = withContext(Dispatchers.IO) {
        require(cartItems.isNotEmpty()) { "Cannot checkout with an empty cart." }
        require(
            !subtotal.isNaN() && !subtotal.isInfinite() && subtotal >= 0.0 &&
                !taxAmount.isNaN() && !taxAmount.isInfinite() && taxAmount >= 0.0 &&
                !totalAmount.isNaN() && !totalAmount.isInfinite() && totalAmount >= 0.0 &&
                !cashPaid.isNaN() && !cashPaid.isInfinite() && cashPaid >= 0.0 &&
                !nonCashPaid.isNaN() && !nonCashPaid.isInfinite() && nonCashPaid >= 0.0 &&
                !discountAmount.isNaN() && !discountAmount.isInfinite() && discountAmount >= 0.0 &&
                !vatExemptSales.isNaN() && !vatExemptSales.isInfinite() && vatExemptSales >= 0.0
        ) {
            "Checkout monetary amounts must be valid non-negative numbers."
        }
        require(
            !gcashDelta.isNaN() && !gcashDelta.isInfinite() &&
                !mayaDelta.isNaN() && !mayaDelta.isInfinite() &&
                !smartLoadDelta.isNaN() && !smartLoadDelta.isInfinite() &&
                !globeLoadDelta.isNaN() && !globeLoadDelta.isInfinite()
        ) {
            "Wallet movement deltas must be finite numbers."
        }

        val timestamp = System.currentTimeMillis()
        var createdTransactionId = 0

        val normSubtotal = StorePointRepository.roundMoney(subtotal)
        val normTax = StorePointRepository.roundMoney(taxAmount)
        val normTotal = StorePointRepository.roundMoney(totalAmount)
        val normCashPaid = StorePointRepository.roundMoney(cashPaid)
        val normNonCashPaid = StorePointRepository.roundMoney(nonCashPaid)
        val normDiscountAmount = StorePointRepository.roundMoney(discountAmount)
        val normVatExemptSales = StorePointRepository.roundMoney(vatExemptSales)
        val cleanDiscountType = discountType.trim().uppercase().ifBlank { "NONE" }
        val cleanSeniorName = seniorPwdName.trim()
        val cleanSeniorId = seniorPwdId.trim()
        val normGcashDelta = StorePointRepository.roundMoney(gcashDelta)
        val normMayaDelta = StorePointRepository.roundMoney(mayaDelta)
        val normSmartDelta = StorePointRepository.roundMoney(smartLoadDelta)
        val normGlobeDelta = StorePointRepository.roundMoney(globeLoadDelta)
        val isSplitTender = paymentMethod.trim().startsWith("SPLIT", ignoreCase = true)
        val normChange = when {
            paymentMethod.equals("CASH", ignoreCase = true) ->
                StorePointRepository.roundMoney((normCashPaid - normTotal).coerceAtLeast(0.0))
            isSplitTender && normNonCashPaid > 0.0 -> {
                val cashRequired = StorePointRepository.roundMoney((normTotal - normNonCashPaid).coerceAtLeast(0.0))
                StorePointRepository.roundMoney((normCashPaid - cashRequired).coerceAtLeast(0.0))
            }
            isSplitTender ->
                StorePointRepository.roundMoney((normCashPaid - normTotal).coerceAtLeast(0.0))
            else -> 0.0
        }
        var resolvedCustomerName = customerName

        db.withTransaction {
            if (paymentMethod == "CASH" && normTotal > 0.0 && normCashPaid < normTotal) {
                throw IllegalArgumentException(
                    "Insufficient payment: received $normCashPaid but the total is $normTotal."
                )
            }
            if (isSplitTender && normNonCashPaid > 0.0 && normTotal > 0.0 &&
                StorePointRepository.roundMoney(normCashPaid + normNonCashPaid) < normTotal - 0.009
            ) {
                throw IllegalArgumentException(
                    "Insufficient split payment: cash ($normCashPaid) + non-cash ($normNonCashPaid) is less than total $normTotal."
                )
            }

            var sukiCustomerBalanceBefore = 0.0
            if (paymentMethod.equals("SUKI_CREDIT", ignoreCase = true)) {
                val cid = customerId
                    ?: throw IllegalArgumentException("Select a Suki Tab customer account before charging credit.")
                val account = db.customerCreditDao.getCustomerByIdSync(cid)
                    ?: throw IllegalArgumentException("Suki Tab customer account #$cid not found.")
                if (!account.isActive) {
                    throw IllegalStateException("Suki Tab account for ${account.name} is inactive.")
                }
                if (account.creditLimit <= 0.0) {
                    throw IllegalStateException("${account.name} has no credit limit configured.")
                }
                val projectedBalance = StorePointRepository.roundMoney(account.currentBalance + normTotal)
                if (projectedBalance > StorePointRepository.roundMoney(account.creditLimit) + 0.001) {
                    throw IllegalStateException(
                        "Credit limit exceeded for ${account.name}: balance ${account.currentBalance} + $normTotal exceeds limit ${account.creditLimit}."
                    )
                }
                sukiCustomerBalanceBefore = account.currentBalance
                if (resolvedCustomerName.isBlank()) {
                    resolvedCustomerName = account.name
                }
            }

            for (item in cartItems) {
                if (item.quantity <= 0 || item.multiplier <= 0) {
                    throw IllegalArgumentException("Invalid quantity for ${item.product.name}.")
                }
                if (item.selectedPrice.isNaN() || item.selectedPrice.isInfinite() || item.selectedPrice < 0.0) {
                    throw IllegalArgumentException("Invalid unit price for ${item.product.name}.")
                }
                if (item.discountPerUnit.isNaN() || item.discountPerUnit.isInfinite() || item.discountPerUnit < 0.0) {
                    throw IllegalArgumentException("Invalid discount for ${item.product.name}.")
                }
                if (item.quantity * item.multiplier <= 0) {
                    throw IllegalArgumentException("Invalid quantity for ${item.product.name}.")
                }
            }

            validateSufficientWalletBalance(normGcashDelta, "GCash wallet") { db.queryGcashBalance() }
            validateSufficientWalletBalance(normMayaDelta, "Maya wallet") { db.queryMayaBalance() }
            validateSufficientWalletBalance(normSmartDelta, "Smart Load wallet") { db.querySmartLoadBalance() }
            validateSufficientWalletBalance(normGlobeDelta, "Globe Load wallet") { db.queryGlobeLoadBalance() }

            db.openHelper.writableDatabase.execSQL(
                "INSERT INTO transactions (timestamp, cashierUsername, subtotal, taxAmount, totalAmount, paymentMethod, cashPaid, changeAmount, status, customerName, discountType, discountAmount, vatExemptSales, seniorPwdName, seniorPwdId) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    timestamp, cashierUsername, normSubtotal, normTax, normTotal,
                    paymentMethod, normCashPaid, normChange, "COMPLETED", resolvedCustomerName,
                    cleanDiscountType, normDiscountAmount, normVatExemptSales, cleanSeniorName, cleanSeniorId
                )
            )
            createdTransactionId = db.lastInsertRowId()

            if (paymentMethod.equals("SUKI_CREDIT", ignoreCase = true) && customerId != null) {
                val newBalance = StorePointRepository.roundMoney(sukiCustomerBalanceBefore + normTotal)
                db.openHelper.writableDatabase.execSQL(
                    "UPDATE customer_accounts SET currentBalance = ?, updatedAt = ? WHERE id = ?",
                    arrayOf<Any?>(newBalance, timestamp, customerId)
                )
                db.openHelper.writableDatabase.execSQL(
                    "INSERT INTO customer_credit_ledger (customerId, timestamp, actorUsername, type, amount, balanceAfter, paymentMethod, transactionId, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    arrayOf<Any?>(
                        customerId, timestamp, cashierUsername, "CHARGE", normTotal,
                        newBalance, "SUKI_CREDIT", createdTransactionId,
                        "POS Sale #$createdTransactionId"
                    )
                )
            }

            for (item in cartItems) {
                persistCheckoutLineItem(createdTransactionId, timestamp, cashierUsername, item)
            }

            val resolvedNotes = resolveDigitalWalletNotes(
                cartItems = cartItems,
                gcashNotes = gcashNotes,
                mayaNotes = mayaNotes,
                smartLoadNotes = smartLoadNotes,
                globeLoadNotes = globeLoadNotes
            )

            applyWalletDelta(normGcashDelta, "gcashBalance", StorePointRepository.WalletType.GCASH, cashierUsername, createdTransactionId, resolvedNotes.gcash)
            applyWalletDelta(normMayaDelta, "mayaBalance", StorePointRepository.WalletType.MAYA, cashierUsername, createdTransactionId, resolvedNotes.maya)
            applyWalletDelta(normSmartDelta, "smartLoadBalance", StorePointRepository.WalletType.SMART, cashierUsername, createdTransactionId, resolvedNotes.smart)
            applyWalletDelta(normGlobeDelta, "globeLoadBalance", StorePointRepository.WalletType.GLOBE, cashierUsername, createdTransactionId, resolvedNotes.globe)
        }

        Transaction(
            id = createdTransactionId,
            timestamp = timestamp,
            cashierUsername = cashierUsername,
            subtotal = normSubtotal,
            taxAmount = normTax,
            totalAmount = normTotal,
            paymentMethod = paymentMethod,
            cashPaid = normCashPaid,
            changeAmount = normChange,
            status = "COMPLETED",
            customerName = resolvedCustomerName,
            discountType = cleanDiscountType,
            discountAmount = normDiscountAmount,
            vatExemptSales = normVatExemptSales,
            seniorPwdName = cleanSeniorName,
            seniorPwdId = cleanSeniorId
        )
    }

    private fun validateSufficientWalletBalance(delta: Double, label: String, currentBalance: () -> Double) {
        if (delta == 0.0) return
        val balance = currentBalance()
        if (StorePointRepository.roundMoney(balance + delta) < 0.0) {
            throw IllegalStateException(
                "Insufficient $label balance for this transaction (balance: $balance, required: ${-delta})."
            )
        }
    }

    private fun persistCheckoutLineItem(
        createdTransactionId: Int,
        timestamp: Long,
        cashierUsername: String,
        item: CartItemDetails
    ) {
        val product = item.product
        val uomName = item.uomName
        val productName = if (
            uomName.equals("Base Unit", ignoreCase = true) ||
            uomName.equals("Piece", ignoreCase = true) ||
            uomName.equals("Stick", ignoreCase = true)
        ) {
            product.name
        } else {
            "${product.name} ($uomName)"
        }
        val unitDiscount = StorePointRepository.roundMoney(
            item.discountPerUnit.coerceAtLeast(0.0).coerceAtMost(item.selectedPrice)
        )
        val normItemPrice = StorePointRepository.roundMoney((item.selectedPrice - unitDiscount).coerceAtLeast(0.0))
        val lineDiscountTotal = StorePointRepository.roundMoney(unitDiscount * item.quantity)
        val resolvedVariant = db.resolveVariantForCheckout(product.id, item.variantId, uomName)
        val resolvedVariantId = item.variantId ?: resolvedVariant?.id
        val rawCostPerSelectedUnit = when {
            item.variantCost != null && item.variantCost > 0.0 -> item.variantCost
            resolvedVariant != null && resolvedVariant.cost > 0.0 -> resolvedVariant.cost
            else -> product.cost * item.multiplier
        }
        val normItemCost = StorePointRepository.roundMoney(rawCostPerSelectedUnit)
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO transaction_items (transactionId, productId, productName, price, quantity, cost, uomName, discountAmount, variantId) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            arrayOf<Any?>(
                createdTransactionId, product.id, productName,
                normItemPrice, item.quantity, normItemCost, uomName, lineDiscountTotal, resolvedVariantId
            )
        )
        if (product.id > 0 && product.trackInventory) {
            if (resolvedVariant != null && resolvedVariant.stockCount > 0) {
                val variantStockBefore = resolvedVariant.stockCount
                db.openHelper.writableDatabase.execSQL(
                    "UPDATE product_variants SET stockCount = stockCount - ? WHERE id = ? AND stockCount >= ?",
                    arrayOf<Any?>(item.quantity, resolvedVariant.id, item.quantity)
                )
                if (db.queryChanges() == 0) {
                    val currentVarStock = db.queryVariantStock(resolvedVariant.id)
                    throw IllegalStateException(
                        "Insufficient variant stock for ${product.name} (${resolvedVariant.variantName}): requires ${item.quantity}, only $currentVarStock available."
                    )
                }
                val variantStockAfter = db.queryVariantStock(resolvedVariant.id)
                db.inventoryMovementDao.insertMovementBlocking(
                    InventoryMovementEntity(
                        productId = product.id,
                        productName = productName,
                        timestamp = timestamp,
                        actorUsername = cashierUsername,
                        movementType = "VARIANT_SALE",
                        quantityDelta = -item.quantity.toDouble(),
                        stockBefore = variantStockBefore,
                        stockAfter = variantStockAfter,
                        reference = "TX-$createdTransactionId",
                        notes = "variantId=${resolvedVariant.id}"
                    )
                )
            } else {
                val effectiveQty = item.quantity * item.multiplier
                db.openHelper.writableDatabase.execSQL(
                    "UPDATE products SET stockCount = stockCount - ? WHERE id = ? AND stockCount >= ?",
                    arrayOf<Any?>(effectiveQty, product.id, effectiveQty)
                )
                if (db.queryChanges() == 0) {
                    val currentStock = db.queryStock(product.id)
                    throw IllegalStateException(
                        "Insufficient stock for ${product.name}: requires $effectiveQty base units, only $currentStock available."
                    )
                }
            }
        }
    }

    private data class ResolvedWalletNotes(
        val gcash: String?,
        val maya: String?,
        val smart: String?,
        val globe: String?
    )

    private fun resolveDigitalWalletNotes(
        cartItems: List<CartItemDetails>,
        gcashNotes: String?,
        mayaNotes: String?,
        smartLoadNotes: String?,
        globeLoadNotes: String?
    ): ResolvedWalletNotes {
        var resolvedGcash = gcashNotes
        var resolvedMaya = mayaNotes
        var resolvedSmart = smartLoadNotes
        var resolvedGlobe = globeLoadNotes

        if (resolvedGcash == null || resolvedMaya == null || resolvedSmart == null || resolvedGlobe == null) {
            for (ci in cartItems) {
                val pName = ci.product.name
                val feeMatch = """Fee:\s*([\d.]+)""".toRegex(RegexOption.IGNORE_CASE).find(pName)
                val feeAmt = feeMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                val amtMatch = """(?:Amt|Amount):\s*([\d.]+)""".toRegex(RegexOption.IGNORE_CASE).find(pName)
                val principalAmt = amtMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0

                if (pName.contains("Maya", ignoreCase = true)) {
                    if (resolvedMaya == null) {
                        val action = if (pName.contains("Cash Out", ignoreCase = true) || pName.contains("Cash-Out", ignoreCase = true)) "Cash-Out" else "Cash-In"
                        resolvedMaya = "Fee Profit: ₱${String.format(Locale.US, "%.2f", feeAmt)} | Maya $action ₱${String.format(Locale.US, "%.2f", principalAmt)}"
                    }
                } else if (pName.contains("GCash", ignoreCase = true)) {
                    if (resolvedGcash == null) {
                        val action = if (pName.contains("Cash Out", ignoreCase = true) || pName.contains("Cash-Out", ignoreCase = true)) "Cash-Out" else "Cash-In"
                        resolvedGcash = "Fee Profit: ₱${String.format(Locale.US, "%.2f", feeAmt)} | GCash $action ₱${String.format(Locale.US, "%.2f", principalAmt)}"
                    }
                }
                if (pName.contains("Load", ignoreCase = true)) {
                    val isSmartOrDito = pName.contains("Smart", ignoreCase = true) ||
                        pName.contains("TNT", ignoreCase = true) ||
                        pName.contains("DITO", ignoreCase = true)
                    val netProfit = feeAmt + (principalAmt * 0.02)
                    val profitStr = "Fee Profit: ₱${String.format(Locale.US, "%.2f", netProfit)} (Markup: ₱${String.format(Locale.US, "%.2f", feeAmt)} + 2% Rebate) | Load ₱${String.format(Locale.US, "%.2f", principalAmt)}"
                    if (isSmartOrDito && resolvedSmart == null) {
                        resolvedSmart = profitStr
                    } else if (!isSmartOrDito && resolvedGlobe == null) {
                        resolvedGlobe = profitStr
                    }
                }
            }
        }
        return ResolvedWalletNotes(resolvedGcash, resolvedMaya, resolvedSmart, resolvedGlobe)
    }

    private fun applyWalletDelta(
        delta: Double,
        column: String,
        walletType: String,
        cashierUsername: String,
        transactionId: Int,
        notes: String?
    ) {
        if (delta == 0.0) return
        db.openHelper.writableDatabase.execSQL(
            "UPDATE store_config SET $column = ROUND($column + ?, 2) WHERE id = 1",
            arrayOf<Any?>(delta)
        )
        db.logWalletConsumptionSync(walletType, delta, cashierUsername, transactionId, notes)
    }

    // --- Parked / Held Transactions ---
    val allParkedTransactions: Flow<List<ParkedTransaction>> = parkedTransactionDao.getAllParkedTransactions()
    val allParkedWithItems: Flow<List<ParkedTransactionWithItems>> = parkedTransactionDao.getAllParkedWithItems()

    suspend fun getParkedItems(parkedId: Int): List<ParkedTransactionItem> =
        parkedTransactionDao.getParkedItems(parkedId)

    suspend fun parkTransaction(note: String, items: List<Pair<Product, Int>>) {
        parkTransactionWithDetails(
            note = note,
            items = items.map { (product, qty) ->
                CartItemDetails(
                    product = product,
                    quantity = qty,
                    uomName = "Base Unit",
                    multiplier = 1,
                    selectedPrice = product.price,
                    discountPerUnit = 0.0
                )
            }
        )
    }

    suspend fun parkTransactionWithDetails(
        note: String,
        items: List<CartItemDetails>
    ) = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        db.withTransaction {
            db.openHelper.writableDatabase.execSQL(
                "INSERT INTO parked_transactions (timestamp, note) VALUES (?, ?)",
                arrayOf<Any?>(timestamp, note)
            )
            val parkedId = db.lastInsertRowId()
            for (item in items) {
                val product = item.product
                val normPrice = StorePointRepository.roundMoney(item.selectedPrice)
                val normDiscount = StorePointRepository.roundMoney(item.discountPerUnit.coerceAtLeast(0.0))
                db.openHelper.writableDatabase.execSQL(
                    "INSERT INTO parked_transaction_items (parkedTransactionId, productId, productName, price, quantity, uomName, uomMultiplier, discountAmount, variantId) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    arrayOf<Any?>(
                        parkedId, product.id, product.name, normPrice, item.quantity,
                        item.uomName, item.multiplier.coerceAtLeast(1), normDiscount, item.variantId
                    )
                )
            }
        }
    }

    suspend fun deleteParkedTransaction(parkedId: Int) = withContext(Dispatchers.IO) {
        db.withTransaction {
            parkedTransactionDao.deleteParkedItems(parkedId)
            parkedTransactionDao.deleteParked(parkedId)
        }
    }

    // --- Returns & Refunds ---
    val allReturns: Flow<List<ReturnTransaction>> = returnDao.getAllReturns()
    val allReturnsWithItems: Flow<List<ReturnTransactionWithItems>> = returnDao.getAllReturnsWithItems()

    suspend fun getAllReturnsSync(): List<ReturnTransaction> = returnDao.getAllReturnsSync()

    fun getReturnsForTransaction(transactionId: Int): Flow<List<ReturnTransaction>> =
        returnDao.getReturnsForTransaction(transactionId)

    fun getReturnItems(returnTxId: Int): Flow<List<ReturnItem>> =
        returnDao.getReturnItems(returnTxId)

    suspend fun getReturnItemsSync(returnTxId: Int): List<ReturnItem> =
        returnDao.getReturnItemsSync(returnTxId)

    suspend fun getReturnWithItems(id: Int): ReturnTransactionWithItems? =
        returnDao.getReturnWithItems(id)

    suspend fun insertReturnTransaction(returnTx: ReturnTransaction): Long =
        returnDao.insertReturnTransaction(returnTx)

    suspend fun insertReturnItem(item: ReturnItem) {
        returnDao.insertReturnItem(item)
    }

    suspend fun processReturnAtomic(
        returnTx: ReturnTransaction,
        items: List<ReturnItem>,
        cashRefund: Boolean,
        sessionId: Int?,
        newOriginalStatus: String
    ): ReturnTransaction = db.processReturnAtomicImpl(
        returnTx = returnTx,
        items = items,
        cashRefund = cashRefund,
        sessionId = sessionId,
        newOriginalStatus = newOriginalStatus
    )
}
