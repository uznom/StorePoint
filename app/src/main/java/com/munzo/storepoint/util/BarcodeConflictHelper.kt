package com.munzo.storepoint.util

import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.UomOption

data class BarcodeConflict(
    val candidateBarcode: String,
    val conflictingProduct: Product,
    val matchedFieldLabel: String
)

data class BarcodeIndexEntry(
    val product: Product,
    val matchedFieldLabel: String,
    val matchedUom: UomOption? = null
)

/**
 * Pure domain resolver for O(1) product barcode lookup and duplicate barcode conflict detection
 * across base SKU and multi-UOM pack barcodes (`barcode`, `barcode10s`, `barcode20s`,
 * `barcodeReam`, `barcodeMasterCase`, `barcodeCustomUom`).
 */
object BarcodeConflictHelper {

    @Volatile
    private var cachedProductsRef: List<Product>? = null

    @Volatile
    private var cachedMultiIndex: Map<String, List<BarcodeIndexEntry>> = emptyMap()

    /**
     * Builds a flat O(1) lookup map from normalized lowercase barcode to [Product].
     */
    fun buildProductBarcodeMap(products: List<Product>): Map<String, Product> {
        val multi = getOrBuildMultiIndex(products)
        val result = HashMap<String, Product>(multi.size)
        for ((key, entries) in multi) {
            val first = entries.firstOrNull() ?: continue
            result[key] = first.product
        }
        return result
    }

    /**
     * Returns or builds an identity-cached O(1) multi-entry index for [products].
     */
    fun getOrBuildMultiIndex(products: List<Product>): Map<String, List<BarcodeIndexEntry>> {
        val currentRef = cachedProductsRef
        if (currentRef === products) {
            return cachedMultiIndex
        }
        val map = HashMap<String, MutableList<BarcodeIndexEntry>>(products.size * 2)
        for (p in products) {
            if (p.isArchived) continue
            val base = p.barcode.trim()
            if (base.isNotEmpty()) {
                map.getOrPut(base.lowercase()) { SmartEntryList() }
                    .add(BarcodeIndexEntry(p, "Base Barcode", null))
            }
            if (p.hasStick10s) {
                val b10 = p.barcode10s.trim()
                if (b10.isNotEmpty()) {
                    map.getOrPut(b10.lowercase()) { SmartEntryList() }
                        .add(BarcodeIndexEntry(p, "10s Pack Barcode", UomOption("10s Pack", 10, p.priceStick10s)))
                }
            }
            if (p.hasStick20s) {
                val b20 = p.barcode20s.trim()
                if (b20.isNotEmpty()) {
                    map.getOrPut(b20.lowercase()) { SmartEntryList() }
                        .add(BarcodeIndexEntry(p, "20s Pack Barcode", UomOption("20s Pack", 20, p.priceStick20s)))
                }
            }
            if (p.hasReam) {
                val bReam = p.barcodeReam.trim()
                if (bReam.isNotEmpty()) {
                    map.getOrPut(bReam.lowercase()) { SmartEntryList() }
                        .add(BarcodeIndexEntry(p, "Ream Barcode", UomOption("Ream", 200, p.priceReam)))
                }
            }
            if (p.hasMasterCase) {
                val bCase = p.barcodeMasterCase.trim()
                if (bCase.isNotEmpty()) {
                    map.getOrPut(bCase.lowercase()) { SmartEntryList() }
                        .add(BarcodeIndexEntry(p, "Master Case Barcode", UomOption("Master Case", 10000, p.priceMasterCase)))
                }
            }
            if (p.hasCustomUom) {
                val bCustom = p.barcodeCustomUom.trim()
                if (bCustom.isNotEmpty()) {
                    val customLabel = p.customUomName.trim().ifBlank { "Custom UOM" }
                    map.getOrPut(bCustom.lowercase()) { SmartEntryList() }
                        .add(
                            BarcodeIndexEntry(
                                product = p,
                                matchedFieldLabel = "$customLabel Barcode",
                                matchedUom = UomOption(p.customUomName, p.customUomMultiplier, p.customUomPrice)
                            )
                        )
                }
            }
        }
        cachedMultiIndex = map
        cachedProductsRef = products
        return map
    }

    @Suppress("FunctionName")
    private fun SmartEntryList(): MutableList<BarcodeIndexEntry> = ArrayList(1)

    fun findEntryByAnyBarcode(
        barcode: String,
        products: List<Product>
    ): BarcodeIndexEntry? {
        val norm = barcode.trim().lowercase()
        if (norm.isEmpty()) return null
        return getOrBuildMultiIndex(products)[norm]?.firstOrNull()
    }

    fun findProductByAnyBarcode(
        barcode: String,
        products: List<Product>,
        precomputedIndex: Map<String, Product>? = null
    ): Product? {
        val norm = barcode.trim().lowercase()
        if (norm.isEmpty()) return null
        if (precomputedIndex != null) {
            return precomputedIndex[norm]
        }
        return getOrBuildMultiIndex(products)[norm]?.firstOrNull()?.product
    }

    fun findConflict(
        candidateBarcode: String,
        products: List<Product>,
        excludingProductId: Int = 0
    ): BarcodeConflict? {
        val trimmed = candidateBarcode.trim()
        if (trimmed.isEmpty()) return null
        val norm = trimmed.lowercase()
        val entries = getOrBuildMultiIndex(products)[norm] ?: return null
        val match = entries.firstOrNull { entry ->
            excludingProductId <= 0 || entry.product.id != excludingProductId
        } ?: return null

        return BarcodeConflict(
            candidateBarcode = trimmed,
            conflictingProduct = match.product,
            matchedFieldLabel = match.matchedFieldLabel
        )
    }

    fun findFirstConflictForProductBarcodes(
        barcodesWithLabels: List<Pair<String, String>>,
        products: List<Product>,
        excludingProductId: Int = 0
    ): BarcodeConflict? {
        for ((code, _) in barcodesWithLabels) {
            val conflict = findConflict(
                candidateBarcode = code,
                products = products,
                excludingProductId = excludingProductId
            )
            if (conflict != null) return conflict
        }
        return null
    }

    fun findSelfCollision(
        barcodesWithLabels: List<Pair<String, String>>
    ): String? {
        val seen = mutableMapOf<String, String>()
        for ((code, label) in barcodesWithLabels) {
            val norm = code.trim().lowercase()
            if (norm.isEmpty()) continue
            val existingLabel = seen[norm]
            if (existingLabel != null) {
                return "Duplicate barcode '$code' entered for both $existingLabel and $label on this item."
            }
            seen[norm] = label
        }
        return null
    }
}
