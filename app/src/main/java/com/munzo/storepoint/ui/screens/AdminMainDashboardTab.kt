package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveStaggeredEntrance
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.DailyDashboardMetricsCalculator
import com.munzo.storepoint.util.StockAlertSeverity
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal enum class StockAlertFilter {
    ALL,
    OUT_OF_STOCK,
    LOW_ONLY
}

@Composable
fun MainDashboardTab(
    storeConfig: StoreConfig?,
    transactions: List<Transaction>,
    transactionItems: List<TransactionItem>,
    products: List<Product>,
    categories: List<Category>,
    activeSession: CashierSession?,
    currencySymbol: String,
    lowStockThreshold: Int = DailyDashboardMetricsCalculator.DEFAULT_LOW_STOCK_THRESHOLD,
    expiryWarningDays: Int = DailyDashboardMetricsCalculator.DEFAULT_EXPIRY_WARNING_DAYS,
    returns: List<ReturnTransaction> = emptyList(),
    onRestockProduct: (Product) -> Unit,
    onEditProduct: (Product) -> Unit,
    onNavigateTab: (String) -> Unit,
    onOpenPosRegister: () -> Unit
) {
    val metrics = LocalAdaptiveMetrics.current
    var alertThreshold by remember(lowStockThreshold) { mutableIntStateOf(lowStockThreshold) }
    var alertFilter by remember { mutableStateOf(StockAlertFilter.ALL) }

    val snapshot = remember(transactions, transactionItems, products, categories, alertThreshold, expiryWarningDays, returns) {
        DailyDashboardMetricsCalculator.compute(
            transactions = transactions,
            transactionItems = transactionItems,
            products = products,
            categories = categories,
            lowStockThreshold = alertThreshold,
            expiryWarningDays = expiryWarningDays,
            returns = returns
        )
    }

    val filteredAlerts = remember(snapshot.lowStockAlerts, alertFilter) {
        when (alertFilter) {
            StockAlertFilter.ALL -> snapshot.lowStockAlerts
            StockAlertFilter.OUT_OF_STOCK -> snapshot.lowStockAlerts.filter { it.severity == StockAlertSeverity.OUT_OF_STOCK }
            StockAlertFilter.LOW_ONLY -> snapshot.lowStockAlerts.filter { it.severity != StockAlertSeverity.OUT_OF_STOCK }
        }
    }

    val currentLocale = LocalLocale.current.platformLocale
    val formattedDate = remember(currentLocale) {
        SimpleDateFormat("EEE, MMM d, yyyy", currentLocale).format(Date())
    }

    if (metrics.isExpandedWidth) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .hyperOsOverscrollVertical()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                ExpressiveStaggeredEntrance(index = 0) {
                    DailySalesHeroCard(
                        storeName = storeConfig?.storeName ?: stringResource(R.string.app_name),
                        formattedDate = formattedDate,
                        activeSession = activeSession,
                        sales = snapshot.sales,
                        currencySymbol = currencySymbol
                    )
                }
                ExpressiveStaggeredEntrance(index = 1) {
                    DailyPaymentBreakdownCard(
                        paymentBreakdown = snapshot.sales.paymentBreakdown,
                        currencySymbol = currencySymbol,
                        onViewFullAnalytics = { onNavigateTab("analytics") }
                    )
                }
                ExpressiveStaggeredEntrance(index = 2) {
                    DashboardQuickActionsRow(
                        onOpenPosRegister = onOpenPosRegister,
                        onOpenCatalog = { onNavigateTab("products") },
                        onOpenReceipts = { onNavigateTab("receipts") },
                        onOpenStockAudit = { onNavigateTab("movements") },
                        onOpenAnalytics = { onNavigateTab("analytics") },
                        onOpenSuppliers = { onNavigateTab("suppliers") }
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight()
                    .hyperOsOverscrollVertical()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                ExpressiveStaggeredEntrance(index = 1) {
                    LowStockAlertsSection(
                        alerts = filteredAlerts,
                        totalAlertCount = snapshot.lowStockAlerts.size,
                        outOfStockCount = snapshot.outOfStockCount,
                        lowStockCount = snapshot.lowStockCount,
                        healthyStockCount = snapshot.healthyStockCount,
                        totalTrackedProducts = snapshot.totalTrackedProducts,
                        alertThreshold = alertThreshold,
                        activeFilter = alertFilter,
                        currencySymbol = currencySymbol,
                        onSelectFilter = { alertFilter = it },
                        onSelectThreshold = { alertThreshold = it },
                        onRestockProduct = onRestockProduct,
                        onEditProduct = onEditProduct,
                        onViewAllCatalog = { onNavigateTab("products") }
                    )
                }
                ExpressiveStaggeredEntrance(index = 2) {
                    DashboardExpiryAlertsSection(
                        expiryAlerts = snapshot.expiryAlerts,
                        expiredCount = snapshot.expiredProductCount,
                        expiringSoonCount = snapshot.expiringSoonCount,
                        expiryWarningDays = expiryWarningDays,
                        onEditProduct = onEditProduct
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hyperOsOverscrollVertical()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
        ) {
            ExpressiveStaggeredEntrance(index = 0) {
                DailySalesHeroCard(
                    storeName = storeConfig?.storeName ?: stringResource(R.string.app_name),
                    formattedDate = formattedDate,
                    activeSession = activeSession,
                    sales = snapshot.sales,
                    currencySymbol = currencySymbol
                )
            }

            ExpressiveStaggeredEntrance(index = 1) {
                LowStockAlertsSection(
                    alerts = filteredAlerts,
                    totalAlertCount = snapshot.lowStockAlerts.size,
                    outOfStockCount = snapshot.outOfStockCount,
                    lowStockCount = snapshot.lowStockCount,
                    healthyStockCount = snapshot.healthyStockCount,
                    totalTrackedProducts = snapshot.totalTrackedProducts,
                    alertThreshold = alertThreshold,
                    activeFilter = alertFilter,
                    currencySymbol = currencySymbol,
                    onSelectFilter = { alertFilter = it },
                    onSelectThreshold = { alertThreshold = it },
                    onRestockProduct = onRestockProduct,
                    onEditProduct = onEditProduct,
                    onViewAllCatalog = { onNavigateTab("products") }
                )
            }

            ExpressiveStaggeredEntrance(index = 2) {
                DashboardExpiryAlertsSection(
                    expiryAlerts = snapshot.expiryAlerts,
                    expiredCount = snapshot.expiredProductCount,
                    expiringSoonCount = snapshot.expiringSoonCount,
                    expiryWarningDays = expiryWarningDays,
                    onEditProduct = onEditProduct
                )
            }

            ExpressiveStaggeredEntrance(index = 3) {
                DailyPaymentBreakdownCard(
                    paymentBreakdown = snapshot.sales.paymentBreakdown,
                    currencySymbol = currencySymbol,
                    onViewFullAnalytics = { onNavigateTab("analytics") }
                )
            }

            ExpressiveStaggeredEntrance(index = 4) {
                DashboardQuickActionsRow(
                    onOpenPosRegister = onOpenPosRegister,
                    onOpenCatalog = { onNavigateTab("products") },
                    onOpenReceipts = { onNavigateTab("receipts") },
                    onOpenStockAudit = { onNavigateTab("movements") },
                    onOpenAnalytics = { onNavigateTab("analytics") },
                    onOpenSuppliers = { onNavigateTab("suppliers") }
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardQuickActionsRow(
    onOpenPosRegister: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenReceipts: () -> Unit,
    onOpenStockAudit: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenSuppliers: () -> Unit
) {
    val tactile = rememberTactileFeedback()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Quick Shortcuts",
            style = HyperOsTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = HyperOsTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeroChip(
                text = "POS Register",
                icon = StorePointIcons.Store,
                color = HeroColor.Primary,
                variant = HeroChipVariant.Flat,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenPosRegister()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_open_pos_btn")
            )
            HeroChip(
                text = "Receipt History",
                icon = StorePointIcons.ReceiptText,
                color = HeroColor.Default,
                variant = HeroChipVariant.Flat,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenReceipts()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_open_receipts_btn")
            )
            HeroChip(
                text = "Stock Audit Log",
                icon = StorePointIcons.History,
                color = HeroColor.Default,
                variant = HeroChipVariant.Flat,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenStockAudit()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_open_movements_btn")
            )
            HeroChip(
                text = "Inventory Catalog",
                icon = StorePointIcons.Package,
                color = HeroColor.Default,
                variant = HeroChipVariant.Flat,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenCatalog()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            HeroChip(
                text = "Full Analytics",
                icon = StorePointIcons.ChartIncreasing,
                color = HeroColor.Default,
                variant = HeroChipVariant.Flat,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenAnalytics()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            HeroChip(
                text = "Suppliers & POs",
                icon = StorePointIcons.Truck,
                color = HeroColor.Default,
                variant = HeroChipVariant.Flat,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenSuppliers()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

internal fun formatDashboardCurrency(symbol: String, amount: Double): String {
    return "$symbol${String.format(Locale.US, "%,.2f", amount)}"
}

internal fun formatHourLabel(hour: Int): String = when {
    hour == 0 -> "12 AM"
    hour < 12 -> "$hour AM"
    hour == 12 -> "12 PM"
    else -> "${hour - 12} PM"
}
