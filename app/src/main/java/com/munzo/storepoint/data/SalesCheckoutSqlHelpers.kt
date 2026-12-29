package com.munzo.storepoint.data

/**
 * Internal transactional SQLite query and wallet-ledger helpers shared by
 * [SalesCheckoutRepository] and [SalesReturnsProcessor].
 */
internal data class CheckoutVariantInfo(
    val id: Int,
    val variantName: String,
    val stockCount: Int,
    val cost: Double
)

internal fun AppDatabase.queryStock(productId: Int): Int {
    val cursor = query("SELECT stockCount AS s FROM products WHERE id = ?", arrayOf<Any?>(productId))
    return cursor.use {
        if (it.moveToNext()) it.getInt(it.getColumnIndexOrThrow("s")) else 0
    }
}

internal fun AppDatabase.queryVariantStock(variantId: Int): Int {
    val cursor = query("SELECT stockCount AS s FROM product_variants WHERE id = ?", arrayOf<Any?>(variantId))
    return cursor.use {
        if (it.moveToNext()) it.getInt(it.getColumnIndexOrThrow("s")) else 0
    }
}

internal fun AppDatabase.resolveVariantForCheckout(
    productId: Int,
    variantId: Int?,
    uomName: String
): CheckoutVariantInfo? {
    if (variantId != null && variantId > 0) {
        val c = query(
            "SELECT id, variantName, stockCount, cost FROM product_variants WHERE id = ? LIMIT 1",
            arrayOf<Any?>(variantId)
        )
        c.use {
            if (it.moveToNext()) {
                return CheckoutVariantInfo(
                    id = it.getInt(0),
                    variantName = it.getString(1),
                    stockCount = it.getInt(2),
                    cost = it.getDouble(3)
                )
            }
        }
    }
    if (productId > 0 && uomName.isNotBlank() &&
        !uomName.equals("Base Unit", ignoreCase = true) &&
        !uomName.equals("pc", ignoreCase = true) &&
        !uomName.equals("Piece", ignoreCase = true)
    ) {
        val c = query(
            "SELECT id, variantName, stockCount, cost FROM product_variants WHERE productId = ? AND variantName = ? LIMIT 1",
            arrayOf<Any?>(productId, uomName)
        )
        c.use {
            if (it.moveToNext()) {
                return CheckoutVariantInfo(
                    id = it.getInt(0),
                    variantName = it.getString(1),
                    stockCount = it.getInt(2),
                    cost = it.getDouble(3)
                )
            }
        }
    }
    return null
}

internal fun AppDatabase.wasVariantStockDeductedInTx(originalTxId: Int, variantId: Int): Boolean {
    val cursor = query(
        "SELECT 1 FROM inventory_movements WHERE movementType = 'VARIANT_SALE' AND reference = ? AND notes = ? LIMIT 1",
        arrayOf<Any?>("TX-$originalTxId", "variantId=$variantId")
    )
    return cursor.use { it.moveToFirst() }
}

internal fun AppDatabase.queryWalletBalanceColumn(column: String): Double {
    val cursor = query("SELECT $column AS bal FROM store_config WHERE id = 1", null)
    return cursor.use {
        if (it.moveToNext()) it.getDouble(it.getColumnIndexOrThrow("bal")) else 0.0
    }
}

internal fun AppDatabase.queryGcashBalance(): Double = queryWalletBalanceColumn("gcashBalance")
internal fun AppDatabase.queryMayaBalance(): Double = queryWalletBalanceColumn("mayaBalance")
internal fun AppDatabase.querySmartLoadBalance(): Double = queryWalletBalanceColumn("smartLoadBalance")
internal fun AppDatabase.queryGlobeLoadBalance(): Double = queryWalletBalanceColumn("globeLoadBalance")

internal fun AppDatabase.lastInsertRowId(): Int =
    openHelper.writableDatabase.compileStatement("SELECT last_insert_rowid()").simpleQueryForLong().toInt()

internal fun AppDatabase.queryChanges(): Int =
    openHelper.writableDatabase.compileStatement("SELECT changes()").simpleQueryForLong().toInt()

internal fun AppDatabase.queryPriorReturnedQtyByProduct(originalTxId: Int): Map<Int, Int> {
    val result = mutableMapOf<Int, Int>()
    val cursor = query(
        """
        SELECT ri.productId AS pid, COALESCE(SUM(ri.quantity), 0) AS qty
        FROM return_items ri
        INNER JOIN return_transactions rt ON rt.id = ri.returnTransactionId
        WHERE rt.originalTransactionId = ?
        GROUP BY ri.productId
        """.trimIndent(),
        arrayOf<Any?>(originalTxId)
    )
    cursor.use {
        while (it.moveToNext()) {
            result[it.getInt(it.getColumnIndexOrThrow("pid"))] = it.getInt(it.getColumnIndexOrThrow("qty"))
        }
    }
    return result
}

