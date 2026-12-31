package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.StorePointRepository.WalletType
import com.munzo.storepoint.data.WalletLedgerEntry
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSpinner
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.LazyPaginationFooter
import com.munzo.storepoint.ui.components.rememberPaginatedList
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.abs

/**
 * Admin-only wallet reload and history.
 */
@Composable
fun WalletReloadCard(
    viewModel: StorePointViewModel,
    isAdmin: Boolean,
    curr: String,
    modifier: Modifier = Modifier
) {
    var selectedWallet by remember { mutableStateOf(WalletType.SMART) }
    var showReloadDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    var amountInput by remember { mutableStateOf("") }
    var referenceInput by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val walletOptions = listOf(
        "GCash" to WalletType.GCASH,
        "Maya" to WalletType.MAYA,
        "Smart / TNT" to WalletType.SMART,
        "Globe / TM" to WalletType.GLOBE
    )
    val currentLabel = walletOptions.first { it.second == selectedWallet }.first

    HeroCard(
        modifier = modifier.fillMaxWidth(),
        shape = HyperOsSquircleShape(18.dp),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Reload Wallet Float",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Record money you loaded into your own e-wallet accounts.",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isAdmin) {
                Surface(
                    shape = HyperOsSquircleShape(10.dp),
                    color = HyperOsTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Admin access required. Only an owner or supervisor can reload a wallet float.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Text(
                    text = "Select the wallet you funded:",
                    style = HyperOsTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hyperOsOverscrollHorizontal()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    walletOptions.forEach { (label, key) ->
                        HeroFilterChip(
                            selected = selectedWallet == key,
                            onClick = { selectedWallet = key },
                            label = label
                        )
                    }
                }

                HeroButton(
                    onClick = {
                        amountInput = ""
                        referenceInput = ""
                        dialogError = ""
                        showReloadDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_reload_open_btn"),
                    icon = Icons.Default.Add,
                    text = "Reload $currentLabel"
                )

                HeroTextButton(
                    onClick = { showHistoryDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Default.History,
                    text = "View $currentLabel ledger history"
                )
            }
        }
    }

    if (showReloadDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { if (!isSaving) showReloadDialog = false },
            adaptiveSheetOnCompact = true,
            icon = {
                Icon(
                    Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.primary
                )
            },
            title = { Text("Reload $currentLabel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Enter the amount you loaded into your own $currentLabel account. " +
                            "This increases the float StorePoint sells from and is recorded in the wallet ledger.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                    HeroInput(
                        value = amountInput,
                        onValueChange = { input ->
                            amountInput = input.filter { it.isDigit() || it == '.' }
                            dialogError = ""
                        },
                        label = { Text("Amount ($curr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = dialogError.isNotEmpty(),
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_reload_amount_input")
                    )
                    HeroInput(
                        value = referenceInput,
                        onValueChange = { referenceInput = it },
                        label = { Text("Reference (optional)") },
                        placeholder = { Text("e.g. GCash ref no.") },
                        singleLine = true,
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_reload_ref_input")
                    )
                    if (dialogError.isNotEmpty()) {
                        Text(
                            dialogError,
                            color = HyperOsTheme.colorScheme.error,
                            style = HyperOsTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                HeroButton(
                    enabled = !isSaving && amountInput.isNotBlank(),
                    modifier = Modifier.testTag("wallet_reload_confirm_btn"),
                    onClick = {
                        val amount = amountInput.toDoubleOrNull()
                        if (amount == null || amount <= 0.0) {
                            dialogError = "Enter an amount greater than zero."
                        } else {
                            isSaving = true
                            viewModel.reloadWallet(
                                walletLabel = currentLabel,
                                amount = amount,
                                reference = referenceInput,
                                onSuccess = {
                                    isSaving = false
                                    showReloadDialog = false
                                },
                                onFailure = { err ->
                                    isSaving = false
                                    dialogError = err
                                }
                            )
                        }
                    }
                ) {
                    if (isSaving) {
                        HeroSpinner(size = 16.dp, strokeWidth = 2.dp)
                    } else {
                        Text("Confirm Reload")
                    }
                }
            },
            dismissButton = {
                HeroTextButton(onClick = { showReloadDialog = false }, enabled = !isSaving, text = "Cancel")
            }
        )
    }

    if (showHistoryDialog) {
        WalletHistoryDialog(
            viewModel = viewModel,
            walletLabel = currentLabel,
            curr = curr,
            onDismiss = { showHistoryDialog = false }
        )
    }
}

@Composable
private fun WalletHistoryDialog(
    viewModel: StorePointViewModel,
    walletLabel: String,
    curr: String,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentLocale = LocalLocale.current.platformLocale
    var entries by remember { mutableStateOf<List<WalletLedgerEntry>?>(null) }
    var derivedBalance by remember { mutableStateOf<Double?>(null) }

    remember(walletLabel) {
        scope.launch {
            entries = viewModel.getRecentWalletHistory(walletLabel, 50)
            derivedBalance = viewModel.getSystemDerivedWalletBalance(walletLabel)
        }
        true
    }

    val formatter = remember(currentLocale) { SimpleDateFormat("MMM d, h:mm a", currentLocale) }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        scrollable = false,
        icon = {
            Icon(
                Icons.Default.History,
                contentDescription = null,
                tint = HyperOsTheme.colorScheme.primary
            )
        },
        title = { Text("$walletLabel History") },
        text = {
            val list = entries
            when {
                list == null -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HeroSpinner()
                }

                list.isEmpty() -> ExpressiveEmptyState(
                    icon = Icons.Default.History,
                    title = "No Movements Yet",
                    subtitle = "Wallet reloads, sales, and reconciliations will appear here."
                )

                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val totalInflow = list.filter { it.delta > 0 }.sumOf { it.delta }
                    val totalOutflow = list.filter { it.delta < 0 }.sumOf { abs(it.delta) }
                    val totalFeeProfit = list.sumOf { entry ->
                        val feeMatch = Regex("""Fee Profit:\s*₱?([\d.]+)""").find(entry.notes)
                        feeMatch?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
                    }

                    derivedBalance?.let {
                        Surface(
                            shape = HyperOsSquircleShape(14.dp),
                            color = HyperOsTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    "System-derived balance",
                                    style = HyperOsTheme.typography.labelSmall,
                                    color = HyperOsTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    "$curr${String.format(currentLocale, "%.2f", it)}",
                                    style = HyperOsTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Surface(
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "LEDGER RECONCILIATION SUMMARY",
                                style = HyperOsTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.outline
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Inflows (Reloads/Cash-In):", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                                Text("+$curr${String.format(currentLocale, "%.2f", totalInflow)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.primary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Outflows (Disbursed/Sales):", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                                Text("-$curr${String.format(currentLocale, "%.2f", totalOutflow)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.error)
                            }
                            if (totalFeeProfit > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Accumulated Fee Profits:", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.tertiary)
                                    Text("+$curr${String.format(currentLocale, "%.2f", totalFeeProfit)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = HyperOsTheme.colorScheme.tertiary)
                                }
                            }
                        }
                    }

                    val walletListState = rememberLazyListState()
                    val paginatedWalletEntries = rememberPaginatedList(
                        items = list,
                        listState = walletListState,
                        resetKey = walletLabel
                    )
                    LazyColumn(
                        state = walletListState,
                        modifier = Modifier
                            .heightIn(max = 280.dp)
                            .hyperOsOverscrollVertical(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            items = paginatedWalletEntries.visibleItems,
                            key = { it.id },
                            contentType = { "wallet_ledger_row" }
                        ) { entry ->
                            WalletLedgerRow(entry, curr, formatter)
                        }
                        if (paginatedWalletEntries.hasMore) {
                            item(key = "wallet_ledger_pagination_footer", contentType = "pagination_footer") {
                                LazyPaginationFooter(window = paginatedWalletEntries, itemLabel = "wallet movements")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            HeroTextButton(onClick = onDismiss, text = "Close")
        }
    )
}

@Composable
private fun WalletLedgerRow(
    entry: WalletLedgerEntry,
    curr: String,
    formatter: SimpleDateFormat
) {
    val currentLocale = LocalLocale.current.platformLocale
    val isCredit = entry.delta >= 0.0
    val tint = if (isCredit) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.error

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, HyperOsTheme.colorScheme.outlineVariant, HyperOsSquircleShape(10.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.type,
                    style = HyperOsTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatter.format(Date(entry.timestamp)),
                    style = HyperOsTheme.typography.labelSmall,
                    color = HyperOsTheme.colorScheme.outline
                )
            }
            Text(
                text = buildString {
                    append(entry.actorUsername)
                    if (entry.reference.isNotBlank()) append(" - ${entry.reference}")
                },
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.notes.isNotBlank()) {
                Text(
                    text = entry.notes,
                    style = HyperOsTheme.typography.labelSmall,
                    color = HyperOsTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = (if (isCredit) "+" else "") +
                    "$curr${String.format(currentLocale, "%.2f", entry.delta)}",
                style = HyperOsTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = "bal $curr${String.format(currentLocale, "%.2f", entry.balanceAfter)}",
                style = HyperOsTheme.typography.labelSmall,
                color = HyperOsTheme.colorScheme.outline
            )
        }
    }
}
