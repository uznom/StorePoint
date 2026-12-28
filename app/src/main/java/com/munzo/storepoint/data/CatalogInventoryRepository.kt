package com.munzo.storepoint.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Domain delegate handling catalog entities: categories, products, variants, and inventory movements.
 */
internal class CatalogInventoryRepository(private val db: AppDatabase) {

    private val categoryDao = db.categoryDao
    private val productDao = db.productDao
    private val productVariantDao = db.productVariantDao
    private val inventoryMovementDao = db.inventoryMovementDao
    private val drawerTransactionDao = db.drawerTransactionDao

    // --- Categories ---
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()

    suspend fun saveCategory(category: Category) {
        if (category.id > 0) {
            categoryDao.updateCategory(category)
        } else {
            categoryDao.insertCategory(category)
        }
    }

    suspend fun deleteCategory(id: Int, softDelete: Boolean = true) {
        if (softDelete) {
            categoryDao.archiveCategory(id)
        } else {
            categoryDao.deleteCategory(id)
        }
    }

    suspend fun unarchiveCategory(id: Int) {
        categoryDao.unarchiveCategory(id)
    }

    // --- Products ---
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val archivedProducts: Flow<List<Product>> = productDao.getArchivedProducts()

    suspend fun getAllProductsSync(): List<Product> = productDao.getAllProductsSync()

    fun getProductById(id: Int): Flow<Product?> = productDao.getProductById(id)

    suspend fun getProductByBarcode(barcode: String): Product? = productDao.getProductByBarcode(barcode)

    suspend fun saveProduct(product: Product) {
        // CRITICAL: Never use INSERT OR REPLACE on an existing product row.
        // With PRAGMA foreign_keys = ON, SQLite executes DELETE + INSERT for REPLACE,
        // which triggers ON DELETE CASCADE and wipes product_variants and bill_of_materials.
        if (product.id > 0) {
            productDao.updateProduct(product)
        } else {
            productDao.insertProduct(product)
        }
    }

    suspend fun deleteProduct(id: Int, softDelete: Boolean = true) {
        if (softDelete) {
            productDao.archiveProduct(id)
        } else {
            productDao.deleteProduct(id)
        }
    }

    suspend fun unarchiveProduct(id: Int) {
        productDao.unarchiveProduct(id)
    }

    suspend fun updateStock(productId: Int, newStock: Int) {
        productDao.updateStock(productId, newStock.coerceAtLeast(0))
    }

    suspend fun updateStockAndCost(productId: Int, newStock: Int, newCost: Double) {
        val safeCost = StorePointRepository.roundMoney(newCost.coerceAtLeast(0.0))
        productDao.updateStockAndCost(productId, newStock.coerceAtLeast(0), safeCost)
    }

    suspend fun updateQuickSellPinned(productId: Int, pinned: Boolean) {
        productDao.updateQuickSellPinned(productId, pinned)
    }

    val quickSellPinnedProducts: Flow<List<Product>> = productDao.getQuickSellPinnedProducts()

    fun getCatalogStockSummaryFlow(lowStockThreshold: Int): Flow<CatalogStockSummary> =
        productDao.getCatalogStockSummaryFlow(lowStockThreshold)

    suspend fun getCatalogStockSummarySync(lowStockThreshold: Int): CatalogStockSummary =
        withContext(Dispatchers.IO) {
            productDao.getCatalogStockSummarySync(lowStockThreshold)
        }

