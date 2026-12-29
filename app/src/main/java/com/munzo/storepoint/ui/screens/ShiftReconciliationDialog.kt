package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.data.ShiftReconciliation
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.effectiveHasGCash
import com.munzo.storepoint.data.effectiveHasLoad
import com.munzo.storepoint.data.effectiveHasMaya
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.printShiftReconciliationReceipt
import com.munzo.storepoint.ui.reconcileShiftAndClose
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.rememberActionTapGuard
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.EscPosHelper
import java.util.Locale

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
        RegionCatalog.regionByCode(storeConfig?.countryCode)
    }
    val billDenoms = activeRegion.defaultBillDenoms
    val coinDenoms = activeRegion.defaultCoinDenoms

    var count1000Str by remember { mutableStateOf("") }
    var count500Str by remember { mutableStateOf("") }
    var count200Str by remember { mutableStateOf("") }
    var count100Str by remember { mutableStateOf("") }
    var count50Str by remember { mutableStateOf("") }
    var count20Str by remember { mutableStateOf("") }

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

    var gcashCountStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", expectedGCash)) }
    var mayaCountStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", expectedMaya)) }
    var smartLoadCountStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", expectedSmartLoad)) }
    var globeLoadCountStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", expectedGlobeLoad)) }

    val countedGCash = gcashCountStr.toDoubleOrNull() ?: 0.0
    val countedMaya = mayaCountStr.toDoubleOrNull() ?: 0.0
    val countedSmart = smartLoadCountStr.toDoubleOrNull() ?: 0.0
    val countedGlobe = globeLoadCountStr.toDoubleOrNull() ?: 0.0

    val hasEnteredCashCount = count1000Str.isNotBlank() || count500Str.isNotBlank() ||
        count200Str.isNotBlank() || count100Str.isNotBlank() || count50Str.isNotBlank() ||
        count20Str.isNotBlank() || count10Str.isNotBlank() || count5Str.isNotBlank() ||
        count1Str.isNotBlank() || count25cStr.isNotBlank() || countOtherCoinsStr.isNotBlank()

    val hasEnteredGCashCount = storeConfig?.effectiveHasGCash != true || gcashCountStr.isNotBlank()
    val hasEnteredMayaCount = storeConfig?.effectiveHasMaya != true || mayaCountStr.isNotBlank()
    val hasEnteredSmartCount = storeConfig?.effectiveHasLoad != true || smartLoadCountStr.isNotBlank()
    val hasEnteredGlobeCount = storeConfig?.effectiveHasLoad != true || globeLoadCountStr.isNotBlank()
    val allMandatoryCountsEntered = hasEnteredCashCount && hasEnteredGCashCount && hasEnteredMayaCount && hasEnteredSmartCount && hasEnteredGlobeCount

    val cashVariance = remember(totalCountedCash, expectedCash) { StorePointRepository.roundMoney(totalCountedCash - expectedCash) }
    val gcashVariance = remember(countedGCash, expectedGCash) { StorePointRepository.roundMoney(countedGCash - expectedGCash) }
    val mayaVariance = remember(countedMaya, expectedMaya) { StorePointRepository.roundMoney(countedMaya - expectedMaya) }
    val smartVariance = remember(countedSmart, expectedSmartLoad) { StorePointRepository.roundMoney(countedSmart - expectedSmartLoad) }
    val globeVariance = remember(countedGlobe, expectedGlobeLoad) { StorePointRepository.roundMoney(countedGlobe - expectedGlobeLoad) }

    val hasCashDiscrepancy = Math.abs(cashVariance) >= 0.01
    val hasGcashDiscrepancy = storeConfig?.effectiveHasGCash == true && Math.abs(gcashVariance) >= 0.01
    val hasMayaDiscrepancy = storeConfig?.effectiveHasMaya == true && Math.abs(mayaVariance) >= 0.01
    val hasSmartDiscrepancy = storeConfig?.effectiveHasLoad == true && Math.abs(smartVariance) >= 0.01
    val hasGlobeDiscrepancy = storeConfig?.effectiveHasLoad == true && Math.abs(globeVariance) >= 0.01
    val hasAnyDiscrepancy = hasCashDiscrepancy || hasGcashDiscrepancy || hasMayaDiscrepancy || hasSmartDiscrepancy || hasGlobeDiscrepancy

    var managerUsername by remember { mutableStateOf("") }
    var managerPin by remember { mutableStateOf("") }
    var discrepancyNote by remember { mutableStateOf("") }
    var managerOverrideVerified by remember { mutableStateOf(false) }
    var overrideError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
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
                if (!hasEnteredCashCount) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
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

                ShiftReconciliationCashCard(
                    activeRegion = activeRegion,
                    curr = curr,
                    billDenoms = billDenoms,
                    coinDenoms = coinDenoms,
                    billCounts = listOf(count1000Str, count500Str, count200Str, count100Str, count50Str, count20Str),
                    coinCounts = listOf(count10Str, count5Str, count1Str, count25cStr),
                    otherCoins = countOtherCoinsStr,
                    totalBills = totalBills,
                    totalCoins = totalCoins,
                    totalCountedCash = totalCountedCash,
                    hasEnteredCashCount = hasEnteredCashCount,
                    hasCashDiscrepancy = hasCashDiscrepancy,
                    cashVariance = cashVariance,
                    onBillChange = { index, value ->
                        when (index) {
                            0 -> count1000Str = value
                            1 -> count500Str = value
                            2 -> count200Str = value
                            3 -> count100Str = value
                            4 -> count50Str = value
                            5 -> count20Str = value
                        }
                    },
                    onCoinChange = { index, value ->
                        when (index) {
                            0 -> count10Str = value
                            1 -> count5Str = value
                            2 -> count1Str = value
                            3 -> count25cStr = value
                        }
                    },
                    onOtherCoinsChange = { countOtherCoinsStr = it }
                )

                ShiftDrawerFormulaCard(
                    curr = curr,
                    startingFloat = startingFloat,
                    cashSales = cashSales,
                    cashIn = cashIn,
                    cashOut = cashOut,
                    cashRefunds = cashRefunds,
                    expectedCash = expectedCash
                )

                if (storeConfig?.effectiveHasGCash == true) {
                    ShiftDigitalWalletCard(
                        title = "2. GCash Digital Wallet",
                        formulaHint = "Formula: (Starting Balance + Cash In Inflow - Cash Out Disbursed)",
                        fieldLabel = "Physical GCash App Ending Balance ($curr)",
                        inputTestTag = "count_gcash_input",
                        curr = curr,
                        startingBalance = gcashStartingBalance,
                        inflow = gcashInflow,
                        disbursed = gcashDisbursed,
                        expectedBalance = expectedGCash,
                        variance = gcashVariance,
                        hasDiscrepancy = hasGcashDiscrepancy,
                        countStr = gcashCountStr,
                        onCountChange = { gcashCountStr = it }
                    )
                }

                if (storeConfig?.effectiveHasMaya == true) {
                    ShiftDigitalWalletCard(
                        title = "Maya Digital Wallet",
                        formulaHint = "Formula: (Starting Balance + Cash Out Inflow - Cash In Disbursed)",
                        fieldLabel = "Physical Maya App Ending Balance ($curr)",
                        inputTestTag = "count_maya_input",
                        curr = curr,
                        startingBalance = mayaStartingBalance,
                        inflow = mayaInflow,
                        disbursed = mayaDisbursed,
                        expectedBalance = expectedMaya,
                        variance = mayaVariance,
                        hasDiscrepancy = hasMayaDiscrepancy,
                        countStr = mayaCountStr,
                        onCountChange = { mayaCountStr = it }
                    )
                }

                if (storeConfig?.effectiveHasLoad == true) {
                    ShiftPrepaidLoadCard(
                        smartLoadCountStr = smartLoadCountStr,
                        smartStartingBalance = smartStartingBalance,
                        smartReloadSales = smartReloadSales,
                        expectedSmartLoad = expectedSmartLoad,
                        globeLoadCountStr = globeLoadCountStr,
                        globeStartingBalance = globeStartingBalance,
                        globeReloadSales = globeReloadSales,
                        expectedGlobeLoad = expectedGlobeLoad,
                        onSmartChange = { smartLoadCountStr = it },
                        onGlobeChange = { globeLoadCountStr = it }
                    )
                }

                if (hasAnyDiscrepancy) {
                    ShiftDiscrepancyOverrideCard(
                        context = context,
                        allUsers = allUsers,
                        discrepancyNote = discrepancyNote,
                        managerUsername = managerUsername,
                        managerPin = managerPin,
                        managerOverrideVerified = managerOverrideVerified,
                        overrideError = overrideError,
                        onNoteChange = { discrepancyNote = it },
                        onManagerUsernameChange = { managerUsername = it },
                        onManagerPinChange = { managerPin = it },
                        onOverrideErrorChange = { overrideError = it },
                        onOverrideVerified = { approvedBy ->
                            managerUsername = approvedBy
                            managerOverrideVerified = true
                            overrideError = null
                        }
                    )
                }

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
                        countedMaya = if (storeConfig?.effectiveHasMaya == true) countedMaya else 0.0,
                        expectedMaya = if (storeConfig?.effectiveHasMaya == true) expectedMaya else 0.0
                    ) { success, msg, recon ->
                        isSubmitting = false
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        if (success && recon != null) {
                            tactile.perform(TactileHapticRole.ConfirmSuccess)
                            savedReconciliation = recon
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
