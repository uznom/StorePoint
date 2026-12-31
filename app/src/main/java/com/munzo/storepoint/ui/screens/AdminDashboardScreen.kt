package com.munzo.storepoint.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.User
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.layout.AdminNavMode
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.util.PdfExportUtil
import top.yukonga.miuix.kmp.basic.Scaffold

@Composable
fun AdminDashboardScreen(
    viewModel: StorePointViewModel,
    onBackToPOS: () -> Unit,
    onNavigateToInventoryPortal: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val metrics = LocalAdaptiveMetrics.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val isKioskActive by viewModel.isKioskModeActive.collectAsStateWithLifecycle()

    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsStateWithLifecycle()
    val expiryWarningDays by viewModel.expiryWarningDays.collectAsStateWithLifecycle()
    val catalogStockSummary by viewModel.catalogStockSummary.collectAsStateWithLifecycle()
    val productById by viewModel.productById.collectAsStateWithLifecycle()

    val lowStockAlertCount = catalogStockSummary.lowStockCount + catalogStockSummary.outOfStockCount

    var activeTab by remember { mutableStateOf("dashboard") }
    var showMoreNavSheet by remember { mutableStateOf(false) }
    var showReturnRefundDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTab != "dashboard") {
        activeTab = "dashboard"
    }

    var deleteConfirmType by remember { mutableStateOf<String?>(null) }
    var deleteConfirmId by remember { mutableStateOf<Any?>(null) }
    var deleteConfirmName by remember { mutableStateOf("") }

    var showProductDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var productToRestock by remember { mutableStateOf<Product?>(null) }
    var productForVariants by remember { mutableStateOf<Product?>(null) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showUserDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<User?>(null) }
    var showBulkProductionDialog by remember { mutableStateOf(false) }

    val curr = storeConfig?.currencySymbol ?: "₱"
    val isPhilippinesRegion = storeConfig?.countryCode?.equals(RegionCatalog.COUNTRY_PH, ignoreCase = true) ?: true
    val tabs = remember(isPhilippinesRegion) { adminTabDestinations(isPhilippinesRegion) }

    Scaffold(
        containerColor = HyperOsTheme.colorScheme.background,
        topBar = {
            AdminTopAppBar(
                viewModel = viewModel,
                isKioskActive = isKioskActive,
                onBackToPOS = onBackToPOS,
                onNavigateToInventoryPortal = onNavigateToInventoryPortal,
                onOpenBulkProduction = { showBulkProductionDialog = true },
                onExportReportPdf = {
                    storeConfig?.let { config ->
                        PdfExportUtil.exportSalesAndInventoryReportPdf(
                            context,
                            config,
                            viewModel.allTransactions.value,
                            products
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (metrics.adminNavMode == AdminNavMode.BottomBar) {
                AdminCompactBottomBar(
                    tabs = tabs,
                    activeTab = activeTab,
                    lowStockAlertCount = lowStockAlertCount,
                    onSelectTab = { activeTab = it },
                    onOpenMore = { showMoreNavSheet = true }
                )
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(HyperOsTheme.colorScheme.background)
        ) {
            if (metrics.adminNavMode != AdminNavMode.BottomBar) {
                AdminSideNavigationRail(
                    navMode = metrics.adminNavMode,
                    tabs = tabs,
                    activeTab = activeTab,
                    lowStockAlertCount = lowStockAlertCount,
                    onSelectTab = { activeTab = it }
                )
            }

            val reduceMotion = LocalReduceMotion.current
            val intensity = LocalMotionIntensity.current
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .padding(metrics.screenPadding)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { ExpressiveMotion.tabTransition(reduceMotion, intensity) },
                    label = "adminTabContent"
                ) { tabId ->
                    when (tabId) {
                        "dashboard" -> {
                            val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
                            val transactionItems by viewModel.allTransactionItems.collectAsStateWithLifecycle()
                            val returns by viewModel.allReturns.collectAsStateWithLifecycle()
                            MainDashboardTab(
                                storeConfig = storeConfig,
                                transactions = transactions,
                                transactionItems = transactionItems,
                                products = products,
                                categories = categories,
                                activeSession = activeSession,
                                currencySymbol = curr,
                                lowStockThreshold = lowStockThreshold,
                                expiryWarningDays = expiryWarningDays,
                                returns = returns,
                                onRestockProduct = { productToRestock = it },
                                onEditProduct = {
                                    editingProduct = it
                                    showProductDialog = true
                                },
                                onNavigateTab = { activeTab = it },
                                onOpenPosRegister = onBackToPOS
                            )
                        }
                        "analytics" -> {
                            val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
                            val transactionItems by viewModel.allTransactionItems.collectAsStateWithLifecycle()
                            val sessions by viewModel.allCashierSessions.collectAsStateWithLifecycle()
                            val returns by viewModel.allReturns.collectAsStateWithLifecycle()
                            AnalyticsTab(
                                transactions = transactions,
                                transactionItems = transactionItems,
                                sessions = sessions,
                                products = products,
                                curr = curr,
                                gcashBalance = storeConfig?.gcashBalance ?: 0.0,
                                smartLoadBalance = storeConfig?.smartLoadBalance ?: 0.0,
                                globeLoadBalance = storeConfig?.globeLoadBalance ?: 0.0,
                                storeConfig = storeConfig,
                                viewModel = viewModel,
                                returns = returns
                            )
                        }
                        "products" -> ProductsTab(
                            products = products,
                            categories = categories,
                            curr = curr,
                            onEdit = {
                                editingProduct = it
                                showProductDialog = true
                            },
                            onDelete = { id ->
                                val item = productById[id] ?: products.find { it.id == id }
                                deleteConfirmName = item?.name ?: "Product #$id"
                                deleteConfirmId = id
                                deleteConfirmType = "product"
                            },
                            onAddClick = {
                                editingProduct = null
                                showProductDialog = true
                            },
                            onRestockClick = { productToRestock = it },
                            onVariantsClick = { productForVariants = it },
                            viewModel = viewModel
                        )
                        "receipts" -> ReceiptHistoryContent(
                            viewModel = viewModel,
                            curr = curr,
                            onRequestReturn = { showReturnRefundDialog = true }
                        )
                        "movements" -> InventoryMovementAuditTab(viewModel = viewModel)
                        "audits" -> AdminAuditLogsTab(
                            viewModel = viewModel,
                            curr = curr,
                            onRequestReturn = { showReturnRefundDialog = true }
                        )
                        "suki" -> AdminSukiCreditTab(viewModel = viewModel, curr = curr)
                        "suppliers" -> SuppliersAndPurchasesTab(viewModel = viewModel)
                        "categories" -> CategoriesTab(
                            categories = categories,
                            onDelete = { id ->
                                val item = categories.find { it.id == id }
                                deleteConfirmName = item?.name ?: "Category #$id"
                                deleteConfirmId = id
                                deleteConfirmType = "category"
                            },
                            onAddClick = {
                                editingCategory = null
                                showCategoryDialog = true
                            },
                            onEditClick = {
                                editingCategory = it
                                showCategoryDialog = true
                            }
                        )
                        "users" -> {
                            val users by viewModel.allUsers.collectAsStateWithLifecycle()
                            UsersTab(
                                users = users,
                                onDelete = { name ->
                                    deleteConfirmName = name
                                    deleteConfirmId = name
                                    deleteConfirmType = "user"
                                },
                                onAddClick = {
                                    editingUser = null
                                    showUserDialog = true
                                },
                                onEdit = { usr ->
                                    editingUser = usr
                                    showUserDialog = true
                                },
                                onPrintBadge = { usr ->
                                    val config = storeConfig ?: StoreConfig(
                                        id = 1,
                                        storeName = "StorePoint POS",
                                        currencySymbol = "₱",
                                        taxPercentage = 12.0
                                    )
                                    PdfExportUtil.exportCashierBadgePdf(
                                        context = context,
                                        storeConfig = config,
                                        username = usr.username,
                                        role = usr.role,
                                        barcodeId = usr.barcodeId
                                    )
                                },
                                viewModel = viewModel
                            )
                        }
                        "calendar" -> CalendarTab(viewModel = viewModel)
                        "security" -> SecurityTab(viewModel)
                        "about" -> AboutScreenContent(viewModel = viewModel, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }

        if (showMoreNavSheet) {
            AdminMoreNavigationSheet(
                moreTabs = tabs.drop(4),
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
                onDismiss = { showMoreNavSheet = false }
            )
        }

        if (deleteConfirmType != null) {
            AdminDeleteConfirmDialog(
                targetName = deleteConfirmName,
                onConfirm = {
                    val id = deleteConfirmId
                    when (deleteConfirmType) {
                        "product" -> if (id is Int) viewModel.deleteProduct(id)
                        "category" -> if (id is Int) viewModel.deleteCategory(id)
                        "user" -> if (id is String) viewModel.deleteUser(id)
                    }
                    deleteConfirmType = null
                },
                onDismiss = { deleteConfirmType = null }
            )
        }

        if (showProductDialog) {
            ProductCrudDialog(
                editingProduct = editingProduct,
                categories = categories,
                allProducts = products,
                onSwitchEditingProduct = { switched -> editingProduct = switched },
                onDismiss = { showProductDialog = false },
                onSubmit = { name, categoryId, price, stock, barcode, expirationDate,
                             hasStick10s, priceStick10s, hasStick20s, priceStick20s, hasReam, priceReam, hasMasterCase, priceMasterCase,
                             hasCustomUom, customUomName, customUomMultiplier, customUomPrice,
                             barcode10s, barcode20s, barcodeReam, barcodeMasterCase, barcodeCustomUom, cost, baseUom, trackInventory,
                             isBnpcEligible, isVatExempt ->
                    val prod = (editingProduct ?: Product(
                        name = name,
                        categoryId = categoryId,
                        price = price,
                        stockCount = stock,
                        barcode = barcode,
                        expirationDate = expirationDate,
                        cost = cost,
                        baseUom = baseUom,
                        trackInventory = trackInventory,
                        isBnpcEligible = isBnpcEligible,
                        isVatExempt = isVatExempt
                    )).copy(
                        name = name,
                        categoryId = categoryId,
                        price = price,
                        stockCount = stock,
                        barcode = barcode,
                        expirationDate = expirationDate,
                        hasStick10s = hasStick10s,
                        priceStick10s = priceStick10s,
                        hasStick20s = hasStick20s,
                        priceStick20s = priceStick20s,
                        hasReam = hasReam,
                        priceReam = priceReam,
                        hasMasterCase = hasMasterCase,
                        priceMasterCase = priceMasterCase,
                        hasCustomUom = hasCustomUom,
                        customUomName = customUomName,
                        customUomMultiplier = customUomMultiplier,
                        customUomPrice = customUomPrice,
                        barcode10s = barcode10s,
                        barcode20s = barcode20s,
                        barcodeReam = barcodeReam,
                        barcodeMasterCase = barcodeMasterCase,
                        barcodeCustomUom = barcodeCustomUom,
                        cost = cost,
                        baseUom = baseUom,
                        trackInventory = trackInventory,
                        isBnpcEligible = isBnpcEligible,
                        isVatExempt = isVatExempt
                    )
                    viewModel.saveProduct(prod)
                    showProductDialog = false
                }
            )
        }

        val prodToRestockLocal = productToRestock
        if (prodToRestockLocal != null) {
            ReceiveInventoryDialog(
                product = prodToRestockLocal,
                currencySymbol = curr,
                drawerCash = viewModel.getCurrentDrawerCash(),
                onDismiss = { productToRestock = null },
                onConfirm = { qty, multiplier, totalCost, payFromDrawer ->
                    viewModel.restockProductWithUom(
                        product = prodToRestockLocal,
                        quantity = qty,
                        multiplier = multiplier,
                        totalCost = totalCost,
                        payFromDrawer = payFromDrawer
                    )
                    productToRestock = null
                }
            )
        }

        if (showCategoryDialog) {
            AdminCategoryCrudDialog(
                editingCategory = editingCategory,
                onSave = { cat ->
                    viewModel.saveCategory(cat)
                    showCategoryDialog = false
                },
                onDismiss = { showCategoryDialog = false }
            )
        }

        if (showUserDialog) {
            AdminUserCrudDialog(
                editingUser = editingUser,
                onSave = { user ->
                    viewModel.saveUser(user)
                    showUserDialog = false
                },
                onDismiss = { showUserDialog = false }
            )
        }

        val variantProduct = productForVariants
        if (variantProduct != null) {
            ProductVariantsDialog(
                product = variantProduct,
                viewModel = viewModel,
                onDismiss = { productForVariants = null }
            )
        }

        if (showBulkProductionDialog) {
            BulkProductionDialog(
                viewModel = viewModel,
                onDismiss = { showBulkProductionDialog = false }
            )
        }

        if (showReturnRefundDialog) {
            ReturnRefundDialog(
                viewModel = viewModel,
                onDismiss = { showReturnRefundDialog = false }
            )
        }
    }
}
