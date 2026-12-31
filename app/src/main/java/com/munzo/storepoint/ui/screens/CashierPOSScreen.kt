package com.munzo.storepoint.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.data.effectiveHasGCash
import com.munzo.storepoint.data.effectiveHasLoad
import com.munzo.storepoint.data.effectiveHasMaya
import com.munzo.storepoint.data.hasAnyDigitalService
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.UiMessageSeverity
import com.munzo.storepoint.ui.components.rememberDebouncedQuery
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.APP_VERSION
import com.munzo.storepoint.util.PendingDigitalService
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Scaffold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CashierPOSScreen(
    viewModel: StorePointViewModel,
    onAdminDashboardNavigate: () -> Unit,
    onLogout: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val metrics = LocalAdaptiveMetrics.current
    var isDrawerOpen by remember { mutableStateOf(false) }

    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val cartItems by viewModel.cart.collectAsStateWithLifecycle()
    val parkedList by viewModel.parkedTransactions.collectAsStateWithLifecycle()
    val pendingPrintJobs by viewModel.pendingPrintJobs.collectAsStateWithLifecycle()
    val isScannerOpen by viewModel.isScannerOpen.collectAsStateWithLifecycle()
    val isKioskActive by viewModel.isKioskModeActive.collectAsStateWithLifecycle()
    val selectedCartUoms by viewModel.selectedCartUoms.collectAsStateWithLifecycle()
    val cartItemDiscounts by viewModel.cartItemDiscounts.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()
    val catalogStockSummary by viewModel.catalogStockSummary.collectAsStateWithLifecycle()
    val restoredLineCount by viewModel.restoredCartLineCountFlow.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    val debouncedSearchQuery = rememberDebouncedQuery(searchQuery)
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    val categoryNameById = remember(categories) { categories.associate { it.id to it.name } }
    var activePortraitTab by remember { mutableIntStateOf(0) }
    var activeCatalogSection by remember { mutableIntStateOf(0) }

    // Reactive restored-basket notice
    var showRestoredNotice by remember { mutableStateOf(false) }
    var displayedRestoredCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(restoredLineCount) {
        if (restoredLineCount > 0) {
            displayedRestoredCount = restoredLineCount
            showRestoredNotice = true
            viewModel.acknowledgeCartRestore()
        }
    }
    LaunchedEffect(showRestoredNotice) {
        if (showRestoredNotice) {
            delay(4000)
            showRestoredNotice = false
        }
    }

    val isProductsLoading = products.isEmpty() && categories.isEmpty()

    // Dialog states
    var showShiftStartDialog by remember { mutableStateOf(false) }
    var showShiftCloseDialog by remember { mutableStateOf(false) }
    var showActiveShiftLogoutWarning by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showParkDialog by remember { mutableStateOf(false) }
    var showParkedTxDialog by remember { mutableStateOf(false) }
    var showReceiptDialog by remember { mutableStateOf(false) }
    var showReturnRefundDialog by remember { mutableStateOf(false) }
    var showBulkProductionDialog by remember { mutableStateOf(false) }
    var showDrawerCashInOutDialog by remember { mutableStateOf(false) }
    var showSukiTabDialog by remember { mutableStateOf(false) }
    var showPrintQueueDialog by remember { mutableStateOf(false) }
    var showXReadingDialog by remember { mutableStateOf(false) }
    var showReceiptHistoryDialog by remember { mutableStateOf(false) }
    var showFastCashierSwitchDialog by remember { mutableStateOf(false) }
    var productForVariantPicker by remember { mutableStateOf<Product?>(null) }
    var productForDiscountDialog by remember { mutableStateOf<Product?>(null) }
    var lastScannedBarcodeFeedback by remember { mutableStateOf<String?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showCallAdminDialog by remember { mutableStateOf(false) }
    var showTerminalAppsDialog by remember { mutableStateOf(false) }
    var showPostCheckoutDigitalDialog by remember { mutableStateOf(false) }
    var pendingDigitalServices by remember { mutableStateOf<List<PendingDigitalService>>(emptyList()) }
    var lastCompletedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var lastCompletedItems by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    var checkoutPulseTrigger by remember { mutableIntStateOf(0) }

    // Shift drawer inputs
    var initialCashInput by remember { mutableStateOf("100.00") }
    var initialGCashInput by remember { mutableStateOf("0.00") }
    var initialMayaInput by remember { mutableStateOf("0.00") }
    var initialSmartLoadInput by remember { mutableStateOf("0.00") }
    var initialGlobeLoadInput by remember { mutableStateOf("0.00") }

    // Scanner & Park inputs
    var scannerQuantityInput by remember { mutableStateOf("1") }
    var manualBarcodeInput by remember { mutableStateOf("") }
    var parkNoteInput by remember { mutableStateOf("") }

    val curr = storeConfig?.currencySymbol ?: "₱"
    val isSensitiveDataVisible = true
    val checkedCartItems = remember { mutableStateMapOf<Int, Boolean>() }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showClearCartConfirm by remember { mutableStateOf(false) }
    var longPressedCartItem by remember { mutableStateOf<Product?>(null) }
    var itemPendingDelete by remember { mutableStateOf<Product?>(null) }

    val activeCartItems by remember(cartItems, checkedCartItems) {
        derivedStateOf { cartItems.filter { checkedCartItems[it.first.id] != false } }
    }
    val cartQtyByProductId by remember(cartItems) {
        derivedStateOf {
            buildMap {
                cartItems.forEach { (product, qty) ->
                    put(product.id, (get(product.id) ?: 0) + qty)
                }
            }
        }
    }
    val effectiveTaxLabel = remember(storeConfig?.taxLabel) {
        storeConfig?.let { com.munzo.storepoint.data.RegionCatalog.normalizeTaxLabel(it.taxLabel) }
            ?: com.munzo.storepoint.data.RegionCatalog.TAX_LABEL_VAT
    }
    val isTaxInclusive = storeConfig?.isTaxInclusive ?: true
    val doubleTaxRate = remember(storeConfig?.taxPercentage, effectiveTaxLabel) {
        com.munzo.storepoint.data.RegionCatalog.effectiveTaxRate(
            storeConfig?.taxPercentage ?: 12.0,
            effectiveTaxLabel
        )
    }
    val grossCartTotal = remember(activeCartItems, selectedCartUoms, cartItemDiscounts) {
        activeCartItems.sumOf {
            val uom = selectedCartUoms[it.first.id] ?: UomOption("Base Unit", 1, it.first.price)
            val discount = cartItemDiscounts[it.first.id] ?: 0.0
            (uom.price - discount).coerceAtLeast(0.0) * it.second
        }
    }
    val taxAmount = remember(grossCartTotal, doubleTaxRate, isTaxInclusive) {
        when {
            doubleTaxRate <= 0.0 -> 0.0
            isTaxInclusive -> StorePointRepository.calculateVatFromInclusive(grossCartTotal, doubleTaxRate)
            else -> StorePointRepository.calculateExclusiveTax(grossCartTotal, doubleTaxRate)
        }
    }
    val subtotal = remember(grossCartTotal, doubleTaxRate, isTaxInclusive) {
        when {
            doubleTaxRate <= 0.0 -> StorePointRepository.roundMoney(grossCartTotal)
            isTaxInclusive -> StorePointRepository.calculateVatableSalesFromInclusive(grossCartTotal, doubleTaxRate)
            else -> StorePointRepository.roundMoney(grossCartTotal)
        }
    }
    val totalAmount = remember(grossCartTotal, taxAmount, doubleTaxRate, isTaxInclusive) {
        if (!isTaxInclusive && doubleTaxRate > 0.0) {
            StorePointRepository.roundMoney(grossCartTotal + taxAmount)
        } else {
            StorePointRepository.roundMoney(grossCartTotal)
        }
    }
    val totalCartUnits = remember(cartItems) { cartItems.sumOf { it.second } }

    LaunchedEffect(activeSession, storeConfig) {
        if (activeSession == null) {
            showShiftStartDialog = true
            storeConfig?.let {
                initialGCashInput = String.format(Locale.US, "%.2f", it.gcashBalance)
                initialMayaInput = String.format(Locale.US, "%.2f", it.mayaBalance)
                initialSmartLoadInput = String.format(Locale.US, "%.2f", it.smartLoadBalance)
                initialGlobeLoadInput = String.format(Locale.US, "%.2f", it.globeLoadBalance)
            }
        } else {
            showShiftStartDialog = false
        }
    }

    // Hands-free USB / Bluetooth HID hardware barcode scanner capture
    LaunchedEffect(Unit) {
        viewModel.hidBarcodeScans.collect { scannedBarcode ->
            if (activeSession != null && !showPaymentDialog && !showShiftStartDialog && !showShiftCloseDialog) {
                tactile.perform(TactileHapticRole.ScanSuccess)
                viewModel.handleBarcodeScan(scannedBarcode, applyCooldown = true)
            }
        }
    }

    val hotkeyModifier = Modifier.onKeyEvent { keyEvent ->
        if (keyEvent.type == KeyEventType.KeyDown) {
            when (keyEvent.key) {
                Key.F4 -> {
                    if (cartItems.isNotEmpty()) {
                        parkNoteInput = "Parked at ${SimpleDateFormat("HH:mm", Locale.US).format(Date())}"
                        showParkDialog = true
                    } else {
                        viewModel.emitUiMessage("Nothing to park. Cart is empty.", UiMessageSeverity.WARNING)
                    }
                    true
                }
                Key.F9 -> {
                    if (activeCartItems.isNotEmpty() && activeSession != null) {
                        showPaymentDialog = true
                    } else if (activeSession == null) {
                        viewModel.emitUiMessage("Shift session must be active to pay.", UiMessageSeverity.WARNING)
                    } else {
                        viewModel.emitUiMessage("No checked items in cart to checkout.", UiMessageSeverity.WARNING)
                    }
                    true
                }
                else -> false
            }
        } else {
            false
        }
    }

    BackHandler(enabled = isDrawerOpen || searchQuery.isNotEmpty()) {
        if (isDrawerOpen) {
            isDrawerOpen = false
        } else if (searchQuery.isNotEmpty()) {
            searchQuery = ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(hotkeyModifier)
    ) {
        Scaffold(
            containerColor = HyperOsTheme.colorScheme.background,
            topBar = {
                val lowStockAlertCount = catalogStockSummary.lowStockCount + catalogStockSummary.outOfStockCount
                CashierTopAppBar(
                    viewModel = viewModel,
                    isKioskActive = isKioskActive,
                    storeName = storeConfig?.storeName ?: "StorePoint POS",
                    activeUser = activeUser,
                    parkedCount = parkedList.size,
                    pendingPrintCount = pendingPrintJobs.size,
                    lowStockAlertCount = lowStockAlertCount,
                    onOpenDrawer = { isDrawerOpen = true },
                    onAdminDashboardNavigate = onAdminDashboardNavigate,
                    onCallAdmin = { showCallAdminDialog = true },
                    onReturns = { showReturnRefundDialog = true },
                    onParked = { showParkedTxDialog = true },
                    onPrintQueue = { showPrintQueueDialog = true },
                    onTerminalApps = { showTerminalAppsDialog = true },
                    onAbout = { showAboutDialog = true }
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .background(HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
            ) {
                    val isPortrait = maxWidth < 650.dp
                    val showDigital = storeConfig?.hasAnyDigitalService == true

                    val catalogContent: @Composable () -> Unit = {
                        CashierCatalogPane(
                            viewModel = viewModel,
                            storeConfig = storeConfig,
                            categories = categories,
                            products = products,
                            categoryNameById = categoryNameById,
                            cartQtyByProductId = cartQtyByProductId,
                            curr = curr,
                            isPortrait = isPortrait,
                            isProductsLoading = isProductsLoading,
                            isSensitiveDataVisible = isSensitiveDataVisible,
                            activeCatalogSection = activeCatalogSection,
                            onCatalogSectionChange = { idx ->
                                activeCatalogSection = idx
                                if (isPortrait) activePortraitTab = idx + 1
                            },
                            searchQuery = searchQuery,
                            debouncedSearchQuery = debouncedSearchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            selectedCategory = selectedCategory,
                            onSelectCategory = { selectedCategory = it },
                            onOpenScanner = { viewModel.isScannerOpen.value = true },
                            onSelectProductForVariantPicker = { productForVariantPicker = it }
                        )
                    }

                    val registerContent: @Composable () -> Unit = {
                        CashierCartPane(
                            viewModel = viewModel,
                            products = products,
                            categoryNameById = categoryNameById,
                            cartItems = cartItems,
                            activeCartItems = activeCartItems,
                            checkedCartItems = checkedCartItems,
                            selectedCartUoms = selectedCartUoms,
                            cartItemDiscounts = cartItemDiscounts,
                            scannerQuantityInput = scannerQuantityInput,
                            onScannerQuantityChange = { scannerQuantityInput = it },
                            manualBarcodeInput = manualBarcodeInput,
                            onManualBarcodeChange = { manualBarcodeInput = it },
                            curr = curr,
                            doubleTaxRate = doubleTaxRate,
                            taxLabel = effectiveTaxLabel,
                            isTaxInclusive = isTaxInclusive,
                            subtotal = subtotal,
                            taxAmount = taxAmount,
                            totalAmount = totalAmount,
                            hasActiveSession = activeSession != null,
                            checkoutPulseTrigger = checkoutPulseTrigger,
                            onOpenScanner = { viewModel.isScannerOpen.value = true },
                            onRequestBulkDelete = { showBulkDeleteConfirm = true },
                            onRequestClearCart = { showClearCartConfirm = true },
                            onLongPressCartItem = { longPressedCartItem = it },
                            onRequestItemDelete = { itemPendingDelete = it },
                            onRequestItemDiscount = { productForDiscountDialog = it },
                            onRequestPark = {
                                parkNoteInput = "Parked Note #${parkedList.size + 1}"
                                showParkDialog = true
                            },
                            onRequestCharge = { showPaymentDialog = true }
                        )
                    }

                    if (isPortrait) {
                        CashierCompactWorkspace(
                            showDigital = showDigital,
                            activePortraitTab = activePortraitTab,
                            cartLineCount = cartItems.size,
                            totalItemUnits = totalCartUnits,
                            totalAmount = totalAmount,
                            curr = curr,
                            canCharge = activeCartItems.isNotEmpty() && activeSession != null,
                            onSelectPortraitTab = { tabIdx, catalogSection ->
                                activePortraitTab = tabIdx
                                if (catalogSection != null) activeCatalogSection = catalogSection
                            },
                            onQuickCharge = { showPaymentDialog = true },
                            registerContent = registerContent,
                            catalogContent = catalogContent
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            val catalogWeight = metrics.posCatalogWeight.coerceIn(0.50f, 0.65f)
                            val registerWeight = 1f - catalogWeight
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(catalogWeight)
                            ) {
                                catalogContent()
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(registerWeight)
                            ) {
                                registerContent()
                            }
                        }
                    }
                }
            }

            // --- Dialog Hosts ---
            if (showShiftStartDialog) {
                CashierShiftStartDialog(
                    storeConfig = storeConfig,
                    curr = curr,
                    initialCashInput = initialCashInput,
                    onInitialCashChange = { initialCashInput = it },
                    initialGCashInput = initialGCashInput,
                    onInitialGCashChange = { initialGCashInput = it },
                    initialMayaInput = initialMayaInput,
                    onInitialMayaChange = { initialMayaInput = it },
                    initialSmartLoadInput = initialSmartLoadInput,
                    onInitialSmartLoadChange = { initialSmartLoadInput = it },
                    initialGlobeLoadInput = initialGlobeLoadInput,
                    onInitialGlobeLoadChange = { initialGlobeLoadInput = it },
                    onConfirmStart = {
                        viewModel.startCashierShift(
                            startingCash = initialCashInput.toDoubleOrNull() ?: 0.0,
                            startingGCash = if (storeConfig?.effectiveHasGCash == true) initialGCashInput.toDoubleOrNull() ?: 0.0 else null,
                            startingMaya = if (storeConfig?.effectiveHasMaya == true) initialMayaInput.toDoubleOrNull() ?: 0.0 else null,
                            startingSmartLoad = if (storeConfig?.effectiveHasLoad == true) initialSmartLoadInput.toDoubleOrNull() ?: 0.0 else null,
                            startingGlobeLoad = if (storeConfig?.effectiveHasLoad == true) initialGlobeLoadInput.toDoubleOrNull() ?: 0.0 else null
                        )
                        showShiftStartDialog = false
                    }
                )
            }

            if (showShiftCloseDialog) {
                val session = activeSession
                if (session != null) {
                    CashierShiftCloseCoordinator(
                        session = session,
                        storeConfig = storeConfig,
                        viewModel = viewModel,
                        onDismiss = { showShiftCloseDialog = false },
                        onShiftClosed = {
                            showShiftCloseDialog = false
                            tactile.perform(TactileHapticRole.ConfirmSuccess)
                            viewModel.emitUiMessage("Shift closed and reconciled successfully.", UiMessageSeverity.SUCCESS)
                        }
                    )
                } else {
                    showShiftCloseDialog = false
                }
            }

            if (showActiveShiftLogoutWarning) {
                ActiveShiftLogoutWarningDialog(
                    activeSession = activeSession,
                    activeUser = activeUser,
                    onReconcileNow = {
                        showActiveShiftLogoutWarning = false
                        showShiftCloseDialog = true
                    },
                    onAdminForceLogout = {
                        showActiveShiftLogoutWarning = false
                        viewModel.logout()
                        onLogout()
                    },
                    onDismiss = { showActiveShiftLogoutWarning = false }
                )
            }

            if (isScannerOpen) {
                BarcodeScannerDialog(
                    products = products,
                    title = "Continuous Barcode Scanner",
                    instruction = "Point camera at barcodes. Items are scanned and added continuously.",
                    continuous = true,
                    lastScannedBarcode = lastScannedBarcodeFeedback,
                    onBarcodeScanned = { barcode ->
                        val norm = barcode.trim().lowercase()
                        val variantMatch = viewModel.variantBarcodeIndex.value[norm]
                        val match = if (variantMatch != null) {
                            viewModel.productById.value[variantMatch.productId]
                                ?: products.find { it.id == variantMatch.productId }
                        } else {
                            viewModel.productBarcodeIndex.value[norm]
                                ?: products.find { it.barcode.equals(barcode.trim(), ignoreCase = true) }
                        }
                        lastScannedBarcodeFeedback = when {
                            match != null && variantMatch != null -> "${match.name} (${variantMatch.variantName}) (+1)"
                            match != null -> "${match.name} (+1)"
                            else -> barcode
                        }
                        tactile.perform(if (match != null) TactileHapticRole.ScanSuccess else TactileHapticRole.WarningReject)
                        viewModel.handleBarcodeScan(barcode, applyCooldown = true)
                    },
                    onDismiss = {
                        viewModel.isScannerOpen.value = false
                        lastScannedBarcodeFeedback = null
                    }
                )
            }

            if (showParkDialog) {
                ParkSaleDialog(
                    parkNoteInput = parkNoteInput,
                    onParkNoteChange = { parkNoteInput = it },
                    onConfirmPark = {
                        viewModel.parkActiveTransaction(parkNoteInput.trim())
                        showParkDialog = false
                    },
                    onDismiss = { showParkDialog = false }
                )
            }

            if (showParkedTxDialog) {
                ResumeParkedTransactionsDialog(
                    parkedList = parkedList,
                    onResume = { id ->
                        viewModel.resumeParkedTransaction(id) { showParkedTxDialog = false }
                    },
                    onDelete = { id -> viewModel.deleteParkedTransaction(id) },
                    onDismiss = { showParkedTxDialog = false }
                )
            }

            itemPendingDelete?.let { productToDelete ->
                CartItemRemoveConfirmDialog(
                    product = productToDelete,
                    onConfirm = {
                        viewModel.removeFromCart(productToDelete)
                        checkedCartItems[productToDelete.id] = false
                        itemPendingDelete = null
                    },
                    onDismiss = { itemPendingDelete = null }
                )
            }

            if (showBulkDeleteConfirm) {
                val checkedQty = cartItems.count { checkedCartItems[it.first.id] != false }
                CartBulkDeleteConfirmDialog(
                    checkedCount = checkedQty,
                    onConfirm = {
                        cartItems.filter { checkedCartItems[it.first.id] != false }.forEach { (p, _) ->
                            viewModel.removeFromCart(p)
                            checkedCartItems[p.id] = false
                        }
                        showBulkDeleteConfirm = false
                    },
                    onDismiss = { showBulkDeleteConfirm = false }
                )
            }

            if (showClearCartConfirm && cartItems.isNotEmpty()) {
                CartClearAllConfirmDialog(
                    itemCount = cartItems.size,
                    totalUnits = cartItems.sumOf { it.second },
                    onConfirm = {
                        viewModel.clearCart()
                        checkedCartItems.clear()
                        showClearCartConfirm = false
                    },
                    onDismiss = { showClearCartConfirm = false }
                )
            }

            longPressedCartItem?.let { product ->
                val qty = cartItems.find { it.first.id == product.id }?.second ?: 0
                val activeUom = selectedCartUoms[product.id] ?: UomOption("Base Unit", 1, product.price)
                CartLongPressUomDialog(
                    product = product,
                    qty = qty,
                    activeUom = activeUom,
                    uomsList = viewModel.getActiveUomsForProduct(product),
                    curr = curr,
                    onSelectUom = { option -> viewModel.selectCartUom(product.id, option) },
                    onDismiss = { longPressedCartItem = null }
                )
            }

            if (showCallAdminDialog) {
                CashierCallAdminDialog(
                    activeUser = activeUser,
                    onDismiss = { showCallAdminDialog = false }
                )
            }

            if (showPaymentDialog) {
                CashierPaymentDialog(
                    totalAmount = totalAmount,
                    subtotal = subtotal,
                    taxAmount = taxAmount,
                    activeCartItems = activeCartItems,
                    curr = curr,
                    viewModel = viewModel,
                    onDismiss = { showPaymentDialog = false },
                    onCheckoutSuccess = { tx, items, pendingServices ->
                        tactile.perform(TactileHapticRole.ConfirmSuccess)
                        checkoutPulseTrigger++
                        pendingDigitalServices = pendingServices
                        lastCompletedTransaction = tx
                        lastCompletedItems = items
                        showPaymentDialog = false
                        showReceiptDialog = true
                    }
                )
            }

            val receiptTx = lastCompletedTransaction
            if (showReceiptDialog && receiptTx != null) {
                CashierReceiptDialog(
                    transaction = receiptTx,
                    items = lastCompletedItems,
                    pendingDigitalServices = pendingDigitalServices,
                    curr = curr,
                    viewModel = viewModel,
                    storeConfig = storeConfig,
                    onDismiss = {
                        showReceiptDialog = false
                        lastCompletedTransaction = null
                        lastCompletedItems = emptyList()
                    },
                    onOpenDigitalServices = {
                        showReceiptDialog = false
                        showPostCheckoutDigitalDialog = true
                    }
                )
            }

            if (showPostCheckoutDigitalDialog && pendingDigitalServices.isNotEmpty()) {
                CashierPostCheckoutDigitalDialog(
                    pendingDigitalServices = pendingDigitalServices,
                    curr = curr,
                    onDismiss = {
                        showPostCheckoutDigitalDialog = false
                        pendingDigitalServices = emptyList()
                        lastCompletedTransaction = null
                        lastCompletedItems = emptyList()
                    },
                    onAllCompleted = {
                        showPostCheckoutDigitalDialog = false
                        pendingDigitalServices = emptyList()
                        lastCompletedTransaction = null
                        lastCompletedItems = emptyList()
                    }
                )
            }

            if (showTerminalAppsDialog) {
                CashierTerminalAppsDialog(onDismiss = { showTerminalAppsDialog = false })
            }

            productForVariantPicker?.let { product ->
                CashierVariantPickerDialog(
                    product = product,
                    curr = curr,
                    viewModel = viewModel,
                    onDismiss = { productForVariantPicker = null }
                )
            }

            productForDiscountDialog?.let { prod ->
                val activeUom = selectedCartUoms[prod.id] ?: UomOption("Base Unit", 1, prod.price)
                val currentDiscount = cartItemDiscounts[prod.id] ?: 0.0
                CashierItemDiscountDialog(
                    product = prod,
                    activeUom = activeUom,
                    currentDiscount = currentDiscount,
                    curr = curr,
                    viewModel = viewModel,
                    onDismiss = { productForDiscountDialog = null }
                )
            }

            if (showReturnRefundDialog) {
                ReturnRefundDialog(viewModel = viewModel, onDismiss = { showReturnRefundDialog = false })
            }

            if (showBulkProductionDialog) {
                BulkProductionDialog(viewModel = viewModel, onDismiss = { showBulkProductionDialog = false })
            }

            if (showDrawerCashInOutDialog) {
                DrawerCashInOutDialog(viewModel = viewModel, onDismiss = { showDrawerCashInOutDialog = false })
            }

            if (showSukiTabDialog) {
                CashierSukiTabDialog(viewModel = viewModel, curr = curr, onDismiss = { showSukiTabDialog = false })
            }

            if (showPrintQueueDialog) {
                PrintQueueDialog(viewModel = viewModel, onDismiss = { showPrintQueueDialog = false })
            }

            if (showXReadingDialog) {
                ShiftXReadingDialog(viewModel = viewModel, curr = curr, onDismiss = { showXReadingDialog = false })
            }

            if (showReceiptHistoryDialog) {
                ReceiptHistoryDialog(
                    viewModel = viewModel,
                    curr = curr,
                    onRequestReturn = { showReturnRefundDialog = true },
                    onDismiss = { showReceiptHistoryDialog = false }
                )
            }

            if (showFastCashierSwitchDialog) {
                FastCashierSwitchDialog(viewModel = viewModel, onDismiss = { showFastCashierSwitchDialog = false })
            }

            if (showAboutDialog) {
                CashierAboutDialog(appVersion = APP_VERSION, onDismiss = { showAboutDialog = false })
            }

        CashierRestoredCartOverlay(
            visible = showRestoredNotice,
            restoredLineCount = displayedRestoredCount
        )

        // HyperOS smooth overlay navigation drawer (replaces Material 3 ModalNavigationDrawer)
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = fadeIn(ExpressiveMotion.fastEffects()),
            exit = fadeOut(ExpressiveMotion.fastEffects())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isDrawerOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = slideInHorizontally(ExpressiveMotion.defaultSpatial()) { -it },
            exit = slideOutHorizontally(ExpressiveMotion.fastEffects()) { -it }
        ) {
            CashierDrawerContent(
                storeConfig = storeConfig,
                activeUser = activeUser,
                activeSession = activeSession,
                curr = curr,
                isSensitiveDataVisible = isSensitiveDataVisible,
                viewModel = viewModel,
                onCloseDrawer = { isDrawerOpen = false },
                onFastCashierSwitch = { showFastCashierSwitchDialog = true },
                onCashInOut = { showDrawerCashInOutDialog = true },
                onSukiTab = { showSukiTabDialog = true },
                onXReading = { showXReadingDialog = true },
                onReceiptHistory = { showReceiptHistoryDialog = true },
                onReturns = { showReturnRefundDialog = true },
                onBulkProduction = { showBulkProductionDialog = true },
                onCallAdmin = { showCallAdminDialog = true },
                onAdminDashboardNavigate = onAdminDashboardNavigate,
                onRequestShiftClose = { showShiftCloseDialog = true },
                onRequestLogout = {
                    if (activeSession != null) {
                        showActiveShiftLogoutWarning = true
                    } else {
                        viewModel.logout()
                        onLogout()
                    }
                },
                onShowAbout = { showAboutDialog = true }
            )
        }
    }
}
