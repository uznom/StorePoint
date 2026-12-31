package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.domain.CatalogIndexingEngine
import com.munzo.storepoint.domain.CatalogProductUiModel
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroFilledTonalButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.LazyPaginationFooter
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberPaginatedList
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressivePillBadge
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun AdminProductCatalogList(
    products: List<Product>,
    categories: List<Category>,
    curr: String,
    emptyMessage: String,
    onEdit: (Product) -> Unit,
    onDelete: (Int) -> Unit,
    onRestockClick: (Product) -> Unit,
    onVariantsClick: (Product) -> Unit,
    onToggleQuickSellPin: (Product) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val models = remember(products, categories) {
        CatalogIndexingEngine.buildSnapshot(products, categories, emptyList()).items
    }
    AdminProductCatalogList(
        models = models,
        curr = curr,
        lowStockThreshold = 5,
        resetKey = Unit,
        emptyMessage = emptyMessage,
        onEdit = onEdit,
        onDelete = onDelete,
        onRestockClick = onRestockClick,
        onVariantsClick = onVariantsClick,
        onToggleQuickSellPin = onToggleQuickSellPin,
        modifier = modifier
    )
}

@Composable
internal fun AdminProductCatalogList(
    models: List<CatalogProductUiModel>,
    curr: String,
    lowStockThreshold: Int = 5,
    resetKey: Any? = null,
    emptyMessage: String,
    onEdit: (Product) -> Unit,
    onDelete: (Int) -> Unit,
    onRestockClick: (Product) -> Unit,
    onVariantsClick: (Product) -> Unit,
    onToggleQuickSellPin: (Product) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val metrics = LocalAdaptiveMetrics.current
    val colorScheme = HyperOsTheme.colorScheme

    if (models.isEmpty()) {
        ExpressiveEmptyState(
            icon = Icons.Default.Inventory2,
            title = "No Products Found",
            subtitle = emptyMessage,
            modifier = modifier
        )
        return
    }

    val listState = rememberLazyListState()
    val paginatedWindow = rememberPaginatedList(
        items = models,
        listState = listState,
        resetKey = resetKey
    )

    if (metrics.useTabularProductList) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = HyperOsSquircleShape(18.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AdminProductTableHeader()
                HeroDivider(color = colorScheme.outlineVariant.copy(alpha = 0.6f))
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .hyperOsOverscrollVertical()
                ) {
                    itemsIndexed(
                        items = paginatedWindow.visibleItems,
                        key = { _, model -> model.id },
                        contentType = { _, _ -> "admin_product_table_row" }
                    ) { index, model ->
                        AdminProductTableRow(
                            model = model,
                            curr = curr,
                            lowStockThreshold = lowStockThreshold,
                            alternateRow = index % 2 == 1,
                            onEdit = onEdit,
                            onDelete = onDelete,
                            onRestockClick = onRestockClick,
                            onVariantsClick = onVariantsClick,
                            onToggleQuickSellPin = onToggleQuickSellPin
                        )
                        HeroDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                    if (paginatedWindow.hasMore) {
                        item(
                            key = "admin_table_pagination_footer",
                            contentType = "pagination_footer"
                        ) {
                            LazyPaginationFooter(
                                shownCount = paginatedWindow.visibleItems.size,
                                totalCount = paginatedWindow.totalCount,
                                onLoadMore = paginatedWindow.onLoadMore,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier
                .fillMaxWidth()
                .hyperOsOverscrollVertical(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = paginatedWindow.visibleItems,
                key = { it.id },
                contentType = { "admin_product_card" }
            ) { model ->
                AdminProductCardItem(
                    model = model,
                    curr = curr,
                    lowStockThreshold = lowStockThreshold,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onRestockClick = onRestockClick,
                    onVariantsClick = onVariantsClick,
                    onToggleQuickSellPin = onToggleQuickSellPin
                )
            }
            if (paginatedWindow.hasMore) {
                item(
                    key = "admin_card_pagination_footer",
                    contentType = "pagination_footer"
                ) {
                    LazyPaginationFooter(
                        shownCount = paginatedWindow.visibleItems.size,
                        totalCount = paginatedWindow.totalCount,
                        onLoadMore = paginatedWindow.onLoadMore
                    )
                }
            }
        }
    }
}

@Composable
private fun OutlinedActionIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant),
        modifier = modifier.minTouchTarget()
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun AdminProductTableHeader() {
    val colorScheme = HyperOsTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "PRODUCT / BARCODE",
            style = HyperOsTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(2.2f)
        )
        Text(
            text = "CATEGORY",
            style = HyperOsTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.1f)
        )
        Text(
            text = "PRICE / COST",
            style = HyperOsTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.1f)
        )
        Text(
            text = "STOCK",
            style = HyperOsTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = "ACTIONS",
            style = HyperOsTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.width(304.dp)
        )
    }
}

