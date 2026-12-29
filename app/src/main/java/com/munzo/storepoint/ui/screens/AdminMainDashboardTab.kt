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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveStaggeredEntrance
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.DailyDashboardMetricsCalculator
import com.munzo.storepoint.util.StockAlertSeverity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal enum class StockAlertFilter {
    ALL,
    OUT_OF_STOCK,
    LOW_ONLY
}

/**
 * Primary Material 3 overview dashboard displaying real-time daily sales totals,
 * payment channel breakdown, hourly sales pulse, and actionable low-stock product alerts.
 */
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

    val currentLocale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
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
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenPosRegister()
                },
                label = { Text("POS Register", maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.PointOfSale,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_open_pos_btn")
            )
            AssistChip(
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenReceipts()
                },
                label = { Text("Receipt History", maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_open_receipts_btn")
            )
            AssistChip(
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenStockAudit()
                },
                label = { Text("Stock Audit Log", maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_open_movements_btn")
            )
            AssistChip(
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenCatalog()
                },
                label = { Text("Inventory Catalog", maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Inventory,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            AssistChip(
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenAnalytics()
                },
                label = { Text("Full Analytics", maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Assessment,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            AssistChip(
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onOpenSuppliers()
                },
                label = { Text("Suppliers & POs", maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.LocalShipping,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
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
