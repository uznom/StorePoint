package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DrawerCashInOutDialog(
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val allDrawerTransactions by viewModel.allDrawerTransactions.collectAsStateWithLifecycle()

    val curr = storeConfig?.currencySymbol ?: "₱"
    val currentDrawerCash = viewModel.getCurrentDrawerCash()

    var selectedAction by remember { mutableStateOf("CASH_IN") }
    var amountText by remember { mutableStateOf("") }
    var reasonText by remember { mutableStateOf("") }
    var kickDrawer by remember { mutableStateOf(true) }
    var printSlip by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }

    val sessionDrawerTx = remember(allDrawerTransactions, activeSession) {
        val sId = activeSession?.id ?: 0
        allDrawerTransactions.filter { it.sessionId == sId }.sortedByDescending { it.timestamp }
    }

    val cashInPresets = listOf("Float Top-Up", "Change Fund Add", "Petty Cash Injection", "Owner Capital")
    val cashOutPresets = listOf("Store Supplies / Packaging", "Ice / Water Purchase", "Jeepney / Delivery Fare", "Store Utilities", "Staff Meals / Snacks", "Supplier COD Payout")

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val isCashOut = selectedAction == "CASH_OUT"
    val signedAmount = if (isCashOut) -parsedAmount else parsedAmount
    val projectedBalance = StorePointRepository.roundMoney(currentDrawerCash + signedAmount)

    val expressive = expressiveColors()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .clip(HyperOsSquircleShape(28.dp)),
            shape = HyperOsSquircleShape(28.dp),
            color = HyperOsTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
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
                        Surface(
                            shape = CircleShape,
                            color = HyperOsTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.PointOfSale,
                                    contentDescription = null,
                                    tint = HyperOsTheme.colorScheme.primary
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Cash Drawer Management",
                                style = HyperOsTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Petty Cash Inflow & Operational Cash Disbursements",
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minTouchTarget()
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HeroDivider(modifier = Modifier.padding(vertical = 12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .hyperOsOverscrollVertical()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Balance & Shift Session Info Banner
                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        shape = HyperOsSquircleShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Current Drawer Cash Balance",
                                    style = HyperOsTheme.typography.labelMedium,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$curr${String.format(Locale.US, "%.2f", currentDrawerCash)}",
                                    style = ExpressiveType.headlineSmall.tabular,
                                    color = HyperOsTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("current_drawer_cash_display")
                                )
                                val sessionInfo = activeSession?.let {
                                    val sdf = SimpleDateFormat("HH:mm", Locale.US)
                                    "Shift #${it.id} • Cashier: ${it.cashierUsername} • Started: ${sdf.format(Date(it.startTime))}"
                                } ?: "No Active Session"
                                Text(
                                    text = sessionInfo,
                                    style = HyperOsTheme.typography.labelSmall,
                                    color = HyperOsTheme.colorScheme.outline
                                )
                            }

                            HeroButton(
                                onClick = {
                                    viewModel.kickCashDrawer { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                variant = HeroButtonVariant.Bordered,
                                color = HeroColor.Default,
                                text = "Kick Drawer",
                                icon = Icons.Default.LockOpen,
                                modifier = Modifier.testTag("test_drawer_kick_btn")
                            )
                        }
                    }

                    // Action Type Selector (Cash In vs Cash Out)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroFilterChip(
                            selected = selectedAction == "CASH_IN",
                            onClick = { selectedAction = "CASH_IN" },
                            label = "Cash In (Float Top-Up)",
                            color = HeroColor.Success,
                            icon = Icons.Default.ArrowDownward,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_cash_in_chip")
                        )

                        HeroFilterChip(
                            selected = selectedAction == "CASH_OUT",
                            onClick = { selectedAction = "CASH_OUT" },
                            label = "Cash Out (Disbursement)",
                            color = HeroColor.Danger,
                            icon = Icons.Default.ArrowUpward,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_cash_out_chip")
                        )
                    }

                    // Amount Input & Quick Increment Buttons
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (selectedAction == "CASH_IN") "Amount to Insert into Drawer" else "Amount to Disburse from Drawer",
                            style = HyperOsTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )

                        HeroInput(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("Amount ($curr)") },
                            placeholder = { Text("0.00") },
                            leadingIcon = { Text(curr, fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_amount_input"),
                            singleLine = true
                        )

                        // Quick Increment Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hyperOsOverscrollHorizontal()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(50.0, 100.0, 200.0, 500.0, 1000.0).forEach { inc ->
                                HeroChip(
                                    text = "+$curr${inc.toInt()}",
                                    variant = HeroChipVariant.Flat,
                                    onClick = {
                                        val cur = amountText.toDoubleOrNull() ?: 0.0
                                        amountText = String.format(Locale.US, "%.2f", cur + inc)
                                    },
                                    modifier = Modifier.testTag("quick_add_${inc.toInt()}")
                                )
                            }
                            if (amountText.isNotBlank()) {
                                HeroChip(
                                    text = "Clear",
                                    variant = HeroChipVariant.Flat,
                                    onClick = { amountText = "" }
                                )
                            }
                        }
                    }

                    // Reason / Purpose Preset Chips & Custom Input
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Purpose / Category Preset",
                            style = HyperOsTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )

                        val currentPresets = if (selectedAction == "CASH_IN") cashInPresets else cashOutPresets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hyperOsOverscrollHorizontal()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            currentPresets.forEach { preset ->
                                val isSelected = reasonText.equals(preset, ignoreCase = true)
                                HeroFilterChip(
                                    selected = isSelected,
                                    onClick = { reasonText = preset },
                                    label = preset
                                )
                            }
                        }

                        HeroInput(
                            value = reasonText,
                            onValueChange = { reasonText = it },
                            label = { Text("Detailed Reason / Explanation") },
                            placeholder = { Text(if (selectedAction == "CASH_IN") "e.g. Additional ${curr}20 bills from bank" else "e.g. Store supplies or delivery fare") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_reason_input"),
                            maxLines = 2
                        )
                    }

                    // Projected Drawer Balance Preview
                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = HyperOsSquircleShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Drawer Impact Summary", style = HyperOsTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Current Balance:", style = HyperOsTheme.typography.bodySmall)
                                Text("$curr${String.format(Locale.US, "%.2f", currentDrawerCash)}", style = HyperOsTheme.typography.bodySmall)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val deltaSign = if (selectedAction == "CASH_IN") "+" else "-"
                                val deltaColor = if (selectedAction == "CASH_IN") expressive.success else HyperOsTheme.colorScheme.error
                                Text(if (selectedAction == "CASH_IN") "(+) Cash Inflow:" else "(-) Cash Outflow:", style = HyperOsTheme.typography.bodySmall)
                                Text("$deltaSign$curr${String.format(Locale.US, "%.2f", parsedAmount)}", style = HyperOsTheme.typography.bodySmall.tabular, fontWeight = FontWeight.Bold, color = deltaColor)
                            }
                            HeroDivider(thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Projected Drawer Total:", fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodyMedium)
                                Text(
                                    text = "$curr${String.format(Locale.US, "%.2f", projectedBalance)}",
                                    style = ExpressiveType.titleMedium.tabular,
                                    color = if (projectedBalance < 0) HyperOsTheme.colorScheme.error else HyperOsTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("projected_drawer_balance_display")
                                )
                            }
                        }
                    }

                    // Execution Checkbox Toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(HyperOsSquircleShape(10.dp))
                                .minTouchTarget()
                                .clickable { kickDrawer = !kickDrawer }
                                .padding(4.dp)
                        ) {
                            HeroCheckbox(
                                checked = kickDrawer,
                                onCheckedChange = { kickDrawer = it },
                                modifier = Modifier.testTag("kick_drawer_checkbox")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kick Cash Drawer", style = HyperOsTheme.typography.bodySmall)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(HyperOsSquircleShape(10.dp))
                                .minTouchTarget()
                                .clickable { printSlip = !printSlip }
                                .padding(4.dp)
                        ) {
                            HeroCheckbox(
                                checked = printSlip,
                                onCheckedChange = { printSlip = it },
                                modifier = Modifier.testTag("print_slip_checkbox")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Print Thermal Audit Slip", style = HyperOsTheme.typography.bodySmall)
                        }
                    }

                    // Recent Shift Drawer Movements Table
                    if (sessionDrawerTx.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Recent Shift Drawer Movements (${sessionDrawerTx.size})",
                                style = HyperOsTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )

                            sessionDrawerTx.take(5).forEach { tx ->
                                HeroCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = HyperOsCardDefaults.cardColors(
                                        containerColor = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    ),
                                    shape = HyperOsSquircleShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val isTxIn = tx.amount > 0
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isTxIn) expressive.successContainer else HyperOsTheme.colorScheme.errorContainer
                                                ) {
                                                    Text(
                                                        text = if (isTxIn) "CASH IN" else "CASH OUT",
                                                        style = HyperOsTheme.typography.labelSmall,
                                                        color = if (isTxIn) expressive.onSuccessContainer else HyperOsTheme.colorScheme.onErrorContainer,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = sdf.format(Date(tx.timestamp)),
                                                    style = HyperOsTheme.typography.labelSmall,
                                                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = tx.reason,
                                                style = HyperOsTheme.typography.bodySmall,
                                                maxLines = 1
                                            )
                                        }

                                        Text(
                                            text = "${if (tx.amount >= 0) "+" else ""}$curr${String.format(Locale.US, "%.2f", tx.amount)}",
                                            style = ExpressiveType.labelLarge.tabular,
                                            color = if (tx.amount >= 0) expressive.success else HyperOsTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer Buttons
                HeroDivider(modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroOutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        text = "Cancel"
                    )

                    HeroButton(
                        onClick = {
                            if (parsedAmount <= 0.0) {
                                Toast.makeText(context, "Please enter a valid amount greater than 0.", Toast.LENGTH_SHORT).show()
                                return@HeroButton
                            }
                            if (isCashOut && currentDrawerCash < parsedAmount) {
                                Toast.makeText(context, "Insufficient cash in drawer for this cash-out.", Toast.LENGTH_SHORT).show()
                                return@HeroButton
                            }
                            isSubmitting = true
                            viewModel.logCashInOutDrawerTransaction(
                                type = selectedAction,
                                amount = parsedAmount,
                                reason = reasonText,
                                kickDrawer = kickDrawer,
                                printSlip = printSlip
                            ) { success, msg ->
                                isSubmitting = false
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                if (success) {
                                    onDismiss()
                                }
                            }
                        },
                        enabled = !isSubmitting && parsedAmount > 0.0 && (!isCashOut || currentDrawerCash >= parsedAmount),
                        color = if (selectedAction == "CASH_IN") HeroColor.Success else HeroColor.Danger,
                        text = if (selectedAction == "CASH_IN") "Record Cash In" else "Disburse Cash Out",
                        icon = if (selectedAction == "CASH_IN") Icons.Default.AddCircle else Icons.Default.RemoveCircle,
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("confirm_drawer_tx_btn")
                    )
                }
            }
        }
    }
}
