package com.munzo.storepoint.domain

import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ProductVariant
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.util.CachedCartLine
import com.munzo.storepoint.util.SessionStateCache

/**
 * Result of restoring a persisted cart draft against the live Room catalog.
 */
data class RestoredCartDraft(
    val cartMap: Map<Int, Pair<Product, Int>>,
    val selectedUoms: Map<Int, UomOption>,
    val itemDiscounts: Map<Int, Double>,
    val droppedLineCount: Int
)

/**
 * Cohesive domain coordinator responsible for restoring and persisting interrupted POS cart drafts.
 *
 * Resolves saved draft lines against live Room [Product] and [ProductVariant] rows so stale prices,
 * deleted SKUs, or out-of-stock quantities are never resurrected, while preserving variant identity
 * and per-unit line discounts.
 */
class CartDraftCoordinator(
    private val repository: StorePointRepository,
    private val sessionCache: SessionStateCache
) {

    suspend fun restoreAgainstLiveCatalog(): RestoredCartDraft? {
        val draft = sessionCache.loadCartDraft() ?: return null
        val products = repository.getAllProductsSync()
        if (products.isEmpty()) return null
        val variants = repository.getAllVariantsSync()
        return resolveDraftLines(draft, products, variants)
    }

    internal fun resolveDraftLines(
        draft: List<CachedCartLine>,
        products: List<Product>,
        variants: List<ProductVariant>
    ): RestoredCartDraft {
        val productById = products.associateBy { it.id }
        val variantById = variants.associateBy { it.id }
        val variantsByProduct = variants.groupBy { it.productId }

        val restoredCart = mutableMapOf<Int, Pair<Product, Int>>()
        val restoredUoms = mutableMapOf<Int, UomOption>()
        val restoredDiscounts = mutableMapOf<Int, Double>()
        var dropped = 0

        for (line in draft) {
            val product = productById[line.productId]
            if (product == null || line.quantity <= 0) {
                dropped++
                continue
            }

            // Re-resolve live variant if present by variantId or name
            val liveVariant = line.variantId?.let { variantById[it] }
                ?: line.uomName?.let { name ->
                    variantsByProduct[product.id]?.firstOrNull {
                        it.variantName.equals(name, ignoreCase = true)
                    }
                }

            val uom = when {
                liveVariant != null -> UomOption(
                    name = liveVariant.variantName,
                    multiplier = liveVariant.multiplier.coerceAtLeast(1),
                    price = liveVariant.price,
                    variantId = liveVariant.id,
                    variantCost = liveVariant.cost.takeIf { it > 0.0 },
                    variantStock = liveVariant.stockCount.takeIf { it > 0 }
                )
                line.uomName != null -> UomOption(
                    name = line.uomName,
                    multiplier = line.uomMultiplier.coerceAtLeast(1),
                    price = if (line.uomPrice > 0.0) line.uomPrice else product.price,
                    variantId = line.variantId,
                    variantCost = line.variantCost
                )
                else -> null
            }

            // Enforce the exact stock ceiling (variant-owned stock when tracked, otherwise base stock)
            if (product.trackInventory) {
                val variantStock = liveVariant?.stockCount ?: 0
                val exceedsStock = if (liveVariant != null && variantStock > 0) {
                    line.quantity > variantStock
                } else {
                    val effective = line.quantity * (uom?.multiplier ?: 1)
                    effective > product.stockCount
                }
                if (exceedsStock) {
                    dropped++
                    continue
                }
            }

            restoredCart[product.id] = Pair(product, line.quantity)
            if (uom != null) {
                restoredUoms[product.id] = uom
            }
            val safeUnitPrice = uom?.price ?: product.price
            val safeDiscount = StorePointRepository.roundMoney(
                line.discountPerUnit.coerceAtLeast(0.0).coerceAtMost(safeUnitPrice)
            )
            if (safeDiscount > 0.0) {
                restoredDiscounts[product.id] = safeDiscount
            }
        }

        return RestoredCartDraft(
            cartMap = restoredCart,
            selectedUoms = restoredUoms,
            itemDiscounts = restoredDiscounts,
            droppedLineCount = dropped
        )
    }

    fun persistDraft(
        cart: Map<Int, Pair<Product, Int>>,
        uoms: Map<Int, UomOption>,
        discounts: Map<Int, Double>
    ) {
        sessionCache.saveCartDraft(cart, uoms, discounts)
    }

    fun clearDraft() {
        sessionCache.clearCartDraft()
    }
}
