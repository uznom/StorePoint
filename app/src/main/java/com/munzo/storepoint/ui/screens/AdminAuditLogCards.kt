package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.ReturnTransactionWithItems
import com.munzo.storepoint.data.ShiftReconciliation
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.abs

@Composable
internal fun ShiftReconciliationHistoryCard(
    rec: ShiftReconciliation,
    curr: String,
    showMaya: Boolean,
    timestampLabel: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onReprint: () -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    val badgeColor = when {
        rec.hasDiscrepancy && rec.managerOverrideApproved -> HeroColor.Warning
        rec.hasDiscrepancy -> HeroColor.Danger
        else -> HeroColor.Success
    }
    val badgeLabel = when {
        rec.hasDiscrepancy && rec.managerOverrideApproved -> "OVERRIDE"
        rec.hasDiscrepancy -> "VARIANCE"
        else -> "BALANCED"
    }

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shift_audit_card_${rec.id}"),
        backgroundColor = HyperOsTheme.colorScheme.surfaceContainerLow,
        borderColor = if (rec.hasDiscrepancy) HyperOsTheme.colorScheme.error.copy(alpha = 0.45f)
        else HyperOsTheme.colorScheme.outlineVariant,
        shape = HeroUITheme.radius.xl,
        onClick = onToggleExpand
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Shift #${rec.sessionId} · ${rec.cashierUsername}",
                            style = HyperOsTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        HeroChip(
                            text = badgeLabel,
                            color = badgeColor,
                            variant = HeroChipVariant.Flat
                        )
                    }
                    Text(
                        text = timestampLabel,
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse shift details" else "Expand shift details",
                    tint = HyperOsTheme.colorScheme.onSurfaceVariant
                )
            }

            ReconciliationBalanceRow(
                label = "Cash Drawer",
                expected = rec.expectedCash,
                counted = rec.totalCountedCash,
                variance = rec.cashVariance,
                curr = curr
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    ReconciliationBalanceRow(
                        label = "GCash Wallet",
                        expected = rec.expectedGCash,
                        counted = rec.countedGCash,
                        variance = rec.gcashVariance,
                        curr = curr
                    )
                    if (showMaya) {
                        ReconciliationBalanceRow(
                            label = "Maya Wallet",
                            expected = rec.expectedMaya,
                            counted = rec.countedMaya,
                            variance = rec.mayaVariance,
                            curr = curr
                        )
                    }
                    ReconciliationBalanceRow(
                        label = "Smart / TNT Load",
                        expected = rec.expectedSmartLoad,
                        counted = rec.countedSmartLoad,
                        variance = rec.smartLoadVariance,
                        curr = curr
                    )
                    ReconciliationBalanceRow(
                        label = "Globe / TM Load",
                        expected = rec.expectedGlobeLoad,
                        counted = rec.countedGlobeLoad,
                        variance = rec.globeLoadVariance,
                        curr = curr
                    )

                    val denoms = buildList {
                        if (rec.count1000 > 0) add("${curr}1000 × ${rec.count1000}")
                        if (rec.count500 > 0) add("${curr}500 × ${rec.count500}")
                        if (rec.count200 > 0) add("${curr}200 × ${rec.count200}")
                        if (rec.count100 > 0) add("${curr}100 × ${rec.count100}")
                        if (rec.count50 > 0) add("${curr}50 × ${rec.count50}")
                        if (rec.count20 > 0) add("${curr}20 × ${rec.count20}")
                        if (rec.countCoins > 0.0) add("Coins $curr${String.format(currentLocale, "%.2f", rec.countCoins)}")
                    }
                    if (denoms.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hyperOsOverscrollHorizontal()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            denoms.forEach { d ->
                                HeroChip(text = d, variant = HeroChipVariant.Flat, color = HeroColor.Default)
                            }
                        }
                    }

                    if (rec.managerOverrideApproved || rec.discrepancyReason.isNotBlank()) {
                        Surface(
                            shape = HyperOsSquircleShape(12.dp),
                            color = HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (rec.managerOverrideApproved) Icons.Default.VerifiedUser else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (rec.managerOverrideApproved) {
                                            "Approved by ${rec.managerUsername.ifBlank { "Manager" }}"
                                        } else {
                                            "Variance Noted"
                                        },
                                        style = HyperOsTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = HyperOsTheme.colorScheme.onErrorContainer
                                    )
                                }
                                if (rec.discrepancyReason.isNotBlank()) {
                                    Text(
                                        text = rec.discrepancyReason,
                                        style = HyperOsTheme.typography.bodySmall,
                                        color = HyperOsTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    HeroOutlinedButton(
                        onClick = onReprint,
                        text = stringResource(R.string.audit_reprint_z_reading),
                        icon = Icons.Default.Print,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reprint_z_reading_${rec.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ReconciliationBalanceRow(
    label: String,
    expected: Double,
    counted: Double,
    variance: Double,
    curr: String
) {
    val currentLocale = LocalLocale.current.platformLocale
    val isVariance = abs(variance) >= 0.01
    val varPrefix = if (variance > 0.005) "+" else ""
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = HyperOsTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = HyperOsTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Exp $curr${String.format(currentLocale, "%.2f", expected)} · Cnt $curr${String.format(currentLocale, "%.2f", counted)}",
            style = HyperOsTheme.typography.labelSmall.tabular,
            color = HyperOsTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = if (isVariance) "$varPrefix$curr${String.format(currentLocale, "%.2f", variance)}" else "OK",
            style = HyperOsTheme.typography.labelMedium.tabular,
            fontWeight = FontWeight.ExtraBold,
            color = if (isVariance) HyperOsTheme.colorScheme.error else HyperOsTheme.colorScheme.primary
        )
    }
}

@Composable
internal fun ReturnHistoryCard(
    entry: ReturnTransactionWithItems,
    curr: String,
    timestampLabel: String,
    onReprint: () -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    val ret = entry.returnTransaction
    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("return_audit_card_${ret.id}"),
        backgroundColor = HyperOsTheme.colorScheme.surfaceContainerLow,
        borderColor = HyperOsTheme.colorScheme.outlineVariant,
        shape = HeroUITheme.radius.xl
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "#RET-${ret.id} (Orig #TX-${ret.originalTransactionId})",
                            style = HyperOsTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        HeroChip(
                            text = ret.refundMethod.replace("_", " "),
                            color = HeroColor.Primary,
                            variant = HeroChipVariant.Flat
                        )
                    }
                    Text(
                        text = "$timestampLabel · Cashier: ${ret.cashierUsername}",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                    if (ret.customerName.isNotBlank()) {
                        Text(
                            text = "Customer: ${ret.customerName}",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "-$curr${String.format(currentLocale, "%.2f", ret.totalRefundAmount)}",
                    style = HyperOsTheme.typography.titleMedium.tabular,
                    fontWeight = FontWeight.ExtraBold,
                    color = HyperOsTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroChip(
                    text = ret.returnReason,
                    color = HeroColor.Warning,
                    variant = HeroChipVariant.Flat
                )
                if (ret.notes.isNotBlank()) {
                    Text(
                        text = ret.notes,
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (entry.items.isNotEmpty()) {
                HorizontalDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    entry.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.quantity}x ${item.productName} (${item.uomName})",
                                    style = HyperOsTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HeroChip(
                                    text = if (item.restockToInventory) "Restocked" else "Damaged",
                                    color = if (item.restockToInventory) HeroColor.Success else HeroColor.Danger,
                                    variant = HeroChipVariant.Flat
                                )
                                Text(
                                    text = "$curr${String.format(currentLocale, "%.2f", item.refundAmount)}",
                                    style = HyperOsTheme.typography.labelMedium.tabular,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            HeroOutlinedButton(
                onClick = onReprint,
                text = stringResource(R.string.audit_reprint_refund),
                icon = Icons.Default.Print,
                size = HeroSize.Sm,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reprint_return_${ret.id}")
            )
        }
    }
}