@Composable
private fun AdminProductTableRow(
    model: CatalogProductUiModel,
    curr: String,
    lowStockThreshold: Int,
    alternateRow: Boolean,
    onEdit: (Product) -> Unit,
    onDelete: (Int) -> Unit,
    onRestockClick: (Product) -> Unit,
    onVariantsClick: (Product) -> Unit,
    onToggleQuickSellPin: (Product) -> Unit
) {
    val tactile = rememberTactileFeedback()
    val colorScheme = HyperOsTheme.colorScheme
    val item = model.product
    val isLowStock = item.stockCount in 1..lowStockThreshold
    val isOutOfStock = item.stockCount <= 0
    val rowBg = if (alternateRow) colorScheme.surfaceContainerLowest else colorScheme.surface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("admin_product_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(2.2f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.name,
                style = HyperOsTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "#${item.id} • ${item.barcode.ifEmpty { "No barcode" }}" +
                    if (!item.expirationDate.isNullOrBlank()) " • Exp ${item.expirationDate}" else "",
                style = HyperOsTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.isBnpcEligible || item.isVatExempt) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    if (item.isBnpcEligible) {
                        ExpressivePillBadge(
                            text = "BNPC 5%",
                            containerColor = colorScheme.secondaryContainer,
                            contentColor = colorScheme.onSecondaryContainer
                        )
                    }
                    if (item.isVatExempt) {
                        ExpressivePillBadge(
                            text = "VAT-EXEMPT",
                            containerColor = colorScheme.tertiaryContainer,
                            contentColor = colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        Text(
            text = model.categoryName,
            style = HyperOsTheme.typography.labelMedium,
            color = colorScheme.secondary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.1f)
        )

        Column(modifier = Modifier.weight(1.1f)) {
            Text(
                text = "$curr${model.formattedPrice}",
                style = HyperOsTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = "Cost $curr${model.formattedCost}",
                style = HyperOsTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        Column(modifier = Modifier.weight(0.9f)) {
            ExpressivePillBadge(
                text = if (isOutOfStock) "OUT (0)" else "${item.stockCount} ${item.baseUom}",
                containerColor = when {
                    isOutOfStock -> colorScheme.errorContainer
                    isLowStock -> colorScheme.tertiaryContainer
                    else -> colorScheme.primaryContainer
                },
                contentColor = when {
                    isOutOfStock -> colorScheme.error
                    isLowStock -> colorScheme.onTertiaryContainer
                    else -> colorScheme.onPrimaryContainer
                }
            )
        }

        Row(
            modifier = Modifier.width(304.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroFilledTonalButton(
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onRestockClick(item)
                },
                modifier = Modifier.testTag("revised_restock_btn_${item.id}"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.AddCircle, contentDescription = "Restock", modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Restock", style = HyperOsTheme.typography.labelSmall, maxLines = 1)
            }

            OutlinedActionIcon(
                icon = if (item.isQuickSellPinned) Icons.Default.Star else Icons.Default.StarOutline,
                contentDescription = if (item.isQuickSellPinned) "Unpin Quick-Sell" else "Pin to Quick-Sell",
                tint = if (item.isQuickSellPinned) expressiveColors().warning else colorScheme.onSurfaceVariant,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onToggleQuickSellPin(item)
                },
                modifier = Modifier.testTag("product_pin_btn_${item.id}")
            )

            OutlinedActionIcon(
                icon = Icons.Default.Layers,
                contentDescription = "Variants & UOM",
                tint = colorScheme.secondary,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onVariantsClick(item)
                },
                modifier = Modifier.testTag("product_variants_btn_${item.id}")
            )

            OutlinedActionIcon(
                icon = Icons.Default.Edit,
                contentDescription = "Edit product",
                tint = colorScheme.primary,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onEdit(item)
                }
            )

            OutlinedActionIcon(
                icon = Icons.Default.Delete,
                contentDescription = "Delete product",
                tint = colorScheme.error,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onDelete(item.id)
                }
            )
        }
    }
}

