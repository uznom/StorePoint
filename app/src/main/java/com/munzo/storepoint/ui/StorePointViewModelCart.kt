package com.munzo.storepoint.ui

import androidx.lifecycle.viewModelScope
import com.munzo.storepoint.data.*
import com.munzo.storepoint.util.BarcodeConflictHelper
import com.munzo.storepoint.util.DatabaseBackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/** Effective base units for a cart line, accounting for the selected UOM multiplier (H2). */
internal fun StorePointViewModel.cartEffectiveUnits(productId: Int, quantity: Int): Int {
    val multiplier = _selectedCartUoms.value[productId]?.multiplier ?: 1
    return quantity * multiplier
}

/**
 * Validates stock availability for [product] with optional [uom] at [targetQty].
 * When [uom] tracks its own variant stock (`variantStock > 0`), checks against variant stock;
 * otherwise validates against the shared base `product.stockCount` pool.
 * Returns null if valid, or a user-facing error message if insufficient stock.
 */
internal fun cartStockLimitError(
    product: Product,
    uom: UomOption?,
    targetQty: Int
): String? {
    if (!product.trackInventory) return null
    val variantStock = uom?.variantStock
    if (variantStock != null && variantStock > 0) {
        if (targetQty > variantStock) {
            return "Cannot add $targetQty x ${uom.name}: only $variantStock left in variant stock."
        }
        return null
    }
    val safeMult = uom?.multiplier?.coerceAtLeast(1) ?: 1
    val requiredUnits = targetQty * safeMult
    if (product.stockCount <= 0) {
        return "${product.name} is out of stock!"
    }
    if (requiredUnits > product.stockCount) {
        val label = uom?.name ?: "this unit"
        return "Cannot add $targetQty x $label: requires $requiredUnits base units but only ${product.stockCount} in stock."
    }
    return null
}

internal fun StorePointViewModel.cartSelectUomImpl(productId: Int, uom: UomOption) {
    val safeMult = uom.multiplier.coerceAtLeast(1)
    val normalizedUom = uom.copy(multiplier = safeMult)
    val existing = _cartMap.value[productId]
    if (existing != null) {
        val (product, qty) = existing
        val err = cartStockLimitError(product, normalizedUom, qty)
        if (err != null) {
            emitUiMessage(err, UiMessageSeverity.WARNING)
            return
        }
    }
    val currentMap = _selectedCartUoms.value.toMutableMap()
    currentMap[productId] = normalizedUom
    _selectedCartUoms.value = currentMap
}

internal fun StorePointViewModel.cartAddToCartImpl(product: Product, quantity: Int = 1) {
    val safeQty = quantity.coerceAtLeast(1)
    val selectedUom = _selectedCartUoms.value[product.id]
    val currentMap = _cartMap.value.toMutableMap()
    val existing = currentMap[product.id]
    val targetQty = (existing?.second ?: 0) + safeQty

    val err = cartStockLimitError(product, selectedUom, targetQty)
    if (err != null) {
        emitUiMessage(err, UiMessageSeverity.WARNING)
        return
    }

    currentMap[product.id] = Pair(product, targetQty)
    _cartMap.value = currentMap
}

internal fun StorePointViewModel.cartUpdateQuantityImpl(product: Product, quantity: Int) {
    if (quantity <= 0) {
        cartRemoveFromCartImpl(product)
        return
    }
    val selectedUom = _selectedCartUoms.value[product.id]
    val err = cartStockLimitError(product, selectedUom, quantity)
    if (err != null) {
        emitUiMessage(err, UiMessageSeverity.WARNING)
        return
    }

    val currentMap = _cartMap.value.toMutableMap()
    if (currentMap.containsKey(product.id)) {
        currentMap[product.id] = Pair(product, quantity)
        _cartMap.value = currentMap
    }
}

internal fun StorePointViewModel.cartRemoveFromCartImpl(product: Product) {
    val currentMap = _cartMap.value.toMutableMap()
    currentMap.remove(product.id)
    _cartMap.value = currentMap
    val uoms = _selectedCartUoms.value.toMutableMap()
    uoms.remove(product.id)
    _selectedCartUoms.value = uoms
    val discounts = _cartItemDiscounts.value.toMutableMap()
    discounts.remove(product.id)
    _cartItemDiscounts.value = discounts
}

internal fun StorePointViewModel.cartClearCartImpl() {
    _cartMap.value = emptyMap()
    _selectedCartUoms.value = emptyMap()
    _cartItemDiscounts.value = emptyMap()
    // An explicit clear discards the draft too, otherwise the autosave collector would
    // immediately re-persist the now-empty map as a "restorable" (but empty) basket.
    cartDraftCoordinator.clearDraft()
    restoredCartLineCount = 0
}

