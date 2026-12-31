package com.munzo.storepoint.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.munzo.storepoint.data.effectiveHasMaya
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSegmentedTabs
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.printShiftReconciliationReceipt
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.AuditHistoryFilter
import com.munzo.storepoint.util.ReturnMethodFilter
import com.munzo.storepoint.util.ShiftVarianceFilter
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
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
    val currentLocale = LocalLocale.current.platformLocale
    val tactile = rememberTactileFeedback()
    val reconciliations by viewModel.allShiftReconciliations.collectAsStateWithLifecycle()
    val sessions by viewModel.allCashierSessions.collectAsStateWithLifecycle()
    val returnsWithItems by viewModel.allReturnsWithItems.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()

    val shiftsTabLabel = stringResource(R.string.audit_tab_shifts)
    val returnsTabLabel = stringResource(R.string.audit_tab_returns)
    var activeSegment by remember { mutableStateOf("SHIFTS") } // "SHIFTS" | "RETURNS"

    var shiftQuery by remember { mutableStateOf("") }
    var shiftFilter by remember { mutableStateOf(ShiftVarianceFilter.ALL) }
    var expandedShiftId by remember { mutableStateOf<Int?>(null) }

    var returnQuery by remember { mutableStateOf("") }
    var returnFilter by remember { mutableStateOf(ReturnMethodFilter.ALL) }

    val sessionsById = remember(sessions) { sessions.associateBy { it.id } }
    val filteredShifts = com.munzo.storepoint.ui.components.rememberOffThreadFilteredList(
        source = reconciliations,
        query = shiftQuery,
        shiftFilter
    ) { list, q ->
        AuditHistoryFilter.filterShifts(list, q, shiftFilter)
    }
    val shiftSummary = remember(filteredShifts) {
        AuditHistoryFilter.summarizeShifts(filteredShifts)
    }

    val filteredReturns = com.munzo.storepoint.ui.components.rememberOffThreadFilteredList(
        source = returnsWithItems,
        query = returnQuery,
        returnFilter
    ) { list, q ->
        AuditHistoryFilter.filterReturns(list, q, returnFilter)
    }
    val returnSummary = remember(filteredReturns) {
        AuditHistoryFilter.summarizeReturns(filteredReturns)
    }

    val dateFormatter = remember(currentLocale) { SimpleDateFormat("MMM dd, yyyy · hh:mm a", currentLocale) }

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
                    style = HyperOsTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stringResource(R.string.audit_shifts_returns_subtitle),
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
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
            val shiftListState = androidx.compose.foundation.lazy.rememberLazyListState()
            val shiftWindow = com.munzo.storepoint.ui.components.rememberPaginatedList(
                items = filteredShifts,
                listState = shiftListState,
                resetKey = Pair(shiftQuery, shiftFilter)
            )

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
                    value = "$cashVarPrefix$curr${String.format(currentLocale, "%.2f", shiftSummary.netCashVariance)}",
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
                        IconButton(
                            onClick = { shiftQuery = "" },
                            modifier = Modifier.minTouchTarget()
                        ) {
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
                    .hyperOsOverscrollHorizontal()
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
                    state = shiftListState,
                    modifier = Modifier
                        .weight(1f)
                        .hyperOsOverscrollVertical(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(
                        items = shiftWindow.visibleItems,
                        key = { "shift_${it.id}" },
                        contentType = { "shift_reconciliation_card" }
                    ) { rec ->
                        val isExpanded = expandedShiftId == rec.id
                        val sessionStart = sessionsById[rec.sessionId]?.startTime ?: rec.timestamp
                        ShiftReconciliationHistoryCard(
                            rec = rec,
                            curr = curr,
                            showMaya = storeConfig?.effectiveHasMaya == true ||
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
                    if (shiftWindow.hasMore) {
                        item(key = "shift_audit_pagination_footer", contentType = "pagination_footer") {
                            com.munzo.storepoint.ui.components.LazyPaginationFooter(
                                shownCount = shiftWindow.visibleItems.size,
                                totalCount = shiftWindow.totalCount,
                                onLoadMore = shiftWindow.onLoadMore
                            )
                        }
                    }
                }
            }
        } else {
            val returnListState = androidx.compose.foundation.lazy.rememberLazyListState()
            val returnWindow = com.munzo.storepoint.ui.components.rememberPaginatedList(
                items = filteredReturns,
                listState = returnListState,
                resetKey = Pair(returnQuery, returnFilter)
            )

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
                    value = "$curr${String.format(currentLocale, "%.2f", returnSummary.totalRefunded)}",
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
                        IconButton(
                            onClick = { returnQuery = "" },
                            modifier = Modifier.minTouchTarget()
                        ) {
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
                    .hyperOsOverscrollHorizontal()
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
                    state = returnListState,
                    modifier = Modifier
                        .weight(1f)
                        .hyperOsOverscrollVertical(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(
                        items = returnWindow.visibleItems,
                        key = { "ret_${it.returnTransaction.id}" },
                        contentType = { "return_history_card" }
                    ) { entry ->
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
                    if (returnWindow.hasMore) {
                        item(key = "return_audit_pagination_footer", contentType = "pagination_footer") {
                            com.munzo.storepoint.ui.components.LazyPaginationFooter(
                                shownCount = returnWindow.visibleItems.size,
                                totalCount = returnWindow.totalCount,
                                onLoadMore = returnWindow.onLoadMore
                            )
                        }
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
        shape = HyperOsSquircleShape(16.dp),
        color = if (highlight) HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        else HyperOsTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (highlight) HyperOsTheme.colorScheme.error.copy(alpha = 0.35f)
            else HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = HyperOsTheme.typography.labelSmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = HyperOsTheme.typography.titleMedium.tabular,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlight) HyperOsTheme.colorScheme.error else HyperOsTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuditEmptyState(
    icon: ImageVector,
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
                tint = HyperOsTheme.colorScheme.outline,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = title,
                style = HyperOsTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
