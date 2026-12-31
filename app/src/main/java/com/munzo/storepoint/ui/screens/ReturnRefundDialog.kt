package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.data.ReturnItem
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.data.effectiveHasGCash
import com.munzo.storepoint.data.effectiveHasMaya
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HeroSegmentedTabs
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroSpinner
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.MiuixDropdownMenuItem
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberActionTapGuard
import com.munzo.storepoint.ui.components.rememberDebouncedQuery
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun ReturnRefundDialog(
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val curr = storeConfig?.currencySymbol ?: "₱"

    var selectedTransactionId by remember { mutableStateOf<Int?>(null) }
    var transactionSearchQuery by remember { mutableStateOf("") }
    val debouncedTxSearchQuery = rememberDebouncedQuery(transactionSearchQuery)
    var loadedTx by remember { mutableStateOf<Transaction?>(null) }
    var loadedItems by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    var isLoadingTx by remember { mutableStateOf(false) }
    var isSubmittingReturn by remember { mutableStateOf(false) }
    val submitTapGuard = rememberActionTapGuard(700L)

    val returnSelections = remember { mutableStateMapOf<Int, Pair<Int, Boolean>>() }
    var returnReason by remember { mutableStateOf("Defective / Spoiled") }
    var refundMethod by remember { mutableStateOf("CASH") }
    var customerName by remember { mutableStateOf("") }
    var returnNotes by remember { mutableStateOf("") }
    var completedReturnTx by remember { mutableStateOf<ReturnTransaction?>(null) }
    var completedReturnItems by remember { mutableStateOf<List<ReturnItem>>(emptyList()) }

    val recentTransactions = remember(allTransactions, debouncedTxSearchQuery) {
        if (debouncedTxSearchQuery.isBlank()) {
            allTransactions.take(15)
        } else {
            allTransactions.filter {
                it.id.toString().contains(debouncedTxSearchQuery) ||
                    it.cashierUsername.contains(debouncedTxSearchQuery, ignoreCase = true) ||
                    it.paymentMethod.contains(debouncedTxSearchQuery, ignoreCase = true)
            }.take(15)
        }
    }

    fun loadTransaction(txId: Int) {
        isLoadingTx = true
        selectedTransactionId = txId
        returnSelections.clear()
        viewModel.getTransactionWithItems(txId) { tx, items ->
            isLoadingTx = false
            loadedTx = tx
            loadedItems = items
            refundMethod = if (tx?.paymentMethod.equals("SUKI_CREDIT", ignoreCase = true)) {
                "SUKI_CREDIT"
            } else if (refundMethod == "SUKI_CREDIT") {
                "CASH"
            } else {
                refundMethod
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .imePadding(),
            shape = HyperOsSquircleShape(28.dp),
            color = HyperOsTheme.colorScheme.surface
        ) {
            val ret = completedReturnTx
            if (ret != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Return Success",
                        tint = HyperOsTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "Return Processed Successfully",
                        style = HyperOsTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Return Slip #${ret.id} (Original Tx #${ret.originalTransactionId})",
                        style = HyperOsTheme.typography.bodyMedium,
                        color = HyperOsTheme.colorScheme.outline
                    )

                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = HyperOsSquircleShape(16.dp),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Refunded:", color = HyperOsTheme.colorScheme.onSurface)
                                Text(
                                    "$curr${String.format(currentLocale, "%.2f", ret.totalRefundAmount)}",
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.primary
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Refund Tender:", color = HyperOsTheme.colorScheme.onSurface)
                                Text(ret.refundMethod, fontWeight = FontWeight.SemiBold, color = HyperOsTheme.colorScheme.onSurface)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Reason:", color = HyperOsTheme.colorScheme.onSurface)
                                Text(ret.returnReason, color = HyperOsTheme.colorScheme.onSurface)
                            }
                            if (ret.customerName.isNotBlank()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Customer:", color = HyperOsTheme.colorScheme.onSurface)
                                    Text(ret.customerName, color = HyperOsTheme.colorScheme.onSurface)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Processed By:", color = HyperOsTheme.colorScheme.onSurface)
                                Text(ret.cashierUsername, color = HyperOsTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    HeroButton(
                        onClick = {
                            viewModel.printRefundReceiptHardware(ret, completedReturnItems) { _, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        variant = HeroButtonVariant.Bordered,
                        color = HeroColor.Default,
                        text = "Print Thermal Refund Slip",
                        icon = Icons.Default.Print,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("print_refund_receipt_btn")
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroButton(
                            onClick = {
                                completedReturnTx = null
                                loadedTx = null
                                loadedItems = emptyList()
                                selectedTransactionId = null
                            },
                            variant = HeroButtonVariant.Bordered,
                            color = HeroColor.Default,
                            text = "Process Another Return",
                            modifier = Modifier.weight(1f)
                        )
                        HeroButton(
                            onClick = onDismiss,
                            text = "Done",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("return_done_button")
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = HyperOsTheme.colorScheme.surface,
                    topBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.minTouchTarget()
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = HyperOsTheme.colorScheme.onSurface
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Returns, Refunds & Exchanges",
                                        style = HyperOsTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Lookup sale, restock items, and issue refund tender",
                                        style = HyperOsTheme.typography.bodySmall,
                                        color = HyperOsTheme.colorScheme.outline
                                    )
                                }
                            }
                            HorizontalDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                ) { paddingValues ->
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
                        val isCompact = maxWidth < 650.dp
                        var mobileTab by remember { mutableIntStateOf(if (selectedTransactionId == null) 0 else 1) }

                        @Composable
                        fun TransactionSelectorSection(modifier: Modifier = Modifier) {
                            Column(
                                modifier = modifier,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "1. Select Completed Transaction",
                                    style = HyperOsTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.onSurface
                                )

                                HeroInput(
                                    value = transactionSearchQuery,
                                    onValueChange = { transactionSearchQuery = it },
                                    label = { Text("Search Tx #, Cashier, Tender") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("return_tx_search_input"),
                                    singleLine = true
                                )

                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(HyperOsSquircleShape(14.dp))
                                        .background(HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .hyperOsOverscrollVertical()
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(recentTransactions) { tx ->
                                        val isSelected = selectedTransactionId == tx.id
                                        val dateStr = SimpleDateFormat("MMM dd, HH:mm", currentLocale).format(Date(tx.timestamp))
                                        HeroCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    loadTransaction(tx.id)
                                                    if (isCompact) mobileTab = 1
                                                }
                                                .testTag("tx_card_${tx.id}"),
                                            shape = HyperOsSquircleShape(16.dp),
                                            colors = HyperOsCardDefaults.cardColors(
                                                containerColor = if (isSelected) HyperOsTheme.colorScheme.primaryContainer else HyperOsTheme.colorScheme.surfaceContainerLow
                                            ),
                                            border = BorderStroke(
                                                if (isSelected) 2.dp else 1.dp,
                                                if (isSelected) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Tx #${tx.id} • ${tx.paymentMethod}",
                                                        fontWeight = FontWeight.Bold,
                                                        style = HyperOsTheme.typography.bodyMedium,
                                                        color = HyperOsTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        "$dateStr • Cashier: ${tx.cashierUsername}",
                                                        style = HyperOsTheme.typography.labelSmall,
                                                        color = HyperOsTheme.colorScheme.outline
                                                    )
                                                    if (tx.status != "COMPLETED") {
                                                        Surface(
                                                            color = HyperOsTheme.colorScheme.errorContainer,
                                                            shape = RoundedCornerShape(4.dp),
                                                            modifier = Modifier.padding(top = 2.dp)
                                                        ) {
                                                            Text(
                                                                tx.status,
                                                                style = HyperOsTheme.typography.labelSmall,
                                                                color = HyperOsTheme.colorScheme.onErrorContainer,
                                                                modifier = Modifier.padding(horizontal = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    "$curr${String.format(currentLocale, "%.2f", tx.totalAmount)}",
                                                    fontWeight = FontWeight.Bold,
                                                    color = HyperOsTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        @Composable
                        fun ReturnItemsSection(modifier: Modifier = Modifier) {
                            Column(
                                modifier = modifier,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "2. Items to Return & Restock Options",
                                        style = HyperOsTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )
                                    if (isCompact && loadedTx != null) {
                                        HeroTextButton(
                                            onClick = { mobileTab = 0 },
                                            size = HeroSize.Sm,
                                            icon = Icons.Default.SwapHoriz,
                                            text = "Change Tx"
                                        )
                                    }
                                }

                                if (isLoadingTx) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        HeroSpinner()
                                    }
                                } else if (loadedTx == null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clip(HyperOsSquircleShape(14.dp))
                                            .background(HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.ReceiptLong,
                                                contentDescription = null,
                                                tint = HyperOsTheme.colorScheme.outline,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Text(
                                                "Select a transaction to review its items",
                                                color = HyperOsTheme.colorScheme.outline
                                            )
                                            if (isCompact) {
                                                HeroButton(
                                                    onClick = { mobileTab = 0 },
                                                    text = "Pick a Transaction"
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val activeTx = loadedTx
                                    if (isCompact && activeTx != null) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = HyperOsTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                            shape = HyperOsSquircleShape(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "Tx #${activeTx.id} (${activeTx.paymentMethod})",
                                                    fontWeight = FontWeight.Bold,
                                                    style = HyperOsTheme.typography.labelMedium,
                                                    color = HyperOsTheme.colorScheme.onSecondaryContainer
                                                )
                                                Text(
                                                    "Original Total: $curr${String.format(currentLocale, "%.2f", activeTx.totalAmount)}",
                                                    style = HyperOsTheme.typography.labelSmall,
                                                    color = HyperOsTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }

                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clip(HyperOsSquircleShape(14.dp))
                                            .background(HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                                            .hyperOsOverscrollVertical()
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(loadedItems) { item ->
                                            val currentSelection = returnSelections[item.id]
                                            val isChecked = currentSelection != null
                                            val returnQty = currentSelection?.first ?: 1
                                            val restock = currentSelection?.second ?: true

                                            HeroCard(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = HyperOsSquircleShape(16.dp),
                                                colors = HyperOsCardDefaults.cardColors(
                                                    containerColor = if (isChecked) HyperOsTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f) else HyperOsTheme.colorScheme.surfaceContainerLow
                                                ),
                                                border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.weight(1f),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            HeroCheckbox(
                                                                checked = isChecked,
                                                                onCheckedChange = { checked ->
                                                                    if (checked) {
                                                                        returnSelections[item.id] = Pair(1, true)
                                                                    } else {
                                                                        returnSelections.remove(item.id)
                                                                    }
                                                                },
                                                                modifier = Modifier.testTag("return_check_${item.id}")
                                                            )
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    item.productName,
                                                                    fontWeight = FontWeight.Bold,
                                                                    style = HyperOsTheme.typography.bodyMedium,
                                                                    color = HyperOsTheme.colorScheme.onSurface
                                                                )
                                                                Text(
                                                                    "Sold: ${item.quantity} • Unit: $curr${String.format(currentLocale, "%.2f", item.price)}",
                                                                    style = HyperOsTheme.typography.bodySmall,
                                                                    color = HyperOsTheme.colorScheme.outline
                                                                )
                                                            }
                                                        }
                                                        val itemsNetSubtotal = loadedItems.sumOf { li ->
                                                            (li.price * li.quantity - li.discountAmount).coerceAtLeast(0.0)
                                                        }
                                                        val currentTxForItem = loadedTx
                                                        val paidRatio = if (currentTxForItem != null && itemsNetSubtotal > 0.0) {
                                                            (currentTxForItem.totalAmount / itemsNetSubtotal).coerceIn(0.0, 1.0)
                                                        } else 1.0
                                                        val effectiveUnitPrice = StorePointRepository.roundMoney(
                                                            ((item.price * item.quantity - item.discountAmount).coerceAtLeast(0.0) / item.quantity.coerceAtLeast(1)) * paidRatio
                                                        )
                                                        Text(
                                                            "$curr${String.format(currentLocale, "%.2f", effectiveUnitPrice * (if (isChecked) returnQty else item.quantity))}",
                                                            fontWeight = FontWeight.Bold,
                                                            color = HyperOsTheme.colorScheme.onSurface
                                                        )
                                                    }

                                                    if (isChecked) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(top = 4.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Text(
                                                                    "Return Qty:",
                                                                    style = HyperOsTheme.typography.bodySmall,
                                                                    color = HyperOsTheme.colorScheme.onSurface
                                                                )
                                                                IconButton(
                                                                    onClick = {
                                                                        if (returnQty > 1) {
                                                                            returnSelections[item.id] = Pair(returnQty - 1, restock)
                                                                        }
                                                                    },
                                                                    modifier = Modifier
                                                                        .minTouchTarget()
                                                                        .testTag("return_qty_dec_${item.id}")
                                                                ) {
                                                                    Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
                                                                }
                                                                Text(
                                                                    "$returnQty",
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = HyperOsTheme.colorScheme.onSurface
                                                                )
                                                                IconButton(
                                                                    onClick = {
                                                                        if (returnQty < item.quantity) {
                                                                            returnSelections[item.id] = Pair(returnQty + 1, restock)
                                                                        }
                                                                    },
                                                                    modifier = Modifier
                                                                        .minTouchTarget()
                                                                        .testTag("return_qty_inc_${item.id}")
                                                                ) {
                                                                    Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
                                                                }
                                                            }

                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier.minTouchTarget()
                                                            ) {
                                                                HeroCheckbox(
                                                                    checked = restock,
                                                                    onCheckedChange = { checked ->
                                                                        returnSelections[item.id] = Pair(returnQty, checked)
                                                                    }
                                                                )
                                                                Text(
                                                                    "Restock",
                                                                    style = HyperOsTheme.typography.labelSmall,
                                                                    color = HyperOsTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    val txItemsNetSubtotal = loadedItems.sumOf { li ->
                                        (li.price * li.quantity - li.discountAmount).coerceAtLeast(0.0)
                                    }
                                    val currentTxForSummary = loadedTx
                                    val txPaidRatio = if (currentTxForSummary != null && txItemsNetSubtotal > 0.0) {
                                        (currentTxForSummary.totalAmount / txItemsNetSubtotal).coerceIn(0.0, 1.0)
                                    } else 1.0
                                    val totalRefundAmount = StorePointRepository.roundMoney(
                                        returnSelections.entries.sumOf { (itemId, selection) ->
                                            val item = loadedItems.find { it.id == itemId }
                                            if (item != null) {
                                                val effUnit = StorePointRepository.roundMoney(
                                                    ((item.price * item.quantity - item.discountAmount).coerceAtLeast(0.0) / item.quantity.coerceAtLeast(1)) * txPaidRatio
                                                )
                                                effUnit * selection.first
                                            } else 0.0
                                        }.coerceAtMost(loadedTx?.totalAmount ?: Double.MAX_VALUE)
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                HyperOsSquircleShape(14.dp)
                                            )
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val reasons = listOf(
                                            "Defective / Spoiled",
                                            "Expired Product",
                                            "Wrong Item Given",
                                            "Customer Changed Mind",
                                            "Size / Exchange"
                                        )
                                        var reasonExpanded by remember { mutableStateOf(false) }

                                        val methods = buildList {
                                            if (loadedTx?.paymentMethod.equals("SUKI_CREDIT", ignoreCase = true)) {
                                                val isPh = storeConfig?.countryCode?.equals(RegionCatalog.COUNTRY_PH, ignoreCase = true) ?: true
                                                add("SUKI_CREDIT" to RegionCatalog.creditReversalLabel(isPh))
                                            }
                                            add("CASH" to "Cash Drawer")
                                            if (storeConfig?.effectiveHasGCash == true) {
                                                add("GCASH" to "GCash Wallet")
                                            }
                                            if (storeConfig?.effectiveHasMaya == true) {
                                                add("MAYA" to "Maya Wallet")
                                            }
                                            add("STORE_CREDIT" to "Store Credit")
                                            add("EXCHANGE" to "Item Exchange")
                                        }
                                        var methodExpanded by remember { mutableStateOf(false) }

                                        if (isCompact) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    HeroOutlinedButton(
                                                        onClick = { reasonExpanded = true },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        icon = Icons.Default.ReportProblem,
                                                        trailingIcon = Icons.Default.ArrowDropDown,
                                                        text = "Reason: $returnReason"
                                                    )
                                                    MiuixDropdownMenu(expanded = reasonExpanded, onDismissRequest = { reasonExpanded = false }) {
                                                        reasons.forEach { r ->
                                                            MiuixDropdownMenuItem(
                                                                text = r,
                                                                onClick = {
                                                                    returnReason = r
                                                                    reasonExpanded = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }

                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    val label = methods.find { it.first == refundMethod }?.second ?: refundMethod
                                                    HeroOutlinedButton(
                                                        onClick = { methodExpanded = true },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        icon = Icons.Default.Payment,
                                                        trailingIcon = Icons.Default.ArrowDropDown,
                                                        text = "Refund: $label"
                                                    )
                                                    MiuixDropdownMenu(expanded = methodExpanded, onDismissRequest = { methodExpanded = false }) {
                                                        methods.forEach { (m, name) ->
                                                            MiuixDropdownMenuItem(
                                                                text = name,
                                                                onClick = {
                                                                    refundMethod = m
                                                                    methodExpanded = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(modifier = Modifier.weight(1f)) {
                                                    HeroOutlinedButton(
                                                        onClick = { reasonExpanded = true },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        text = returnReason
                                                    )
                                                    MiuixDropdownMenu(expanded = reasonExpanded, onDismissRequest = { reasonExpanded = false }) {
                                                        reasons.forEach { r ->
                                                            MiuixDropdownMenuItem(
                                                                text = r,
                                                                onClick = {
                                                                    returnReason = r
                                                                    reasonExpanded = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }

                                                Box(modifier = Modifier.weight(1f)) {
                                                    val label = methods.find { it.first == refundMethod }?.second ?: refundMethod
                                                    HeroOutlinedButton(
                                                        onClick = { methodExpanded = true },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        text = label
                                                    )
                                                    MiuixDropdownMenu(expanded = methodExpanded, onDismissRequest = { methodExpanded = false }) {
                                                        methods.forEach { (m, name) ->
                                                            MiuixDropdownMenuItem(
                                                                text = name,
                                                                onClick = {
                                                                    refundMethod = m
                                                                    methodExpanded = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Refund Total:",
                                                style = HyperOsTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = HyperOsTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                "$curr${String.format(currentLocale, "%.2f", totalRefundAmount)}",
                                                style = HyperOsTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = HyperOsTheme.colorScheme.primary
                                            )
                                        }

                                        HeroButton(
                                            onClick = {
                                                if (isSubmittingReturn || !submitTapGuard.tryAcquire()) return@HeroButton
                                                if (returnSelections.isEmpty()) {
                                                    Toast.makeText(context, "Please select at least 1 item to return", Toast.LENGTH_SHORT).show()
                                                    return@HeroButton
                                                }
                                                val drafts = returnSelections.mapNotNull { (itemId, sel) ->
                                                    val item = loadedItems.find { it.id == itemId }
                                                    if (item != null) {
                                                        val effUnit = StorePointRepository.roundMoney(
                                                            ((item.price * item.quantity - item.discountAmount).coerceAtLeast(0.0) / item.quantity.coerceAtLeast(1)) * txPaidRatio
                                                        )
                                                        StorePointViewModel.ReturnItemDraft(
                                                            originalItem = item,
                                                            returnQuantity = sel.first,
                                                            unitRefundPrice = effUnit,
                                                            restockToInventory = sel.second
                                                        )
                                                    } else null
                                                }

                                                val targetTx = loadedTx
                                                if (targetTx == null) {
                                                    Toast.makeText(context, "Transaction is no longer loaded. Please select it again.", Toast.LENGTH_SHORT).show()
                                                    return@HeroButton
                                                }
                                                isSubmittingReturn = true
                                                viewModel.processReturn(
                                                    originalTransactionId = targetTx.id,
                                                    returnedItems = drafts,
                                                    refundMethod = refundMethod,
                                                    returnReason = returnReason,
                                                    customerName = customerName,
                                                    notes = returnNotes,
                                                    onSuccess = { ret ->
                                                        isSubmittingReturn = false
                                                        completedReturnItems = drafts.map { draft ->
                                                            ReturnItem(
                                                                returnTransactionId = ret.id,
                                                                productId = draft.originalItem.productId,
                                                                productName = draft.originalItem.productName,
                                                                quantity = draft.returnQuantity,
                                                                unitPrice = draft.unitRefundPrice,
                                                                refundAmount = draft.returnQuantity * draft.unitRefundPrice,
                                                                uomName = draft.originalItem.uomName,
                                                                restockToInventory = draft.restockToInventory,
                                                                variantId = draft.originalItem.variantId
                                                            )
                                                        }
                                                        completedReturnTx = ret
                                                        Toast.makeText(context, "Return #${ret.id} processed successfully!", Toast.LENGTH_LONG).show()
                                                    },
                                                    onFailure = { err ->
                                                        isSubmittingReturn = false
                                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                                    }
                                                )
                                            },
                                            text = if (isSubmittingReturn) {
                                                "Processing Return..."
                                            } else {
                                                "Complete Return ($curr${String.format(currentLocale, "%.2f", totalRefundAmount)})"
                                            },
                                            icon = Icons.Default.AssignmentReturn,
                                            enabled = returnSelections.isNotEmpty() && !isSubmittingReturn,
                                            color = HeroColor.Primary,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("process_return_submit_btn")
                                        )
                                    }
                                }
                            }
                        }

                        if (isCompact) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val returnTabLabels = listOf(
                                    "1. Select Tx",
                                    if (returnSelections.isEmpty()) "2. Return Items" else "2. Return Items (${returnSelections.size})"
                                )
                                HeroSegmentedTabs(
                                    items = listOf(0, 1),
                                    selectedItem = mobileTab,
                                    onItemSelected = { mobileTab = it },
                                    labelProvider = { returnTabLabels[it] },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    if (mobileTab == 0) {
                                        TransactionSelectorSection(modifier = Modifier.fillMaxSize())
                                    } else {
                                        ReturnItemsSection(modifier = Modifier.fillMaxSize())
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                TransactionSelectorSection(
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .fillMaxHeight()
                                )
                                ReturnItemsSection(
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
