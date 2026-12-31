package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.effectiveHasGCash
import com.munzo.storepoint.data.effectiveHasLoad
import com.munzo.storepoint.data.effectiveHasMaya
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.MayaColor
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date

@Composable
internal fun CashierDrawerBalancesCard(
    session: CashierSession,
    storeConfig: StoreConfig?,
    curr: String,
    isSensitiveDataVisible: Boolean,
    viewModel: StorePointViewModel,
    onCashInOut: () -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = HyperOsSquircleShape(16.dp),
        color = HyperOsTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Shift started",
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )
                val startTimeFormatted = SimpleDateFormat("HH:mm", currentLocale).format(Date(session.startTime))
                Text(
                    text = if (isSensitiveDataVisible) startTimeFormatted else "••:••",
                    style = HyperOsTheme.typography.bodySmall.tabular,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Opening cash",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isSensitiveDataVisible) "$curr${String.format(currentLocale, "%.2f", session.startingCash)}" else "$curr••••",
                        style = HyperOsTheme.typography.bodyMedium.tabular,
                        fontWeight = FontWeight.Bold
                    )
                }
                HeroTextButton(
                    onClick = onCashInOut,
                    modifier = Modifier.testTag("quick_cash_in_out_btn"),
                    icon = Icons.Default.PointOfSale,
                    size = HeroSize.Sm,
                    text = "Cash In/Out"
                )
            }

            if (storeConfig?.effectiveHasGCash == true) {
                WalletBalanceRowWithAdjust(
                    title = "GCash Balance",
                    dialogTitle = "Update GCash Balance",
                    dialogBody = "Enter the accurate secondary GCash digital balance of this outlet's retailing account:",
                    fieldLabel = "GCash Balance ($curr)",
                    buttonTag = "drawer_adjust_gcash_btn",
                    fieldTag = "temp_gcash_balance_field",
                    balance = storeConfig.gcashBalance,
                    curr = curr,
                    isSensitiveDataVisible = isSensitiveDataVisible,
                    valueColor = HyperOsTheme.colorScheme.tertiary,
                    onSave = { viewModel.reconcileWalletBalance("GCash", it, notes = "Drawer balance adjustment") }
                )
            }

            if (storeConfig?.effectiveHasMaya == true) {
                WalletBalanceRowWithAdjust(
                    title = "Maya Balance",
                    dialogTitle = "Update Maya Balance",
                    dialogBody = "Enter the current Maya digital wallet balance for this outlet's retailing account:",
                    fieldLabel = "Maya Balance ($curr)",
                    buttonTag = "drawer_adjust_maya_btn",
                    fieldTag = "temp_maya_balance_field",
                    balance = storeConfig.mayaBalance,
                    curr = curr,
                    isSensitiveDataVisible = isSensitiveDataVisible,
                    valueColor = MayaColor,
                    onSave = { viewModel.reconcileWalletBalance("Maya", it, notes = "Drawer balance adjustment") }
                )
            }

            if (storeConfig?.effectiveHasLoad == true) {
                WalletBalanceRowWithAdjust(
                    title = "Smart/TNT Load Wallet",
                    dialogTitle = "Update Smart/TNT Load Wallet",
                    dialogBody = "Enter current retailer load wallet balance for Smart/TNT (2% rebate active):",
                    fieldLabel = "Smart Load Balance ($curr)",
                    buttonTag = "drawer_adjust_smart_btn",
                    fieldTag = "temp_smart_balance_field",
                    balance = storeConfig.smartLoadBalance,
                    curr = curr,
                    isSensitiveDataVisible = isSensitiveDataVisible,
                    valueColor = HyperOsTheme.colorScheme.primary,
                    onSave = { viewModel.reconcileWalletBalance("Smart", it, notes = "Drawer balance adjustment") }
                )

                WalletBalanceRowWithAdjust(
                    title = "Globe/TM Load Wallet",
                    dialogTitle = "Update Globe/TM Load Wallet",
                    dialogBody = "Enter current retailer load wallet balance for Globe/TM (2% rebate active):",
                    fieldLabel = "Globe Load Balance ($curr)",
                    buttonTag = "drawer_adjust_globe_btn",
                    fieldTag = "temp_globe_balance_field",
                    balance = storeConfig.globeLoadBalance,
                    curr = curr,
                    isSensitiveDataVisible = isSensitiveDataVisible,
                    valueColor = HyperOsTheme.colorScheme.secondary,
                    onSave = { viewModel.reconcileWalletBalance("Globe", it, notes = "Drawer balance adjustment") }
                )
            }
        }
    }
}

@Composable
private fun WalletBalanceRowWithAdjust(
    title: String,
    dialogTitle: String,
    dialogBody: String,
    fieldLabel: String,
    buttonTag: String,
    fieldTag: String,
    balance: Double,
    curr: String,
    isSensitiveDataVisible: Boolean,
    valueColor: Color,
    onSave: (Double) -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                title,
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (isSensitiveDataVisible) "$curr${String.format(currentLocale, "%.2f", balance)}" else "$curr••••",
                style = HyperOsTheme.typography.bodyMedium.tabular,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }

        HeroTextButton(
            onClick = { showDialog = true },
            modifier = Modifier.testTag(buttonTag),
            icon = Icons.Default.Edit,
            size = HeroSize.Sm,
            text = "Adjust"
        )
    }

    if (showDialog) {
        var tempBalStr by remember(balance) { mutableStateOf(balance.toString()) }
        ExpressiveAlertDialog(
            onDismissRequest = { showDialog = false },
            adaptiveSheetOnCompact = true,
            icon = { Icon(Icons.Default.Edit, contentDescription = null) },
            title = { Text(dialogTitle) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(dialogBody, style = HyperOsTheme.typography.bodyMedium)
                    HeroInput(
                        value = tempBalStr,
                        onValueChange = { tempBalStr = it },
                        label = { Text(fieldLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(fieldTag)
                    )
                }
            },
            confirmButton = {
                HeroButton(
                    onClick = {
                        onSave(tempBalStr.toDoubleOrNull() ?: balance)
                        showDialog = false
                    },
                    text = "Save"
                )
            },
            dismissButton = {
                HeroTextButton(onClick = { showDialog = false }, text = "Cancel")
            }
        )
    }
}
