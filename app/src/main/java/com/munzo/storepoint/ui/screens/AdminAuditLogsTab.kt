package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.ReturnTransactionWithItems
import com.munzo.storepoint.data.ShiftReconciliation
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HeroSegmentedTabs
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.printShiftReconciliationReceipt
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.AuditHistoryFilter
import com.munzo.storepoint.util.ReturnMethodFilter
import com.munzo.storepoint.util.ShiftVarianceFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Admin tab combining historical Shift Reconciliation (Z-Reading) logs and
 * itemized Return & Refund history with search, variance/method filtering, and thermal reprints.
 */
@Composable
fun AdminAuditLogsTab(
    viewModel: StorePointViewModel,
    curr: String,
    onRequestReturn: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val reconciliations by viewModel.allShiftReconciliations.collectAsState()
    val sessions by viewModel.allCashierSessions.collectAsState()
    val returnsWithItems by viewModel.allReturnsWithItems.collectAsState()
    val storeConfig by viewModel.storeConfig.collectAsState()

    val shiftsTabLabel = stringResource(R.string.audit_tab_shifts)
    val returnsTabLabel = stringResource(R.string.audit_tab_returns)
    var activeSegment by remember { mutableStateOf("SHIFTS") } // "SHIFTS" | "RETURNS"

    var shiftQuery by remember { mutableStateOf("") }
    var shiftFilter by remember { mutableStateOf(ShiftVarianceFilter.ALL) }
    var expandedShiftId by remember { mutableStateOf<Int?>(null) }

    var returnQuery by remember { mutableStateOf("") }
    var returnFilter by remember { mutableStateOf(ReturnMethodFilter.ALL) }

    val sessionsById = remember(sessions) { sessions.associateBy { it.id } }
    val filteredShifts = remember(reconciliations, shiftQuery, shiftFilter) {
        AuditHistoryFilter.filterShifts(reconciliations, shiftQuery, shiftFilter)
    }
    val shiftSummary = remember(filteredShifts) {
        AuditHistoryFilter.summarizeShifts(filteredShifts)
    }

    val filteredReturns = remember(returnsWithItems, returnQuery, returnFilter) {
        AuditHistoryFilter.filterReturns(returnsWithItems, returnQuery, returnFilter)
    }
    val returnSummary = remember(filteredReturns) {
        AuditHistoryFilter.summarizeReturns(filteredReturns)
    }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_audit_logs_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.audit_shifts_returns_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stringResource(R.string.audit_shifts_returns_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (activeSegment == "RETURNS") {
                HeroButton(
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onRequestReturn()
                    },
                    text = stringResource(R.string.audit_process_new_return),
                    icon = Icons.Default.Add,
                    size = HeroSize.Sm,
                    variant = HeroButtonVariant.Flat,
                    modifier = Modifier.testTag("audit_new_return_btn")
                )
            }
        }

        HeroSegmentedTabs(
            items = listOf("SHIFTS", "RETURNS"),
            selectedItem = activeSegment,
            onItemSelected = {
                tactile.perform(TactileHapticRole.Tap)
                activeSegment = it
            },
            labelProvider = { seg ->
                if (seg == "SHIFTS") "$shiftsTabLabel (${reconciliations.size})"
                else "$returnsTabLabel (${returnsWithItems.size})"
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("audit_segment_tabs")
        )

        if (activeSegment == "SHIFTS") {
            // Shift Z-Reading KPI strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuditMetricTile(
                    label = "Total Shifts",
                    value = "${shiftSummary.totalShifts}",
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                AuditMetricTile(
                    label = "With Variance",
                    value = "${shiftSummary.discrepancyCount}",
                    highlight = shiftSummary.discrepancyCount > 0,
                    modifier = Modifier.weight(1f)
                )
                val cashVarPrefix = if (shiftSummary.netCashVariance > 0.005) "+" else ""
                AuditMetricTile(
                    label = "Net Cash Var",
                    value = "$cashVarPrefix$curr${String.format(Locale.getDefault(), "%.2f", shiftSummary.netCashVariance)}",
                    highlight = abs(shiftSummary.netCashVariance) >= 0.01,
                    modifier = Modifier.weight(1f)
                )
            }

            HeroInput(
                value = shiftQuery,
                onValueChange = { shiftQuery = it },
                placeholder = { Text("Search cashier, manager, shift #, or reason...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (shiftQuery.isNotEmpty()) {
                        IconButton(onClick = { shiftQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audit_shift_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShiftVarianceFilter.entries.forEach { filter ->
                    HeroFilterChip(
                        selected = shiftFilter == filter,
                        onClick = { shiftFilter = filter },
                        label = { Text(filter.label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("shift_filter_${filter.name.lowercase()}")
                    )
                }
            }

            if (filteredShifts.isEmpty()) {
                AuditEmptyState(
                    icon = Icons.Default.FactCheck,
                    title = "No Shift Reconciliations Found",
                    subtitle = "Completed shift Z-readings will appear here with cash denominations, wallet variances, and reprint options."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredShifts, key = { "shift_${it.id}" }) { rec ->
                        val isExpanded = expandedShiftId == rec.id
                        val sessionStart = sessionsById[rec.sessionId]?.startTime ?: rec.timestamp
                        ShiftReconciliationHistoryCard(
                            rec = rec,
                            curr = curr,
                            showMaya = storeConfig?.hasMaya == true ||
                                abs(rec.expectedMaya) >= 0.01 ||
                                abs(rec.countedMaya) >= 0.01,
                            timestampLabel = dateFormatter.format(Date(rec.timestamp)),
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                expandedShiftId = if (isExpanded) null else rec.id
                            },
                            onReprint = {
                                tactile.perform(TactileHapticRole.Tap)
                                viewModel.printShiftReconciliationReceipt(
                                    reconciliation = rec,
                                    startTime = sessionStart
                                ) { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        } else {
            // Return & Refund KPI strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuditMetricTile(
                    label = "Total Returns",
                    value = "${returnSummary.totalReturns}",
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                AuditMetricTile(
                    label = "Refunded",
                    value = "$curr${String.format(Locale.getDefault(), "%.2f", returnSummary.totalRefunded)}",
                    highlight = returnSummary.totalRefunded > 0.0,
                    modifier = Modifier.weight(1f)
                )
                AuditMetricTile(
                    label = "Restocked",
                    value = "${returnSummary.restockedUnits} pcs",
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            HeroInput(
                value = returnQuery,
                onValueChange = { returnQuery = it },
                placeholder = { Text("Search #RET, #TX, cashier, customer, product, or reason...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (returnQuery.isNotEmpty()) {
                        IconButton(onClick = { returnQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audit_return_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReturnMethodFilter.entries.forEach { filter ->
                    HeroFilterChip(
                        selected = returnFilter == filter,
                        onClick = { returnFilter = filter },
                        label = { Text(filter.label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("return_filter_${filter.name.lowercase()}")
                    )
                }
            }

            if (filteredReturns.isEmpty()) {
                AuditEmptyState(
                    icon = Icons.Default.ReceiptLong,
                    title = "No Return or Refund Records",
                    subtitle = "Processed refunds, exchanges, and restocked items will be tracked here for audit review."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredReturns, key = { "ret_${it.returnTransaction.id}" }) { entry ->
                        ReturnHistoryCard(
                            entry = entry,
                            curr = curr,
                            timestampLabel = dateFormatter.format(Date(entry.returnTransaction.timestamp)),
                            onReprint = {
                                tactile.perform(TactileHapticRole.Tap)
                                viewModel.printRefundReceiptHardware(
                                    returnTransaction = entry.returnTransaction,
                                    items = entry.items
                                ) { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditMetricTile(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabular,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShiftReconciliationHistoryCard(
    rec: ShiftReconciliation,
    curr: String,
    showMaya: Boolean,
    timestampLabel: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onReprint: () -> Unit
) {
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
        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = if (rec.hasDiscrepancy) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outlineVariant,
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
                            style = MaterialTheme.typography.titleSmall,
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
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse shift details" else "Expand shift details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Cash Summary Row
            ReconciliationBalanceRow(
                label = "Cash Drawer",
                expected = rec.expectedCash,
                counted = rec.totalCountedCash,
                variance = rec.cashVariance,
                curr = curr
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Digital Wallets Summary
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

                    // Cash Denomination Chips
                    val denoms = buildList {
                        if (rec.count1000 > 0) add("${curr}1000 × ${rec.count1000}")
                        if (rec.count500 > 0) add("${curr}500 × ${rec.count500}")
                        if (rec.count200 > 0) add("${curr}200 × ${rec.count200}")
                        if (rec.count100 > 0) add("${curr}100 × ${rec.count100}")
                        if (rec.count50 > 0) add("${curr}50 × ${rec.count50}")
                        if (rec.count20 > 0) add("${curr}20 × ${rec.count20}")
                        if (rec.countCoins > 0.0) add("Coins $curr${String.format(Locale.getDefault(), "%.2f", rec.countCoins)}")
                    }
                    if (denoms.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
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
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (rec.managerOverrideApproved) {
                                            "Approved by ${rec.managerUsername.ifBlank { "Manager" }}"
                                        } else {
                                            "Variance Noted"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                if (rec.discrepancyReason.isNotBlank()) {
                                    Text(
                                        text = rec.discrepancyReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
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
    val isVariance = abs(variance) >= 0.01
    val varPrefix = if (variance > 0.005) "+" else ""
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Exp $curr${String.format(Locale.getDefault(), "%.2f", expected)} · Cnt $curr${String.format(Locale.getDefault(), "%.2f", counted)}",
            style = MaterialTheme.typography.labelSmall.tabular,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = if (isVariance) "$varPrefix$curr${String.format(Locale.getDefault(), "%.2f", variance)}" else "OK",
            style = MaterialTheme.typography.labelMedium.tabular,
            fontWeight = FontWeight.ExtraBold,
            color = if (isVariance) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ReturnHistoryCard(
    entry: ReturnTransactionWithItems,
    curr: String,
    timestampLabel: String,
    onReprint: () -> Unit
) {
    val ret = entry.returnTransaction
    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("return_audit_card_${ret.id}"),
        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = MaterialTheme.colorScheme.outlineVariant,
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
                            style = MaterialTheme.typography.titleSmall,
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
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (ret.customerName.isNotBlank()) {
                        Text(
                            text = "Customer: ${ret.customerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "-$curr${String.format(Locale.getDefault(), "%.2f", ret.totalRefundAmount)}",
                    style = MaterialTheme.typography.titleMedium.tabular,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.error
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
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (entry.items.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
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
                                    style = MaterialTheme.typography.bodySmall,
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
                                    text = "$curr${String.format(Locale.getDefault(), "%.2f", item.refundAmount)}",
                                    style = MaterialTheme.typography.labelMedium.tabular,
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

@Composable
private fun AuditEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
