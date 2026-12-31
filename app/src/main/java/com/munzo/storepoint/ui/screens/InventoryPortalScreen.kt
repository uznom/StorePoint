package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveWidthClass
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSegmentedTabs
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.LazyPaginationFooter
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.MiuixDropdownMenuItem
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberExpressiveWidthClass
import com.munzo.storepoint.ui.components.rememberOffThreadFilteredList
import com.munzo.storepoint.ui.components.rememberPaginatedList
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun InventoryPortalScreen(
    viewModel: StorePointViewModel,
    onLogout: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()

    val curr = storeConfig?.currencySymbol ?: "₱"
    var selectedPortalTab by remember { mutableStateOf(0) } // 0: Price Checker, 1: Stocktake Audit, 2: Quick Share
    var showBulkProductionDialog by remember { mutableStateOf(false) }
    var showReceiveDialogForProduct by remember { mutableStateOf<Product?>(null) }
    var showProductPickerForReceive by remember { mutableStateOf(false) }

    var showPortalOverflowMenu by remember { mutableStateOf(false) }

    val canNavigateBackToAdmin = onBack != null && activeUser?.role == "ADMIN"
    androidx.activity.compose.BackHandler(enabled = selectedPortalTab != 0 || canNavigateBackToAdmin) {
        if (selectedPortalTab != 0) {
            selectedPortalTab = 0
        } else if (canNavigateBackToAdmin) {
            onBack?.invoke()
        }
    }

    Scaffold(
        containerColor = HyperOsTheme.colorScheme.background,
        topBar = {
            Surface(
                color = HyperOsTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canNavigateBackToAdmin) {
                        IconButton(
                            onClick = { onBack?.invoke() },
                            modifier = Modifier
                                .minTouchTarget()
                                .testTag("portal_back_to_admin_btn")
                        ) {
                            Icon(
                                StorePointIcons.ArrowLeft,
                                contentDescription = "Back to Admin",
                                tint = HyperOsTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = storeConfig?.storeName ?: "StorePoint",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Inventory",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    val widthClass = rememberExpressiveWidthClass()
                    val showLabels = widthClass != ExpressiveWidthClass.COMPACT

                    if (showLabels) {
                        HeroButton(
                            onClick = { showProductPickerForReceive = true },
                            modifier = Modifier.testTag("portal_receive_stock_btn"),
                            text = "Receive Stock",
                            icon = StorePointIcons.PackagePlus,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Flat,
                            size = HeroSize.Sm
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    } else {
                        IconButton(
                            onClick = { showProductPickerForReceive = true },
                            modifier = Modifier
                                .minTouchTarget()
                                .testTag("portal_receive_stock_btn")
                        ) {
                            Icon(
                                StorePointIcons.PackagePlus,
                                contentDescription = "Receive Stock",
                                tint = HyperOsTheme.colorScheme.primary
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                showPortalOverflowMenu = true
                            },
                            modifier = Modifier
                                .minTouchTarget()
                                .testTag("portal_more_btn")
                        ) {
                            Icon(
                                imageVector = StorePointIcons.MoreVertical,
                                contentDescription = "More Inventory Actions",
                                tint = HyperOsTheme.colorScheme.onSurface
                            )
                        }
                        MiuixDropdownMenu(
                            expanded = showPortalOverflowMenu,
                            onDismissRequest = { showPortalOverflowMenu = false }
                        ) {
                            MiuixDropdownMenuItem(
                                text = "Repackage / BOM",
                                leadingIcon = StorePointIcons.Factory,
                                onClick = {
                                    showPortalOverflowMenu = false
                                    tactile.perform(TactileHapticRole.Tap)
                                    showBulkProductionDialog = true
                                },
                                modifier = Modifier.testTag("portal_bulk_production_btn")
                            )
                            MiuixDropdownMenuItem(
                                text = "Quick Share",
                                leadingIcon = StorePointIcons.Share,
                                onClick = {
                                    showPortalOverflowMenu = false
                                    tactile.perform(TactileHapticRole.Tap)
                                    viewModel.shareInventoryViaQuickShare(context)
                                },
                                modifier = Modifier.testTag("portal_quick_share_btn")
                            )
                            HorizontalDivider(
                                color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            MiuixDropdownMenuItem(
                                text = "Sign Out",
                                leadingIcon = StorePointIcons.LogOut,
                                tint = HyperOsTheme.colorScheme.error,
                                onClick = {
                                    showPortalOverflowMenu = false
                                    tactile.perform(TactileHapticRole.Tap)
                                    viewModel.logout()
                                    onLogout()
                                },
                                modifier = Modifier.testTag("portal_logout_btn")
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        val widthClass = rememberExpressiveWidthClass()
        val isCompact = widthClass == ExpressiveWidthClass.COMPACT

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (isCompact) Dp.Unspecified else 1100.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isCompact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroChip(
                            text = "Auditor: ${activeUser?.username?.uppercase() ?: "STAFF"}",
                            variant = HeroChipVariant.Flat,
                            color = HeroColor.Primary
                        )

                        HeroSegmentedTabs(
                            items = listOf("Price Check", "Stocktake", "Quick Share"),
                            selectedItem = when (selectedPortalTab) {
                                0 -> "Price Check"
                                1 -> "Stocktake"
                                else -> "Quick Share"
                            },
                            onItemSelected = { item ->
                                tactile.perform(TactileHapticRole.Tap)
                                selectedPortalTab = when (item) {
                                    "Price Check" -> 0
                                    "Stocktake" -> 1
                                    else -> 2
                                }
                            },
                            labelProvider = { it },
                            iconProvider = { item ->
                                when (item) {
                                    "Price Check" -> StorePointIcons.ScanBarcode
                                    "Stocktake" -> StorePointIcons.ClipboardCheck
                                    else -> StorePointIcons.Share
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_segmented_tabs")
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroChip(
                            text = "Auditor: ${activeUser?.username?.uppercase() ?: "STAFF"}",
                            variant = HeroChipVariant.Flat,
                            color = HeroColor.Primary
                        )

                        HeroSegmentedTabs(
                            items = listOf("Price Check", "Stocktake Audit", "Quick Share"),
                            selectedItem = when (selectedPortalTab) {
                                0 -> "Price Check"
                                1 -> "Stocktake Audit"
                                else -> "Quick Share"
                            },
                            onItemSelected = { item ->
                                tactile.perform(TactileHapticRole.Tap)
                                selectedPortalTab = when (item) {
                                    "Price Check" -> 0
                                    "Stocktake Audit" -> 1
                                    else -> 2
                                }
                            },
                            labelProvider = { it },
                            iconProvider = { item ->
                                when (item) {
                                    "Price Check" -> StorePointIcons.ScanBarcode
                                    "Stocktake Audit" -> StorePointIcons.ClipboardCheck
                                    else -> StorePointIcons.Share
                                }
                            },
                            modifier = Modifier.testTag("portal_segmented_tabs")
                        )
                    }
                }

                AnimatedContent(
                    targetState = selectedPortalTab,
                    transitionSpec = { ExpressiveMotion.tabTransition(reduceMotion, intensity) },
                    label = "portal_content"
                ) { tabIndex ->
                    when (tabIndex) {
                        0 -> InventoryPriceCheckerTab(
                            products = products,
                            categories = categories,
                            curr = curr,
                            viewModel = viewModel,
                            onReceiveProduct = { showReceiveDialogForProduct = it }
                        )
                        1 -> InventoryStocktakeAuditTab(
                            products = products,
                            categories = categories,
                            curr = curr,
                            viewModel = viewModel,
                            onReceiveProduct = { showReceiveDialogForProduct = it }
                        )
                        2 -> InventoryQuickShareHubTab(
                            viewModel = viewModel,
                            totalProducts = products.size,
                            totalCategories = categories.size
                        )
                    }
                }
            }
        }
    }

    val prod = showReceiveDialogForProduct
    if (prod != null) {
        val drawerCash = viewModel.getCurrentDrawerCash()
        ReceiveInventoryDialog(
            product = prod,
            currencySymbol = curr,
            drawerCash = drawerCash,
            onDismiss = { showReceiveDialogForProduct = null },
            onConfirm = { quantity, multiplier, totalCost, payFromDrawer ->
                viewModel.restockProductWithUom(
                    product = prod,
                    quantity = quantity,
                    multiplier = multiplier,
                    totalCost = totalCost,
                    payFromDrawer = payFromDrawer,
                    onPayoutError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
                showReceiveDialogForProduct = null
            }
        )
    }

    if (showProductPickerForReceive) {
        var pickerQuery by remember { mutableStateOf("") }
        val pickerFiltered = rememberOffThreadFilteredList(
            source = products,
            query = pickerQuery
        ) { list, q ->
            val trimmed = q.trim()
            if (trimmed.isEmpty()) list
            else list.filter {
                it.name.contains(trimmed, ignoreCase = true) ||
                    it.barcode.contains(trimmed, ignoreCase = true) ||
                    it.barcode10s.contains(trimmed, ignoreCase = true) ||
                    it.barcode20s.contains(trimmed, ignoreCase = true) ||
                    it.barcodeReam.contains(trimmed, ignoreCase = true) ||
                    it.barcodeMasterCase.contains(trimmed, ignoreCase = true) ||
                    it.barcodeCustomUom.contains(trimmed, ignoreCase = true)
            }
        }
        val pickerListState = rememberLazyListState()
        val pickerWindow = rememberPaginatedList(
            items = pickerFiltered,
            listState = pickerListState,
            resetKey = pickerQuery
        )
        ExpressiveAlertDialog(
            onDismissRequest = { showProductPickerForReceive = false },
            adaptiveSheetOnCompact = true,
            scrollable = false,
            icon = {
                Icon(
                    StorePointIcons.PackagePlus,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.primary
                )
            },
            title = { Text("Select Product to Receive Stock") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroInput(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        label = { Text("Search product name or barcode") },
                        leadingIcon = { Icon(StorePointIcons.Search, null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receive_picker_search_input")
                    )
                    LazyColumn(
                        state = pickerListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .hyperOsOverscrollVertical(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            items = pickerWindow.visibleItems,
                            key = { it.id },
                            contentType = { "receive_picker_product" }
                        ) { item ->
                            HeroCard(
                                onClick = {
                                    showProductPickerForReceive = false
                                    showReceiveDialogForProduct = item
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = HyperOsSquircleShape(14.dp),
                                colors = HyperOsCardDefaults.cardColors(
                                    containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.name,
                                            fontWeight = FontWeight.Bold,
                                            style = HyperOsTheme.typography.bodyMedium,
                                            color = HyperOsTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "Stock: ${item.stockCount} ${item.baseUom} • Barcode: ${item.barcode.ifEmpty { "N/A" }}",
                                            style = HyperOsTheme.typography.labelSmall,
                                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        StorePointIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (pickerWindow.hasMore) {
                            item(key = "receive_picker_footer", contentType = "pagination_footer") {
                                LazyPaginationFooter(
                                    shownCount = pickerWindow.visibleItems.size,
                                    totalCount = pickerWindow.totalCount,
                                    onLoadMore = pickerWindow.onLoadMore
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                HeroTextButton(onClick = { showProductPickerForReceive = false }) { Text("Close") }
            }
        )
    }

    if (showBulkProductionDialog) {
        BulkProductionDialog(
            viewModel = viewModel,
            onDismiss = { showBulkProductionDialog = false }
        )
    }
}
