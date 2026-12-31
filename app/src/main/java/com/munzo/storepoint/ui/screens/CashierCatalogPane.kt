package com.munzo.storepoint.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.effectiveHasGCash
import com.munzo.storepoint.data.effectiveHasLoad
import com.munzo.storepoint.data.effectiveHasMaya
import com.munzo.storepoint.data.hasAnyDigitalService
import com.munzo.storepoint.domain.CatalogIndexingEngine
import com.munzo.storepoint.domain.CatalogProductUiModel
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroInputVariant
import com.munzo.storepoint.ui.components.HeroSegmentedTabs
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.LazyPaginationFooter
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberOffThreadFilteredList
import com.munzo.storepoint.ui.components.rememberPaginatedGrid
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.layout.ScanSearchField
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.shakeOnTrigger
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun CashierCatalogPane(
    viewModel: StorePointViewModel,
    storeConfig: StoreConfig?,
    categories: List<Category>,
    products: List<Product>,
    categoryNameById: Map<Int, String>,
    cartQtyByProductId: Map<Int, Int> = emptyMap(),
    curr: String,
    isPortrait: Boolean,
    isProductsLoading: Boolean,
    isSensitiveDataVisible: Boolean,
    activeCatalogSection: Int,
    onCatalogSectionChange: (Int) -> Unit,
    searchQuery: String,
    debouncedSearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: Category?,
    onSelectCategory: (Category?) -> Unit,
    onOpenScanner: () -> Unit,
    onSelectProductForVariantPicker: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = LocalAdaptiveMetrics.current
    val tactile = rememberTactileFeedback()
    val catalogSnapshot by viewModel.catalogIndexSnapshot.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()

    val showDigitalCategory = storeConfig?.hasAnyDigitalService == true
    val digitalCategoryId = remember(categories) {
        categories.find {
            it.name.contains("GCash", ignoreCase = true) ||
                it.name.contains("Digital", ignoreCase = true)
        }?.id ?: categories.firstOrNull()?.id ?: 1
    }

    // Prefer off-thread pre-computed catalog UI models; only fall back synchronously on the very first cold frame
    val hasCatalogSnapshot = catalogSnapshot.items.isNotEmpty()
    val catalogModels = remember(hasCatalogSnapshot, catalogSnapshot.posStandardItems, products.isEmpty()) {
        if (hasCatalogSnapshot) {
            catalogSnapshot.posStandardItems
        } else if (products.isNotEmpty()) {
            CatalogIndexingEngine.buildSnapshot(products, categories, emptyList()).posStandardItems
        } else {
            emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(metrics.itemSpacing)
    ) {
        if (showDigitalCategory && !isPortrait) {
            HeroSegmentedTabs(
                items = listOf("Standard Products", "Digital Services"),
                selectedItem = if (activeCatalogSection == 0) "Standard Products" else "Digital Services",
                onItemSelected = { selected ->
                    onCatalogSectionChange(if (selected == "Standard Products") 0 else 1)
                },
                labelProvider = { it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )
        }

        if (activeCatalogSection == 1 && showDigitalCategory) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                DigitalServicesForm(
                    curr = curr,
                    initialService = "GCash",
                    initialNetwork = "Smart",
                    onAddProductToCart = { dynamicProduct ->
                        tactile.perform(TactileHapticRole.ScanSuccess)
                        viewModel.addToCart(dynamicProduct)
                    },
                    initialGCashBalance = storeConfig?.gcashBalance ?: 0.0,
                    mayaBalance = storeConfig?.mayaBalance ?: 0.0,
                    smartLoadBalance = storeConfig?.smartLoadBalance ?: 0.0,
                    globeLoadBalance = storeConfig?.globeLoadBalance ?: 0.0,
                    isSensitiveDataVisible = isSensitiveDataVisible,
                    hasGCash = storeConfig?.effectiveHasGCash ?: false,
                    hasMaya = storeConfig?.effectiveHasMaya ?: false,
                    hasLoad = storeConfig?.effectiveHasLoad ?: false,
                    defaultLoadFee = storeConfig?.loadServiceFee ?: 2.0,
                    defaultGcashFee = storeConfig?.gcashServiceFee ?: 10.0,
                    defaultMayaFee = storeConfig?.mayaServiceFee ?: 10.0,
                    defaultMayaBankFee = storeConfig?.mayaBankFee ?: 15.0,
                    digitalCategoryId = digitalCategoryId
                )
            }
        } else {
            // Adaptive Pill Search Bar with integrated camera trigger
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val searchCopy = ScanSearchField.copyFor(maxWidth)
                HeroInput(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = searchCopy.placeholder,
                            style = HyperOsTheme.typography.bodyMedium,
                            color = HeroUITheme.colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = StorePointIcons.Search,
                            contentDescription = "Search",
                            tint = HeroUITheme.colors.muted,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.minTouchTarget()
                                ) {
                                    Icon(
                                        imageVector = StorePointIcons.Close,
                                        contentDescription = "Clear search",
                                        tint = HeroUITheme.colors.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    tactile.perform(TactileHapticRole.Tap)
                                    onOpenScanner()
                                },
                                shape = CircleShape,
                                color = HeroUITheme.colors.accent.copy(alpha = 0.14f),
                                modifier = Modifier.minTouchTarget().testTag("barcode_cam_trigger")
                            ) {
                                Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = StorePointIcons.ScanBarcode,
                                        contentDescription = "Scan",
                                        tint = HeroUITheme.colors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    },
                    shape = HeroUITheme.radius.full,
                    variant = HeroInputVariant.Flat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("catalog_search_bar"),
                    singleLine = true
                )
            }

            // Category Filter Row
            val standardCategories = remember(categories) {
                categories.filterNot { cat ->
                    cat.name.contains("Digital", ignoreCase = true) ||
                        cat.name.contains("Service", ignoreCase = true)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hyperOsOverscrollHorizontal()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroChip(
                    text = "All",
                    variant = if (selectedCategory == null) HeroChipVariant.Solid else HeroChipVariant.Flat,
                    color = if (selectedCategory == null) HeroColor.Primary else HeroColor.Default,
                    onClick = { onSelectCategory(null) },
                    modifier = Modifier.testTag("cat_chip_all")
                )

                standardCategories.forEach { cat ->
                    val isSelected = selectedCategory?.id == cat.id
                    HeroChip(
                        text = cat.name,
                        icon = if (cat.iconBadge.isNotBlank()) getCategoryIconVector(cat.iconBadge) else null,
                        variant = if (isSelected) HeroChipVariant.Solid else HeroChipVariant.Flat,
                        color = if (isSelected) HeroColor.Primary else HeroColor.Default,
                        onClick = { onSelectCategory(cat) },
                        modifier = Modifier.testTag("cat_chip_${cat.id}")
                    )
                }
            }

            val effectiveQuery = debouncedSearchQuery.trim()
            if (effectiveQuery.isBlank()) {
                CashierQuickSellRibbon(
                    products = products,
                    curr = curr,
                    viewModel = viewModel,
                    variantsByProductId = catalogSnapshot.variantsByProductId,
                    precomputedQuickSellItems = catalogSnapshot.quickSellItems,
                    hasPrecomputedSnapshot = hasCatalogSnapshot,
                    onSelectProductForVariantPicker = onSelectProductForVariantPicker
                )
            }

            // Off-thread filtering over pre-normalized tokens (debounceMs = 0L since effectiveQuery is already debounced)
            val filteredModels = rememberOffThreadFilteredList(
                source = catalogModels,
                query = effectiveQuery,
                selectedCategory?.id,
                debounceMs = 0L
            ) { list, q ->
                CatalogIndexingEngine.filterCatalogModels(
                    items = list,
                    categoryId = selectedCategory?.id,
                    rawQuery = q
                )
            }

            val normEffectiveQuery = remember(effectiveQuery) {
                effectiveQuery.lowercase(java.util.Locale.ROOT)
            }
            val isDigitalSearch = remember(normEffectiveQuery) {
                normEffectiveQuery.isNotEmpty() && (
                    normEffectiveQuery.contains("gcash") ||
                        normEffectiveQuery.contains("g-cash") ||
                        normEffectiveQuery.contains("g cash") ||
                        normEffectiveQuery.contains("maya") ||
                        normEffectiveQuery.contains("load") ||
                        normEffectiveQuery.contains("smart") ||
                        normEffectiveQuery.contains("tnt") ||
                        normEffectiveQuery.contains("globe") ||
                        normEffectiveQuery.contains("tm")
                    )
            }

            when {
                isDigitalSearch -> {
                    val initialService = remember(normEffectiveQuery) {
                        when {
                            normEffectiveQuery.contains("gcash") ||
                                normEffectiveQuery.contains("g-cash") ||
                                normEffectiveQuery.contains("g cash") -> "GCash"
                            normEffectiveQuery.contains("maya") -> "Maya"
                            else -> "Load"
                        }
                    }
                    val initialNetwork = remember(normEffectiveQuery) {
                        when {
                            normEffectiveQuery.contains("smart") -> "Smart"
                            normEffectiveQuery.contains("tnt") -> "TNT"
                            normEffectiveQuery.contains("globe") -> "Globe"
                            normEffectiveQuery.contains("tm") -> "TM"
                            else -> "Smart"
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        DigitalServicesForm(
                            curr = curr,
                            initialService = initialService,
                            initialNetwork = initialNetwork,
                            onAddProductToCart = { dynamicProduct ->
                                tactile.perform(TactileHapticRole.ScanSuccess)
                                viewModel.addToCart(dynamicProduct)
                                onSearchQueryChange("")
                            },
                            initialGCashBalance = storeConfig?.gcashBalance ?: 0.0,
                            mayaBalance = storeConfig?.mayaBalance ?: 0.0,
                            smartLoadBalance = storeConfig?.smartLoadBalance ?: 0.0,
                            globeLoadBalance = storeConfig?.globeLoadBalance ?: 0.0,
                            isSensitiveDataVisible = isSensitiveDataVisible,
                            hasGCash = storeConfig?.effectiveHasGCash ?: false,
                            hasMaya = storeConfig?.effectiveHasMaya ?: false,
                            hasLoad = storeConfig?.effectiveHasLoad ?: false,
                            defaultLoadFee = storeConfig?.loadServiceFee ?: 2.0,
                            defaultGcashFee = storeConfig?.gcashServiceFee ?: 10.0,
                            defaultMayaFee = storeConfig?.mayaServiceFee ?: 10.0,
                            defaultMayaBankFee = storeConfig?.mayaBankFee ?: 15.0,
                            digitalCategoryId = digitalCategoryId
                        )
                    }
                }
                isProductsLoading -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = metrics.catalogMinCellWidth),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(8) { ShimmerProductCard() }
                    }
                }
                filteredModels.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HyperOsTheme.colorScheme.surfaceContainerLowest, HyperOsSquircleShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        ExpressiveEmptyState(
                            icon = StorePointIcons.Search,
                            title = "No matching products",
                            subtitle = "Ensure items are set up in the Admin catalog or adjust your search filter."
                        )
                    }
                }
                else -> {
                    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
                    val paginatedWindow = rememberPaginatedGrid(
                        items = filteredModels,
                        gridState = gridState,
                        resetKey = Pair(selectedCategory?.id, effectiveQuery)
                    )
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = metrics.catalogMinCellWidth),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f).hyperOsOverscrollVertical()
                    ) {
                        items(
                            items = paginatedWindow.visibleItems,
                            key = { it.id },
                            contentType = { "product" }
                        ) { model ->
                            CashierProductGridTile(
                                model = model,
                                inCartQty = cartQtyByProductId[model.id] ?: 0,
                                curr = curr,
                                lowStockThreshold = lowStockThreshold,
                                viewModel = viewModel,
                                onSelectForVariantPicker = { onSelectProductForVariantPicker(model.product) }
                            )
                        }
                        if (paginatedWindow.hasMore) {
                            item(
                                key = "pos_grid_pagination_footer",
                                span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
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
        }
    }
}