internal fun AppDatabase.queryPriorRefundedTotal(originalTxId: Int): Double {
    val cursor = query(
        "SELECT COALESCE(SUM(totalRefundAmount), 0.0) AS total FROM return_transactions WHERE originalTransactionId = ?",
        arrayOf<Any?>(originalTxId)
    )
    return cursor.use {
        if (it.moveToNext()) StorePointRepository.roundMoney(it.getDouble(it.getColumnIndexOrThrow("total"))) else 0.0
    }
}

internal fun AppDatabase.querySukiCustomerIdForTransaction(originalTxId: Int): Int? {
    val cursor = query(
        "SELECT customerId FROM customer_credit_ledger WHERE transactionId = ? AND type = 'CHARGE' LIMIT 1",
        arrayOf<Any?>(originalTxId)
    )
    return cursor.use {
        if (it.moveToNext()) it.getInt(0) else null
    }
}

internal fun AppDatabase.resolveUomMultiplier(productId: Int, uomName: String): Int {
    if (uomName.equals("pc", ignoreCase = true) ||
        uomName.equals("Piece", ignoreCase = true) ||
        uomName.equals("Stick", ignoreCase = true) ||
        uomName.equals("Base Unit", ignoreCase = true)
    ) {
        return 1
    }

    val cursor = query(
        """SELECT hasStick10s, hasStick20s, hasReam, hasMasterCase,
                  hasCustomUom, customUomName, customUomMultiplier
           FROM products WHERE id = ?""",
        arrayOf<Any?>(productId)
    )
    cursor.use {
        if (it.moveToNext()) {
            if (it.getInt(it.getColumnIndexOrThrow("hasStick10s")) == 1 &&
                uomName.equals("10s Pack", ignoreCase = true)
            ) return 10
            if (it.getInt(it.getColumnIndexOrThrow("hasStick20s")) == 1 &&
                uomName.equals("20s Pack", ignoreCase = true)
            ) return 20
            if (it.getInt(it.getColumnIndexOrThrow("hasReam")) == 1 &&
                uomName.equals("Ream", ignoreCase = true)
            ) return 200
            if (it.getInt(it.getColumnIndexOrThrow("hasMasterCase")) == 1 &&
                uomName.equals("Master Case", ignoreCase = true)
            ) return 10000
            if (it.getInt(it.getColumnIndexOrThrow("hasCustomUom")) == 1) {
                val customName = it.getString(it.getColumnIndexOrThrow("customUomName"))
                if (uomName.equals(customName, ignoreCase = true)) {
                    return it.getInt(it.getColumnIndexOrThrow("customUomMultiplier"))
                }
            }
        }
    }

    val variantCursor = query(
        "SELECT multiplier FROM product_variants WHERE productId = ? AND variantName = ? LIMIT 1",
        arrayOf<Any?>(productId, uomName)
    )
    variantCursor.use {
        if (it.moveToNext()) {
            return it.getInt(it.getColumnIndexOrThrow("multiplier"))
        }
    }

    return 1
}

internal fun AppDatabase.logWalletConsumptionSync(
    walletType: String,
    delta: Double,
    cashierUsername: String,
    transactionId: Int,
    customNotes: String? = null,
    customType: String? = null,
    customReference: String? = null
) {
    val balanceColumn = when (walletType) {
        StorePointRepository.WalletType.GCASH -> "gcashBalance"
        StorePointRepository.WalletType.MAYA -> "mayaBalance"
        StorePointRepository.WalletType.SMART -> "smartLoadBalance"
        StorePointRepository.WalletType.GLOBE -> "globeLoadBalance"
        else -> return
    }
    val balanceAfter = openHelper.readableDatabase.query(
        "SELECT $balanceColumn FROM store_config WHERE id = 1"
    ).use { cursor ->
        if (cursor.moveToFirst()) cursor.getDouble(0) else 0.0
    }
    val resolvedType = customType ?: if (delta > 0) {
        StorePointRepository.WalletEntryType.INFLOW
    } else {
        StorePointRepository.WalletEntryType.CONSUMED
    }
    val resolvedNotes = customNotes ?: if (delta > 0) {
        "Digital float cash-in inflow"
    } else {
        "Customer load sale"
    }
    walletLedgerDao.insertWalletEntryBlocking(
        WalletLedgerEntry(
            walletType = walletType,
            timestamp = System.currentTimeMillis(),
            actorUsername = cashierUsername,
            type = resolvedType,
            delta = StorePointRepository.roundMoney(delta),
            balanceAfter = StorePointRepository.roundMoney(balanceAfter),
            reference = customReference ?: "TX-$transactionId",
            notes = resolvedNotes
        )
    )
}
