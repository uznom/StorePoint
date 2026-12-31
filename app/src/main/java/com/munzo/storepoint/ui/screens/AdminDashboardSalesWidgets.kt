package com.munzo.storepoint.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsBadgeTone
import com.munzo.storepoint.ui.theme.HyperOsIconBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.DailySalesSummary
import com.munzo.storepoint.util.HourlySalesBucket
import com.munzo.storepoint.util.PaymentChannelTotal
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale

@Composable
internal fun DailySalesHeroCard(
    storeName: String,
    formattedDate: String,
    activeSession: CashierSession?,
    sales: DailySalesSummary,
    currencySymbol: String
) {
    val colorScheme = HyperOsTheme.colorScheme
    val expressive = expressiveColors()
    val currentLocale = LocalLocale.current.platformLocale

    val heroGradient = Brush.linearGradient(
        colors = listOf(
            colorScheme.primaryContainer,
            colorScheme.secondaryContainer.copy(alpha = 0.85f),
            colorScheme.surfaceContainerHigh
        )
    )
    val arcTintPrimary = colorScheme.primary.copy(alpha = 0.09f)
    val arcTintTertiary = colorScheme.tertiary.copy(alpha = 0.08f)

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_daily_sales_card"),
        shape = HyperOsSquircleShape(24.dp),
        elevation = HyperOsCardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surface)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = storeName.uppercase(currentLocale),
                            style = HyperOsTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formattedDate,
                            style = HyperOsTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = if (activeSession != null) expressive.successContainer else colorScheme.surfaceContainerHighest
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
                                style = HyperOsTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeSession != null) expressive.onSuccessContainer else colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_todays_sales_title),
                        style = HyperOsTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDashboardCurrency(currencySymbol, sales.todayGrossSales),
                            style = ExpressiveType.displaySmall.tabular,
                            color = colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .elasticValuePop(sales.todayGrossSales)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMiniStatTile(
                        modifier = Modifier.weight(1f),
                        icon = StorePointIcons.Receipt,
                        label = "Orders",
                        value = "${sales.todayTransactionCount}",
                        subValue = "${sales.todayUnitsSold} units",
                        tint = colorScheme.primary
                    )
                    HeroMiniStatTile(
                        modifier = Modifier.weight(1f),
                        icon = StorePointIcons.Basket,
                        label = "Avg Ticket",
                        value = formatDashboardCurrency(currencySymbol, sales.todayAverageTicket),
                        subValue = "per sale",
                        tint = colorScheme.tertiary
                    )
                    HeroMiniStatTile(
                        modifier = Modifier.weight(1f),
                        icon = StorePointIcons.TrendingUp,
                        label = "Est. Profit",
                        value = formatDashboardCurrency(currencySymbol, sales.todayNetProfit),
                        subValue = "today",
                        tint = expressive.success
                    )
                }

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
    val colorScheme = HyperOsTheme.colorScheme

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
            "Yday: ${formatDashboardCurrency(currencySymbol, 0.0)}"
        )
        else -> Triple(
            colorScheme.surface.copy(alpha = 0.8f),
            colorScheme.onSurfaceVariant,
            "Daily live"
        )
    }

    Surface(
        shape = HyperOsSquircleShape(10.dp),
        color = container
    ) {
        Text(
            text = text,
            style = HyperOsTheme.typography.labelSmall,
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
    val colorScheme = HyperOsTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = HyperOsSquircleShape(16.dp),
        color = colorScheme.surface.copy(alpha = 0.92f)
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
                    style = HyperOsTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = ExpressiveType.titleMedium.tabular,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.elasticValuePop(value)
            )
            Text(
                text = subValue,
                style = HyperOsTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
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
    val colorScheme = HyperOsTheme.colorScheme
    val barActiveColor = colorScheme.primary
    val barMutedColor = colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
    val peakHour = remember(buckets) {
        buckets.maxByOrNull { it.totalSales }?.takeIf { it.totalSales > 0.0 }
    }

    Surface(
        shape = HyperOsSquircleShape(16.dp),
        color = colorScheme.surface.copy(alpha = 0.84f)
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
                    style = HyperOsTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = if (peakHour != null) {
                        "Peak ${formatHourLabel(peakHour.hourOfDay)}"
                    } else if (!hasAnySalesToday) {
                        "Awaiting first sale"
                    } else {
                        "Today 00:00–23:59"
                    },
                    style = HyperOsTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            val reduceMotion = LocalReduceMotion.current
            val intensity = LocalMotionIntensity.current
            var chartRevealed by remember { mutableStateOf(reduceMotion) }
            LaunchedEffect(Unit) { chartRevealed = true }
            val chartProgress by animateFloatAsState(
                targetValue = if (chartRevealed) 1f else 0f,
                animationSpec = if (reduceMotion) snap() else ExpressiveMotion.slowSpatial(intensity),
                label = "hourlyPulseReveal"
            )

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
                    val targetHeight = if (bucket.totalSales > 0.0) {
                        (minBarHeight + (size.height - minBarHeight) * fraction)
                    } else {
                        minBarHeight
                    }
                    val barHeight = minBarHeight + (targetHeight - minBarHeight) * chartProgress.coerceIn(0f, 1.15f)
                    val left = index * (barWidth + gap)
                    val top = (size.height - barHeight).coerceAtLeast(0f)
                    drawRoundRect(
                        color = if (bucket.totalSales > 0.0) barActiveColor else barMutedColor,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight.coerceAtMost(size.height)),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("12 AM", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text("6 AM", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text("12 PM", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text("6 PM", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text("11 PM", style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun DailyPaymentBreakdownCard(
    paymentBreakdown: List<PaymentChannelTotal>,
    currencySymbol: String,
    onViewFullAnalytics: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val expressive = expressiveColors()
    val colorScheme = HyperOsTheme.colorScheme

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_payment_breakdown_card"),
        shape = HyperOsSquircleShape(22.dp),
        elevation = HyperOsCardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surface)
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
                    HyperOsIconBadge(
                        icon = StorePointIcons.Wallet,
                        tone = HyperOsBadgeTone.Teal,
                        size = 38.dp,
                        iconSize = 19.dp,
                        cornerRadius = 11.dp,
                        contentDescription = "Payment breakdown"
                    )
                    Column {
                        Text(
                            text = "Today's Payment Mix",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Completed sales by tender channel",
                            style = HyperOsTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                HeroTextButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onViewFullAnalytics()
                    },
                    text = "Analytics",
                    size = HeroSize.Sm,
                    modifier = Modifier
                        .minTouchTarget()
                        .testTag("dashboard_open_analytics_btn")
                )
            }

            if (paymentBreakdown.isEmpty()) {
                Surface(
                    shape = HyperOsSquircleShape(14.dp),
                    color = colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = StorePointIcons.Calculator,
                            contentDescription = "No sales yet today",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "No completed sales recorded today yet. Tender totals will update live as checkouts occur.",
                            style = HyperOsTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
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
                        else -> colorScheme.primary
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
                                style = HyperOsTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = formatDashboardCurrency(currencySymbol, item.amount),
                                style = ExpressiveType.labelLarge.tabular,
                                color = colorScheme.onSurface
                            )
                        }
                        ExpressiveSquiggleLinearProgress(
                            progress = animatedShare,
                            modifier = Modifier.fillMaxWidth(),
                            color = barColor,
                            trackColor = colorScheme.surfaceContainerHighest
                        )
                    }
                }
            }
        }
    }
}
