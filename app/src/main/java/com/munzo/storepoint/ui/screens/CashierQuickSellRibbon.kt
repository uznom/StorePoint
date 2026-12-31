package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ProductVariant
import com.munzo.storepoint.domain.CatalogIndexingEngine
import com.munzo.storepoint.domain.CatalogProductUiModel
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * Compact 1-tap horizontal quick-sell ribbon displayed above the catalog grid
 * whenever at least one product is pinned ([Product.isQuickSellPinned] == true).
 *
 * Uses pre-computed [CatalogProductUiModel] items and instant Material 3 card ripple
 * without per-tile bounce animations or per-frame string formatting.
 */
@Composable
internal fun CashierQuickSellRibbon(
    products: List<Product>,
    curr: String,
    viewModel: StorePointViewModel,
    onSelectProductForVariantPicker: (Product) -> Unit,
    modifier: Modifier = Modifier,
    variantsByProductId: Map<Int, List<ProductVariant>>? = null,
    precomputedQuickSellItems: List<CatalogProductUiModel>? = null,
    hasPrecomputedSnapshot: Boolean = false
) {
    val pinnedItems = if (hasPrecomputedSnapshot && precomputedQuickSellItems != null) {
        precomputedQuickSellItems
    } else {
        val snapshot by viewModel.catalogIndexSnapshot.collectAsStateWithLifecycle()
        remember(precomputedQuickSellItems, snapshot.items.isNotEmpty(), snapshot.quickSellItems, products, variantsByProductId) {
            when {
                precomputedQuickSellItems != null && precomputedQuickSellItems.isNotEmpty() -> precomputedQuickSellItems
                snapshot.items.isNotEmpty() -> snapshot.quickSellItems
                else -> {
                    val resolvedVariants = variantsByProductId ?: snapshot.variantsByProductId
                    products.asSequence()
                        .filter { it.isQuickSellPinned }
                        .map { p ->
                            snapshot.itemById[p.id] ?: CatalogIndexingEngine.buildUiModel(
                                product = p,
                                categoryName = snapshot.categoryNameById[p.categoryId] ?: "General",
                                variants = resolvedVariants[p.id].orEmpty()
                            )
                        }
                        .toList()
                }
            }
        }
    }
    if (pinnedItems.isEmpty()) return

    val tactile = rememberTactileFeedback()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = StorePointIcons.Zap,
                contentDescription = null,
                tint = HeroUITheme.colors.accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "QUICK SELL",
                style = HyperOsTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = HeroUITheme.colors.accent
            )
            Text(
                text = "· ${pinnedItems.size}",
                style = HyperOsTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = HeroUITheme.colors.muted
            )
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .hyperOsOverscrollHorizontal()
                .testTag("cashier_quick_sell_ribbon"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(pinnedItems, key = { "qs_${it.id}" }, contentType = { "quick_sell_tile" }) { model ->
                val item = model.product
                val isOutOfStock = item.trackInventory && item.stockCount <= 0

                HeroCard(
                    onClick = {
                        if (isOutOfStock) {
                            tactile.perform(TactileHapticRole.WarningReject)
                        } else if (model.uomCount > 1) {
                            tactile.perform(TactileHapticRole.Tap)
                            onSelectProductForVariantPicker(item)
                        } else {
                            tactile.perform(TactileHapticRole.ScanSuccess)
                            viewModel.addToCart(item)
                            viewModel.playBeep()
                        }
                    },
                    modifier = Modifier
                        .widthIn(min = 112.dp, max = 164.dp)
                        .testTag("quick_sell_tile_${item.id}"),
                    shape = HyperOsSquircleShape(14.dp),
                    colors = HyperOsCardDefaults.cardColors(
                        containerColor = if (isOutOfStock) {
                            HeroUITheme.colors.surfaceSecondary.copy(alpha = 0.55f)
                        } else {
                            HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        }
                    ),
                    border = if (isOutOfStock) {
                        BorderStroke(0.75.dp, HeroUITheme.colors.danger.copy(alpha = 0.42f))
                    } else null,
                    elevation = HyperOsCardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = item.name,
                            style = HyperOsTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOutOfStock) HeroUITheme.colors.muted else HyperOsTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$curr${model.formattedPrice}",
                                style = HyperOsTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = HyperOsTheme.colorScheme.primary,
                                maxLines = 1
                            )
                            Text(
                                text = when {
                                    isOutOfStock -> "OUT"
                                    model.uomCount > 1 -> "${model.uomCount} opt"
                                    else -> "${item.stockCount}"
                                },
                                style = HyperOsTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isOutOfStock -> HeroUITheme.colors.danger
                                    model.uomCount > 1 -> HyperOsTheme.colorScheme.primary
                                    else -> HyperOsTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
