package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.DailyDashboardMetricsCalculator
import com.munzo.storepoint.util.DailySalesSummary
import com.munzo.storepoint.util.HourlySalesBucket
import com.munzo.storepoint.util.LowStockAlertItem
import com.munzo.storepoint.util.PaymentChannelTotal
import com.munzo.storepoint.util.StockAlertSeverity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StockAlertFilter {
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
    onRestockProduct: (Product) -> Unit,
    onEditProduct: (Product) -> Unit,
    onNavigateTab: (String) -> Unit,
    onOpenPosRegister: () -> Unit
) {
    val metrics = LocalAdaptiveMetrics.current
    var alertThreshold by remember(lowStockThreshold) { mutableIntStateOf(lowStockThreshold) }
    var alertFilter by remember { mutableStateOf(StockAlertFilter.ALL) }

    val snapshot = remember(transactions, transactionItems, products, categories, alertThreshold, expiryWarningDays) {
        DailyDashboardMetricsCalculator.compute(
            transactions = transactions,
            transactionItems = transactionItems,
            products = products,
            categories = categories,
            lowStockThreshold = alertThreshold,
            expiryWarningDays = expiryWarningDays
        )
    }

    val filteredAlerts = remember(snapshot.lowStockAlerts, alertFilter) {
        when (alertFilter) {
            StockAlertFilter.ALL -> snapshot.lowStockAlerts
            StockAlertFilter.OUT_OF_STOCK -> snapshot.lowStockAlerts.filter { it.severity == StockAlertSeverity.OUT_OF_STOCK }
            StockAlertFilter.LOW_ONLY -> snapshot.lowStockAlerts.filter { it.severity != StockAlertSeverity.OUT_OF_STOCK }
        }
    }

    val formattedDate = remember {
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date())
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
                DailySalesHeroCard(
                    storeName = storeConfig?.storeName ?: stringResource(R.string.app_name),
                    formattedDate = formattedDate,
                    activeSession = activeSession,
                    sales = snapshot.sales,
                    currencySymbol = currencySymbol
                )
                DailyPaymentBreakdownCard(
                    paymentBreakdown = snapshot.sales.paymentBreakdown,
                    currencySymbol = currencySymbol,
                    onViewFullAnalytics = { onNavigateTab("analytics") }
                )
                DashboardQuickActionsRow(
                    onOpenPosRegister = onOpenPosRegister,
                    onOpenCatalog = { onNavigateTab("products") },
                    onOpenReceipts = { onNavigateTab("receipts") },
                    onOpenStockAudit = { onNavigateTab("movements") },
                    onOpenAnalytics = { onNavigateTab("analytics") },
                    onOpenSuppliers = { onNavigateTab("suppliers") }
                )
                Spacer(Modifier.height(12.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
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
                DashboardExpiryAlertsSection(
                    expiryAlerts = snapshot.expiryAlerts,
                    expiredCount = snapshot.expiredProductCount,
                    expiringSoonCount = snapshot.expiringSoonCount,
                    expiryWarningDays = expiryWarningDays,
                    onEditProduct = onEditProduct
                )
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
            DailySalesHeroCard(
                storeName = storeConfig?.storeName ?: stringResource(R.string.app_name),
                formattedDate = formattedDate,
                activeSession = activeSession,
                sales = snapshot.sales,
                currencySymbol = currencySymbol
            )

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

            DashboardExpiryAlertsSection(
                expiryAlerts = snapshot.expiryAlerts,
                expiredCount = snapshot.expiredProductCount,
                expiringSoonCount = snapshot.expiringSoonCount,
                expiryWarningDays = expiryWarningDays,
                onEditProduct = onEditProduct
            )

            DailyPaymentBreakdownCard(
                paymentBreakdown = snapshot.sales.paymentBreakdown,
                currencySymbol = currencySymbol,
                onViewFullAnalytics = { onNavigateTab("analytics") }
            )

            DashboardQuickActionsRow(
                onOpenPosRegister = onOpenPosRegister,
                onOpenCatalog = { onNavigateTab("products") },
                onOpenReceipts = { onNavigateTab("receipts") },
                onOpenStockAudit = { onNavigateTab("movements") },
                onOpenAnalytics = { onNavigateTab("analytics") },
                onOpenSuppliers = { onNavigateTab("suppliers") }
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DailySalesHeroCard(
    storeName: String,
    formattedDate: String,
    activeSession: CashierSession?,
    sales: DailySalesSummary,
    currencySymbol: String
) {
    val colorScheme = MaterialTheme.colorScheme
    val expressive = expressiveColors()

    val heroGradient = Brush.linearGradient(
        colors = listOf(
            colorScheme.primaryContainer,
            colorScheme.secondaryContainer.copy(alpha = 0.85f),
            colorScheme.surfaceContainerHigh
        )
    )
    val arcTintPrimary = colorScheme.primary.copy(alpha = 0.09f)
    val arcTintTertiary = colorScheme.tertiary.copy(alpha = 0.08f)

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_daily_sales_card"),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .drawBehind {
                    drawCircle(
                        color = arcTintPrimary,
                        radius = size.minDimension * 0.55f,
                        center = Offset(size.width * 0.92f, size.height * 0.12f)
                    )
                    drawCircle(
                        color = arcTintTertiary,
                        radius = size.minDimension * 0.38f,
                        center = Offset(size.width * 0.12f, size.height * 0.95f)
                    )
                }
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Header row: Date & Shift pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = storeName.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = if (activeSession != null) expressive.successContainer else colorScheme.surfaceContainerHighest,
                        border = BorderStroke(
                            1.dp,
                            if (activeSession != null) expressive.success.copy(alpha = 0.3f)
                            else colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (activeSession != null) expressive.success else colorScheme.outline
                                    )
                            )
                            Text(
                                text = if (activeSession != null) "Shift Open" else "Shift Closed",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeSession != null) expressive.onSuccessContainer else colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Headline Daily Sales Total + Trend Pill
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_todays_sales_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatCurrency(currencySymbol, sales.todayGrossSales),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_daily_sales_total_value")
                        )

                        Spacer(Modifier.width(8.dp))

                        SalesDeltaChip(
                            deltaPercent = sales.salesDeltaPercent,
                            yesterdaySales = sales.yesterdayGrossSales,
                            currencySymbol = currencySymbol
                        )
                    }
                }

                // Supporting daily KPIs strip (3 balanced tiles)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMiniStatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Receipt,
                        label = "Orders",
                        value = "${sales.todayTransactionCount}",
                        subValue = "${sales.todayUnitsSold} units",
                        tint = colorScheme.primary
                    )
                    HeroMiniStatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.ShoppingBasket,
                        label = "Avg Ticket",
                        value = formatCurrency(currencySymbol, sales.todayAverageTicket),
                        subValue = "per sale",
                        tint = colorScheme.tertiary
                    )
                    HeroMiniStatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.TrendingUp,
                        label = "Est. Profit",
                        value = formatCurrency(currencySymbol, sales.todayNetProfit),
                        subValue = "today",
                        tint = expressive.success
                    )
                }

                // Hourly Sales Activity Pulse
                HourlySalesPulseChart(
                    buckets = sales.hourlySales,
                    hasAnySalesToday = sales.todayTransactionCount > 0
                )
            }
        }
    }
}