    suspend fun getProductsPageSync(
        categoryId: Int? = null,
        query: String = "",
        limit: Int = 60,
        offset: Int = 0
    ): List<Product> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val safeLimit = limit.coerceAtLeast(1)
        val safeOffset = offset.coerceAtLeast(0)
        val ftsQuery = buildFtsPrefixQuery(trimmed)
        if (ftsQuery != null) {
            val ftsHits = try {
                productDao.searchProductsFtsPageSync(
                    categoryId = categoryId,
                    ftsQuery = ftsQuery,
                    limit = safeLimit,
                    offset = safeOffset
                )
            } catch (_: Exception) {
                emptyList()
            }
            if (ftsHits.isNotEmpty()) return@withContext ftsHits
            // If offset > 0 and FTS found hits on earlier pages, don't mix pagination streams;
            // only fall back to substring LIKE when FTS has zero total matches (e.g. mid-token barcode suffix).
            if (safeOffset > 0) {
                val totalFts = try {
                    productDao.countProductsFtsSync(categoryId = categoryId, ftsQuery = ftsQuery)
                } catch (_: Exception) {
                    0
                }
                if (totalFts > 0) return@withContext emptyList()
            }
        }
        productDao.getProductsPageSync(
            categoryId = categoryId,
            query = trimmed,
            limit = safeLimit,
            offset = safeOffset
        )
    }

    suspend fun getProductsFilteredCountSync(
        categoryId: Int? = null,
        query: String = ""
    ): Int = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val ftsQuery = buildFtsPrefixQuery(trimmed)
        if (ftsQuery != null) {
            val ftsCount = try {
                productDao.countProductsFtsSync(
                    categoryId = categoryId,
                    ftsQuery = ftsQuery
                )
            } catch (_: Exception) {
                0
            }
            if (ftsCount > 0) return@withContext ftsCount
        }
        productDao.getProductsFilteredCountSync(
            categoryId = categoryId,
            query = trimmed
        )
    }

    companion object {
        private val FTS_SAFE_INPUT_REGEX = Regex("^[\\p{L}\\p{N}\\s_-]+$")
        private val FTS_TOKEN_REGEX = Regex("[\\p{L}\\p{N}]+")

        /**
         * Converts a clean alphanumeric search query (e.g. `"coca 330"`) into an FTS4 prefix
         * MATCH expression (`"coca* 330*"`). Returns null for empty queries or queries containing
         * special characters where `LIKE` substring semantics are preferred.
         */
        internal fun buildFtsPrefixQuery(rawQuery: String): String? {
            val trimmed = rawQuery.trim()
            if (trimmed.isEmpty() || !FTS_SAFE_INPUT_REGEX.matches(trimmed)) return null
            val tokens = FTS_TOKEN_REGEX.findAll(trimmed)
                .map { it.value }
                .filter { it.isNotEmpty() }
                .toList()
            if (tokens.isEmpty()) return null
            return tokens.joinToString(" ") { "$it*" }
        }
    }

    /**
     * Atomically applies a batch of physical stocktake / audit adjustments in a single
     * SQLite transaction and records inventory movement audit entries for changed products.
     */
    suspend fun batchUpdateStockAuditAtomic(
        adjustments: Map<Int, Int>,
        actorUsername: String = "system",
        reference: String = "STOCK_AUDIT"
    ): Int = withContext(Dispatchers.IO) {
        if (adjustments.isEmpty()) return@withContext 0
        var updatedCount = 0
        val now = System.currentTimeMillis()
        db.withTransaction {
            for ((productId, countedStock) in adjustments) {
                val clamped = countedStock.coerceAtLeast(0)
                val stockBefore = queryProductStock(productId)
                if (stockBefore != clamped) {
                    productDao.updateStock(productId, clamped)
                    val productName = queryProductName(productId)
                    inventoryMovementDao.insertMovementBlocking(
                        InventoryMovementEntity(
                            productId = productId,
                            productName = productName,
                            timestamp = now,
                            actorUsername = actorUsername,
                            movementType = "ADJUSTMENT",
                            quantityDelta = (clamped - stockBefore).toDouble(),
                            stockBefore = stockBefore,
                            stockAfter = clamped,
                            reference = reference,
                            notes = "Stocktake audit reconciliation"
                        )
                    )
                    updatedCount++
                }
            }
        }
        updatedCount
    }

    private fun queryProductName(productId: Int): String {
        val cursor = db.query("SELECT name AS n FROM products WHERE id = ?", arrayOf<Any?>(productId))
        return cursor.use { if (it.moveToNext()) it.getString(it.getColumnIndexOrThrow("n")) ?: "" else "" }
    }

    /**
     * Atomically applies a stock-in restock, optional unit-cost update, optional drawer payout,
     * and inventory movement log in one SQLite transaction using relative `stockCount + delta`
     * so concurrent checkouts cannot be overwritten by stale UI snapshots.
     */
    suspend fun restockProductAtomic(
        productId: Int,
        productName: String,
        baseUnitsAdded: Int,
        newUnitCost: Double?,
        actorUsername: String,
        reference: String,
        notes: String,
        drawerPayout: DrawerTransaction? = null
    ): Int = withContext(Dispatchers.IO) {
        require(baseUnitsAdded > 0) { "Restock quantity must be greater than zero." }
        if (newUnitCost != null) {
            require(!newUnitCost.isNaN() && !newUnitCost.isInfinite() && newUnitCost >= 0.0) {
                "Unit cost must be a valid non-negative number."
            }
        }
        var stockAfter = 0
        db.withTransaction {
            val stockBefore = queryProductStock(productId)
            if (drawerPayout != null) {
                drawerTransactionDao.insertDrawerTransaction(
                    drawerPayout.copy(amount = StorePointRepository.roundMoney(drawerPayout.amount))
                )
            }
            if (newUnitCost != null && newUnitCost > 0.0) {
                productDao.incrementStockAndUpdateCost(
                    productId,
                    baseUnitsAdded,
                    StorePointRepository.roundMoney(newUnitCost)
                )
            } else {
                productDao.incrementStock(productId, baseUnitsAdded)
            }
            stockAfter = queryProductStock(productId)
            inventoryMovementDao.insertMovementBlocking(
                InventoryMovementEntity(
                    productId = productId,
                    productName = productName,
                    timestamp = System.currentTimeMillis(),
                    actorUsername = actorUsername,
                    movementType = "RESTOCK",
                    quantityDelta = baseUnitsAdded.toDouble(),
                    stockBefore = stockBefore,
                    stockAfter = stockAfter,
                    reference = reference,
                    notes = notes
                )
            )
        }
        stockAfter
    }

    private fun queryProductStock(productId: Int): Int {
        val cursor = db.query("SELECT stockCount AS s FROM products WHERE id = ?", arrayOf<Any?>(productId))
        return cursor.use { if (it.moveToNext()) it.getInt(it.getColumnIndexOrThrow("s")) else 0 }
    }

    // --- Product Variants & Multi-UOM ---
    fun getVariantsForProduct(productId: Int): Flow<List<ProductVariant>> =
        productVariantDao.getVariantsForProduct(productId)

    suspend fun getVariantsForProductSync(productId: Int): List<ProductVariant> =
        productVariantDao.getVariantsForProductSync(productId)

    val allProductVariants: Flow<List<ProductVariant>> = productVariantDao.getAllVariants()

    suspend fun getAllVariantsSync(): List<ProductVariant> = productVariantDao.getAllVariantsSync()

    suspend fun getVariantByIdSync(id: Int): ProductVariant? = productVariantDao.getVariantByIdSync(id)

    suspend fun getVariantByBarcode(barcode: String): ProductVariant? =
        productVariantDao.getVariantByBarcode(barcode)

    suspend fun saveProductVariant(variant: ProductVariant): Long =
        if (variant.id > 0) {
            productVariantDao.updateVariant(variant)
            variant.id.toLong()
        } else {
            productVariantDao.insertVariant(variant)
        }

    suspend fun updateVariantStock(id: Int, newStock: Int) {
        productVariantDao.updateVariantStock(id, newStock.coerceAtLeast(0))
    }

    suspend fun deleteProductVariant(id: Int) {
        productVariantDao.deleteVariant(id)
    }

    suspend fun deleteVariantsForProduct(productId: Int) {
        productVariantDao.deleteVariantsForProduct(productId)
    }

    // --- Inventory Movements ---
    val allInventoryMovements: Flow<List<InventoryMovementEntity>> = inventoryMovementDao.getAllMovements()

    suspend fun logInventoryMovement(movement: InventoryMovementEntity): Long = withContext(Dispatchers.IO) {
        inventoryMovementDao.insertMovement(movement)
    }

    suspend fun getInventoryMovementsForProduct(productId: Int): List<InventoryMovementEntity> =
        withContext(Dispatchers.IO) {
            inventoryMovementDao.getMovementsForProductSync(productId)
        }

    // --- Relational Catalog Queries ---
    val allCategoriesWithProducts: Flow<List<CategoryWithProducts>> = categoryDao.getCategoriesWithProducts()
    val allProductsWithVariants: Flow<List<ProductWithVariants>> = productDao.getAllProductsWithVariants()
    fun getProductWithVariants(id: Int): Flow<ProductWithVariants?> = productDao.getProductWithVariants(id)
}
