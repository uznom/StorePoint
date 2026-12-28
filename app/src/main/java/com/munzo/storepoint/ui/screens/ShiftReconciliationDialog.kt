package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.ShiftReconciliation
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.ui.*
import com.munzo.storepoint.ui.components.*
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.BiometricAuthHelper
import com.munzo.storepoint.util.EscPosHelper
import com.munzo.storepoint.util.SecurityHelper
import java.util.Locale

private fun android.content.Context.findActivity(): android.app.Activity? {
    var ctx = this
    while (ctx is android.content.ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftReconciliationDialog(
    session: CashierSession,
    viewModel: StorePointViewModel,
    expectedCash: Double,
    startingFloat: Double = session.startingCash,
    cashSales: Double = 0.0,
    cashIn: Double = 0.0,
    cashOut: Double = 0.0,
    cashRefunds: Double = 0.0,
    expectedGCash: Double,
    gcashStartingBalance: Double = expectedGCash,
    gcashInflow: Double = 0.0,
    gcashDisbursed: Double = 0.0,
    expectedMaya: Double = 0.0,
    mayaStartingBalance: Double = expectedMaya,
    mayaInflow: Double = 0.0,
    mayaDisbursed: Double = 0.0,
    expectedSmartLoad: Double,
    smartStartingBalance: Double = expectedSmartLoad,
    smartReloadSales: Double = 0.0,
    expectedGlobeLoad: Double,
    globeStartingBalance: Double = expectedGlobeLoad,
    globeReloadSales: Double = 0.0,
    onDismiss: () -> Unit,
    onShiftClosed: (ShiftReconciliation) -> Unit
) {
    val context = LocalContext.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val curr = storeConfig?.currencySymbol ?: "₱"
    val closeTapGuard = rememberActionTapGuard(800L)
    val tactile = rememberTactileFeedback()

    val activeRegion = remember(storeConfig?.countryCode) {
        com.munzo.storepoint.data.RegionCatalog.regionByCode(storeConfig?.countryCode)
    }
    val billDenoms = activeRegion.defaultBillDenoms // 6 bills
    val coinDenoms = activeRegion.defaultCoinDenoms // 4 coins

    // Cash Drawer Physical Bills (6 slots mapped to region denominations)
    var count1000Str by remember { mutableStateOf("") }
    var count500Str by remember { mutableStateOf("") }
    var count200Str by remember { mutableStateOf("") }
    var count100Str by remember { mutableStateOf("") }
    var count50Str by remember { mutableStateOf("") }
    var count20Str by remember { mutableStateOf("") }

    // Cash Drawer Coins Breakdown (4 slots mapped to region denominations + loose change)
    var count10Str by remember { mutableStateOf("") }
    var count5Str by remember { mutableStateOf("") }
    var count1Str by remember { mutableStateOf("") }
    var count25cStr by remember { mutableStateOf("") }
    var countOtherCoinsStr by remember { mutableStateOf("") }

    val c1000 = count1000Str.toIntOrNull() ?: 0
    val c500 = count500Str.toIntOrNull() ?: 0
    val c200 = count200Str.toIntOrNull() ?: 0
    val c100 = count100Str.toIntOrNull() ?: 0
    val c50 = count50Str.toIntOrNull() ?: 0
    val c20 = count20Str.toIntOrNull() ?: 0

    val c10 = count10Str.toIntOrNull() ?: 0
    val c5 = count5Str.toIntOrNull() ?: 0
    val c1 = count1Str.toIntOrNull() ?: 0
    val c25c = count25cStr.toIntOrNull() ?: 0
    val cOtherCoins = countOtherCoinsStr.toDoubleOrNull() ?: 0.0

    // Subtotals
    val totalBills = remember(c1000, c500, c200, c100, c50, c20, billDenoms) {
        StorePointRepository.roundMoney(
            (c1000 * billDenoms.getOrElse(0) { 0.0 }) +
            (c500 * billDenoms.getOrElse(1) { 0.0 }) +
            (c200 * billDenoms.getOrElse(2) { 0.0 }) +
            (c100 * billDenoms.getOrElse(3) { 0.0 }) +
            (c50 * billDenoms.getOrElse(4) { 0.0 }) +
            (c20 * billDenoms.getOrElse(5) { 0.0 })
        )
    }

    val totalCoins = remember(c10, c5, c1, c25c, cOtherCoins, coinDenoms) {
        StorePointRepository.roundMoney(
            (c10 * coinDenoms.getOrElse(0) { 0.0 }) +
            (c5 * coinDenoms.getOrElse(1) { 0.0 }) +
            (c1 * coinDenoms.getOrElse(2) { 0.0 }) +
            (c25c * coinDenoms.getOrElse(3) { 0.0 }) +
            cOtherCoins
        )
    }

    val totalCountedCash = remember(totalBills, totalCoins) {
        StorePointRepository.roundMoney(totalBills + totalCoins)
    }

    // GCash, Maya & Prepaid Load Counts (Pre-fills with ledger balance for quick audit or manual count)
    var gcashCountStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", expectedGCash)) }
    var mayaCountStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", expectedMaya)) }
    var smartLoadCountStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", expectedSmartLoad)) }
    var globeLoadCountStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", expectedGlobeLoad)) }

    val countedGCash = gcashCountStr.toDoubleOrNull() ?: 0.0
    val countedMaya = mayaCountStr.toDoubleOrNull() ?: 0.0
    val countedSmart = smartLoadCountStr.toDoubleOrNull() ?: 0.0
    val countedGlobe = globeLoadCountStr.toDoubleOrNull() ?: 0.0

    // Mandatory Shift Closure Guard:
    // Requires physical cash counts to have been entered (at least one bill or coin field must be entered).
    val hasEnteredCashCount = count1000Str.isNotBlank() || count500Str.isNotBlank() ||
            count200Str.isNotBlank() || count100Str.isNotBlank() || count50Str.isNotBlank() ||
            count20Str.isNotBlank() || count10Str.isNotBlank() || count5Str.isNotBlank() ||
            count1Str.isNotBlank() || count25cStr.isNotBlank() || countOtherCoinsStr.isNotBlank()

    val hasEnteredGCashCount = storeConfig?.hasGCash != true || gcashCountStr.isNotBlank()
    val hasEnteredMayaCount = storeConfig?.hasMaya != true || mayaCountStr.isNotBlank()
    val hasEnteredSmartCount = storeConfig?.hasLoad != true || smartLoadCountStr.isNotBlank()
    val hasEnteredGlobeCount = storeConfig?.hasLoad != true || globeLoadCountStr.isNotBlank()

    val allMandatoryCountsEntered = hasEnteredCashCount && hasEnteredGCashCount && hasEnteredMayaCount && hasEnteredSmartCount && hasEnteredGlobeCount

    // Variances: Variance = Counted - Expected
    val cashVariance = remember(totalCountedCash, expectedCash) {
        StorePointRepository.roundMoney(totalCountedCash - expectedCash)
    }
    val gcashVariance = remember(countedGCash, expectedGCash) {
        StorePointRepository.roundMoney(countedGCash - expectedGCash)
    }
    val mayaVariance = remember(countedMaya, expectedMaya) {
        StorePointRepository.roundMoney(countedMaya - expectedMaya)
    }
    val smartVariance = remember(countedSmart, expectedSmartLoad) {
        StorePointRepository.roundMoney(countedSmart - expectedSmartLoad)
    }
    val globeVariance = remember(countedGlobe, expectedGlobeLoad) {
        StorePointRepository.roundMoney(countedGlobe - expectedGlobeLoad)
    }

    val hasCashDiscrepancy = Math.abs(cashVariance) >= 0.01
    val hasGcashDiscrepancy = storeConfig?.hasGCash == true && Math.abs(gcashVariance) >= 0.01
    val hasMayaDiscrepancy = storeConfig?.hasMaya == true && Math.abs(mayaVariance) >= 0.01
    val hasSmartDiscrepancy = storeConfig?.hasLoad == true && Math.abs(smartVariance) >= 0.01
    val hasGlobeDiscrepancy = storeConfig?.hasLoad == true && Math.abs(globeVariance) >= 0.01

    val hasAnyDiscrepancy = hasCashDiscrepancy || hasGcashDiscrepancy || hasMayaDiscrepancy || hasSmartDiscrepancy || hasGlobeDiscrepancy

    // Manager Override & Audit Controls
    var managerUsername by remember { mutableStateOf("") }
    var managerPin by remember { mutableStateOf("") }
    var discrepancyNote by remember { mutableStateOf("") }
    var managerOverrideVerified by remember { mutableStateOf(false) }
    var overrideError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Completed Reconciliation for Receipt Printing
    var savedReconciliation by remember { mutableStateOf<ShiftReconciliation?>(null) }

    val formulaSummary = remember(startingFloat, cashSales, cashIn, cashOut, cashRefunds) {
        EscPosHelper.DrawerBalancingSummary(
            startingFloat = startingFloat,
            cashSales = cashSales,
            cashIn = cashIn,
            cashOut = cashOut,
            cashRefunds = cashRefunds
        )
    }

    val expressive = expressiveColors()

    ExpressiveAlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        icon = {
            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Text("Shift Handover & Drawer Balancing", style = ExpressiveType.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mandatory Shift Closure Guard Notice / Peak-End Balanced Confirmation
                if (!hasEnteredCashCount) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier.fillMaxWidth().testTag("mandatory_closure_guard_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Mandatory Shift Closure Guard Active", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                Text(
                                    "Physical cash drawer counts are required before ending the shift.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                } else if (!hasAnyDiscrepancy) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = expressive.successContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shift_drawer_balanced_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = expressive.onSuccessContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Shift Drawer Balanced · Ready to Close",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = expressive.onSuccessContainer
                                )
                                Text(
                                    text = "All counted tenders match your shift ledger with zero variance.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = expressive.onSuccessContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // 1) Physical Cash Drawer Denominations Breakdown
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("1. Cash Drawer Physical Count", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Surface(
                                shape = CircleShape,
                                color = if (!hasEnteredCashCount) {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                } else if (hasCashDiscrepancy) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    expressive.successContainer
                                }
                            ) {
                                Text(
                                    text = if (!hasEnteredCashCount) "COUNT REQUIRED"
                                    else if (hasCashDiscrepancy) "VARIANCE: $curr${String.format(Locale.US, "%.2f", cashVariance)}"
                                    else "BALANCED",
                                    color = if (!hasEnteredCashCount) MaterialTheme.colorScheme.onSurfaceVariant
                                    else if (hasCashDiscrepancy) MaterialTheme.colorScheme.onErrorContainer
                                    else expressive.onSuccessContainer,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Bills Grid (region-specific)
                        Text(
                            text = if (activeRegion.isPhilippines) "Peso Paper Bills" else "Paper Bills / Notes (${activeRegion.displayName})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, billDenoms[0]), value = count1000Str, onValueChange = { count1000Str = it }, testTag = "count_1000_input", modifier = Modifier.weight(1f))
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, billDenoms[1]), value = count500Str, onValueChange = { count500Str = it }, testTag = "count_500_input", modifier = Modifier.weight(1f))
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, billDenoms[2]), value = count200Str, onValueChange = { count200Str = it }, testTag = "count_200_input", modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, billDenoms[3]), value = count100Str, onValueChange = { count100Str = it }, testTag = "count_100_input", modifier = Modifier.weight(1f))
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, billDenoms[4]), value = count50Str, onValueChange = { count50Str = it }, testTag = "count_50_input", modifier = Modifier.weight(1f))
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, billDenoms[5]), value = count20Str, onValueChange = { count20Str = it }, testTag = "count_20_input", modifier = Modifier.weight(1f))
                        }

                        // Coins Grid (region-specific)
                        Text(
                            text = if (activeRegion.isPhilippines) "Philippine Coins Breakdown" else "Coins Breakdown",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, coinDenoms[0]), value = count10Str, onValueChange = { count10Str = it }, testTag = "count_10_input", modifier = Modifier.weight(1f))
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, coinDenoms[1]), value = count5Str, onValueChange = { count5Str = it }, testTag = "count_5_input", modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, coinDenoms[2]), value = count1Str, onValueChange = { count1Str = it }, testTag = "count_1_input", modifier = Modifier.weight(1f))
                            if (coinDenoms[3] > 0.0) {
                                DenomField(label = com.munzo.storepoint.data.RegionCatalog.formatDenomLabel(curr, coinDenoms[3]), value = count25cStr, onValueChange = { count25cStr = it }, testTag = "count_25c_input", modifier = Modifier.weight(1f))
                            }
                        }

                        // Loose Change
                        HeroInput(
                            value = countOtherCoinsStr,
                            onValueChange = { countOtherCoinsStr = it },
                            label = {
                                Text(
                                    if (activeRegion.isPhilippines) "Other Loose Coins & Centavos ($curr)"
                                    else "Other Loose Coins ($curr)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("count_coins_input"),
                            singleLine = true
                        )

                        HeroDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // Subtotal summary
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bills Subtotal:", style = MaterialTheme.typography.bodySmall)
                            Text("$curr${String.format(Locale.US, "%.2f", totalBills)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Coins Subtotal:", style = MaterialTheme.typography.bodySmall)
                            Text("$curr${String.format(Locale.US, "%.2f", totalCoins)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Counted Cash:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("$curr${String.format(Locale.US, "%.2f", totalCountedCash)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Drawer Balance Formula Card (Starting Float + Cash Sales + Cash In - Cash Out - Refunds)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("drawer_formula_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Drawer Balance Formula Breakdown",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "(Starting Float + Cash Sales + Cash In - Cash Out - Refunds)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        HeroDivider(modifier = Modifier.padding(vertical = 2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Starting Float:", style = MaterialTheme.typography.bodySmall)
                            Text("$curr${String.format(Locale.US, "%.2f", startingFloat)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("(+) Cash Sales:", style = MaterialTheme.typography.bodySmall)
                            Text("+$curr${String.format(Locale.US, "%.2f", cashSales)}", style = MaterialTheme.typography.bodySmall, color = expressive.success)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("(+) Cash In (Additions):", style = MaterialTheme.typography.bodySmall)
                            Text("+$curr${String.format(Locale.US, "%.2f", cashIn)}", style = MaterialTheme.typography.bodySmall, color = expressive.success)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("(-) Cash Out (Payouts/Expenses):", style = MaterialTheme.typography.bodySmall)
                            Text("-$curr${String.format(Locale.US, "%.2f", cashOut)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("(-) Cash Refunds:", style = MaterialTheme.typography.bodySmall)
                            Text("-$curr${String.format(Locale.US, "%.2f", cashRefunds)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        HeroDivider(modifier = Modifier.padding(vertical = 2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("(=) Expected Cash Drawer:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("$curr${String.format(Locale.US, "%.2f", expectedCash)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 2) GCash Digital Wallet Reconciliation
                if (storeConfig?.hasGCash == true) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("2. GCash Digital Wallet", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Surface(
                                    shape = CircleShape,
                                    color = if (hasGcashDiscrepancy) MaterialTheme.colorScheme.errorContainer else expressive.successContainer
                                ) {
                                    Text(
                                        text = if (hasGcashDiscrepancy) "VAR: $curr${String.format(Locale.US, "%.2f", gcashVariance)}" else "MATCH",
                                        color = if (hasGcashDiscrepancy) MaterialTheme.colorScheme.onErrorContainer else expressive.onSuccessContainer,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // GCash Formula Card
                            Text(
                                "Formula: (Starting Balance + Cash In Inflow - Cash Out Disbursed)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Starting Balance: $curr${String.format(Locale.US, "%.2f", gcashStartingBalance)}", style = MaterialTheme.typography.bodySmall)
                                Text("Inflow: +$curr${String.format(Locale.US, "%.2f", gcashInflow)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Disbursed: -$curr${String.format(Locale.US, "%.2f", gcashDisbursed)}", style = MaterialTheme.typography.bodySmall)
                                Text("Expected Ledger: $curr${String.format(Locale.US, "%.2f", expectedGCash)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }

                            HeroInput(
                                value = gcashCountStr,
                                onValueChange = { gcashCountStr = it },
                                label = { Text("Physical GCash App Ending Balance ($curr)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("count_gcash_input"),
                                singleLine = true
                            )
                        }
                    }
                }

                // 2b) Maya Digital Wallet Reconciliation
                if (storeConfig?.hasMaya == true) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Maya Digital Wallet", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Surface(
                                    shape = CircleShape,
                                    color = if (hasMayaDiscrepancy) MaterialTheme.colorScheme.errorContainer else expressive.successContainer
                                ) {
                                    Text(
                                        text = if (hasMayaDiscrepancy) "VAR: $curr${String.format(Locale.US, "%.2f", mayaVariance)}" else "MATCH",
                                        color = if (hasMayaDiscrepancy) MaterialTheme.colorScheme.onErrorContainer else expressive.onSuccessContainer,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                "Formula: (Starting Balance + Cash Out Inflow - Cash In Disbursed)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Starting Balance: $curr${String.format(Locale.US, "%.2f", mayaStartingBalance)}", style = MaterialTheme.typography.bodySmall)
                                Text("Inflow: +$curr${String.format(Locale.US, "%.2f", mayaInflow)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Disbursed: -$curr${String.format(Locale.US, "%.2f", mayaDisbursed)}", style = MaterialTheme.typography.bodySmall)
                                Text("Expected Ledger: $curr${String.format(Locale.US, "%.2f", expectedMaya)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }

                            HeroInput(
                                value = mayaCountStr,
                                onValueChange = { mayaCountStr = it },
                                label = { Text("Physical Maya App Ending Balance ($curr)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("count_maya_input"),
                                singleLine = true
                            )
                        }
                    }
                }

                // 3) Prepaid Mobile Load Reconciliation
                if (storeConfig?.hasLoad == true) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("3. Prepaid Load SIM Ending Balances", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text("Beginning vs. ending SIM balance evaluated against mobile reload sales.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    HeroInput(
                                        value = smartLoadCountStr,
                                        onValueChange = { smartLoadCountStr = it },
                                        label = { Text("Smart/TNT SIM") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth().testTag("count_smart_input"),
                                        singleLine = true
                                    )
                                    Text("Start: ${String.format(Locale.US, "%.0f", smartStartingBalance)} | Sales: ${String.format(Locale.US, "%.0f", smartReloadSales)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    Text("Expected: ${String.format(Locale.US, "%.0f", expectedSmartLoad)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    HeroInput(
                                        value = globeLoadCountStr,
                                        onValueChange = { globeLoadCountStr = it },
                                        label = { Text("Globe/TM SIM") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth().testTag("count_globe_input"),
                                        singleLine = true
                                    )
                                    Text("Start: ${String.format(Locale.US, "%.0f", globeStartingBalance)} | Sales: ${String.format(Locale.US, "%.0f", globeReloadSales)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    Text("Expected: ${String.format(Locale.US, "%.0f", expectedGlobeLoad)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // 4) Discrepancy & Manager Override Guard
                if (hasAnyDiscrepancy) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().testTag("discrepancy_override_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text("Reconciliation Variance Detected!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            }
                            Text(
                                text = "A variance exists between counted totals and system ledgers. A supervisor/manager PIN and mandatory explanatory notes are required to close this shift.",
                                style = MaterialTheme.typography.bodySmall
                            )

                            HeroInput(
                                value = discrepancyNote,
                                onValueChange = { discrepancyNote = it },
                                label = { Text("Mandatory Discrepancy Reason *") },
                                modifier = Modifier.fillMaxWidth().testTag("discrepancy_reason_input"),
                                maxLines = 3,
                                singleLine = false
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                HeroInput(
                                    value = managerUsername,
                                    onValueChange = { managerUsername = it; overrideError = null },
                                    label = { Text("Manager User") },
                                    modifier = Modifier.weight(1f).testTag("manager_override_user_input"),
                                    singleLine = true
                                )
                                HeroInput(
                                    value = managerPin,
                                    onValueChange = { managerPin = it; overrideError = null },
                                    label = { Text("PIN") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier.weight(1f).testTag("manager_override_pin_input"),
                                    singleLine = true
                                )
                            }

                            overrideError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                            }

                            if (!managerOverrideVerified) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeroButton(
                                        onClick = {
                                            val mgr = allUsers.firstOrNull {
                                                it.username.equals(managerUsername.trim(), ignoreCase = true) &&
                                                        it.role.equals("ADMIN", ignoreCase = true)
                                            }
                                            if (mgr != null && SecurityHelper.verifyPin(managerPin, mgr.pinHash).isMatch) {
                                                if (discrepancyNote.trim().length >= 4) {
                                                    tactile.perform(TactileHapticRole.ConfirmSuccess)
                                                    managerOverrideVerified = true
                                                    overrideError = null
                                                } else {
                                                    tactile.perform(TactileHapticRole.WarningReject)
                                                    overrideError = "Please explain the reason for this variance (min 4 chars)."
                                                }
                                            } else {
                                                tactile.perform(TactileHapticRole.WarningReject)
                                                overrideError = "Invalid manager credentials. Only ADMIN accounts can override."
                                            }
                                        },
                                        variant = HeroButtonVariant.Bordered,
                                        color = HeroColor.Default,
                                        text = "Verify PIN",
                                        icon = Icons.Default.VerifiedUser,
                                        modifier = Modifier.weight(1f).testTag("manager_override_btn")
                                    )

                                    val isBioAvail = remember(context) { BiometricAuthHelper.checkAvailability(context).isAvailable }
                                    if (isBioAvail) {
                                        HeroButton(
                                            onClick = {
                                                if (discrepancyNote.trim().length < 4) {
                                                    overrideError = "Please explain the reason for this variance (min 4 chars)."
                                                    return@HeroButton
                                                }
                                                val fragmentActivity = context.findActivity() as? FragmentActivity
                                                if (fragmentActivity != null) {
                                                    BiometricAuthHelper.authenticate(
                                                        activity = fragmentActivity,
                                                        title = "Supervisor Biometric Override",
                                                        subtitle = "Scan supervisor fingerprint to authorize shift discrepancy",
                                                        onOutcome = { outcome, msg ->
                                                            if (outcome != BiometricAuthHelper.BiometricOutcome.SUCCESS) {
                                                                overrideError = msg
                                                            }
                                                        },
                                                        onSuccess = {
                                                            val adminUser = allUsers.firstOrNull { it.role.equals("ADMIN", ignoreCase = true) }
                                                            managerUsername = adminUser?.username ?: "supervisor"
                                                            managerOverrideVerified = true
                                                            overrideError = null
                                                        }
                                                    )
                                                }
                                            },
                                            text = "Biometric",
                                            icon = Icons.Default.Fingerprint,
                                            modifier = Modifier.weight(1f).testTag("biometric_supervisor_override_btn")
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = expressive.successContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = expressive.onSuccessContainer, modifier = Modifier.size(16.dp))
                                        Text("Manager Override Approved by @${managerUsername.trim()}", color = expressive.onSuccessContainer, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // Receipt Printing Button if already reconciled or available
                savedReconciliation?.let { recon: ShiftReconciliation ->
                    HeroButton(
                        onClick = {
                            viewModel.printShiftReconciliationReceipt(recon, session.startTime, formulaSummary) { _, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        text = "Print Reconciliation Receipt",
                        icon = Icons.Default.Print,
                        variant = HeroButtonVariant.Bordered,
                        color = HeroColor.Default,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val canClose = allMandatoryCountsEntered && (!hasAnyDiscrepancy || managerOverrideVerified)
            HeroButton(
                onClick = {
                    if (isSubmitting || !closeTapGuard.tryAcquire()) return@HeroButton
                    isSubmitting = true
                    viewModel.reconcileShiftAndClose(
                        count1000 = c1000,
                        count500 = c500,
                        count200 = c200,
                        count100 = c100,
                        count50 = c50,
                        count20 = c20,
                        countCoins = totalCoins,
                        totalCountedCash = totalCountedCash,
                        expectedCash = expectedCash,
                        countedGCash = countedGCash,
                        expectedGCash = expectedGCash,
                        countedSmartLoad = countedSmart,
                        expectedSmartLoad = expectedSmartLoad,
                        countedGlobeLoad = countedGlobe,
                        expectedGlobeLoad = expectedGlobeLoad,
                        managerOverrideApproved = managerOverrideVerified,
                        managerUsername = if (managerOverrideVerified) managerUsername.trim() else "",
                        discrepancyReason = discrepancyNote.trim(),
                        countedMaya = if (storeConfig?.hasMaya == true) countedMaya else 0.0,
                        expectedMaya = if (storeConfig?.hasMaya == true) expectedMaya else 0.0
                    ) { success, msg, recon ->
                        isSubmitting = false
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        if (success && recon != null) {
                            tactile.perform(TactileHapticRole.ConfirmSuccess)
                            savedReconciliation = recon
                            // Automatically trigger thermal print slip
                            viewModel.printShiftReconciliationReceipt(recon, session.startTime, formulaSummary) { _, _ -> }
                            onShiftClosed(recon)
                        } else {
                            tactile.perform(TactileHapticRole.WarningReject)
                        }
                    }
                },
                text = if (isSubmitting) "Reconciling..." else "Confirm & Close Shift",
                icon = Icons.Default.Lock,
                enabled = canClose && !isSubmitting,
                color = if (!hasAnyDiscrepancy && hasEnteredCashCount) HeroColor.Primary else HeroColor.Danger,
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("reconciliation_confirm_btn")
            )
        },
        dismissButton = {
            HeroTextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DenomField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val fieldModifier = if (testTag != null) modifier.testTag(testTag) else modifier
    HeroInput(
        value = value,
        onValueChange = { str ->
            if (str.all { it.isDigit() }) onValueChange(str)
        },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = fieldModifier,
        singleLine = true
    )
}
