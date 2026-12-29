package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.LazyPaginationFooter
import com.munzo.storepoint.ui.components.rememberOffThreadFilteredList
import com.munzo.storepoint.ui.components.rememberPaginatedList
import com.munzo.storepoint.ui.theme.ExpressivePillBadge
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.tabular
import java.util.Locale

@Composable
fun AdminSukiCreditTab(
    viewModel: StorePointViewModel,
    curr: String
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val isPhilippinesRegion = storeConfig?.countryCode?.equals(com.munzo.storepoint.data.RegionCatalog.COUNTRY_PH, ignoreCase = true) ?: true
    val creditTerm = com.munzo.storepoint.data.RegionCatalog.creditCustomerTerm(isPhilippinesRegion)
    val customers by viewModel.allCustomers.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var withBalanceOnly by remember { mutableStateOf(false) }

    var showFormDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerAccount?>(null) }
    var repayTarget by remember { mutableStateOf<CustomerAccount?>(null) }
    var historyTarget by remember { mutableStateOf<CustomerAccount?>(null) }
    var deleteTarget by remember { mutableStateOf<CustomerAccount?>(null) }

    val totalReceivables = remember(customers) { customers.sumOf { it.currentBalance } }
    val unpaidAccountsCount = remember(customers) { customers.count { it.currentBalance > 0.01 } }

    val filtered = rememberOffThreadFilteredList(
        customers,
        searchQuery,
        withBalanceOnly
    ) { list, rawQuery ->
        val q = rawQuery.trim()
        list.filter { acct ->
            val matchesBal = !withBalanceOnly || acct.currentBalance > 0.01
            val matchesQuery = q.isEmpty() ||
                acct.name.contains(q, ignoreCase = true) ||
                acct.phone.contains(q, ignoreCase = true) ||
                acct.address.contains(q, ignoreCase = true)
            matchesBal && matchesQuery
        }
    }
    val listState = rememberLazyListState()
    val paginatedCustomers = rememberPaginatedList(
        items = filtered,
        listState = listState,
        resetKey = searchQuery to withBalanceOnly
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_suki_credit_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(com.munzo.storepoint.data.RegionCatalog.creditSectionTitle(isPhilippinesRegion), style = ExpressiveType.titleLarge)
                Text(
                    com.munzo.storepoint.data.RegionCatalog.creditSectionSubtitle(isPhilippinesRegion),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HeroButton(
                onClick = {
                    editingCustomer = null
                    showFormDialog = true
                },
                text = if (isPhilippinesRegion) "New Suki" else "New Account",
                icon = Icons.Default.PersonAdd,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Md,
                modifier = Modifier.testTag("admin_add_suki_btn")
            )
        }

        // KPI Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SukiKpiMiniCard(
                label = "Total Receivables",
                value = "$curr${String.format(currentLocale, "%.2f", totalReceivables)}",
                accentColor = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
            SukiKpiMiniCard(
                label = "With Balance",
                value = "$unpaidAccountsCount / ${customers.size}",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        // Search + Filter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroInput(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search $creditTerm name, phone, or address...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            HeroFilterChip(
                selected = withBalanceOnly,
                onClick = { withBalanceOnly = !withBalanceOnly },
                label = "Unpaid Only"
            )
        }

        if (filtered.isEmpty()) {
            ExpressiveEmptyState(
                icon = Icons.Default.AccountBalanceWallet,
                title = if (customers.isEmpty()) "No $creditTerm Accounts Yet" else "No Matching Accounts",
                subtitle = if (customers.isEmpty()) {
                    val btnLabel = if (isPhilippinesRegion) "New Suki" else "New Account"
                    "Tap '$btnLabel' to start tracking offline credit and repayment ledgers."
                } else {
                    "No $creditTerm accounts match the current search or filter."
                }
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = paginatedCustomers.visibleItems,
                    key = { it.id },
                    contentType = { "suki_customer_card" }
                ) { customer ->
                    val usage = if (customer.creditLimit > 0.0) {
                        (customer.currentBalance / customer.creditLimit).toFloat().coerceIn(0f, 1f)
                    } else if (customer.currentBalance > 0.0) 1f else 0f

                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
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
                                    Text(
                                        text = customer.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            customer.phone.takeIf { it.isNotBlank() },
                                            customer.address.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ").ifBlank { "No contact details" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ExpressivePillBadge(
                                    text = "$curr${String.format(currentLocale, "%.2f", customer.currentBalance)}",
                                    containerColor = if (customer.currentBalance > 0.01) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (customer.currentBalance > 0.01) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Credit Utilization",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Limit: $curr${String.format(currentLocale, "%.2f", customer.creditLimit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                ExpressiveSquiggleLinearProgress(
                                    progress = usage,
                                    modifier = Modifier.fillMaxWidth(),
                                    color = if (usage >= 0.9f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeroButton(
                                    onClick = { repayTarget = customer },
                                    text = "Record Payment",
                                    icon = Icons.Default.Payments,
                                    color = HeroColor.Primary,
                                    variant = HeroButtonVariant.Solid,
                                    size = HeroSize.Sm,
                                    enabled = customer.currentBalance > 0.01
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilledTonalIconButton(
                                        onClick = { historyTarget = customer },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.History, "Ledger", modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconButton(
                                        onClick = {
                                            editingCustomer = customer
                                            showFormDialog = true
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    FilledTonalIconButton(
                                        onClick = { deleteTarget = customer },
                                        modifier = Modifier.size(48.dp),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    ) {
                                        Icon(Icons.Default.Delete, "Delete", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                if (paginatedCustomers.hasMore) {
                    item(key = "suki_customers_pagination_footer", contentType = "pagination_footer") {
                        LazyPaginationFooter(window = paginatedCustomers, itemLabel = "$creditTerm accounts")
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        SukiCustomerFormDialog(
            editingCustomer = editingCustomer,
            curr = curr,
            isPhilippinesRegion = isPhilippinesRegion,
            onSave = { account ->
                viewModel.saveCustomerAccount(account) { ok, msg, _ ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (ok) showFormDialog = false
                }
            },
            onDismiss = { showFormDialog = false }
        )
    }

    repayTarget?.let { target ->
        SukiRepaymentDialog(
            customer = target,
            curr = curr,
            viewModel = viewModel,
            onDismiss = { repayTarget = null }
        )
    }

    historyTarget?.let { target ->
        SukiLedgerHistoryDialog(
            customer = target,
            curr = curr,
            viewModel = viewModel,
            onDismiss = { historyTarget = null }
        )
    }

    deleteTarget?.let { target ->
        ExpressiveAlertDialog(
            onDismissRequest = { deleteTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete $creditTerm Account?", style = ExpressiveType.headlineSmall) },
            text = {
                Text(
                    if (target.currentBalance > 0.01) {
                        "${target.name} still has an unpaid balance of $curr${String.format(currentLocale, "%.2f", target.currentBalance)}. Settle the balance before deleting."
                    } else {
                        "Remove ${target.name} and their settled credit ledger permanently?"
                    }
                )
            },
            confirmButton = {
                if (target.currentBalance <= 0.01) {
                    HeroButton(
                        onClick = {
                            viewModel.deleteCustomerAccount(target.id) { _, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                            deleteTarget = null
                        },
                        text = "Delete",
                        color = HeroColor.Danger,
                        variant = HeroButtonVariant.Solid
                    )
                }
            },
            dismissButton = {
                HeroTextButton(onClick = { deleteTarget = null }, text = "Close")
            }
        )
    }
}

@Composable
private fun SukiKpiMiniCard(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = ExpressiveType.titleLarge.tabular, color = accentColor, maxLines = 1)
        }
    }
}