@Composable
private fun AdminProductCardItem(
    model: CatalogProductUiModel,
    curr: String,
    lowStockThreshold: Int,
    onEdit: (Product) -> Unit,
    onDelete: (Int) -> Unit,
    onRestockClick: (Product) -> Unit,
    onVariantsClick: (Product) -> Unit,
    onToggleQuickSellPin: (Product) -> Unit
) {
    val tactile = rememberTactileFeedback()
    val colorScheme = HyperOsTheme.colorScheme
    val item = model.product
    val isLowStock = item.stockCount in 1..lowStockThreshold
    val isOutOfStock = item.stockCount <= 0

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .testTag("admin_product_item_${item.id}"),
        colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        shape = HyperOsSquircleShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = model.categoryName,
                        style = HyperOsTheme.typography.labelMedium,
                        color = colorScheme.secondary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (item.isBnpcEligible || item.isVatExempt) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            if (item.isBnpcEligible) {
                                ExpressivePillBadge(
                                    text = "BNPC 5%",
                                    containerColor = colorScheme.secondaryContainer,
                                    contentColor = colorScheme.onSecondaryContainer
                                )
                            }
                            if (item.isVatExempt) {
                                ExpressivePillBadge(
                                    text = "VAT-EXEMPT",
                                    containerColor = colorScheme.tertiaryContainer,
                                    contentColor = colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                ExpressivePillBadge(
                    text = if (isOutOfStock) "STOCKED OUT" else "${item.stockCount} IN STOCK",
                    containerColor = when {
                        isOutOfStock -> colorScheme.errorContainer
                        isLowStock -> colorScheme.tertiaryContainer
                        else -> colorScheme.primaryContainer
                    },
                    contentColor = when {
                        isOutOfStock -> colorScheme.error
                        isLowStock -> colorScheme.onTertiaryContainer
                        else -> colorScheme.onPrimaryContainer
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ID: #${item.id}  •  Barcode: ${item.barcode.ifEmpty { "None" }}  •  Cost/Unit: $curr${model.formattedCost}",
                        style = HyperOsTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    if (!item.expirationDate.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = "Expiration Date",
                                tint = colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Expires: ${item.expirationDate}",
                                style = HyperOsTheme.typography.bodySmall,
                                color = colorScheme.error,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Text(
                    text = "$curr${model.formattedPrice}",
                    style = ExpressiveType.titleLarge.tabular,
                    color = colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            HeroDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroFilledTonalButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onRestockClick(item)
                    },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("revised_restock_btn_${item.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = "Receive / Restock Unit", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restock", style = HyperOsTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedActionIcon(
                        icon = if (item.isQuickSellPinned) Icons.Default.Star else Icons.Default.StarOutline,
                        contentDescription = if (item.isQuickSellPinned) "Unpin Quick-Sell" else "Pin to Quick-Sell",
                        tint = if (item.isQuickSellPinned) expressiveColors().warning else colorScheme.onSurfaceVariant,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onToggleQuickSellPin(item)
                        },
                        modifier = Modifier.testTag("product_pin_btn_${item.id}")
                    )

                    OutlinedActionIcon(
                        icon = Icons.Default.Layers,
                        contentDescription = "Variants & UOM",
                        tint = colorScheme.secondary,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onVariantsClick(item)
                        },
                        modifier = Modifier.testTag("product_variants_btn_${item.id}")
                    )

                    OutlinedActionIcon(
                        icon = Icons.Default.Edit,
                        contentDescription = "Edit product",
                        tint = colorScheme.primary,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onEdit(item)
                        }
                    )

                    OutlinedActionIcon(
                        icon = Icons.Default.Delete,
                        contentDescription = "Delete product",
                        tint = colorScheme.error,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onDelete(item.id)
                        }
                    )
                }
            }
        }
    }
}
