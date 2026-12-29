package com.munzo.storepoint.domain

import androidx.compose.runtime.Immutable
import com.munzo.storepoint.data.CatalogStockSummary
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ProductVariant
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.util.BarcodeConflictHelper
import com.munzo.storepoint.util.BarcodeIndexEntry
import java.util.Locale

/**
 * Immutable pre-computed display and search model for a single [Product].
 *
 * Pre-computes formatted price/cost strings, active UOM options, normalized lowercase search
 * tokens, and digital-service flags **off the main UI thread** (`Dispatchers.Default`) so
 * scrolling through 10,000+ SKU grids and lists performs **zero** `String.format`, `groupBy`,
 * `associateBy`, or `contains(ignoreCase = true)` allocations during Compose frames.
 */
@Immutable
data class CatalogProductUiModel(
    val product: Product,
    val categoryName: String,
    val formattedPrice: String,
    val formattedCost: String,
    val marginPercentFormatted: String?,
    val hasPositiveMargin: Boolean,
    val uomOptions: List<UomOption>,
    val uomCount: Int,
    val variants: List<ProductVariant>,
    val normalizedName: String,
    val normalizedBarcode: String,
    val normalizedCategoryName: String,
    val isLegacyDigitalRow: Boolean,
    val isGCash: Boolean,
    val isSmartOrTnt: Boolean,
    val isGlobeOrTm: Boolean
) {
    val id: Int get() = product.id

    fun matchesSearch(normalizedQuery: String): Boolean {
        if (normalizedQuery.isEmpty()) return true
        return normalizedName.contains(normalizedQuery) ||
            normalizedBarcode.contains(normalizedQuery) ||
            normalizedCategoryName.contains(normalizedQuery)
    }
}

/**
 * Snapshot produced off-thread by [CatalogIndexingEngine.buildSnapshot] whenever the catalog,
 * categories, or variants change.
 */
@Immutable
data class CatalogIndexSnapshot(
    val items: List<CatalogProductUiModel> = emptyList(),
    val itemById: Map<Int, CatalogProductUiModel> = emptyMap(),
    val productById: Map<Int, Product> = emptyMap(),
    val variantsByProductId: Map<Int, List<ProductVariant>> = emptyMap(),
    val categoryNameById: Map<Int, String> = emptyMap(),
    val quickSellItems: List<CatalogProductUiModel> = emptyList(),
    val posStandardItems: List<CatalogProductUiModel> = emptyList(),
    val productBarcodeIndex: Map<String, Product> = emptyMap(),
    val productBarcodeEntries: Map<String, BarcodeIndexEntry> = emptyMap(),
    val variantBarcodeIndex: Map<String, ProductVariant> = emptyMap()
)

object CatalogIndexingEngine {

    fun buildUomOptions(
        product: Product,
        categoryName: String,
        variants: List<ProductVariant>
    ): List<UomOption> {
        val isCigarette = categoryName.contains("Cigarette", ignoreCase = true)
        val baseName = when {
            isCigarette -> "Stick"
            product.baseUom.isNotBlank() -> product.baseUom
            else -> "Piece"
        }
        val list = ArrayList<UomOption>(2 + variants.size)
        list.add(UomOption(baseName, 1, product.price))

        for (v in variants) {
            list.add(
                UomOption(
                    name = v.variantName,
                    multiplier = v.multiplier.coerceAtLeast(1),
                    price = v.price,
                    variantId = v.id,
                    variantCost = v.cost.takeIf { it > 0.0 },
                    variantStock = v.stockCount.takeIf { it > 0 }
                )
            )
        }

        if (isCigarette) {
            if (product.hasStick10s) list.add(UomOption("10s Pack", 10, product.priceStick10s))
            if (product.hasStick20s) list.add(UomOption("20s Pack", 20, product.priceStick20s))
            if (product.hasReam) list.add(UomOption("Ream", 200, product.priceReam))
            if (product.hasMasterCase) list.add(UomOption("Master Case", 10000, product.priceMasterCase))
        } else if (product.hasCustomUom) {
            list.add(UomOption(product.customUomName, product.customUomMultiplier, product.customUomPrice))
        }
        return list
    }