internal fun StorePointViewModel.cartHandleBarcodeScanImpl(
    barcode: String,
    quantity: Int = 1,
    applyCooldown: Boolean = false
) {
    val trimmedBarcode = barcode.trim()
    if (trimmedBarcode.isEmpty()) return
    if (applyCooldown && !posScanCooldownGuard.shouldProcess(trimmedBarcode)) return

    launchSafe {
        var product: Product? = null
        var matchedUom: UomOption? = null
        val normalized = trimmedBarcode.lowercase()

        // 1. O(1) reactive variant barcode lookup (covers per-variant pack/flavor SKUs)
        val snapshot = catalogIndexSnapshot.value
        val indexedVariant = snapshot.variantBarcodeIndex[normalized]
        if (indexedVariant != null) {
            product = snapshot.productById[indexedVariant.productId]
                ?: allProducts.value.find { it.id == indexedVariant.productId }
                ?: repository.getProductById(indexedVariant.productId).firstOrNull()
            if (product != null) {
                matchedUom = UomOption(
                    name = indexedVariant.variantName,
                    multiplier = indexedVariant.multiplier.coerceAtLeast(1),
                    price = indexedVariant.price,
                    variantId = indexedVariant.id,
                    variantCost = indexedVariant.cost.takeIf { it > 0.0 },
                    variantStock = indexedVariant.stockCount.takeIf { it > 0 }
                )
            }
        }

        // 2. O(1) reactive base & multi-UOM barcode lookup (zero linear scan)
        if (product == null) {
            val indexedEntry = snapshot.productBarcodeEntries[normalized]
                ?: BarcodeConflictHelper.findEntryByAnyBarcode(trimmedBarcode, allProducts.value)
            if (indexedEntry != null) {
                product = indexedEntry.product
                matchedUom = indexedEntry.matchedUom
            }
        }

        // 3. Direct indexed Room fallback for variants (in case variant flow hasn't emitted yet)
        if (product == null) {
            val variant = repository.getVariantByBarcode(trimmedBarcode)
            if (variant != null) {
                product = snapshot.productById[variant.productId]
                    ?: allProducts.value.find { it.id == variant.productId }
                    ?: repository.getProductById(variant.productId).firstOrNull()
                if (product != null) {
                    matchedUom = UomOption(
                        name = variant.variantName,
                        multiplier = variant.multiplier.coerceAtLeast(1),
                        price = variant.price,
                        variantId = variant.id,
                        variantCost = variant.cost.takeIf { it > 0.0 },
                        variantStock = variant.stockCount.takeIf { it > 0 }
                    )
                }
            }
        }

        // 4. Direct indexed Room fallback for base products
        if (product == null) {
            product = repository.getProductByBarcode(trimmedBarcode)
        }

        // 5. Name substring fallback for manual SKU typing
        if (product == null) {
            product = allProducts.value.find { prod ->
                prod.name.contains(trimmedBarcode, ignoreCase = true)
            }
        }

        if (product != null) {
            val safeQty = quantity.coerceAtLeast(1)
            val prevQty = _cartMap.value[product.id]?.second ?: 0
            if (matchedUom != null) {
                val safeUom = matchedUom.copy(multiplier = matchedUom.multiplier.coerceAtLeast(1))
                val err = cartStockLimitError(product, safeUom, prevQty + safeQty)
                if (err != null) {
                    emitUiMessage(err, UiMessageSeverity.WARNING)
                    return@launchSafe
                }
                val uomMap = _selectedCartUoms.value.toMutableMap()
                uomMap[product.id] = safeUom
                _selectedCartUoms.value = uomMap
            }
            cartAddToCartImpl(product, safeQty)
            val newQty = _cartMap.value[product.id]?.second ?: 0
            if (newQty > prevQty) {
                playBeep()
                val tagStr = if (matchedUom != null) " (${matchedUom.name})" else ""
                emitUiMessage("Added: $safeQty x ${product.name}$tagStr", UiMessageSeverity.SUCCESS)
            }
        } else {
            emitUiMessage("No product matches scan query '$barcode'.", UiMessageSeverity.WARNING, longDuration = true)
        }
    }
}

internal fun StorePointViewModel.cartParkActiveTransactionImpl(note: String) {
    if (_cartMap.value.isEmpty()) {
        emitUiMessage("Cannot park an empty cart.", UiMessageSeverity.WARNING)
        return
    }
    launchSafe {
        val uomsSnapshot = _selectedCartUoms.value
        val discountsSnapshot = _cartItemDiscounts.value
        val detailedItems = _cartMap.value.values.map { (product, qty) ->
            val uom = uomsSnapshot[product.id] ?: UomOption("Base Unit", 1, product.price)
            val discount = discountsSnapshot[product.id] ?: 0.0
            CartItemDetails(
                product = product,
                quantity = qty,
                uomName = uom.name,
                multiplier = uom.multiplier,
                selectedPrice = uom.price,
                discountPerUnit = discount,
                variantId = uom.variantId,
                variantCost = uom.variantCost
            )
        }
        repository.parkTransactionWithDetails(note, detailedItems)
        cartClearCartImpl()
        emitUiMessage("Transaction successfully parked ($note)", UiMessageSeverity.SUCCESS)
    }
}

