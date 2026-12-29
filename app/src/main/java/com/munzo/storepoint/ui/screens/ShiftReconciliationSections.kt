package com.munzo.storepoint.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.data.RegionProfile
import com.munzo.storepoint.data.User
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.BiometricAuthHelper
import com.munzo.storepoint.util.SecurityHelper
import java.util.Locale

internal fun Context.findReconciliationActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
internal fun ShiftReconciliationCashCard(
    activeRegion: RegionProfile,
    curr: String,
    billDenoms: List<Double>,
    coinDenoms: List<Double>,
    billCounts: List<String>,
    coinCounts: List<String>,
    otherCoins: String,
    totalBills: Double,
    totalCoins: Double,
    totalCountedCash: Double,
    hasEnteredCashCount: Boolean,
    hasCashDiscrepancy: Boolean,
    cashVariance: Double,
    onBillChange: (Int, String) -> Unit,
    onCoinChange: (Int, String) -> Unit,
    onOtherCoinsChange: (String) -> Unit
) {
    val expressive = expressiveColors()
    val billTags = listOf(
        "count_1000_input",
        "count_500_input",
        "count_200_input",
        "count_100_input",
        "count_50_input",
        "count_20_input"
    )
    val coinTags = listOf(
        "count_10_input",
        "count_5_input",
        "count_1_input",
        "count_25c_input"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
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

            Text(
                text = if (activeRegion.isPhilippines) "Peso Paper Bills" else "Paper Bills / Notes (${activeRegion.displayName})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0..2) {
                    DenomField(
                        label = RegionCatalog.formatDenomLabel(curr, billDenoms[i]),
                        value = billCounts[i],
                        onValueChange = { onBillChange(i, it) },
                        testTag = billTags[i],
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 3..5) {
                    DenomField(
                        label = RegionCatalog.formatDenomLabel(curr, billDenoms[i]),
                        value = billCounts[i],
                        onValueChange = { onBillChange(i, it) },
                        testTag = billTags[i],
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = if (activeRegion.isPhilippines) "Philippine Coins Breakdown" else "Coins Breakdown",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0..1) {
                    DenomField(
                        label = RegionCatalog.formatDenomLabel(curr, coinDenoms[i]),
                        value = coinCounts[i],
                        onValueChange = { onCoinChange(i, it) },
                        testTag = coinTags[i],
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DenomField(
                    label = RegionCatalog.formatDenomLabel(curr, coinDenoms[2]),
                    value = coinCounts[2],
                    onValueChange = { onCoinChange(2, it) },
                    testTag = coinTags[2],
                    modifier = Modifier.weight(1f)
                )
                if (coinDenoms[3] > 0.0) {
                    DenomField(
                        label = RegionCatalog.formatDenomLabel(curr, coinDenoms[3]),
                        value = coinCounts[3],
                        onValueChange = { onCoinChange(3, it) },
                        testTag = coinTags[3],
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HeroInput(
                value = otherCoins,
                onValueChange = onOtherCoinsChange,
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
}

@Composable
internal fun ShiftDrawerFormulaCard(
    curr: String,
    startingFloat: Double,
    cashSales: Double,
    cashIn: Double,
    cashOut: Double,
    cashRefunds: Double,
    expectedCash: Double
) {
    val expressive = expressiveColors()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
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
}

@Composable
internal fun ShiftDigitalWalletCard(
    title: String,
    formulaHint: String,
    fieldLabel: String,
    inputTestTag: String,
    curr: String,
    startingBalance: Double,
    inflow: Double,
    disbursed: Double,
    expectedBalance: Double,
    variance: Double,
    hasDiscrepancy: Boolean,
    countStr: String,
    onCountChange: (String) -> Unit
) {
    val expressive = expressiveColors()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Surface(
                    shape = CircleShape,
                    color = if (hasDiscrepancy) MaterialTheme.colorScheme.errorContainer else expressive.successContainer
                ) {
                    Text(
                        text = if (hasDiscrepancy) "VAR: $curr${String.format(Locale.US, "%.2f", variance)}" else "MATCH",
                        color = if (hasDiscrepancy) MaterialTheme.colorScheme.onErrorContainer else expressive.onSuccessContainer,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Text(formulaHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Starting Balance: $curr${String.format(Locale.US, "%.2f", startingBalance)}", style = MaterialTheme.typography.bodySmall)
                Text("Inflow: +$curr${String.format(Locale.US, "%.2f", inflow)}", style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Disbursed: -$curr${String.format(Locale.US, "%.2f", disbursed)}", style = MaterialTheme.typography.bodySmall)
                Text("Expected Ledger: $curr${String.format(Locale.US, "%.2f", expectedBalance)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }

            HeroInput(
                value = countStr,
                onValueChange = onCountChange,
                label = { Text(fieldLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag(inputTestTag),
                singleLine = true
            )
        }
    }
}

@Composable
internal fun ShiftPrepaidLoadCard(
    smartLoadCountStr: String,
    smartStartingBalance: Double,
    smartReloadSales: Double,
    expectedSmartLoad: Double,
    globeLoadCountStr: String,
    globeStartingBalance: Double,
    globeReloadSales: Double,
    expectedGlobeLoad: Double,
    onSmartChange: (String) -> Unit,
    onGlobeChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("3. Prepaid Load SIM Ending Balances", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Text("Beginning vs. ending SIM balance evaluated against mobile reload sales.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    HeroInput(
                        value = smartLoadCountStr,
                        onValueChange = onSmartChange,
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
                        onValueChange = onGlobeChange,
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

@Composable
internal fun ShiftDiscrepancyOverrideCard(
    context: Context,
    allUsers: List<User>,
    discrepancyNote: String,
    managerUsername: String,
    managerPin: String,
    managerOverrideVerified: Boolean,
    overrideError: String?,
    onNoteChange: (String) -> Unit,
    onManagerUsernameChange: (String) -> Unit,
    onManagerPinChange: (String) -> Unit,
    onOverrideErrorChange: (String?) -> Unit,
    onOverrideVerified: (String) -> Unit
) {
    val tactile = rememberTactileFeedback()
    val expressive = expressiveColors()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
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
                onValueChange = onNoteChange,
                label = { Text("Mandatory Discrepancy Reason *") },
                modifier = Modifier.fillMaxWidth().testTag("discrepancy_reason_input"),
                maxLines = 3,
                singleLine = false
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HeroInput(
                    value = managerUsername,
                    onValueChange = {
                        onManagerUsernameChange(it)
                        onOverrideErrorChange(null)
                    },
                    label = { Text("Manager User") },
                    modifier = Modifier.weight(1f).testTag("manager_override_user_input"),
                    singleLine = true
                )
                HeroInput(
                    value = managerPin,
                    onValueChange = {
                        onManagerPinChange(it)
                        onOverrideErrorChange(null)
                    },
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
                                    onOverrideVerified(managerUsername)
                                } else {
                                    tactile.perform(TactileHapticRole.WarningReject)
                                    onOverrideErrorChange("Please explain the reason for this variance (min 4 chars).")
                                }
                            } else {
                                tactile.perform(TactileHapticRole.WarningReject)
                                onOverrideErrorChange("Invalid manager credentials. Only ADMIN accounts can override.")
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
                                    onOverrideErrorChange("Please explain the reason for this variance (min 4 chars).")
                                    return@HeroButton
                                }
                                val fragmentActivity = context.findReconciliationActivity() as? FragmentActivity
                                if (fragmentActivity != null) {
                                    BiometricAuthHelper.authenticate(
                                        activity = fragmentActivity,
                                        title = "Supervisor Biometric Override",
                                        subtitle = "Scan supervisor fingerprint to authorize shift discrepancy",
                                        onOutcome = { outcome, msg ->
                                            if (outcome != BiometricAuthHelper.BiometricOutcome.SUCCESS) {
                                                onOverrideErrorChange(msg)
                                            }
                                        },
                                        onSuccess = {
                                            val adminUser = allUsers.firstOrNull { it.role.equals("ADMIN", ignoreCase = true) }
                                            onOverrideVerified(adminUser?.username ?: "supervisor")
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