    fun buildUiModel(
        product: Product,
        categoryName: String,
        variants: List<ProductVariant>
    ): CatalogProductUiModel {
        val uoms = buildUomOptions(product, categoryName, variants)
        val normName = product.name.lowercase(Locale.ROOT)
        val normBarcode = product.barcode.lowercase(Locale.ROOT)
        val normCategory = categoryName.lowercase(Locale.ROOT)

        val isLegacyDigital = normName.contains("gcash cash-in") ||
            normName.contains("gcash cash-out") ||
            normName.contains("smart load") ||
            normCategory.contains("digital")

        val formattedPrice = String.format(Locale.US, "%.2f", product.price)
        val formattedCost = String.format(Locale.US, "%.2f", product.cost)
        val marginPercentFormatted = if (product.cost > 0.0 && product.price > 0.0) {
            val marginPct = ((product.price - product.cost) / product.price) * 100.0
            String.format(Locale.US, "%.0f%%", marginPct)
        } else {
            null
        }

        return CatalogProductUiModel(
            product = product,
            categoryName = categoryName,
            formattedPrice = formattedPrice,
            formattedCost = formattedCost,
            marginPercentFormatted = marginPercentFormatted,
            hasPositiveMargin = product.price > product.cost,
            uomOptions = uoms,
            uomCount = uoms.size,
            variants = variants,
            normalizedName = normName,
            normalizedBarcode = normBarcode,
            normalizedCategoryName = normCategory,
            isLegacyDigitalRow = isLegacyDigital,
            isGCash = normName.contains("gcash"),
            isSmartOrTnt = normName.contains("smart") || normName.contains("tnt"),
            isGlobeOrTm = normName.contains("globe") || normName.contains("tm")
        )
    }

    fun buildSnapshot(
        products: List<Product>,
        categories: List<Category>,
        variants: List<ProductVariant>
    ): CatalogIndexSnapshot {
        val categoryNameById = HashMap<Int, String>(categories.size * 2 + 1)
        for (c in categories) {
            categoryNameById[c.id] = c.name
        }

        val variantsByProductId = HashMap<Int, MutableList<ProductVariant>>()
        val variantBarcodeIndex = HashMap<String, ProductVariant>(variants.size * 2 + 1)
        for (v in variants) {
            variantsByProductId.getOrPut(v.productId) { ArrayList(2) }.add(v)
            val normV = v.barcode.trim().lowercase(Locale.ROOT)
            if (normV.isNotEmpty() && !variantBarcodeIndex.containsKey(normV)) {
                variantBarcodeIndex[normV] = v
            }
        }

        val count = products.size
        val items = ArrayList<CatalogProductUiModel>(count)
        val itemById = HashMap<Int, CatalogProductUiModel>(count * 2 + 1)
        val productById = HashMap<Int, Product>(count * 2 + 1)
        val productBarcodeIndex = HashMap<String, Product>(count * 2 + 1)
        val productBarcodeEntries = HashMap<String, BarcodeIndexEntry>(count * 2 + 1)
        val quickSellItems = ArrayList<CatalogProductUiModel>()
        val posStandardItems = ArrayList<CatalogProductUiModel>(count)

        for (p in products) {
            val catName = categoryNameById[p.categoryId] ?: "General"
            val prodVariants = variantsByProductId[p.id] ?: emptyList()
            val model = buildUiModel(p, catName, prodVariants)
            items.add(model)
            itemById[p.id] = model
            productById[p.id] = p
            BarcodeConflictHelper.indexProductEntries(p) { key, entry ->
                if (!productBarcodeEntries.containsKey(key)) {
                    productBarcodeEntries[key] = entry
                    productBarcodeIndex[key] = p
                }
            }
            if (p.isQuickSellPinned) {
                quickSellItems.add(model)
            }
            if (!model.isLegacyDigitalRow) {
                posStandardItems.add(model)
            }
        }

        return CatalogIndexSnapshot(
            items = items,
            itemById = itemById,
            productById = productById,
            variantsByProductId = variantsByProductId,
            categoryNameById = categoryNameById,
            quickSellItems = quickSellItems,
            posStandardItems = posStandardItems,
            productBarcodeIndex = productBarcodeIndex,
            productBarcodeEntries = productBarcodeEntries,
            variantBarcodeIndex = variantBarcodeIndex
        )
    }

