package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.domain.CatalogIndexingEngine
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroInputVariant
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.LazyPaginationFooter
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberOffThreadFilteredList
import com.munzo.storepoint.ui.components.rememberPaginatedList
import com.munzo.storepoint.ui.layout.ScanSearchField
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsBadgeTone
import com.munzo.storepoint.ui.theme.HyperOsIconBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale

/**
 * Tab 1: Live Price Checker and Product Lookup for Aisle Audits
 */
@Composable
fun InventoryPriceCheckerTab(
    products: List<Product>,
    categories: List<Category>,
    curr: String,
    viewModel: StorePointViewModel,
    onReceiveProduct: (Product) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var selectedStockFilter by remember { mutableStateOf("ALL") }

    val catalogSnapshot by viewModel.catalogIndexSnapshot.collectAsStateWithLifecycle()
    val stockSummary by viewModel.catalogStockSummary.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()

    val outOfStockCount = if (stockSummary.totalCount == products.size && products.isNotEmpty()) {
        stockSummary.outOfStockCount
    } else {
        remember(products) { products.count { it.stockCount <= 0 } }
    }
    val lowStockCount = if (stockSummary.totalCount == products.size && products.isNotEmpty()) {
        stockSummary.lowStockCount
    } else {
        remember(products, lowStockThreshold) { products.count { it.stockCount in 1..lowStockThreshold } }
    }
    val inStockCount = if (stockSummary.totalCount == products.size && products.isNotEmpty()) {
        stockSummary.inStockCount
    } else {
        remember(products, lowStockThreshold) { products.count { it.stockCount > lowStockThreshold } }
    }

    val sourceModels = remember(catalogSnapshot.items, products, categories) {
        if (catalogSnapshot.items.size == products.size && catalogSnapshot.items.isNotEmpty()) {
            catalogSnapshot.items
        } else {
            CatalogIndexingEngine.buildSnapshot(products, categories, emptyList()).items
        }
    }

    val filteredModels = rememberOffThreadFilteredList(
        source = sourceModels,
        query = query,
        selectedStockFilter,
        lowStockThreshold
    ) { list, q ->
        val norm = q.trim().lowercase(Locale.ROOT)
        if (norm.isEmpty() && selectedStockFilter == "ALL") {
            list
        } else {
            list.filter { model ->
                val item = model.product
                val matchesStock = when (selectedStockFilter) {
                    "OUT_OF_STOCK" -> item.stockCount <= 0
                    "LOW_STOCK" -> item.stockCount in 1..lowStockThreshold
                    "IN_STOCK" -> item.stockCount > lowStockThreshold
                    else -> true
                }
                if (!matchesStock) return@filter false
                if (norm.isEmpty()) return@filter true
                model.matchesSearch(norm) ||
                    (item.hasStick10s && item.barcode10s.lowercase(Locale.ROOT).contains(norm)) ||
                    (item.hasStick20s && item.barcode20s.lowercase(Locale.ROOT).contains(norm)) ||
                    (item.hasReam && item.barcodeReam.lowercase(Locale.ROOT).contains(norm)) ||
                    (item.hasMasterCase && item.barcodeMasterCase.lowercase(Locale.ROOT).contains(norm)) ||
                    (item.hasCustomUom && item.barcodeCustomUom.lowercase(Locale.ROOT).contains(norm))
            }
        }
    }

    val listState = rememberLazyListState()
    val paginatedWindow = rememberPaginatedList(
        items = filteredModels,
        listState = listState,
        resetKey = Pair(query, selectedStockFilter)
    )

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Unified HyperOS recessed pill Search & Integrated Scanner trigger
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val searchCopy = ScanSearchField.copyFor(maxWidth)
            HeroInput(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = searchCopy.placeholder,
                        style = HyperOsTheme.typography.bodyMedium,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = StorePointIcons.Search,
                        contentDescription = null,
                        tint = HyperOsTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.minTouchTarget()
                            ) {
                                Icon(
                                    imageVector = StorePointIcons.Close,
                                    contentDescription = "Clear",
                                    tint = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { showScanner = true },
                            shape = CircleShape,
                            color = HyperOsTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .minTouchTarget()
                                .testTag("price_check_scanner_btn")
                        ) {
                            Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    StorePointIcons.ScanBarcode,
                                    contentDescription = "Scan Barcode",
                                    tint = HyperOsTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                },
                variant = HeroInputVariant.Flat,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("price_check_search_field"),
                singleLine = true,
                shape = CircleShape
            )
        }

        // Camera Scanner Dialog
        if (showScanner) {
            BarcodeScannerDialog(
                products = products,
                title = "Price Checker Scanner",
                instruction = "Scan any product barcode or shelf label to verify current pricing.",
                onBarcodeScanned = { scannedCode ->
                    val norm = scannedCode.trim().lowercase(Locale.ROOT)
                    val matched = viewModel.productBarcodeIndex.value[norm]
                        ?: com.munzo.storepoint.util.BarcodeConflictHelper.findProductByAnyBarcode(
                            scannedCode,
                            products
                        )
                    if (matched != null) {
                        selectedProduct = matched
                        query = matched.name
                        viewModel.playBeep()
                        Toast.makeText(context, "Matched: ${matched.name}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "No item found for barcode '$scannedCode'", Toast.LENGTH_LONG).show()
                    }
                    showScanner = false
                },
                onDismiss = { showScanner = false }
            )
        }

        // Active Product Price Card Highlight
        val prod = selectedProduct
        if (prod != null) {
            val prodModel = catalogSnapshot.itemById[prod.id]
            val catName = prodModel?.categoryName
                ?: categories.find { it.id == prod.categoryId }?.name
                ?: "Uncategorized"
            val formattedPrice = prodModel?.formattedPrice ?: String.format(Locale.US, "%.2f", prod.price)

            HeroCard(
                modifier = Modifier.fillMaxWidth(),
                shape = HyperOsSquircleShape(24.dp),
                colors = HyperOsCardDefaults.cardColors(
                    containerColor = HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prod.name,
                                style = HyperOsTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Category: $catName • Barcode: ${prod.barcode.ifEmpty { "None" }}",
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.outline
                            )
                        }

                        IconButton(
                            onClick = { selectedProduct = null },
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Icon(
                                StorePointIcons.Close,
                                contentDescription = "Close details",
                                tint = HyperOsTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Large Price Display
                    Surface(
                        shape = HyperOsSquircleShape(16.dp),
                        color = HyperOsTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Retail Price (${prod.baseUom}):",
                                    style = HyperOsTheme.typography.labelMedium,
                                    color = HyperOsTheme.colorScheme.outline
                                )
                                Text(
                                    text = "$curr$formattedPrice",
                                    style = HyperOsTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.primary
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "Available Stock:",
                                    style = HyperOsTheme.typography.labelMedium,
                                    color = HyperOsTheme.colorScheme.outline
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        prod.stockCount <= 0 -> HyperOsTheme.colorScheme.errorContainer
                                        prod.stockCount in 1..lowStockThreshold -> HyperOsTheme.colorScheme.secondaryContainer
                                        else -> HyperOsTheme.colorScheme.primaryContainer
                                    }
                                ) {
                                    Text(
                                        text = "${prod.stockCount} ${prod.baseUom}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        fontWeight = FontWeight.Bold,
                                        style = HyperOsTheme.typography.labelMedium,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Multi-UOM Price Breakdown
                    val uomOptions = prodModel?.uomOptions ?: viewModel.getActiveUomsForProduct(prod)
                    if (uomOptions.size > 1) {
                        Text(
                            "Multi-Unit Pricing Breakdown:",
                            style = HyperOsTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uomOptions.filter { it.multiplier > 1 }.forEach { uom ->
                                HeroCard(
                                    modifier = Modifier.weight(1f),
                                    shape = HyperOsSquircleShape(14.dp),
                                    colors = HyperOsCardDefaults.cardColors(
                                        containerColor = HyperOsTheme.colorScheme.surface
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            uom.name,
                                            style = HyperOsTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = HyperOsTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "$curr${String.format(Locale.US, "%.2f", uom.price)}",
                                            style = HyperOsTheme.typography.bodyMedium,
                                            color = HyperOsTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "${uom.multiplier} ${prod.baseUom}/unit",
                                            style = HyperOsTheme.typography.labelSmall,
                                            color = HyperOsTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HeroButton(
                        onClick = { onReceiveProduct(prod) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("price_check_receive_stock_btn"),
                        text = "Receive / Restock Item",
                        icon = StorePointIcons.PackagePlus,
                        color = HeroColor.Primary,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Md
                    )
                }
            }
        }

        // Real-Time Stock Auditing Status Chips & Safety Threshold Indicators
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .hyperOsOverscrollHorizontal()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeroFilterChip(
                selected = selectedStockFilter == "ALL",
                onClick = { selectedStockFilter = "ALL" },
                label = "All (${products.size})",
                icon = StorePointIcons.List
            )
            HeroFilterChip(
                selected = selectedStockFilter == "LOW_STOCK",
                onClick = { selectedStockFilter = "LOW_STOCK" },
                label = "Low Stock Alert ($lowStockCount)",
                color = HeroColor.Warning,
                icon = StorePointIcons.Warning
            )
            HeroFilterChip(
                selected = selectedStockFilter == "OUT_OF_STOCK",
                onClick = { selectedStockFilter = "OUT_OF_STOCK" },
                label = "Out of Stock ($outOfStockCount)",
                color = HeroColor.Danger,
                icon = StorePointIcons.Error
            )
            HeroFilterChip(
                selected = selectedStockFilter == "IN_STOCK",
                onClick = { selectedStockFilter = "IN_STOCK" },
                label = "In Stock ($inStockCount)",
                color = HeroColor.Success,
                icon = StorePointIcons.Success
            )
        }

        // Product Catalog List for Quick Price Inspection
        Text(
            text = "Store Catalog (${filteredModels.size} items)",
            style = HyperOsTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = HyperOsTheme.colorScheme.onSurface
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .hyperOsOverscrollVertical(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = paginatedWindow.visibleItems,
                key = { it.id },
                contentType = { "price_check_product" }
            ) { model ->
                val item = model.product
                val roles = expressiveColors()
                val isOut = item.stockCount <= 0
                val isLow = item.stockCount in 1..lowStockThreshold
                val statusTint = when {
                    isOut -> HyperOsTheme.colorScheme.error
                    isLow -> roles.warning
                    else -> HyperOsTheme.colorScheme.primary
                }
                val statusBg = when {
                    isOut -> HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                    isLow -> roles.warningContainer.copy(alpha = 0.75f)
                    else -> HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                }
                val statusIcon = when {
                    isOut -> StorePointIcons.Error
                    isLow -> StorePointIcons.Warning
                    else -> StorePointIcons.Package
                }
                val statusTone = when {
                    isOut -> HyperOsBadgeTone.Coral
                    isLow -> HyperOsBadgeTone.Amber
                    else -> HyperOsBadgeTone.Blue
                }

                HeroCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = HyperOsSquircleShape(16.dp),
                    border = null,
                    colors = HyperOsCardDefaults.cardColors(
                        containerColor = HyperOsTheme.colorScheme.surface
                    ),
                    elevation = HyperOsCardDefaults.cardElevation(defaultElevation = 0.dp),
                    onClick = {
                        selectedProduct = item
                        viewModel.playBeep()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HyperOsIconBadge(
                            icon = statusIcon,
                            tone = statusTone,
                            size = 38.dp,
                            iconSize = 18.dp,
                            cornerRadius = 11.dp
                        )

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = item.name,
                                fontWeight = FontWeight.SemiBold,
                                style = ExpressiveType.bodyMedium,
                                color = HyperOsTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.stockCount} ${item.baseUom} · ${item.barcode.ifEmpty { "No barcode" }}",
                                style = HyperOsTheme.typography.labelSmall.tabular,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "$curr${model.formattedPrice}",
                                style = ExpressiveType.titleSmall.tabular,
                                fontWeight = FontWeight.Black,
                                color = HyperOsTheme.colorScheme.primary,
                                maxLines = 1
                            )
                            if (isOut || isLow) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isOut) HyperOsTheme.colorScheme.errorContainer else roles.warningContainer
                                ) {
                                    Text(
                                        text = if (isOut) "OUT" else "LOW",
                                        style = HyperOsTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isOut) HyperOsTheme.colorScheme.onErrorContainer else roles.onWarningContainer,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = StorePointIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = HyperOsTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (paginatedWindow.hasMore) {
                item(key = "price_check_pagination_footer", contentType = "pagination_footer") {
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