internal fun StorePointViewModel.cartResumeParkedTransactionImpl(parkedId: Int, onComplete: () -> Unit = {}) {
    launchSafe {
        val items = repository.getParkedItems(parkedId)
        val liveVariantsById = repository.getAllVariantsSync().associateBy { it.id }
        val resumedCartItems = mutableListOf<Pair<Product, Int>>()
        val restoredUoms = mutableMapOf<Int, UomOption>()
        val restoredDiscounts = mutableMapOf<Int, Double>()

        for (item in items) {
            val dbProd = allProducts.value.find { it.id == item.productId }
            val resolvedProduct = dbProd ?: Product(
                id = item.productId,
                name = item.productName,
                categoryId = 0,
                price = item.price,
                stockCount = item.quantity,
                barcode = ""
            )
            resumedCartItems.add(Pair(resolvedProduct, item.quantity))
            val liveVariant = item.variantId?.let { liveVariantsById[it] }
            if (liveVariant != null) {
                restoredUoms[resolvedProduct.id] = UomOption(
                    name = liveVariant.variantName,
                    multiplier = liveVariant.multiplier.coerceAtLeast(1),
                    price = item.price,
                    variantId = liveVariant.id,
                    variantCost = liveVariant.cost.takeIf { it > 0.0 },
                    variantStock = liveVariant.stockCount.takeIf { it > 0 }
                )
            } else if (item.uomMultiplier > 1 || !item.uomName.equals("Base Unit", ignoreCase = true) || item.variantId != null) {
                restoredUoms[resolvedProduct.id] = UomOption(
                    name = item.uomName,
                    multiplier = item.uomMultiplier.coerceAtLeast(1),
                    price = item.price,
                    variantId = item.variantId
                )
            }
            if (item.discountAmount > 0.0) {
                restoredDiscounts[resolvedProduct.id] = item.discountAmount
            }
        }

        _cartMap.value = resumedCartItems.associateBy { it.first.id }.toMutableMap()
        _selectedCartUoms.value = restoredUoms
        _cartItemDiscounts.value = restoredDiscounts
        repository.deleteParkedTransaction(parkedId)
        onComplete()
        emitUiMessage("Parked transaction resumed successfully.", UiMessageSeverity.SUCCESS)
    }
}

internal fun StorePointViewModel.cartDeleteParkedTransactionImpl(parkedId: Int) {
    launchSafe {
        repository.deleteParkedTransaction(parkedId)
        emitUiMessage("Parked transaction cleared.", UiMessageSeverity.INFO)
    }
}

