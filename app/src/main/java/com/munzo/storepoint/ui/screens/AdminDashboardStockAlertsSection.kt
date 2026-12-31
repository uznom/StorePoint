package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsBadgeTone
import com.munzo.storepoint.ui.theme.HyperOsIconBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.LowStockAlertItem
import com.munzo.storepoint.util.StockAlertSeverity
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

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
    val colorScheme = HyperOsTheme.colorScheme
    val expressive = expressiveColors()

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_low_stock_section"),
        shape = HyperOsSquircleShape(24.dp),
        elevation = HyperOsCardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                    HyperOsIconBadge(
                        icon = if (totalAlertCount > 0) StorePointIcons.Warning else StorePointIcons.ShieldCheck,
                        tone = when {
                            outOfStockCount > 0 -> HyperOsBadgeTone.Coral
                            totalAlertCount > 0 -> HyperOsBadgeTone.Amber
                            else -> HyperOsBadgeTone.Emerald
                        },
                        size = 40.dp,
                        iconSize = 20.dp,
                        cornerRadius = 12.dp,
                        contentDescription = stringResource(R.string.dashboard_low_stock_alerts_title)
                    )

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
                                Surface(
                                    shape = CircleShape,
                                    color = if (outOfStockCount > 0) colorScheme.error else expressive.warning
                                ) {
                                    Text(
                                        text = "$totalAlertCount",
                                        style = HyperOsTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (outOfStockCount > 0) colorScheme.onError else expressive.onWarning,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "$healthyStockCount of $totalTrackedProducts tracked items healthy (alert ≤ $alertThreshold)",
                            style = HyperOsTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HeroTextButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onViewAllCatalog()
                    },
                    text = "Catalog",
                    size = HeroSize.Sm,
                    modifier = Modifier
                        .minTouchTarget()
                        .testTag("dashboard_open_catalog_btn")
                )
            }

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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hyperOsOverscrollHorizontal()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroFilterChip(
                    selected = activeFilter == StockAlertFilter.ALL,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onSelectFilter(StockAlertFilter.ALL)
                    },
                    label = "All ($totalAlertCount)",
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_filter_all")
                )
                HeroFilterChip(
                    selected = activeFilter == StockAlertFilter.OUT_OF_STOCK,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onSelectFilter(StockAlertFilter.OUT_OF_STOCK)
                    },
                    label = "Out ($outOfStockCount)",
                    color = HeroColor.Danger,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_filter_out_of_stock")
                )
                HeroFilterChip(
                    selected = activeFilter == StockAlertFilter.LOW_ONLY,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onSelectFilter(StockAlertFilter.LOW_ONLY)
                    },
                    label = "Low ($lowStockCount)",
                    color = HeroColor.Warning,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_filter_low_stock")
                )

                Spacer(Modifier.width(4.dp))

                listOf(5, 10, 20).forEach { thresholdOption ->
                    HeroFilterChip(
                        selected = alertThreshold == thresholdOption,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onSelectThreshold(thresholdOption)
                        },
                        label = "≤ $thresholdOption",
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_threshold_$thresholdOption")
                    )
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.55f))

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
                        shape = HyperOsSquircleShape(18.dp),
                        color = expressive.successContainer.copy(alpha = 0.55f),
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
                                imageVector = StorePointIcons.Success,
                                contentDescription = stringResource(R.string.dashboard_low_stock_empty_title),
                                tint = expressive.success,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.dashboard_low_stock_empty_title),
                                style = HyperOsTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = expressive.onSuccessContainer
                            )
                            Text(
                                text = if (totalAlertCount == 0) {
                                    stringResource(R.string.dashboard_low_stock_empty_subtitle)
                                } else {
                                    "No items match this filter. Switch filters to inspect other alerts."
                                },
                                style = HyperOsTheme.typography.bodySmall,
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
                                    HeroTextButton(
                                        onClick = {
                                            tactile.perform(TactileHapticRole.Tap)
                                            visibleAlertLimit = (visibleAlertLimit + 10).coerceAtMost(alerts.size)
                                        },
                                        text = "Show More Alerts (${visibleAlerts.size} / ${alerts.size})",
                                        size = HeroSize.Sm,
                                        modifier = Modifier
                                            .minTouchTarget()
                                            .testTag("dashboard_load_more_alerts_btn")
                                    )
                                }
                                if (visibleAlertLimit > 5) {
                                    HeroTextButton(
                                        onClick = {
                                            tactile.perform(TactileHapticRole.Tap)
                                            visibleAlertLimit = 5
                                        },
                                        text = "Show Less",
                                        size = HeroSize.Sm,
                                        modifier = Modifier
                                            .minTouchTarget()
                                            .testTag("dashboard_show_less_alerts_btn")
                                    )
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
        shape = HyperOsSquircleShape(14.dp),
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
                style = HyperOsTheme.typography.labelSmall,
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
    val colorScheme = HyperOsTheme.colorScheme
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
        onClick = onCardClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_alert_card_${alert.product.id}"),
        shape = HyperOsSquircleShape(18.dp),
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
                HyperOsIconBadge(
                    icon = if (isOutOfStock) StorePointIcons.Error else StorePointIcons.Warning,
                    tone = if (isOutOfStock) HyperOsBadgeTone.Coral else HyperOsBadgeTone.Amber,
                    size = 42.dp,
                    iconSize = 20.dp,
                    cornerRadius = 12.dp,
                    contentDescription = if (isOutOfStock) "Out of stock" else "Low stock"
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = alert.product.name,
                        style = HyperOsTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${alert.categoryName} • ${formatDashboardCurrency(currencySymbol, alert.product.price)}",
                        style = HyperOsTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HeroButton(
                    onClick = onRestockClick,
                    text = stringResource(R.string.dashboard_restock_action),
                    icon = StorePointIcons.Plus,
                    color = if (isOutOfStock) HeroColor.Danger else HeroColor.Primary,
                    variant = HeroButtonVariant.Flat,
                    size = HeroSize.Sm,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_restock_product_${alert.product.id}")
                )
            }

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
                    shape = HyperOsSquircleShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = if (isOutOfStock) {
                            "OUT OF STOCK"
                        } else {
                            "${alert.product.stockCount} / $alertThreshold ${alert.product.baseUom}"
                        },
                        style = HyperOsTheme.typography.labelSmall,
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
