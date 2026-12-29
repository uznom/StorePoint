package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.ExpressiveModalBottomSheet
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.PdfExportUtil
import com.munzo.storepoint.util.ReceiptDateRange
import com.munzo.storepoint.util.ReceiptHistoryFilter
import com.munzo.storepoint.util.ReceiptStatusFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared searchable Receipt History & Reprint viewer used in both Admin Dashboard
 * and Cashier POS Drawer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptHistoryContent(
    viewModel: StorePointViewModel,
    curr: String,
    onRequestReturn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allItems by viewModel.allTransactionItems.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var dateRange by remember { mutableStateOf(ReceiptDateRange.LAST_7_DAYS) }
    var statusFilter by remember { mutableStateOf(ReceiptStatusFilter.ALL) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var isPrinting by remember { mutableStateOf(false) }

    val itemIndex by androidx.compose.runtime.produceState(emptyMap<Int, List<TransactionItem>>() to emptyMap<Int, Int>(), allItems) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val grouped = allItems.groupBy { it.transactionId }
            grouped to grouped.mapValues { (_, list) -> list.sumOf { it.quantity } }
        }
    }
    val itemsByTxId = itemIndex.first
    val itemCountByTxId = itemIndex.second
    val filteredTransactions = com.munzo.storepoint.ui.components.rememberOffThreadFilteredList(
        source = transactions,
        query = searchQuery,
        dateRange,
        statusFilter
    ) { list, q ->
        ReceiptHistoryFilter.filter(
            transactions = list,
            query = q,
            dateRange = dateRange,
            statusFilter = statusFilter
        )
    }
    val filteredTotal = remember(filteredTransactions) {
        StorePointRepository.roundMoney(
            filteredTransactions
                .filter { it.status.uppercase() !in setOf("VOIDED", "CANCELLED", "REFUNDED") }
                .sumOf { it.totalAmount }
        )
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val paginatedWindow = com.munzo.storepoint.ui.components.rememberPaginatedList(
        items = filteredTransactions,
        listState = listState,
        resetKey = Triple(searchQuery, dateRange, statusFilter)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("receipt_history_root"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Input
        HeroInput(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text(stringResource(R.string.receipt_history_search_label)) },
            placeholder = { Text(stringResource(R.string.receipt_history_search_placeholder)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("receipt_history_search_input"),
            shape = HeroUITheme.radius.md
        )

        // Date Range Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReceiptDateRange.entries.forEach { range ->
                HeroFilterChip(
                    selected = dateRange == range,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        dateRange = range
                    },
                    label = { Text(range.label, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("receipt_range_${range.name.lowercase()}")
                )
            }
        }

        // Status Filter Pills + Summary Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReceiptStatusFilter.entries.forEach { status ->
                HeroFilterChip(
                    selected = statusFilter == status,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        statusFilter = status
                    },
                    label = { Text(status.label, fontWeight = FontWeight.Medium) },
                    modifier = Modifier.testTag("receipt_status_${status.name.lowercase()}")
                )
            }
        }

        // Summary Strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveLargeIncreasedShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = filteredTransactions.size,
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn()).togetherWith(
                            slideOutVertically { -it / 2 } + fadeOut()
                        )
                    },
                    label = "receiptMatchCount",
                    modifier = Modifier.elasticValuePop(filteredTransactions.size)
                ) { count ->
                    Text(
                        text = "$count receipts matched",
                        style = MaterialTheme.typography.labelLarge.tabular,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                AnimatedContent(
                    targetState = filteredTotal,
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn()).togetherWith(
                            slideOutVertically { -it / 2 } + fadeOut()
                        )
                    },
                    label = "receiptNetTotal",
                    modifier = Modifier.elasticValuePop(filteredTotal)
                ) { total ->
                    Text(
                        text = "Net Active: $curr${String.format(Locale.US, "%.2f", total)}",
                        style = MaterialTheme.typography.labelLarge.tabular,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                ExpressiveEmptyState(
                    icon = Icons.Default.ReceiptLong,
                    title = stringResource(R.string.receipt_history_empty_title),
                    subtitle = stringResource(R.string.receipt_history_empty_subtitle)
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = paginatedWindow.visibleItems,
                    key = { it.id },
                    contentType = { "receipt_history_row" }
                ) { tx ->
                    ReceiptHistoryRowCard(
                        transaction = tx,
                        itemCount = itemCountByTxId[tx.id] ?: 0,
                        curr = curr,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            selectedTransaction = tx
                        },
                        modifier = Modifier.animateItem()
                    )
                }
                if (paginatedWindow.hasMore) {
                    item(key = "receipt_history_pagination_footer", contentType = "pagination_footer") {
                        com.munzo.storepoint.ui.components.LazyPaginationFooter(
                            shownCount = paginatedWindow.visibleItems.size,
                            totalCount = paginatedWindow.totalCount,
                            onLoadMore = paginatedWindow.onLoadMore
                        )
                    }
                }
            }
        }
    }

    // Receipt Detail Bottom Sheet
    selectedTransaction?.let { tx ->
        val txItems = itemsByTxId[tx.id].orEmpty()
        ExpressiveModalBottomSheet(
            onDismissRequest = { selectedTransaction = null }
        ) {
            ReceiptDetailSheetContent(
                transaction = tx,
                items = txItems,
                curr = curr,
                isPrinting = isPrinting,
                onReprintThermal = {
                    isPrinting = true
                    viewModel.printReceiptHardware(tx, txItems) { ok, msg ->
                        isPrinting = false
                        tactile.perform(if (ok) TactileHapticRole.ConfirmSuccess else TactileHapticRole.WarningReject)
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                onExportPdf = {
                    val config = storeConfig ?: StoreConfig(
                        id = 1,
                        storeName = "StorePoint POS",
                        currencySymbol = curr,
                        taxPercentage = 12.0
                    )
                    tactile.perform(TactileHapticRole.Tap)
                    PdfExportUtil.exportReceiptPdf(context, config, tx, txItems)
                },
                onLaunchReturn = onRequestReturn?.let { openReturn ->
                    {
                        selectedTransaction = null
                        openReturn()
                    }
                }
            )
        }
    }
}

/**
 * Full-screen responsive dialog wrapper so Cashiers can search and reprint past receipts
 * straight from the Cashier Navigation Drawer.
 */
@Composable
fun ReceiptHistoryDialog(
    viewModel: StorePointViewModel,
    curr: String,
    onRequestReturn: () -> Unit,
    onDismiss: () -> Unit
) {
    val metrics = LocalAdaptiveMetrics.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HeroCard(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 16.dp)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = metrics.heightDp * 0.88f),
            shape = HeroUITheme.radius.xxl,
            backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            borderColor = MaterialTheme.colorScheme.outlineVariant
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.receipt_history_title),
                            style = ExpressiveType.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("receipt_history_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close receipt history")
                    }
                }

                ReceiptHistoryContent(
                    viewModel = viewModel,
                    curr = curr,
                    onRequestReturn = {
                        onDismiss()
                        onRequestReturn()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ReceiptHistoryRowCard(
    transaction: Transaction,
    itemCount: Int,
    curr: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentLocale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
    val formattedDate = remember(transaction.timestamp, currentLocale) {
        SimpleDateFormat("MMM dd, yyyy · hh:mm a", currentLocale).format(Date(transaction.timestamp))
    }
    val statusColor = when (transaction.status.uppercase()) {
        "REFUNDED", "PARTIALLY_REFUNDED" -> HeroColor.Warning
        "VOIDED", "CANCELLED" -> HeroColor.Danger
        else -> HeroColor.Success
    }
    val accentTint = when (statusColor) {
        HeroColor.Warning -> MaterialTheme.colorScheme.tertiary
        HeroColor.Danger -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        shape = ExpressiveLargeIncreasedShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accentTint.copy(alpha = 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("receipt_row_${transaction.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "#TX-${transaction.id}",
                        style = MaterialTheme.typography.titleMedium.tabular,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HeroChip(
                        text = transaction.paymentMethod,
                        color = HeroColor.Primary,
                        variant = HeroChipVariant.Flat
                    )
                    val statutoryBadge = when (transaction.discountType.uppercase()) {
                        "SENIOR_PWD" -> "SC/PWD 20%"
                        "SENIOR_PWD_BNPC_5" -> "SC/PWD 5% BNPC"
                        else -> null
                    }
                    if (statutoryBadge != null) {
                        HeroChip(
                            text = statutoryBadge,
                            color = HeroColor.Success,
                            variant = HeroChipVariant.Flat
                        )
                    }
                }
                Text(
                    text = "$curr${String.format(Locale.US, "%.2f", transaction.totalAmount)}",
                    style = MaterialTheme.typography.titleMedium.tabular,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$formattedDate · @${transaction.cashierUsername} · $itemCount items",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                HeroChip(
                    text = transaction.status.replace('_', ' '),
                    color = statusColor,
                    variant = HeroChipVariant.Flat
                )
            }

            val beneficiarySummary = buildList {
                if (transaction.seniorPwdName.isNotBlank()) add("SC/PWD: ${transaction.seniorPwdName}")
                if (transaction.seniorPwdId.isNotBlank()) add("ID: ${transaction.seniorPwdId}")
            }.joinToString(" · ")
            if (beneficiarySummary.isNotBlank()) {
                Text(
                    text = beneficiarySummary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (transaction.customerName.isNotBlank()) {
                Text(
                    text = transaction.customerName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReceiptDetailSheetContent(
    transaction: Transaction,
    items: List<TransactionItem>,
    curr: String,
    isPrinting: Boolean,
    onReprintThermal: () -> Unit,
    onExportPdf: () -> Unit,
    onLaunchReturn: (() -> Unit)?
) {
    val currentLocale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
    val formattedDate = remember(transaction.timestamp, currentLocale) {
        SimpleDateFormat("MMM dd, yyyy · hh:mm:ss a", currentLocale).format(Date(transaction.timestamp))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Receipt #TX-${transaction.id}",
                    style = ExpressiveType.headlineSmall.tabular,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$formattedDate · Cashier @${transaction.cashierUsername}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HeroChip(
                text = transaction.status.replace('_', ' '),
                color = if (transaction.status.equals("COMPLETED", ignoreCase = true)) HeroColor.Success else HeroColor.Warning,
                variant = HeroChipVariant.Solid
            )
        }

        if (transaction.seniorPwdName.isNotBlank() || transaction.seniorPwdId.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (transaction.discountType.equals("SENIOR_PWD_BNPC_5", ignoreCase = true)) {
                            "Senior / PWD 5% BNPC Grocery Discount"
                        } else {
                            "Senior / PWD 20% Statutory Discount"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (transaction.seniorPwdName.isNotBlank()) {
                        Text(
                            text = "Beneficiary: ${transaction.seniorPwdName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (transaction.seniorPwdId.isNotBlank()) {
                        Text(
                            text = "OSCA / PWD ID: ${transaction.seniorPwdId}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else if (transaction.customerName.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "Customer / Notes: ${transaction.customerName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (items.isEmpty()) {
            Text(
                text = "No line items recorded for this transaction.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.productName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${item.quantity} × $curr${String.format(Locale.US, "%.2f", item.price)} (${item.uomName})",
                                style = MaterialTheme.typography.labelSmall.tabular,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$curr${String.format(Locale.US, "%.2f", item.price * item.quantity)}",
                            style = MaterialTheme.typography.bodyMedium.tabular,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        ReceiptTotalRow("Subtotal / Net Base", "$curr${String.format(Locale.US, "%.2f", transaction.subtotal)}")
        if (transaction.discountAmount > 0.0) {
            val discLabel = when (transaction.discountType.uppercase()) {
                "SENIOR_PWD" -> "Less SC/PWD 20%"
                "SENIOR_PWD_BNPC_5" -> "Less SC/PWD 5% BNPC"
                else -> "Order Discount"
            }
            ReceiptTotalRow(discLabel, "-$curr${String.format(Locale.US, "%.2f", transaction.discountAmount)}")
        }
        if (transaction.vatExemptSales > 0.0) {
            ReceiptTotalRow("VAT-Exempt Sales", "$curr${String.format(Locale.US, "%.2f", transaction.vatExemptSales)}")
        }
        ReceiptTotalRow(
            if (transaction.taxAmount <= 0.0 && (transaction.vatExemptSales > 0.0 || transaction.customerName.contains("VAT-Exempt", ignoreCase = true))) "VAT (Exempt)" else "Included VAT",
            "$curr${String.format(Locale.US, "%.2f", transaction.taxAmount)}"
        )
        ReceiptTotalRow("Total Paid (${transaction.paymentMethod})", "$curr${String.format(Locale.US, "%.2f", transaction.totalAmount)}", bold = true)
        if (transaction.cashPaid > 0.0) {
            ReceiptTotalRow("Tendered / Change", "$curr${String.format(Locale.US, "%.2f", transaction.cashPaid)} / $curr${String.format(Locale.US, "%.2f", transaction.changeAmount)}")
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroButton(
                onClick = onReprintThermal,
                enabled = !isPrinting,
                text = if (isPrinting) "Printing…" else "Reprint",
                icon = Icons.Default.Print,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Md,
                modifier = Modifier
                    .weight(1f)
                    .testTag("receipt_detail_reprint_btn")
            )
            HeroButton(
                onClick = onExportPdf,
                text = "PDF",
                icon = Icons.Default.Description,
                color = HeroColor.Default,
                variant = HeroButtonVariant.Bordered,
                size = HeroSize.Md,
                modifier = Modifier
                    .weight(1f)
                    .testTag("receipt_detail_pdf_btn")
            )
        }

        if (onLaunchReturn != null && transaction.status.uppercase() !in setOf("VOIDED", "CANCELLED", "REFUNDED")) {
            HeroButton(
                onClick = onLaunchReturn,
                text = "Process Return / Refund",
                icon = Icons.Default.AssignmentReturn,
                color = HeroColor.Warning,
                variant = HeroButtonVariant.Flat,
                size = HeroSize.Md,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_detail_return_btn")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ReceiptTotalRow(
    label: String,
    value: String,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall).tabular,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
