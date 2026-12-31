package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.data.effectiveTaxLabel
import com.munzo.storepoint.data.isPhilippinesRegion
import com.munzo.storepoint.data.taxExemptSalesLabel
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.ExpressiveMetricCard
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale

@Composable
fun AnalyticsTab(
    transactions: List<Transaction>,
    transactionItems: List<TransactionItem>,
    sessions: List<CashierSession>,
    products: List<Product>,
    curr: String,
    gcashBalance: Double,
    smartLoadBalance: Double = 0.0,
    globeLoadBalance: Double = 0.0,
    storeConfig: StoreConfig? = null,
    viewModel: StorePointViewModel? = null,
    returns: List<ReturnTransaction> = emptyList()
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val colorScheme = HyperOsTheme.colorScheme
    val activeSales = remember(transactions) {
        transactions.filter {
            !it.status.equals("VOIDED", ignoreCase = true) &&
                !it.status.equals("CANCELLED", ignoreCase = true) &&
                !it.status.equals("REFUNDED", ignoreCase = true)
        }
    }
    val activeSaleIds = remember(activeSales) { activeSales.map { it.id }.toSet() }
    val activeSaleItems = remember(transactionItems, activeSaleIds) {
        transactionItems.filter { it.transactionId in activeSaleIds }
    }
    val partialRefundByTxId = remember(returns, activeSaleIds) {
        returns
            .filter { it.originalTransactionId in activeSaleIds }
            .groupBy { it.originalTransactionId }
            .mapValues { (_, list) -> StorePointRepository.roundMoney(list.sumOf { it.totalRefundAmount }) }
    }
    val itemsByTxId = remember(activeSaleItems) {
        activeSaleItems.groupBy { it.transactionId }
    }
    val totalRevenue = remember(activeSales, partialRefundByTxId) {
        StorePointRepository.roundMoney(
            activeSales.sumOf { tx ->
                val refunded = partialRefundByTxId[tx.id] ?: 0.0
                (tx.totalAmount - refunded).coerceAtLeast(0.0)
            }
        )
    }
    val totalProfit = remember(activeSales, itemsByTxId, partialRefundByTxId) {
        StorePointRepository.roundMoney(
            activeSales.sumOf { tx ->
                val txItems = itemsByTxId[tx.id].orEmpty()
                val rawCost = txItems.sumOf { it.cost * it.quantity }
                val refunded = partialRefundByTxId[tx.id] ?: 0.0
                val netTxRevenue = (tx.totalAmount - refunded).coerceAtLeast(0.0)
                val retainedRatio = if (tx.totalAmount > 0.0) {
                    (netTxRevenue / tx.totalAmount).coerceIn(0.0, 1.0)
                } else {
                    0.0
                }
                netTxRevenue - (rawCost * retainedRatio)
            }
        )
    }
    val totalVatCollected = remember(activeSales, partialRefundByTxId) {
        StorePointRepository.roundMoney(
            activeSales.sumOf { tx ->
                val refunded = partialRefundByTxId[tx.id] ?: 0.0
                val retainedRatio = if (tx.totalAmount > 0.0) {
                    ((tx.totalAmount - refunded).coerceAtLeast(0.0) / tx.totalAmount).coerceIn(0.0, 1.0)
                } else 0.0
                tx.taxAmount * retainedRatio
            }
        )
    }
    val totalVatExemptSales = remember(activeSales) {
        StorePointRepository.roundMoney(activeSales.sumOf { it.vatExemptSales })
    }
    val totalStatutoryAndOrderDiscounts = remember(activeSales, activeSaleItems) {
        val orderDiscounts = activeSales.sumOf { it.discountAmount }
        val lineDiscounts = activeSaleItems.sumOf { it.discountAmount }
        StorePointRepository.roundMoney(orderDiscounts + lineDiscounts)
    }
    val avgTransaction = if (activeSales.isNotEmpty()) StorePointRepository.roundMoney(totalRevenue / activeSales.size) else 0.0
    val stockSummary = viewModel?.catalogStockSummary?.collectAsState()?.value
    val lowStockCount = if (stockSummary != null && stockSummary.totalCount == products.size && products.isNotEmpty()) {
        stockSummary.lowStockCount
    } else {
        remember(products) { products.count { it.stockCount in 1..5 } }
    }
    val outOfStockCount = if (stockSummary != null && stockSummary.totalCount == products.size && products.isNotEmpty()) {
        stockSummary.outOfStockCount
    } else {
        remember(products) { products.count { it.stockCount <= 0 } }
    }

    val topProducts = remember(activeSaleItems) {
        activeSaleItems
            .groupBy { it.productName }
            .map { (name, items) ->
                val totalQty = items.sumOf { it.quantity }
                val totalSales = StorePointRepository.roundMoney(items.sumOf { (it.price * it.quantity - it.discountAmount).coerceAtLeast(0.0) })
                val totalProfitItem = StorePointRepository.roundMoney(items.sumOf { ((it.price * it.quantity - it.discountAmount).coerceAtLeast(0.0)) - (it.cost * it.quantity) })
                Triple(name, totalQty, Pair(totalSales, totalProfitItem))
            }
            .sortedByDescending { it.third.first }
            .take(5)
    }

    val expressive = expressiveColors()
    val taxCollectedLabel = "${storeConfig?.effectiveTaxLabel ?: "VAT"} Collected"
    val taxExemptLabel = storeConfig?.taxExemptSalesLabel ?: "VAT-Exempt Sales"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .hyperOsOverscrollVertical()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveMetricCard(
                modifier = Modifier.weight(1f),
                title = "Total Net Sales",
                value = "$curr${String.format(Locale.US, "%.2f", totalRevenue)}",
                icon = Icons.Default.TrendingUp,
                accentColor = colorScheme.primary
            )
            ExpressiveMetricCard(
                modifier = Modifier.weight(1f),
                title = "Earned Net Profit",
                value = "$curr${String.format(Locale.US, "%.2f", totalProfit)}",
                icon = Icons.Default.MonetizationOn,
                accentColor = expressive.success
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveMetricCard(
                modifier = Modifier.weight(1f),
                title = "Avg Basket Ticket Size",
                value = "$curr${String.format(Locale.US, "%.2f", avgTransaction)}",
                icon = Icons.Default.ShoppingBasket,
                accentColor = colorScheme.secondary
            )
            ExpressiveMetricCard(
                modifier = Modifier.weight(1f),
                title = "Low-Stock Warnings",
                value = "${lowStockCount + outOfStockCount} items",
                icon = Icons.Default.Warning,
                accentColor = if (outOfStockCount > 0) colorScheme.error else expressive.warning,
                subtitle = if (outOfStockCount > 0) "$outOfStockCount out of stock" else "$lowStockCount low stock"
            )
        }

        HeroCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("analytics_tax_summary_card"),
            colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
            shape = HyperOsSquircleShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (storeConfig?.isPhilippinesRegion == false) "Tax & Discount Summary" else "Tax & Statutory Discount Summary",
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(taxCollectedLabel, style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Text(
                            "$curr${String.format(Locale.US, "%.2f", totalVatCollected)}",
                            style = HyperOsTheme.typography.bodyMedium.tabular,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(taxExemptLabel, style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Text(
                            "$curr${String.format(Locale.US, "%.2f", totalVatExemptSales)}",
                            style = HyperOsTheme.typography.bodyMedium.tabular,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Discounts", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                        Text(
                            "$curr${String.format(Locale.US, "%.2f", totalStatutoryAndOrderDiscounts)}",
                            style = HyperOsTheme.typography.bodyMedium.tabular,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary
                        )
                    }
                }
            }
        }

        Text("Sales Revenue Trend Visualization", style = ExpressiveType.titleMedium, color = colorScheme.onSurface)
        InteractiveSalesTrendChart(activeSales, curr)

        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
            shape = HyperOsSquircleShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Top-Performing Product Rankings",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            "Best-selling catalog items ranked by volume & revenue",
                            style = HyperOsTheme.typography.bodySmall,
                            color = colorScheme.outline
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Leaderboard,
                        contentDescription = "Rankings",
                        tint = colorScheme.primary
                    )
                }

                if (topProducts.isEmpty()) {
                    ExpressiveEmptyState(
                        icon = Icons.Default.Leaderboard,
                        title = "No Sales Rankings Yet",
                        subtitle = "Complete register checkouts to see top-performing product leaderboards."
                    )
                } else {
                    topProducts.forEachIndexed { index, (productName, qtySold, salesProfit) ->
                        val (sales, profit) = salesProfit
                        val rankColor = when (index) {
                            0 -> expressive.rankGold
                            1 -> expressive.rankSilver
                            2 -> expressive.rankBronze
                            else -> colorScheme.onSurfaceVariant
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colorScheme.surfaceContainerHigh, HyperOsSquircleShape(16.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = CircleShape,
                                    color = rankColor.copy(alpha = 0.2f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "#${index + 1}",
                                            style = ExpressiveType.labelMedium.tabular,
                                            color = rankColor
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        productName,
                                        style = ExpressiveType.titleSmall,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "$qtySold units sold • Profit: $curr${String.format(Locale.US, "%.2f", profit)}",
                                        style = HyperOsTheme.typography.labelSmall.tabular,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                "$curr${String.format(Locale.US, "%.2f", sales)}",
                                style = ExpressiveType.titleMedium.tabular,
                                color = colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        AnalyticsExportEngineCard(
            context = context,
            storeConfig = storeConfig,
            transactions = transactions,
            sessions = sessions,
            products = products
        )

        val cfg = storeConfig
        if (cfg != null && cfg.isPhilippinesRegion) {
            AnalyticsDigitalFeeConfigCard(
                storeConfig = cfg,
                curr = curr,
                viewModel = viewModel
            )
        }

        AnalyticsShiftSessionsCard(
            sessions = sessions,
            curr = curr,
            currentLocale = currentLocale
        )
    }
}