@Composable
private fun CashierProductGridTile(
    model: CatalogProductUiModel,
    inCartQty: Int,
    curr: String,
    lowStockThreshold: Int,
    viewModel: StorePointViewModel,
    onSelectForVariantPicker: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val intensity = LocalMotionIntensity.current
    var rejectShake by remember { mutableIntStateOf(0) }
    val item = model.product
    val isLowStock = item.trackInventory && item.stockCount in 1..lowStockThreshold
    val isOutOfStock = item.trackInventory && item.stockCount <= 0

    HeroCard(
        onClick = {
            if (isOutOfStock) {
                rejectShake++
                tactile.perform(TactileHapticRole.WarningReject)
                Toast.makeText(context, "${item.name} is out of stock", Toast.LENGTH_SHORT).show()
            } else if (model.uomCount > 1) {
                tactile.perform(TactileHapticRole.Tap)
                onSelectForVariantPicker()
            } else {
                tactile.perform(TactileHapticRole.ScanSuccess)
                viewModel.addToCart(item)
                viewModel.playBeep()
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .shakeOnTrigger(rejectShake, amplitude = 6f)
            .testTag("product_card_${item.id}"),
        shape = HeroUITheme.radius.lg,
        colors = HyperOsCardDefaults.cardColors(
            containerColor = when {
                isOutOfStock -> HyperOsTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.58f)
                inCartQty > 0 -> HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                else -> HyperOsTheme.colorScheme.surface
            }
        ),
        border = when {
            isOutOfStock -> BorderStroke(1.dp, HeroUITheme.colors.danger.copy(alpha = 0.42f))
            inCartQty > 0 -> BorderStroke(1.5.dp, HyperOsTheme.colorScheme.primary.copy(alpha = 0.65f))
            isLowStock -> BorderStroke(1.dp, HeroUITheme.colors.warning.copy(alpha = 0.52f))
            else -> null
        },
        elevation = HyperOsCardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    color = when {
                                        isOutOfStock -> HeroUITheme.colors.danger
                                        isLowStock -> HeroUITheme.colors.warning
                                        else -> HyperOsTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    },
                                    shape = CircleShape
                                )
                        )
                        Text(
                            text = model.categoryName.uppercase(java.util.Locale.ROOT),
                            style = HyperOsTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isOutOfStock) HeroUITheme.colors.muted.copy(alpha = 0.7f) else HyperOsTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AnimatedVisibility(
                            visible = inCartQty > 0,
                            enter = scaleIn(ExpressiveMotion.fastSpatial(intensity)) + fadeIn(ExpressiveMotion.fastEffects()),
                            exit = scaleOut(ExpressiveMotion.fastEffects()) + fadeOut(ExpressiveMotion.fastEffects())
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = HyperOsTheme.colorScheme.primary,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .elasticValuePop(inCartQty)
                                    .testTag("product_in_cart_badge_${item.id}")
                            ) {
                                Text(
                                    text = "×$inCartQty",
                                    style = ExpressiveType.labelSmall.tabular,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HyperOsTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isOutOfStock || isLowStock) {
                            HeroChip(
                                text = if (isOutOfStock) "OUT" else "LOW ${item.stockCount}",
                                variant = HeroChipVariant.Flat,
                                color = if (isOutOfStock) HeroColor.Danger else HeroColor.Warning
                            )
                        } else if (item.trackInventory && inCartQty == 0) {
                            Text(
                                text = "${item.stockCount}",
                                style = HyperOsTheme.typography.labelSmall.tabular,
                                fontWeight = FontWeight.SemiBold,
                                color = HeroUITheme.colors.muted
                            )
                        }
                    }
                }

                Text(
                    text = item.name,
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isOutOfStock) HeroUITheme.colors.muted else HyperOsTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$curr${model.formattedPrice}",
                        style = HyperOsTheme.typography.titleMedium.tabular,
                        fontWeight = FontWeight.Black,
                        color = if (isOutOfStock) HeroUITheme.colors.muted else HyperOsTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (model.uomCount > 1) {
                        Surface(
                            shape = HyperOsSquircleShape(8.dp),
                            color = HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "${model.uomCount} opt",
                                style = HyperOsTheme.typography.labelSmall.tabular,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    } else if (model.isGCash || model.isSmartOrTnt || model.isGlobeOrTm) {
                        IconButton(
                            onClick = {
                                try {
                                    if (model.isGCash) {
                                        val pkg = "com.globe.gcash.android"
                                        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                                        if (intent != null) {
                                            context.startActivity(intent)
                                        } else {
                                            val playIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                                            playIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            context.startActivity(playIntent)
                                        }
                                    } else {
                                        val ussd = if (model.isSmartOrTnt) "*343#" else "*100#"
                                        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                            data = Uri.parse("tel:" + Uri.encode(ussd))
                                        }
                                        context.startActivity(dialIntent)
                                    }
                                } catch (_: Exception) {
                                }
                            },
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Icon(
                                imageVector = StorePointIcons.ExternalLink,
                                contentDescription = "Launch payment app or dial USSD",
                                tint = HeroUITheme.colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else if (!isOutOfStock) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(
                                    color = if (inCartQty > 0) {
                                        HyperOsTheme.colorScheme.primary
                                    } else {
                                        HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = StorePointIcons.Plus,
                                contentDescription = null,
                                tint = if (inCartQty > 0) {
                                    HyperOsTheme.colorScheme.onPrimary
                                } else {
                                    HyperOsTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
            }
        }
    }
}
