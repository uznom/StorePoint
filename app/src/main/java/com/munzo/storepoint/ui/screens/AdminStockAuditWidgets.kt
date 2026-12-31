package com.munzo.storepoint.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.components.ExpressiveButton
import com.munzo.storepoint.ui.components.ExpressiveButtonSize
import com.munzo.storepoint.ui.components.ExpressiveButtonVariant
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilledTonalButton
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.glassPanel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AuditConsoleHeaderRow(
    hasAuditedItems: Boolean,
    onShareReport: () -> Unit,
    onSyncAll: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompactConsole = maxWidth < 540.dp
        if (isCompactConsole) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Inventory, null, tint = HyperOsTheme.colorScheme.primary)
                    Text("Local Audit Console", style = HyperOsTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                if (hasAuditedItems) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroFilledTonalButton(
                            onClick = onShareReport,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("audit_share_report_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share Report", style = HyperOsTheme.typography.labelSmall)
                        }

                        HeroButton(
                            onClick = onSyncAll,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("audit_sync_all_btn"),
                            text = "Correct All",
                            icon = Icons.Default.Sync,
                            color = HeroColor.Success,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Sm
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Inventory, null, tint = HyperOsTheme.colorScheme.primary)
                    Text("Local Audit Console", style = HyperOsTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                if (hasAuditedItems) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeroFilledTonalButton(
                            onClick = onShareReport,
                            modifier = Modifier.testTag("audit_share_report_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share Report", style = HyperOsTheme.typography.labelSmall)
                        }

                        ExpressiveButton(
                            onClick = onSyncAll,
                            modifier = Modifier.testTag("audit_sync_all_btn"),
                            label = "Sync All",
                            icon = Icons.Default.Sync,
                            variant = ExpressiveButtonVariant.FILLED,
                            size = ExpressiveButtonSize.XS
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AuditSummaryCounterCard(
    label: String,
    value: String,
    popKey: Int,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    HeroCard(
        modifier = modifier,
        colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.surface),
        elevation = HyperOsCardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.outline)
            Text(
                text = value,
                style = HyperOsTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                modifier = Modifier.elasticValuePop(popKey)
            )
        }
    }
}

@Composable
internal fun AuditWorksheetRow(
    item: Product,
    physicalQty: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onEditDetails: () -> Unit,
    onQuickScanBarcode: () -> Unit,
    onCorrect: () -> Unit,
    onRemove: () -> Unit
) {
    val systemQty = item.stockCount
    val variance = physicalQty - systemQty
    val isMatch = variance == 0

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(cornerRadius = 16.dp),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = if (isMatch) Color.Transparent else HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        ),
        shape = HyperOsSquircleShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.name, fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodyMedium)
                Text(
                    "System Stock: $systemQty • Barcode: ${item.barcode.ifBlank { "None" }}",
                    style = HyperOsTheme.typography.labelSmall,
                    color = HyperOsTheme.colorScheme.outline
                )

                val badgeBg = when {
                    isMatch -> HyperOsTheme.colorScheme.primaryContainer
                    variance > 0 -> HyperOsTheme.colorScheme.secondaryContainer
                    else -> HyperOsTheme.colorScheme.errorContainer
                }
                val badgeFg = when {
                    isMatch -> HyperOsTheme.colorScheme.onPrimaryContainer
                    variance > 0 -> HyperOsTheme.colorScheme.onSecondaryContainer
                    else -> HyperOsTheme.colorScheme.onErrorContainer
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(HyperOsSquircleShape(8.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isMatch -> Icons.Default.CheckCircle
                                    variance > 0 -> Icons.Default.ArrowUpward
                                    else -> Icons.Default.Warning
                                },
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = badgeFg
                            )
                            Text(
                                text = when {
                                    isMatch -> "DB Match"
                                    variance > 0 -> "Surplus (+$variance)"
                                    else -> "Shortage ($variance)"
                                },
                                color = badgeFg,
                                style = HyperOsTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onQuickScanBarcode,
                        modifier = Modifier
                            .minTouchTarget()
                            .testTag("audit_row_scan_barcode_btn_${item.id}")
                    ) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = "Scan Barcode for ${item.name}",
                            tint = HyperOsTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = onEditDetails,
                        modifier = Modifier
                            .minTouchTarget()
                            .testTag("audit_row_edit_btn_${item.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Details for ${item.name}",
                            tint = HyperOsTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    onClick = onDecrement,
                    shape = HyperOsSquircleShape(10.dp),
                    color = Color.Transparent,
                    modifier = Modifier.minTouchTarget()
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(HyperOsSquircleShape(10.dp))
                                .background(HyperOsTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Remove, "Decrease audited quantity", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Text(
                    text = "$physicalQty",
                    fontWeight = FontWeight.Bold,
                    style = HyperOsTheme.typography.titleMedium,
                    modifier = Modifier
                        .widthIn(min = 28.dp)
                        .elasticValuePop(physicalQty),
                    textAlign = TextAlign.Center
                )

                Surface(
                    onClick = onIncrement,
                    shape = HyperOsSquircleShape(10.dp),
                    color = Color.Transparent,
                    modifier = Modifier.minTouchTarget()
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(HyperOsSquircleShape(10.dp))
                                .background(HyperOsTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, "Increase audited quantity", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (!isMatch) {
                ExpressiveButton(
                    onClick = onCorrect,
                    modifier = Modifier.testTag("correct_stock_btn_${item.id}"),
                    label = "Correct",
                    icon = Icons.Default.Sync,
                    variant = ExpressiveButtonVariant.TONAL,
                    size = ExpressiveButtonSize.XS,
                    containerColor = HyperOsTheme.colorScheme.tertiaryContainer,
                    contentColor = HyperOsTheme.colorScheme.onTertiaryContainer
                )
            } else {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.minTouchTarget()
                ) {
                    Icon(Icons.Default.Delete, "Remove from monitor list", tint = HyperOsTheme.colorScheme.outline)
                }
            }
        }
    }
}

internal fun shareStocktakeAuditReport(
    context: Context,
    productById: Map<Int, Product>,
    auditedItems: Map<Int, Int>
) {
    val report = StringBuilder()
    report.append("--- STOREPOINT STOCKTAKE AUDIT ---\n")
    report.append("Date Conducted: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())}\n\n")

    var totalChecked = 0
    var discrepancies = 0
    auditedItems.forEach { (id, checkedCount) ->
        val p = productById[id]
        if (p != null) {
            totalChecked++
            val variance = checkedCount - p.stockCount
            if (variance != 0) {
                discrepancies++
                report.append("• ${p.name}\n")
                report.append("  System: ${p.stockCount} | Scanned: $checkedCount\n")
                report.append("  Variance: ${if (variance > 0) "+$variance" else "$variance"}\n\n")
            }
        }
    }

    report.append("Summary metrics:\n")
    report.append("- Items Checked: $totalChecked\n")
    report.append("- Discrepancy Alerts: $discrepancies\n")
    report.append("-----------------------------\n")

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Inventory Audit Log")
        putExtra(Intent.EXTRA_TEXT, report.toString())
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Inventory Audit Report"))
}
