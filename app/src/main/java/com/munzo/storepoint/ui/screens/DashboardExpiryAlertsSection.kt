package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsBadgeTone
import com.munzo.storepoint.ui.theme.HyperOsIconBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.ExpiryAlertItem
import com.munzo.storepoint.util.ExpiryAlertSeverity
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun DashboardExpiryAlertsSection(
    expiryAlerts: List<ExpiryAlertItem>,
    expiredCount: Int,
    expiringSoonCount: Int,
    expiryWarningDays: Int,
    onEditProduct: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = HyperOsTheme.colorScheme
    HeroCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_expiry_alerts_section"),
        backgroundColor = colorScheme.surface,
        borderWidth = 0.dp,
        shape = HeroUITheme.radius.xxl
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    HyperOsIconBadge(
                        icon = if (expiredCount > 0) StorePointIcons.Warning else StorePointIcons.ClockAlert,
                        tone = if (expiredCount > 0) HyperOsBadgeTone.Coral else HyperOsBadgeTone.Amber,
                        size = 40.dp,
                        iconSize = 20.dp,
                        cornerRadius = 12.dp,
                        contentDescription = stringResource(R.string.dashboard_expiry_alerts_title)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_expiry_alerts_title),
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Perishables expiring within $expiryWarningDays days",
                            style = HyperOsTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (expiryAlerts.isNotEmpty()) {
                    HeroChip(
                        text = if (expiredCount > 0) "$expiredCount Expired" else "$expiringSoonCount Soon",
                        color = if (expiredCount > 0) HeroColor.Danger else HeroColor.Warning,
                        variant = HeroChipVariant.Solid
                    )
                }
            }

            if (expiryAlerts.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ExpressiveLargeIncreasedShape,
                    color = colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = StorePointIcons.ShieldCheck,
                            contentDescription = null,
                            tint = HeroUITheme.colors.success,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.dashboard_expiry_empty_title),
                                style = HyperOsTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.dashboard_expiry_empty_subtitle, expiryWarningDays),
                                style = HyperOsTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    expiryAlerts.take(8).forEach { alert ->
                        ExpiryAlertRow(
                            alert = alert,
                            onEditProduct = { onEditProduct(alert.product) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpiryAlertRow(
    alert: ExpiryAlertItem,
    onEditProduct: () -> Unit
) {
    val colorScheme = HyperOsTheme.colorScheme
    val badgeColor = when (alert.severity) {
        ExpiryAlertSeverity.EXPIRED -> HeroColor.Danger
        ExpiryAlertSeverity.URGENT_7D -> HeroColor.Warning
        ExpiryAlertSeverity.SOON -> HeroColor.Primary
    }
    val countdownLabel = when {
        alert.daysUntilExpiry < 0 -> "Expired ${-alert.daysUntilExpiry}d ago"
        alert.daysUntilExpiry == 0 -> "Expires today"
        else -> "${alert.daysUntilExpiry}d left"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expiry_alert_row_${alert.product.id}"),
        shape = ExpressiveLargeIncreasedShape,
        color = if (alert.severity == ExpiryAlertSeverity.EXPIRED) {
            colorScheme.errorContainer.copy(alpha = 0.25f)
        } else {
            colorScheme.surfaceContainerLow
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = alert.product.name,
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroChip(
                        text = countdownLabel,
                        color = badgeColor,
                        variant = HeroChipVariant.Flat
                    )
                    Text(
                        text = "Exp ${alert.expirationDate} · ${alert.product.stockCount} ${alert.product.baseUom}",
                        style = HyperOsTheme.typography.labelSmall.tabular,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            HeroButton(
                onClick = onEditProduct,
                text = "Inspect",
                icon = StorePointIcons.Edit,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Flat,
                size = HeroSize.Sm,
                modifier = Modifier
                    .minTouchTarget()
                    .testTag("expiry_inspect_btn_${alert.product.id}")
            )
        }
    }
}
