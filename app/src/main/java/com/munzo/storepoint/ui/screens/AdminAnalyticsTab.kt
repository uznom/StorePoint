package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.*
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.*
import com.munzo.storepoint.ui.theme.*
import com.munzo.storepoint.util.PdfExportUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Analytics and Financial Reporting Page
@Composable
fun AnalyticsTab(
    transactions: List<Transaction>,
    transactionItems: List<com.munzo.storepoint.data.TransactionItem>,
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

    // Top-performing products calculation (accounting for per-line discounts)
    val topProducts = remember(activeSaleItems) {
        activeSaleItems
            .groupBy { it.productName }
            .map { (name, items) ->
                val totalQty = items.sumOf { it.quantity }
                val totalSales = StorePointRepository.roundMoney(items.sumOf { (it.price * it.quantity - it.discountAmount).coerceAtLeast(0.0) })
                val totalProfitItem = StorePointRepository.roundMoney(items.sumOf { ((it.price * it.quantity - it.discountAmount).coerceAtLeast(0.0)) - (it.cost * it.quantity) })
                Triple(name, totalQty, Pair(totalSales, totalProfitItem))
            }
            .sortedByDescending { it.third.first } // Ranked by sales revenue
            .take(5)
    }

    val expressive = expressiveColors()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // High-level cards row 1: Revenue & Profits
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveMetricCard(
                modifier = Modifier.weight(1f),
                title = "Total Net Sales",
                value = "$curr${String.format(Locale.US, "%.2f", totalRevenue)}",
                icon = Icons.Default.TrendingUp,
                accentColor = MaterialTheme.colorScheme.primary
            )

            ExpressiveMetricCard(
                modifier = Modifier.weight(1f),
                title = "Earned Net Profit",
                value = "$curr${String.format(Locale.US, "%.2f", totalProfit)}",
                icon = Icons.Default.MonetizationOn,
                accentColor = expressive.success
            )
        }

        // High-level cards row 2: Average Basket & Stock Warnings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveMetricCard(
                modifier = Modifier.weight(1f),
                title = "Avg Basket Ticket Size",
                value = "$curr${String.format(Locale.US, "%.2f", avgTransaction)}",
                icon = Icons.Default.ShoppingBasket,
                accentColor = MaterialTheme.colorScheme.secondary
            )

            ExpressiveMetricCard(
                modifier = Modifier.weight(1f),
                title = "Low-Stock Warnings",
                value = "${lowStockCount + outOfStockCount} items",
                icon = Icons.Default.Warning,
                accentColor = if (outOfStockCount > 0) MaterialTheme.colorScheme.error else expressive.warning,
                subtitle = if (outOfStockCount > 0) "$outOfStockCount out of stock" else "$lowStockCount low stock"
            )
        }

        // PH Tax & Statutory Discounts Summary Card
        HeroCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("analytics_tax_summary_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tax & Statutory Discount Summary",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("VAT Collected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "$curr${String.format(Locale.US, "%.2f", totalVatCollected)}",
                            style = MaterialTheme.typography.bodyMedium.tabular,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("VAT-Exempt Sales", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "$curr${String.format(Locale.US, "%.2f", totalVatExemptSales)}",
                            style = MaterialTheme.typography.bodyMedium.tabular,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Discounts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "$curr${String.format(Locale.US, "%.2f", totalStatutoryAndOrderDiscounts)}",
                            style = MaterialTheme.typography.bodyMedium.tabular,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Sales Revenue Trend Plot
        Text("Sales Revenue Trend Visualization", style = ExpressiveType.titleMedium)
        InteractiveSalesTrendChart(activeSales, curr)

        // Top-Performing Product Rankings
        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(24.dp)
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
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Best-selling catalog items ranked by volume & revenue",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Leaderboard,
                        contentDescription = "Rankings",
                        tint = MaterialTheme.colorScheme.primary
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
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(16.dp))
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
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "$qtySold units sold • Profit: $curr${String.format(Locale.US, "%.2f", profit)}",
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                "$curr${String.format(Locale.US, "%.2f", sales)}",
                                style = ExpressiveType.titleMedium.tabular,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // PDF & CSV Export Engine (PdfExportUtil)
        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "PDF & CSV Financial Export Engine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Export print-ready audit PDFs and spreadsheet CSV sheets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }

                // 1) Sales Summary Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sales Summaries", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("Daily transactions, payment methods & VAT tax breakdown", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroButton(
                            onClick = {
                                storeConfig?.let { cfg ->
                                    PdfExportUtil.exportSalesAndInventoryReportPdf(context, cfg, transactions, products)
                                }
                            },
                            modifier = Modifier.testTag("export_sales_pdf_btn"),
                            text = "PDF",
                            icon = Icons.Default.PictureAsPdf,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Bordered,
                            size = HeroSize.Sm
                        )

                        HeroButton(
                            onClick = {
                                storeConfig?.let { cfg ->
                                    PdfExportUtil.exportSalesSummaryCsv(context, cfg, transactions)
                                }
                            },
                            modifier = Modifier.testTag("export_sales_csv_btn"),
                            text = "CSV",
                            icon = Icons.Default.Description,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Sm
                        )
                    }
                }

                HeroDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // 2) Daily Register Journal Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Register Journals", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("Cashier shift sessions, starting floats, drawer cash counts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroButton(
                            onClick = {
                                storeConfig?.let { cfg ->
                                    PdfExportUtil.exportDailyRegisterJournalPdf(context, cfg, sessions)
                                }
                            },
                            modifier = Modifier.testTag("export_journal_pdf_btn"),
                            text = "PDF",
                            icon = Icons.Default.PictureAsPdf,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Bordered,
                            size = HeroSize.Sm
                        )

                        HeroButton(
                            onClick = {
                                storeConfig?.let { cfg ->
                                    PdfExportUtil.exportDailyRegisterJournalCsv(context, cfg, sessions)
                                }
                            },
                            modifier = Modifier.testTag("export_journal_csv_btn"),
                            text = "CSV",
                            icon = Icons.Default.Description,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Sm
                        )
                    }
                }

                HeroDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // 3) Inventory Valuation Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Inventory Valuation Reports", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("Asset valuation (COGS vs Retail), stock quantities & profit margins", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroButton(
                            onClick = {
                                storeConfig?.let { cfg ->
                                    PdfExportUtil.exportInventoryValuationPdf(context, cfg, products)
                                }
                            },
                            modifier = Modifier.testTag("export_inventory_pdf_btn"),
                            text = "PDF",
                            icon = Icons.Default.PictureAsPdf,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Bordered,
                            size = HeroSize.Sm
                        )

                        HeroButton(
                            onClick = {
                                storeConfig?.let { cfg ->
                                    PdfExportUtil.exportInventoryValuationCsv(context, cfg, products)
                                }
                            },
                            modifier = Modifier.testTag("export_inventory_csv_btn"),
                            text = "CSV",
                            icon = Icons.Default.Description,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Sm
                        )
                    }
                }
            }
        }

        // Digital Service Charges Configuration Card
        var showEditFeesDialog by remember { mutableStateOf(false) }
        var editLoadFee by remember(storeConfig) { mutableStateOf(String.format(Locale.US, "%.2f", storeConfig?.loadServiceFee ?: 2.0)) }
        var editGcashFee by remember(storeConfig) { mutableStateOf(String.format(Locale.US, "%.2f", storeConfig?.gcashServiceFee ?: 10.0)) }
        var editMayaFee by remember(storeConfig) { mutableStateOf(String.format(Locale.US, "%.2f", storeConfig?.mayaServiceFee ?: 10.0)) }
        var editMayaBankFee by remember(storeConfig) { mutableStateOf(String.format(Locale.US, "%.2f", storeConfig?.mayaBankFee ?: 15.0)) }

        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PriceChange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Digital Service Fee Configuration",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Custom fee tuning for GCash tiers, Maya transfers & prepaid load",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    HeroButton(
                        onClick = {
                            editLoadFee = String.format(Locale.US, "%.2f", storeConfig?.loadServiceFee ?: 2.0)
                            editGcashFee = String.format(Locale.US, "%.2f", storeConfig?.gcashServiceFee ?: 10.0)
                            editMayaFee = String.format(Locale.US, "%.2f", storeConfig?.mayaServiceFee ?: 10.0)
                            editMayaBankFee = String.format(Locale.US, "%.2f", storeConfig?.mayaBankFee ?: 15.0)
                            showEditFeesDialog = true
                        },
                        modifier = Modifier.testTag("edit_digital_fees_btn"),
                        text = "Tune Fees",
                        icon = Icons.Default.Edit,
                        color = HeroColor.Primary,
                        variant = HeroButtonVariant.Flat,
                        size = HeroSize.Sm
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Prepaid Load Fee Pill
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Prepaid Load", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(Locale.US, "%.2f", storeConfig?.loadServiceFee ?: 2.0)}",
                                style = ExpressiveType.titleSmall.tabular,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("per load transaction", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // GCash Fee Pill
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("GCash Tier Fee", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(Locale.US, "%.2f", storeConfig?.gcashServiceFee ?: 10.0)}",
                                style = ExpressiveType.titleSmall.tabular,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("per ₱1,000 bracket", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Maya Fee Pill
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Maya Transfer Fee", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$curr${String.format(Locale.US, "%.2f", storeConfig?.mayaServiceFee ?: 10.0)}",
                                style = ExpressiveType.titleSmall.tabular,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("Bank: $curr${String.format(Locale.US, "%.2f", storeConfig?.mayaBankFee ?: 15.0)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (showEditFeesDialog) {
            ExpressiveAlertDialog(
                onDismissRequest = { showEditFeesDialog = false },
                adaptiveSheetOnCompact = true,
                icon = {
                    Icon(
                        imageVector = Icons.Default.PriceChange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = { Text("Tune Digital Service Charges", style = ExpressiveType.headlineSmall) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Set default store convenience fees for mobile load, GCash brackets, and Maya transfers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HeroInput(
                            value = editLoadFee,
                            onValueChange = { editLoadFee = it },
                            label = { Text("Prepaid Load Charge ($curr)") },
                            supportingText = { Text("Default customer surcharge (e.g. ₱2.00 on ₱20 load)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_load_fee_input")
                        )

                        HeroInput(
                            value = editGcashFee,
                            onValueChange = { editGcashFee = it },
                            label = { Text("GCash Service Charge ($curr)") },
                            supportingText = { Text("Base rate per ₱1,000 tier (e.g. ₱10.00)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_gcash_fee_input")
                        )

                        HeroInput(
                            value = editMayaFee,
                            onValueChange = { editMayaFee = it },
                            label = { Text("Maya Service Charge ($curr)") },
                            supportingText = { Text("Base store convenience fee (e.g. ₱10.00)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_maya_fee_input")
                        )

                        HeroInput(
                            value = editMayaBankFee,
                            onValueChange = { editMayaBankFee = it },
                            label = { Text("Maya Cash-In Bank Fee ($curr)") },
                            supportingText = { Text("Partner bank transfer surcharge (e.g. ₱15.00)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_maya_bank_fee_input")
                        )
                    }
                },
                confirmButton = {
                    HeroButton(
                        onClick = {
                            val lFee = editLoadFee.toDoubleOrNull() ?: 2.0
                            val gFee = editGcashFee.toDoubleOrNull() ?: 10.0
                            val mFee = editMayaFee.toDoubleOrNull() ?: 10.0
                            val mbFee = editMayaBankFee.toDoubleOrNull() ?: 15.0
                            viewModel?.updateDigitalServiceFees(lFee, gFee, mFee, mbFee)
                            showEditFeesDialog = false
                        },
                        modifier = Modifier.testTag("save_service_fees_btn"),
                        text = "Save Charges",
                        color = HeroColor.Primary,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Md
                    )
                },
                dismissButton = {
                    HeroTextButton(onClick = { showEditFeesDialog = false }, text = "Cancel")
                }
            )
        }

        // Shifts history audit log list
        var visibleShiftCount by remember(sessions.size) { mutableIntStateOf(6) }
        val visibleSessions = remember(sessions, visibleShiftCount) {
            sessions.take(visibleShiftCount)
        }
        Text("Staff Register Shift Sessions Log (${sessions.size})", style = ExpressiveType.titleMedium)
        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (sessions.isEmpty()) {
                    Text("No shifts recorded in local database yet.", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(12.dp))
                } else {
                    visibleSessions.forEach { session ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Cashier: ${session.cashierUsername.uppercase()}", fontWeight = FontWeight.Bold)
                                val stTime = SimpleDateFormat("MM-dd HH:mm", currentLocale).format(Date(session.startTime))
                                val edTime = if (session.endTime != null) SimpleDateFormat("HH:mm", currentLocale).format(Date(session.endTime)) else "Active shift"
                                Text("Time frame: $stTime - $edTime", style = MaterialTheme.typography.labelSmall)
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (session.status == "ACTIVE") "SHIFT ACTIVE" else "CLOSED",
                                    color = if (session.status == "ACTIVE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Float start: $curr${session.startingCash}", style = MaterialTheme.typography.labelSmall)
                                if (session.endingCash != null) {
                                    Text("Drawer end: $curr${session.endingCash}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        HeroDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    if (visibleSessions.size < sessions.size) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HeroTextButton(
                            onClick = { visibleShiftCount = (visibleShiftCount + 20).coerceAtMost(sessions.size) },
                            text = "Load More Shift Sessions (${visibleSessions.size} / ${sessions.size})",
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}

// Canvas-drawn sales trend diagram
@Composable
fun InteractiveSalesTrendChart(transactions: List<Transaction>, curr: String) {
    val rawPrices = transactions.map { it.totalAmount }
    val dataPoints = if (rawPrices.isEmpty()) {
        listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
    } else if (rawPrices.size < 5) {
        rawPrices.map { it.toFloat() } + List(5 - rawPrices.size) { 0f }
    } else {
        rawPrices.take(10).map { it.toFloat() }
    }

    val maxVal = (dataPoints.maxOrNull() ?: 100f).coerceAtLeast(10f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        val chartAccent = MaterialTheme.colorScheme.primary
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val spacing = width / (dataPoints.size - 1).coerceAtLeast(1)

            val path = Path()
            val points = mutableListOf<Offset>()

            dataPoints.forEachIndexed { i, value ->
                val x = i * spacing
                val y = height - (value / maxVal) * (height - 30f) - 15f
                points.add(Offset(x, y))

                if (i == 0) {
                    path.moveTo(x, y)
                } else {
                    val prev = points[i - 1]
                    val controlX = (prev.x + x) / 2
                    path.cubicTo(controlX, prev.y, controlX, y, x, y)
                }
            }

            if (dataPoints.isNotEmpty()) {
                points.forEach { (x, y) ->
                    drawCircle(
                        color = chartAccent,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                }

                drawPath(
                    path = path,
                    color = chartAccent,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        // Overlay descriptions
        Text(
            "Max plot value: $curr${Math.round(maxVal)}",
            modifier = Modifier.align(Alignment.TopEnd),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            "Time ->",
            modifier = Modifier.align(Alignment.BottomEnd),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    }
}
