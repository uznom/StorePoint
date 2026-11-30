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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.ExpiryAlertItem
import com.munzo.storepoint.util.ExpiryAlertSeverity

/**
 * Proactive Expiring & Expired Perishable Stock Alert section for the Main Dashboard.
 */
@Composable
fun DashboardExpiryAlertsSection(
    expiryAlerts: List<ExpiryAlertItem>,
    expiredCount: Int,
    expiringSoonCount: Int,
    expiryWarningDays: Int,
    onEditProduct: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    HeroCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_expiry_alerts_section"),
        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = MaterialTheme.colorScheme.outlineVariant,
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = if (expiredCount > 0) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (expiredCount > 0) Icons.Default.Warning else Icons.Default.Schedule,
                            contentDescription = stringResource(R.string.dashboard_expiry_alerts_title),
                            tint = if (expiredCount > 0) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_expiry_alerts_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Perishables expiring within $expiryWarningDays days",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = HeroUITheme.colors.success,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.dashboard_expiry_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.dashboard_expiry_empty_subtitle, expiryWarningDays),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (alert.severity == ExpiryAlertSeverity.EXPIRED) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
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
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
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
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            FilledTonalButton(
                onClick = onEditProduct,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("expiry_inspect_btn_${alert.product.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Inspect", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