internal fun StorePointViewModel.cartExecuteCheckoutImpl(
    paymentMethod: String,
    cashPaid: Double,
    subtotal: Double,
    taxAmount: Double,
    totalAmount: Double,
    checkoutItems: List<Pair<Product, Int>>? = null,
    customerName: String = "",
    customerId: Int? = null,
    nonCashPaid: Double = 0.0,
    discountType: String = "NONE",
    discountAmount: Double = 0.0,
    vatExemptSales: Double = 0.0,
    seniorPwdName: String = "",
    seniorPwdId: String = "",
    onError: (String) -> Unit = {},
    onSuccess: (Transaction) -> Unit
) {
    val itemsToProcess = checkoutItems ?: _cartMap.value.values.toList()
    if (itemsToProcess.isEmpty()) {
        val errorMsg = "Shopping cart is empty."
        emitUiMessage(errorMsg, UiMessageSeverity.WARNING)
        onError(errorMsg)
        return
    }

    launchSafe {
        val cashier = activeUser.value?.username ?: "system_user"

        val mappedItemsForCheckout = itemsToProcess.map { item ->
            val prod = item.first
            val qty = item.second
            val uom = _selectedCartUoms.value[prod.id] ?: UomOption("Base Unit", 1, prod.price)
            val discount = _cartItemDiscounts.value[prod.id] ?: 0.0
            CartItemDetails(
                product = prod,
                quantity = qty,
                uomName = uom.name,
                multiplier = uom.multiplier,
                selectedPrice = uom.price,
                discountPerUnit = discount,
                variantId = uom.variantId,
                variantCost = uom.variantCost
            )
        }

        var gcashDelta = 0.0
        var mayaDelta = 0.0
        var smartLoadDelta = 0.0
        var globeLoadDelta = 0.0

        for (item in mappedItemsForCheckout) {
            val prod = item.product
            val qty = item.quantity

            val isCashIn = prod.name.contains("Cash In", ignoreCase = true) || prod.name.contains("Cash-In", ignoreCase = true)
            val isCashOut = prod.name.contains("Cash Out", ignoreCase = true) || prod.name.contains("Cash-Out", ignoreCase = true)
            val isLoad = prod.name.contains("Load", ignoreCase = true)
            val isMayaService = prod.name.contains("Maya", ignoreCase = true)

            val amtMatch = """(?:Amt|Amount):\s*([\d.]+)""".toRegex(RegexOption.IGNORE_CASE).find(prod.name)
            val amt = amtMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0

            val feeMatch = """Fee:\s*([\d.]+)""".toRegex(RegexOption.IGNORE_CASE).find(prod.name)
            val parsedFee = feeMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 2.0

            val bankFeeMatch = """BankFee:\s*([\d.]+)""".toRegex(RegexOption.IGNORE_CASE).find(prod.name)
            val bankFee = bankFeeMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0

            if (isLoad) {
                // Retailer load wallet cost has 2% rebate: e.g. load 20 costs retailer 19.60
                val loadAmt = if (amt > 0.0) amt else (item.selectedPrice - parsedFee).coerceAtLeast(0.0)
                val retailerWalletCost = StorePointRepository.roundMoney(loadAmt * 0.98)
                val isSmart = prod.name.contains("Smart", ignoreCase = true) || prod.name.contains("TNT", ignoreCase = true) || prod.name.contains("DITO", ignoreCase = true)
                if (isSmart) {
                    smartLoadDelta -= retailerWalletCost * qty
                } else {
                    // Globe / TM
                    globeLoadDelta -= retailerWalletCost * qty
                }
            } else if (isCashIn && amt > 0.0) {
                if (isMayaService) {
                    mayaDelta -= (amt + bankFee) * qty
                } else {
                    gcashDelta -= (amt + bankFee) * qty
                }
            } else if (isCashOut && amt > 0.0) {
                if (isMayaService) {
                    mayaDelta += amt * qty
                } else {
                    gcashDelta += amt * qty
                }
            } else if (prod.name.contains("Maya Cash-In", ignoreCase = true)) {
                mayaDelta -= item.selectedPrice * qty
            } else if (prod.name.contains("Maya Cash-Out", ignoreCase = true)) {
                mayaDelta += item.selectedPrice * qty
            } else if (prod.name.contains("GCash Cash-In", ignoreCase = true)) {
                gcashDelta -= item.selectedPrice * qty
            } else if (prod.name.contains("GCash Cash-Out", ignoreCase = true)) {
                gcashDelta += item.selectedPrice * qty
            }
        }
        val normGcashDelta = StorePointRepository.roundMoney(gcashDelta)
        val normMayaDelta = StorePointRepository.roundMoney(mayaDelta)
        val normSmartLoadDelta = StorePointRepository.roundMoney(smartLoadDelta)
        val normGlobeLoadDelta = StorePointRepository.roundMoney(globeLoadDelta)

        try {
            val tx = repository.checkout(
                cashierUsername = cashier,
                cartItems = mappedItemsForCheckout,
                paymentMethod = paymentMethod,
                cashPaid = cashPaid,
                subtotal = subtotal,
                taxAmount = taxAmount,
                totalAmount = totalAmount,
                gcashDelta = normGcashDelta,
                smartLoadDelta = normSmartLoadDelta,
                globeLoadDelta = normGlobeLoadDelta,
                customerName = customerName.trim(),
                customerId = customerId,
                mayaDelta = normMayaDelta,
                nonCashPaid = nonCashPaid,
                discountType = discountType,
                discountAmount = discountAmount,
                vatExemptSales = vatExemptSales,
                seniorPwdName = seniorPwdName,
                seniorPwdId = seniorPwdId
            )

            if (checkoutItems != null) {
                val checkedOutIds = checkoutItems.map { it.first.id }.toSet()
                _cartMap.value = _cartMap.value.filterKeys { it !in checkedOutIds }.toMutableMap()
                _selectedCartUoms.value = _selectedCartUoms.value.filterKeys { it !in checkedOutIds }
                _cartItemDiscounts.value = _cartItemDiscounts.value.filterKeys { it !in checkedOutIds }
            } else {
                cartClearCartImpl()
            }
            onSuccess(tx)

            // Silently persist auto-backup snapshot to public internal storage for disaster recovery
            launchSafe(Dispatchers.IO) {
                try {
                    DatabaseBackupManager.savePersistentSnapshot(context, db, tx.id)
                } catch (e: Throwable) {
                    android.util.Log.e("StorePointCheckout", "Silent transaction auto-backup failed: ${e.message}", e)
                }
            }
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Checkout failed."
            emitUiMessage(msg, UiMessageSeverity.ERROR, longDuration = true)
            onError(msg)
        }
    }
}
