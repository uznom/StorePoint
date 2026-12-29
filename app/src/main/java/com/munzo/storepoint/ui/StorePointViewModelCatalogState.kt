package com.munzo.storepoint.ui

import com.munzo.storepoint.data.CatalogStockSummary
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ProductVariant
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.domain.CatalogIndexSnapshot
import com.munzo.storepoint.domain.CatalogIndexingEngine
import com.munzo.storepoint.util.BarcodeConflictHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Shared reactive Room-flow helper preventing uncaught query failures from crashing UI collectors.
 */
internal fun <T> Flow<T>.safeRoomStateIn(
    scope: CoroutineScope,
    started: SharingStarted,
    initialValue: T
): StateFlow<T> = this
    .catch { e ->
        if (e is CancellationException) throw e
    }
    .stateIn(scope, started, initialValue)

/**
 * Lazy, off-thread catalog index and lookup [StateFlow] bundle extracted from [StorePointViewModel]
 * so 10,000-SKU indexing performs zero main-thread allocations and subscribes only when used.
 */
internal class CatalogReactiveState(
    private val repository: StorePointRepository,
    private val lowStockThreshold: StateFlow<Int>,
    private val scope: CoroutineScope
) {
    /** O(1) normalized barcode lookup map across base and multi-UOM barcodes. */
    val productBarcodeIndex: StateFlow<Map<String, Product>> by lazy {
        repository.allProducts
            .map { products -> BarcodeConflictHelper.buildProductBarcodeMap(products) }
            .flowOn(Dispatchers.Default)
            .safeRoomStateIn(scope, SharingStarted.Eagerly, emptyMap())
    }

    /** O(1) normalized barcode lookup map across dynamic [ProductVariant] barcodes. */
    val variantBarcodeIndex: StateFlow<Map<String, ProductVariant>> by lazy {
        repository.allProductVariants
            .map { variants ->
                buildMap(variants.size) {
                    for (variant in variants) {
                        val norm = variant.barcode.trim().lowercase()
                        if (norm.isNotEmpty() && !containsKey(norm)) {
                            put(norm, variant)
                        }
                    }
                }
            }
            .flowOn(Dispatchers.Default)
            .safeRoomStateIn(scope, SharingStarted.Eagerly, emptyMap())
    }

    /** Pre-computed [CatalogIndexSnapshot] for zero-allocation catalog scrolling. */
    val catalogIndexSnapshot: StateFlow<CatalogIndexSnapshot> by lazy {
        combine(
            repository.allProducts,
            repository.allCategories,
            repository.allProductVariants
        ) { products, categories, variants ->
            CatalogIndexingEngine.buildSnapshot(products, categories, variants)
        }
            .flowOn(Dispatchers.Default)
            .safeRoomStateIn(scope, SharingStarted.Eagerly, CatalogIndexSnapshot())
    }

    val productById: StateFlow<Map<Int, Product>> by lazy {
        catalogIndexSnapshot
            .map { it.productById }
            .safeRoomStateIn(scope, SharingStarted.Eagerly, emptyMap())
    }

    val variantsByProductId: StateFlow<Map<Int, List<ProductVariant>>> by lazy {
        catalogIndexSnapshot
            .map { it.variantsByProductId }
            .safeRoomStateIn(scope, SharingStarted.Eagerly, emptyMap())
    }

    /** Off-thread SQLite aggregate stock summary reactive to [lowStockThreshold] changes. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val catalogStockSummary: StateFlow<CatalogStockSummary> by lazy {
        lowStockThreshold
            .flatMapLatest { threshold ->
                repository.getCatalogStockSummaryFlow(threshold)
            }
            .flowOn(Dispatchers.IO)
            .safeRoomStateIn(scope, SharingStarted.WhileSubscribed(5000), CatalogStockSummary())
    }

    /** Lightweight single-row latest transaction stream for Print Queue & Reprint surfaces. */
    val latestTransaction: StateFlow<Transaction?> by lazy {
        repository.latestTransaction
            .safeRoomStateIn(scope, SharingStarted.WhileSubscribed(5000), null)
    }
}