@Composable
private fun SalesDeltaChip(
    deltaPercent: Double?,
    yesterdaySales: Double,
    currencySymbol: String
) {
    val expressive = expressiveColors()
    val colorScheme = MaterialTheme.colorScheme

    val (container, content, text) = when {
        deltaPercent != null && deltaPercent >= 0.0 -> Triple(
            expressive.successContainer,
            expressive.onSuccessContainer,
            "+${String.format(Locale.US, "%.1f", deltaPercent)}% vs yday"
        )
        deltaPercent != null -> Triple(
            colorScheme.errorContainer,
            colorScheme.onErrorContainer,
            "${String.format(Locale.US, "%.1f", deltaPercent)}% vs yday"
        )
        yesterdaySales == 0.0 -> Triple(
            colorScheme.surface.copy(alpha = 0.8f),
            colorScheme.onSurfaceVariant,
            "Yday: ${formatCurrency(currencySymbol, 0.0)}"
        )
        else -> Triple(
            colorScheme.surface.copy(alpha = 0.8f),
            colorScheme.onSurfaceVariant,
            "Daily live"
        )
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = container
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun HeroMiniStatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    subValue: String,
    tint: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HourlySalesPulseChart(
    buckets: List<HourlySalesBucket>,
    hasAnySalesToday: Boolean
) {
    val barActiveColor = MaterialTheme.colorScheme.primary
    val barMutedColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
    val peakHour = remember(buckets) {
        buckets.maxByOrNull { it.totalSales }?.takeIf { it.totalSales > 0.0 }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hourly Sales Pulse",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (peakHour != null) {
                        "Peak ${formatHourLabel(peakHour.hourOfDay)}"
                    } else if (!hasAnySalesToday) {
                        "Awaiting first sale"
                    } else {
                        "Today 00:00–23:59"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                val count = buckets.size.coerceAtLeast(1)
                val maxVal = buckets.maxOfOrNull { it.totalSales }?.coerceAtLeast(1.0) ?: 1.0
                val gap = 3.dp.toPx()
                val totalGap = gap * (count - 1)
                val barWidth = ((size.width - totalGap) / count).coerceAtLeast(2.dp.toPx())
                val minBarHeight = 4.dp.toPx()

                buckets.forEachIndexed { index, bucket ->
                    val fraction = (bucket.totalSales / maxVal).toFloat().coerceIn(0f, 1f)
                    val barHeight = if (bucket.totalSales > 0.0) {
                        (minBarHeight + (size.height - minBarHeight) * fraction)
                    } else {
                        minBarHeight
                    }
                    val left = index * (barWidth + gap)
                    val top = size.height - barHeight
                    drawRoundRect(
                        color = if (bucket.totalSales > 0.0) barActiveColor else barMutedColor,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("12 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("6 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("12 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("6 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("11 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DailyPaymentBreakdownCard(
    paymentBreakdown: List<PaymentChannelTotal>,
    currencySymbol: String,
    onViewFullAnalytics: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val expressive = expressiveColors()

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_payment_breakdown_card"),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = "Payment breakdown",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Today's Payment Mix",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Completed sales by tender channel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onViewFullAnalytics()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_open_analytics_btn")
                ) {
                    Text("Analytics", maxLines = 1)
                }
            }

            if (paymentBreakdown.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PointOfSale,
                            contentDescription = "No sales yet today",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "No completed sales recorded today yet. Tender totals will update live as checkouts occur.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                paymentBreakdown.forEach { item ->
                    val barColor = when {
                        item.channel.equals("Cash", ignoreCase = true) -> expressive.success
                        item.channel.equals("GCash", ignoreCase = true) -> expressive.gcash
                        item.channel.equals("Maya", ignoreCase = true) -> expressive.maya
                        item.channel.contains("Credit", ignoreCase = true) -> expressive.credit
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val animatedShare by animateFloatAsState(
                        targetValue = item.shareFraction,
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "channelShare"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.channel} (${item.transactionCount})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formatCurrency(currencySymbol, item.amount),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedShare },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LowStockAlertsSection(
    alerts: List<LowStockAlertItem>,
    totalAlertCount: Int,
    outOfStockCount: Int,
    lowStockCount: Int,
    healthyStockCount: Int,
    totalTrackedProducts: Int,
    alertThreshold: Int,
    activeFilter: StockAlertFilter,
    currencySymbol: String,
    onSelectFilter: (StockAlertFilter) -> Unit,
    onSelectThreshold: (Int) -> Unit,
    onRestockProduct: (Product) -> Unit,
    onEditProduct: (Product) -> Unit,
    onViewAllCatalog: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val colorScheme = MaterialTheme.colorScheme
    val expressive = expressiveColors()

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_low_stock_section"),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (outOfStockCount > 0) colorScheme.errorContainer
                        else if (totalAlertCount > 0) expressive.warningContainer
                        else expressive.successContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (totalAlertCount > 0) Icons.Default.Warning else Icons.Default.Verified,
                                contentDescription = stringResource(R.string.dashboard_low_stock_alerts_title),
                                tint = if (outOfStockCount > 0) colorScheme.onErrorContainer
                                else if (totalAlertCount > 0) expressive.onWarningContainer
                                else expressive.onSuccessContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_low_stock_alerts_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (totalAlertCount > 0) {
                                Badge(
                                    containerColor = if (outOfStockCount > 0) colorScheme.error else expressive.warning,
                                    contentColor = if (outOfStockCount > 0) colorScheme.onError else expressive.onWarning
                                ) {
                                    Text(
                                        text = "$totalAlertCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "$healthyStockCount of $totalTrackedProducts tracked items healthy (alert ≤ $alertThreshold)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onViewAllCatalog()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_open_catalog_btn")
                ) {
                    Text("Catalog", maxLines = 1)
                }
            }

            // Summary counters row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StockSeveritySummaryPill(
                    modifier = Modifier.weight(1f),
                    label = "Out of Stock",
                    count = outOfStockCount,
                    containerColor = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer
                )
                StockSeveritySummaryPill(
                    modifier = Modifier.weight(1f),
                    label = "Low Stock",
                    count = lowStockCount,
                    containerColor = expressive.warningContainer,
                    contentColor = expressive.onWarningContainer
                )
                StockSeveritySummaryPill(
                    modifier = Modifier.weight(1f),
                    label = "Healthy",
                    count = healthyStockCount,
                    containerColor = expressive.successContainer,
                    contentColor = expressive.onSuccessContainer
                )
            }

            // Filter & Threshold Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = activeFilter == StockAlertFilter.ALL,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onSelectFilter(StockAlertFilter.ALL)
                    },
                    label = { Text("All ($totalAlertCount)", maxLines = 1) },
                    modifier = Modifier.testTag("dashboard_filter_all")
                )
                FilterChip(
                    selected = activeFilter == StockAlertFilter.OUT_OF_STOCK,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onSelectFilter(StockAlertFilter.OUT_OF_STOCK)
                    },
                    label = { Text("Out ($outOfStockCount)", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorScheme.errorContainer,
                        selectedLabelColor = colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.testTag("dashboard_filter_out_of_stock")
                )
                FilterChip(
                    selected = activeFilter == StockAlertFilter.LOW_ONLY,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onSelectFilter(StockAlertFilter.LOW_ONLY)
                    },
                    label = { Text("Low ($lowStockCount)", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = expressive.warningContainer,
                        selectedLabelColor = expressive.onWarningContainer
                    ),
                    modifier = Modifier.testTag("dashboard_filter_low_stock")
                )

                Spacer(Modifier.width(4.dp))

                listOf(5, 10, 20).forEach { thresholdOption ->
                    FilterChip(
                        selected = alertThreshold == thresholdOption,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onSelectThreshold(thresholdOption)
                        },
                        label = { Text("≤ $thresholdOption", maxLines = 1) },
                        modifier = Modifier.testTag("dashboard_threshold_$thresholdOption")
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.55f))

            // Alert List or Healthy Empty State
            AnimatedContent(
                targetState = alerts.isEmpty(),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "lowStockListState"
            ) { isEmpty ->
                if (isEmpty) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = expressive.successContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, expressive.success.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_low_stock_empty")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.dashboard_low_stock_empty_title),
                                tint = expressive.success,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.dashboard_low_stock_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = expressive.onSuccessContainer
                            )
                            Text(
                                text = if (totalAlertCount == 0) {
                                    stringResource(R.string.dashboard_low_stock_empty_subtitle)
                                } else {
                                    "No items match this filter. Switch filters to inspect other alerts."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = expressive.onSuccessContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        alerts.forEach { alert ->
                            LowStockAlertCard(
                                alert = alert,
                                alertThreshold = alertThreshold,
                                currencySymbol = currencySymbol,
                                onRestockClick = {
                                    tactile.perform(TactileHapticRole.Tap)
                                    onRestockProduct(alert.product)
                                },
                                onCardClick = {
                                    tactile.perform(TactileHapticRole.Tap)
                                    onEditProduct(alert.product)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockSeveritySummaryPill(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = contentColor.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LowStockAlertCard(
    alert: LowStockAlertItem,
    alertThreshold: Int,
    currencySymbol: String,
    onRestockClick: () -> Unit,
    onCardClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val expressive = expressiveColors()

    val isOutOfStock = alert.severity == StockAlertSeverity.OUT_OF_STOCK
    val isCritical = alert.severity == StockAlertSeverity.CRITICAL

    val accentColor = when {
        isOutOfStock -> colorScheme.error
        isCritical -> colorScheme.error.copy(alpha = 0.85f)
        else -> expressive.warning
    }
    val badgeBg = if (isOutOfStock) colorScheme.errorContainer else expressive.warningContainer
    val badgeFg = if (isOutOfStock) colorScheme.onErrorContainer else expressive.onWarningContainer

    val animatedFill by animateFloatAsState(
        targetValue = alert.fillRatio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "stockFillRatio"
    )

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onCardClick)
            .testTag("dashboard_alert_card_${alert.product.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isOutOfStock) {
                colorScheme.errorContainer.copy(alpha = 0.16f)
            } else {
                colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isOutOfStock) colorScheme.error.copy(alpha = 0.35f)
            else colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isOutOfStock) Icons.Default.Error else Icons.Default.Warning,
                            contentDescription = if (isOutOfStock) "Out of stock" else "Low stock",
                            tint = badgeFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = alert.product.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${alert.categoryName} • ${formatCurrency(currencySymbol, alert.product.price)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onRestockClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isOutOfStock) colorScheme.errorContainer else colorScheme.primaryContainer,
                        contentColor = if (isOutOfStock) colorScheme.onErrorContainer else colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_restock_product_${alert.product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.dashboard_restock_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // Stock level progress bar + explicit count label
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedFill },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape),
                    color = accentColor,
                    trackColor = colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = if (isOutOfStock) {
                            "OUT OF STOCK"
                        } else {
                            "${alert.product.stockCount} / $alertThreshold ${alert.product.baseUom}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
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

private fun formatCurrency(symbol: String, amount: Double): String {
    return "$symbol${String.format(Locale.US, "%,.2f", amount)}"
}

private fun formatHourLabel(hour: Int): String = when {
    hour == 0 -> "12 AM"
    hour < 12 -> "$hour AM"
    hour == 12 -> "12 PM"
    else -> "${hour - 12} PM"
}