    fun computeStockSummary(
        products: List<Product>,
        lowStockThreshold: Int
    ): CatalogStockSummary {
        var inStock = 0
        var lowStock = 0
        var outOfStock = 0
        for (p in products) {
            if (!p.trackInventory || p.stockCount > lowStockThreshold) {
                inStock++
            } else if (p.stockCount in 1..lowStockThreshold) {
                lowStock++
            } else {
                outOfStock++
            }
        }
        return CatalogStockSummary(
            totalCount = products.size,
            inStockCount = inStock,
            lowStockCount = lowStock,
            outOfStockCount = outOfStock
        )
    }

    /**
     * Filters [items] off-thread by optional [categoryId], stock filter ("ALL", "IN_STOCK",
     * "LOW", "LOW_STOCK", "OUT", "OUT_OF_STOCK"), and case-insensitive [rawQuery].
     */
    fun filterCatalogModels(
        items: List<CatalogProductUiModel>,
        categoryId: Int? = null,
        stockFilter: String = "ALL",
        rawQuery: String = "",
        lowStockThreshold: Int = 5,
        excludeLegacyDigital: Boolean = false
    ): List<CatalogProductUiModel> {
        val normQuery = rawQuery.trim().lowercase(Locale.ROOT)
        if (categoryId == null && stockFilter == "ALL" && normQuery.isEmpty() && !excludeLegacyDigital) {
            return items
        }
        val result = ArrayList<CatalogProductUiModel>(items.size.coerceAtMost(256))
        for (item in items) {
            if (excludeLegacyDigital && item.isLegacyDigitalRow) continue
            val p = item.product
            if (categoryId != null && p.categoryId != categoryId) continue
            val matchesStock = when (stockFilter) {
                "IN_STOCK" -> !p.trackInventory || p.stockCount > lowStockThreshold
                "LOW", "LOW_STOCK" -> p.trackInventory && p.stockCount in 1..lowStockThreshold
                "OUT", "OUT_OF_STOCK" -> p.trackInventory && p.stockCount <= 0
                else -> true
            }
            if (!matchesStock) continue
            if (normQuery.isNotEmpty() && !item.matchesSearch(normQuery)) continue
            result.add(item)
        }
        return result
    }

    /**
     * Fast bounded search for Stocktake / Audit autocomplete dropdowns (returns at most [limit]
     * matching products, prioritizing prefix matches before substring matches).
     */
    fun searchTopAutocompleteProducts(
        items: List<CatalogProductUiModel>,
        rawQuery: String,
        limit: Int = 20
    ): List<Product> {
        val normQuery = rawQuery.trim().lowercase(Locale.ROOT)
        if (normQuery.isEmpty() || limit <= 0) return emptyList()
        val prefixMatches = ArrayList<Product>(limit)
        val substringMatches = ArrayList<Product>(limit)
        for (item in items) {
            if (item.normalizedName.startsWith(normQuery) || item.normalizedBarcode.startsWith(normQuery)) {
                prefixMatches.add(item.product)
                if (prefixMatches.size >= limit) break
            } else if (
                prefixMatches.size + substringMatches.size < limit &&
                (item.normalizedName.contains(normQuery) || item.normalizedBarcode.contains(normQuery))
            ) {
                substringMatches.add(item.product)
            }
        }
        if (prefixMatches.size >= limit || substringMatches.isEmpty()) {
            return prefixMatches
        }
        val remaining = (limit - prefixMatches.size).coerceAtMost(substringMatches.size)
        for (i in 0 until remaining) {
            prefixMatches.add(substringMatches[i])
        }
        return prefixMatches
    }
}
