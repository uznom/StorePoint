package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.ParkedTransaction
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.data.User
import com.munzo.storepoint.data.effectiveHasGCash
import com.munzo.storepoint.data.effectiveHasLoad
import com.munzo.storepoint.data.effectiveHasMaya
import com.munzo.storepoint.data.hasAnyDigitalService
import com.munzo.storepoint.domain.ShiftCloseSummary
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveButton
import com.munzo.storepoint.ui.components.ExpressiveButtonSize
import com.munzo.storepoint.ui.components.ExpressiveButtonVariant
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberActionTapGuard
import com.munzo.storepoint.ui.theme.ExpressiveMorphingLoader
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tactileBounce
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun CashierShiftStartDialog(
    storeConfig: StoreConfig?,
    curr: String,
    initialCashInput: String,
    onInitialCashChange: (String) -> Unit,
    initialGCashInput: String,
    onInitialGCashChange: (String) -> Unit,
    initialMayaInput: String = "0.00",
    onInitialMayaChange: (String) -> Unit = {},
    initialSmartLoadInput: String,
    onInitialSmartLoadChange: (String) -> Unit,
    initialGlobeLoadInput: String,
    onInitialGlobeLoadChange: (String) -> Unit,
    onConfirmStart: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val startTapGuard = rememberActionTapGuard(700L)

    ExpressiveAlertDialog(
        onDismissRequest = {},
        confirmButton = {
            HeroButton(
                onClick = {
                    startTapGuard.runGuarded {
                        tactile.perform(TactileHapticRole.ConfirmSuccess)
                        onConfirmStart()
                    }
                },
                modifier = Modifier.testTag("shift_start_confirm"),
                text = "Register Drawer Start",
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Md
            )
        },
        title = { Text("Open Shift Drawer Session") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val hasAnyDigital = storeConfig?.hasAnyDigitalService == true

                Text(
                    if (hasAnyDigital) {
                        "Welcome cashier! Register the physical starting cash float and the digital wallet balance to start your shift session."
                    } else {
                        "Welcome cashier! Register the physical starting cash float to start your shift session."
                    }
                )

                HeroInput(
                    value = initialCashInput,
                    onValueChange = onInitialCashChange,
                    label = { Text("Starting Cash float ($curr)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("starting_cash_input")
                )

                if (storeConfig?.effectiveHasGCash == true) {
                    HeroInput(
                        value = initialGCashInput,
                        onValueChange = onInitialGCashChange,
                        label = { Text("Starting GCash Balance ($curr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("starting_gcash_input")
                    )
                }

                if (storeConfig?.effectiveHasMaya == true) {
                    HeroInput(
                        value = initialMayaInput,
                        onValueChange = onInitialMayaChange,
                        label = { Text("Starting Maya Balance ($curr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("starting_maya_input")
                    )
                }

                if (storeConfig?.effectiveHasLoad == true) {
                    HeroInput(
                        value = initialSmartLoadInput,
                        onValueChange = onInitialSmartLoadChange,
                        label = { Text("Starting Smart/TNT Load Wallet ($curr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("starting_smart_load_input")
                    )

                    HeroInput(
                        value = initialGlobeLoadInput,
                        onValueChange = onInitialGlobeLoadChange,
                        label = { Text("Starting Globe/TM Load Wallet ($curr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("starting_globe_load_input")
                    )
                }

                if (hasAnyDigital) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = HyperOsTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Wallet balances pre-fill automatically from the ending balances of your previous shift.",
                            style = HyperOsTheme.typography.bodySmall,
                            color = HyperOsTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    )
}

@Composable
internal fun CashierShiftCloseCoordinator(
    session: CashierSession,
    storeConfig: StoreConfig?,
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit,
    onShiftClosed: () -> Unit
) {
    // Targeted session-scoped SQLite queries via ShiftWalletCoordinator
    var summary by remember(session.id) { mutableStateOf<ShiftCloseSummary?>(null) }

    LaunchedEffect(session.id, storeConfig) {
        summary = viewModel.computeShiftCloseSummary(session)
    }

    val resolved = summary
    if (resolved == null) {
        ExpressiveAlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Calculating Shift Totals") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ExpressiveMorphingLoader(label = "Summarizing drawer & wallet ledgers...")
                }
            },
            confirmButton = {},
            dismissButton = {
                HeroTextButton(onClick = onDismiss, text = "Cancel")
            }
        )
        return
    }

    ShiftReconciliationDialog(
        session = session,
        viewModel = viewModel,
        expectedCash = resolved.expectedCash,
        startingFloat = resolved.startingFloat,
        cashSales = resolved.cashSales,
        cashIn = resolved.cashIn,
        cashOut = resolved.cashOut,
        cashRefunds = resolved.cashRefunds,
        expectedGCash = resolved.expectedGCash,
        gcashStartingBalance = resolved.gcashStartingBalance,
        gcashInflow = resolved.gcashInflow,
        gcashDisbursed = resolved.gcashDisbursed,
        expectedMaya = resolved.expectedMaya,
        mayaStartingBalance = resolved.mayaStartingBalance,
        mayaInflow = resolved.mayaInflow,
        mayaDisbursed = resolved.mayaDisbursed,
        expectedSmartLoad = resolved.expectedSmartLoad,
        smartStartingBalance = resolved.smartStartingBalance,
        smartReloadSales = resolved.smartReloadSales,
        expectedGlobeLoad = resolved.expectedGlobeLoad,
        globeStartingBalance = resolved.globeStartingBalance,
        globeReloadSales = resolved.globeReloadSales,
        onDismiss = onDismiss,
        onShiftClosed = { _ -> onShiftClosed() }
    )
}

@Composable
internal fun ActiveShiftLogoutWarningDialog(
    activeSession: CashierSession?,
    activeUser: User?,
    onReconcileNow: () -> Unit,
    onAdminForceLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = HyperOsTheme.colorScheme.error) },
        title = { Text("Active Shift Handover Required") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "You have an active open cashier shift (#SES-${activeSession?.id}). Store policy requires physical drawer balancing and reconciliation before logging out.",
                    style = HyperOsTheme.typography.bodyMedium
                )
                Text(
                    "Please reconcile your shift now or cancel to return to POS operations.",
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.outline
                )
            }
        },
        confirmButton = {
            HeroButton(
                onClick = onReconcileNow,
                modifier = Modifier.testTag("logout_warning_reconcile_btn"),
                text = "Reconcile & Close Shift"
            )
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeUser?.role.equals("ADMIN", ignoreCase = true)) {
                    HeroTextButton(
                        onClick = onAdminForceLogout,
                        color = HeroColor.Danger,
                        text = "Admin Force Logout"
                    )
                }
                HeroTextButton(onClick = onDismiss, text = "Cancel")
            }
        }
    )
}

@Composable
internal fun ParkSaleDialog(
    parkNoteInput: String,
    onParkNoteChange: (String) -> Unit,
    onConfirmPark: () -> Unit,
    onDismiss: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val parkTapGuard = rememberActionTapGuard(700L)

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        confirmButton = {
            ExpressiveButton(
                onClick = {
                    if (parkNoteInput.isNotBlank()) {
                        parkTapGuard.runGuarded {
                            tactile.perform(TactileHapticRole.ConfirmSuccess)
                            onConfirmPark()
                        }
                    }
                },
                modifier = Modifier.testTag("park_submit_button"),
                label = "Park Sale",
                variant = ExpressiveButtonVariant.FILLED,
                size = ExpressiveButtonSize.M
            )
        },
        dismissButton = {
            HeroTextButton(onClick = onDismiss, text = "Browse")
        },
        title = { Text("Park Transaction (Hold)") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Hold catalog cart temporarily. You can retrieve it instantly later using the held sidebar panels.")
                HeroInput(
                    value = parkNoteInput,
                    onValueChange = onParkNoteChange,
                    label = { Text("Reference text / Customer name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("park_note_input")
                )
            }
        }
    )
}

@Composable
internal fun ResumeParkedTransactionsDialog(
    parkedList: List<ParkedTransaction>,
    onResume: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        scrollable = false,
        confirmButton = {},
        dismissButton = {
            HeroTextButton(onClick = onDismiss, text = "Close")
        },
        title = { Text("Parked Held Transactions Archive (${parkedList.size})") },
        text = {
            if (parkedList.isEmpty()) {
                ExpressiveEmptyState(
                    icon = Icons.Default.History,
                    title = "No Held Sales",
                    subtitle = "No pending sales are currently on hold."
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .hyperOsOverscrollVertical(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(parkedList, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .background(HyperOsTheme.colorScheme.surfaceContainerLow, HyperOsSquircleShape(14.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.note, style = HyperOsTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Held: ${SimpleDateFormat("HH:mm:ss", currentLocale).format(Date(item.timestamp))}",
                                    style = HyperOsTheme.typography.labelSmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                HeroButton(
                                    onClick = { onResume(item.id) },
                                    size = HeroSize.Sm,
                                    modifier = Modifier.testTag("resume_park_btn_${item.id}"),
                                    text = "Resume"
                                )

                                IconButton(
                                    onClick = { onDelete(item.id) },
                                    modifier = Modifier.minTouchTarget()
                                ) {
                                    Icon(Icons.Default.Delete, "Delete parked transaction", tint = HyperOsTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
internal fun CartItemRemoveConfirmDialog(
    product: Product,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Item Removal") },
        text = { Text("Are you sure you want to remove '${product.name}' from your checkout cart?") },
        confirmButton = {
            ExpressiveButton(
                onClick = {
                    tactile.perform(TactileHapticRole.WarningReject)
                    onConfirm()
                    Toast.makeText(context, "${product.name} removed from cart.", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.testTag("single_delete_confirm_btn"),
                label = "Confirm Remove",
                variant = ExpressiveButtonVariant.FILLED,
                size = ExpressiveButtonSize.M,
                containerColor = HyperOsTheme.colorScheme.error,
                contentColor = HyperOsTheme.colorScheme.onError
            )
        },
        dismissButton = {
            HeroTextButton(onClick = onDismiss, text = "Cancel")
        }
    )
}

@Composable
internal fun CartBulkDeleteConfirmDialog(
    checkedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Bulk Deletion") },
        text = { Text("Are you sure you want to delete all $checkedCount checked item(s) from the checkout cart? This action cannot be undone.") },
        confirmButton = {
            ExpressiveButton(
                onClick = {
                    tactile.perform(TactileHapticRole.WarningReject)
                    onConfirm()
                    Toast.makeText(context, "Deleted $checkedCount item(s) successfully.", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.testTag("bulk_delete_confirm_button"),
                label = "Confirm Bulk Delete",
                variant = ExpressiveButtonVariant.FILLED,
                size = ExpressiveButtonSize.M,
                containerColor = HyperOsTheme.colorScheme.error,
                contentColor = HyperOsTheme.colorScheme.onError
            )
        },
        dismissButton = {
            HeroTextButton(onClick = onDismiss, text = "Cancel")
        }
    )
}

@Composable
internal fun CartClearAllConfirmDialog(
    itemCount: Int,
    totalUnits: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val clearedMessage = stringResource(R.string.cart_cleared_toast)

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.DeleteSweep,
                contentDescription = null,
                tint = HyperOsTheme.colorScheme.error
            )
        },
        title = { Text(stringResource(R.string.cart_clear_confirm_title)) },
        text = {
            Text(stringResource(R.string.cart_clear_confirm_message, itemCount, totalUnits))
        },
        confirmButton = {
            ExpressiveButton(
                onClick = {
                    tactile.perform(TactileHapticRole.WarningReject)
                    onConfirm()
                    Toast.makeText(context, clearedMessage, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.testTag("clear_cart_confirm_btn"),
                label = stringResource(R.string.cart_clear_confirm_action),
                variant = ExpressiveButtonVariant.FILLED,
                size = ExpressiveButtonSize.M,
                containerColor = HyperOsTheme.colorScheme.error,
                contentColor = HyperOsTheme.colorScheme.onError
            )
        },
        dismissButton = {
            HeroTextButton(
                onClick = onDismiss,
                text = stringResource(R.string.cart_clear_cancel_action),
                modifier = Modifier.testTag("clear_cart_cancel_btn")
            )
        }
    )
}

@Composable
internal fun CartLongPressUomDialog(
    product: Product,
    qty: Int,
    activeUom: UomOption,
    uomsList: List<UomOption>,
    curr: String,
    onSelectUom: (UomOption) -> Unit,
    onDismiss: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val subtotalValue = activeUom.price * qty

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        confirmButton = {
            HeroButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_uom_edit_dialog"),
                text = "Close"
            )
        },
        title = {
            Text(text = "Edit Item Measurement & Pricing")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Product Name: ${product.name}", style = HyperOsTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text("Current Unit of Measurement: ${activeUom.name}", style = HyperOsTheme.typography.bodyMedium)
                Text("Base Retail Price: $curr${String.format(Locale.US, "%.2f", product.price)}", style = HyperOsTheme.typography.bodySmall)
                if (product.cost > 0.0) {
                    Text(
                        "Dealer's Cost Price: $curr${String.format(Locale.US, "%.2f", product.cost * activeUom.multiplier)}",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("Selected Qty: $qty unit(s)", style = HyperOsTheme.typography.bodySmall)
                Text(
                    "Line Subtotal: $curr${String.format(Locale.US, "%.2f", subtotalValue)}",
                    style = HyperOsTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.primary
                )

                HeroDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Switch Unit of Measurement:", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold)

                uomsList.forEach { option ->
                    val isOptionSelected = activeUom.name == option.name
                    val optionShape = HyperOsSquircleShape(16.dp)
                    HeroCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileBounce(pressFeedback = true) {
                                tactile.perform(TactileHapticRole.CartAdjust)
                                onSelectUom(option)
                            }
                            .border(
                                width = if (isOptionSelected) 2.dp else 0.dp,
                                color = if (isOptionSelected) HyperOsTheme.colorScheme.primary else Color.Transparent,
                                shape = optionShape
                            ),
                        shape = optionShape,
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = if (isOptionSelected) HyperOsTheme.colorScheme.primaryContainer
                            else HyperOsTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(option.name, style = HyperOsTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("Multiplier: ×${option.multiplier}", style = HyperOsTheme.typography.labelSmall)
                            }
                            Text(
                                text = "$curr${String.format(Locale.US, "%.2f", option.price)}",
                                style = HyperOsTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    )
}
