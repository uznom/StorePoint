package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.LowStockAlertItem
import com.munzo.storepoint.util.StockAlertSeverity

@Composable
internal fun LowStockAlertsSection(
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
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = colorScheme.surfaceContainerLow)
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
                                style = ExpressiveType.titleMedium,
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
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_filter_all")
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
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_filter_out_of_stock")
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
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_filter_low_stock")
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
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_threshold_$thresholdOption")
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.55f))

            // Alert List or Healthy Empty State (Miller's Law: default 5 visible items to avoid cognitive overload)
            var visibleAlertLimit by remember(activeFilter, alertThreshold) {
                mutableIntStateOf(5)
            }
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
                    val visibleAlerts = remember(alerts, visibleAlertLimit) {
                        alerts.take(visibleAlertLimit)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        visibleAlerts.forEach { alert ->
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
                        if (visibleAlerts.size < alerts.size || visibleAlertLimit > 5) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (visibleAlerts.size < alerts.size) {
                                    TextButton(
                                        onClick = {
                                            tactile.perform(TactileHapticRole.Tap)
                                            visibleAlertLimit = (visibleAlertLimit + 10).coerceAtMost(alerts.size)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("dashboard_load_more_alerts_btn")
                                    ) {
                                        Text("Show More Alerts (${visibleAlerts.size} / ${alerts.size})")
                                    }
                                }
                                if (visibleAlertLimit > 5) {
                                    TextButton(
                                        onClick = {
                                            tactile.perform(TactileHapticRole.Tap)
                                            visibleAlertLimit = 5
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("dashboard_show_less_alerts_btn")
                                    ) {
                                        Text("Show Less")
                                    }
                                }
                            }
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
                style = ExpressiveType.titleLarge.tabular,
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

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onCardClick)
            .testTag("dashboard_alert_card_${alert.product.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (isOutOfStock) {
            colorScheme.errorContainer.copy(alpha = 0.24f)
        } else {
            colorScheme.surfaceContainer
        }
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
                        text = "${alert.categoryName} • ${formatDashboardCurrency(currencySymbol, alert.product.price)}",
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
                ExpressiveSquiggleLinearProgress(
                    progress = animatedFill,
                    modifier = Modifier.weight(1f),
                    color = accentColor,
                    trackColor = colorScheme.surfaceContainerHighest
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
