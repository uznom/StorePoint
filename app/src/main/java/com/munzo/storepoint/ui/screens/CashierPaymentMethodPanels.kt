package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.rememberDebouncedQuery
import com.munzo.storepoint.ui.theme.GCashColor
import com.munzo.storepoint.ui.theme.MayaColor
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.shakeOnTrigger
import com.munzo.storepoint.ui.theme.tabular
import java.util.Locale

@Composable
internal fun CashPaymentPanel(
    curr: String,
    effectiveTotal: Double,
    amountPaidInput: String,
    parsedPayAmount: Double,
    calculatedChange: Double,
    shakeTrigger: Int,
    onAmountPaidChange: (String) -> Unit
) {
    val tactile = rememberTactileFeedback()
    val currentLocale = LocalLocale.current.platformLocale
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Quick-Pay Cash Denominations:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeroChip(
                text = "Exact",
                color = HeroColor.Primary,
                variant = HeroChipVariant.Flat,
                onClick = {
                    tactile.perform(TactileHapticRole.Tap)
                    onAmountPaidChange(String.format(Locale.US, "%.2f", if (effectiveTotal < 0.0) 0.0 else effectiveTotal))
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("denom_exact_btn")
            )
            for (denom in listOf(20, 50, 100, 200, 500, 1000)) {
                HeroChip(
                    text = "+$curr$denom",
                    variant = HeroChipVariant.Flat,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        val current = amountPaidInput.replace(',', '.').toDoubleOrNull() ?: 0.0
                        onAmountPaidChange(
                            if (current == 0.0) String.format(Locale.US, "%.2f", denom.toDouble())
                            else String.format(Locale.US, "%.2f", current + denom)
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("denom_${denom}_btn")
                )
            }
        }

        HeroInput(
            value = amountPaidInput,
            onValueChange = onAmountPaidChange,
            label = { Text("Tendered Cash Paid Amount ($curr)") },
            placeholder = { Text(String.format(currentLocale, "%.2f", if (effectiveTotal < 0.0) 0.0 else effectiveTotal)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .shakeOnTrigger(shakeTrigger)
                .testTag("tendered_cash_input"),
            trailingIcon = {
                if (amountPaidInput.isNotEmpty()) {
                    IconButton(onClick = { onAmountPaidChange("") }) {
                        Icon(Icons.Default.Clear, "Clear")
                    }
                }
            }
        )

        AnimatedVisibility(
            visible = effectiveTotal < 0.0 || (amountPaidInput.isNotBlank() && parsedPayAmount >= effectiveTotal),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val changeLabel = if (effectiveTotal < 0.0) "CASH TO PAY OUT:" else "CHANGE TO RETURN:"
                    Text(
                        changeLabel,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$curr${String.format(currentLocale, "%.2f", calculatedChange)}",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleLarge.tabular,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.elasticValuePop(calculatedChange)
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = amountPaidInput.isNotBlank() && parsedPayAmount < effectiveTotal,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                "Insufficient tender cash paid (Short by $curr${String.format(currentLocale, "%.2f", effectiveTotal - parsedPayAmount)}).",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
internal fun DigitalWalletPaymentPanel(
    brandName: String,
    brandColor: Color,
    icon: ImageVector,
    placeholderRef: String,
    curr: String,
    effectiveTotal: Double,
    ewalletRefNumber: String,
    onRefChange: (String) -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        HeroCard(
            colors = CardDefaults.cardColors(containerColor = brandColor.copy(alpha = 0.12f)),
            border = BorderStroke(1.5.dp, brandColor.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, null, tint = brandColor)
                    Text("$brandName Digital Payment Settlement", fontWeight = FontWeight.Bold, color = brandColor)
                }
                Text(
                    "Collect exact amount $curr${String.format(currentLocale, "%.2f", effectiveTotal)} via customer $brandName transfer or QR code.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        HeroInput(
            value = ewalletRefNumber,
            onValueChange = onRefChange,
            label = { Text("$brandName Reference Number (Optional)") },
            placeholder = { Text(placeholderRef) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("ewallet_ref_input")
        )
    }
}

@Composable
internal fun CardQrphPaymentPanel(
    curr: String,
    effectiveTotal: Double,
    selectedCardSubtype: String,
    isPhilippinesRegion: Boolean = true,
    onSubtypeSelected: (String) -> Unit,
    refNumber: String,
    onRefChange: (String) -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    val subtypeLabel = when (selectedCardSubtype) {
        "QRPH" -> "QRPh National QR"
        "BANK_TRANSFER" -> "Bank Transfer"
        else -> "Debit / Credit Card"
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        HeroCard(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.CreditCard, null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("$subtypeLabel Settlement", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                }
                Text(
                    if (isPhilippinesRegion) {
                        "Charge exact amount $curr${String.format(currentLocale, "%.2f", effectiveTotal)} on your card terminal, QRPh standee, or bank transfer."
                    } else {
                        "Charge exact amount $curr${String.format(currentLocale, "%.2f", effectiveTotal)} on your card terminal or via bank transfer."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            com.munzo.storepoint.data.RegionCatalog.availableCardSubtypes(isPhilippinesRegion).forEach { (code, label) ->
                HeroFilterChip(
                    selected = selectedCardSubtype == code,
                    onClick = { onSubtypeSelected(code) },
                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("card_subtype_${code.lowercase()}")
                )
            }
        }

        HeroInput(
            value = refNumber,
            onValueChange = onRefChange,
            label = { Text("Approval / Trace / Ref # (Optional)") },
            placeholder = { Text("e.g. APPR-482910 or last 4 digits") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("card_ref_input")
        )
    }
}

@Composable
internal fun SplitTenderPaymentPanel(
    curr: String,
    effectiveTotal: Double,
    splitCashPaidInput: String,
    parsedSplitCash: Double,
    splitWalletBalance: Double,
    splitCashChange: Double,
    selectedSplitWallet: String,
    isPhilippinesRegion: Boolean = true,
    ewalletRefNumber: String,
    onSplitCashChange: (String) -> Unit,
    onSelectSplitWallet: (String) -> Unit,
    onRefChange: (String) -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    val splitWallets = remember(isPhilippinesRegion) {
        com.munzo.storepoint.data.RegionCatalog.availableSplitWallets(isPhilippinesRegion)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            if (isPhilippinesRegion) "Split Bill: Part Cash + Part E-Wallet / Card" else "Split Bill: Part Cash + Part Card",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (denom in listOf(20, 50, 100, 200, 500)) {
                if (denom < effectiveTotal) {
                    HeroChip(
                        text = "Cash $curr$denom",
                        variant = HeroChipVariant.Flat,
                        onClick = { onSplitCashChange(String.format(Locale.US, "%.2f", denom.toDouble())) }
                    )
                }
            }
        }

        HeroInput(
            value = splitCashPaidInput,
            onValueChange = onSplitCashChange,
            label = { Text("Cash Tendered Portion ($curr)") },
            placeholder = { Text("e.g. 100.00") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("split_cash_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Remaining:", style = MaterialTheme.typography.bodySmall)
            splitWallets.forEach { wallet ->
                HeroFilterChip(
                    selected = selectedSplitWallet.equals(wallet, ignoreCase = true),
                    onClick = { onSelectSplitWallet(wallet) },
                    label = { Text(wallet) },
                    modifier = Modifier.testTag("split_wallet_${wallet.lowercase(Locale.US)}")
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Cash Paid:", style = MaterialTheme.typography.bodySmall)
                    Text("$curr${String.format(currentLocale, "%.2f", parsedSplitCash)}", fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Balance via $selectedSplitWallet:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("$curr${String.format(currentLocale, "%.2f", splitWalletBalance)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                }
                if (splitCashChange > 0.0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cash Change:", style = MaterialTheme.typography.bodySmall)
                        Text("$curr${String.format(currentLocale, "%.2f", splitCashChange)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        HeroInput(
            value = ewalletRefNumber,
            onValueChange = onRefChange,
            label = { Text("$selectedSplitWallet Ref # (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun SukiCreditPaymentPanel(
    curr: String,
    effectiveTotal: Double,
    activeSukiCustomers: List<CustomerAccount>,
    sukiSearchQuery: String,
    selectedSukiCustomer: CustomerAccount?,
    isPhilippinesRegion: Boolean = true,
    shakeTrigger: Int,
    onSearchQueryChange: (String) -> Unit,
    onSelectCustomer: (CustomerAccount) -> Unit,
    onRequestQuickAdd: () -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    val creditTerm = com.munzo.storepoint.data.RegionCatalog.creditCustomerTerm(isPhilippinesRegion)
    val debouncedSukiQuery = rememberDebouncedQuery(sukiSearchQuery)
    val filteredSuki = remember(activeSukiCustomers, debouncedSukiQuery) {
        val q = debouncedSukiQuery.trim()
        if (q.isEmpty()) activeSukiCustomers
        else activeSukiCustomers.filter {
            it.name.contains(q, ignoreCase = true) || it.phone.contains(q, ignoreCase = true)
        }
    }
    val currentPicked = selectedSukiCustomer?.let { sel ->
        activeSukiCustomers.find { it.id == sel.id } ?: sel
    }
    val projectedBalance = (currentPicked?.currentBalance ?: 0.0) + effectiveTotal
    val limitExceeded = currentPicked != null && projectedBalance > currentPicked.creditLimit + 0.009

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroInput(
                value = sukiSearchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search $creditTerm customer...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            HeroButton(
                onClick = onRequestQuickAdd,
                text = "+ New",
                icon = Icons.Default.PersonAdd,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Flat,
                size = HeroSize.Sm
            )
        }

        if (filteredSuki.isEmpty()) {
            Text(
                if (isPhilippinesRegion) {
                    "No Suki accounts found. Tap '+ New' to register a Suki credit customer."
                } else {
                    "No store credit accounts found. Tap '+ New' to register a credit customer."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                filteredSuki.take(6).forEach { acct ->
                    val isChosen = currentPicked?.id == acct.id
                    Surface(
                        onClick = { onSelectCustomer(acct) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isChosen) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isChosen) 1.5.dp else 1.dp,
                            color = if (isChosen) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suki_customer_option_${acct.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acct.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                if (acct.phone.isNotBlank()) {
                                    Text(acct.phone, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "Bal: $curr${String.format(currentLocale, "%.2f", acct.currentBalance)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Limit: $curr${String.format(currentLocale, "%.2f", acct.creditLimit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (currentPicked != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (limitExceeded) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .shakeOnTrigger(shakeTrigger)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Current Balance:", style = MaterialTheme.typography.bodySmall)
                        Text("$curr${String.format(currentLocale, "%.2f", currentPicked.currentBalance)}", fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("New Projected Balance:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "$curr${String.format(currentLocale, "%.2f", projectedBalance)}",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (limitExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    if (limitExceeded) {
                        Text(
                            "Exceeds credit limit ($curr${String.format(currentLocale, "%.2f", currentPicked.creditLimit)}). Increase limit or record a payment first.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

internal fun walletBrandIcon(isGcash: Boolean): ImageVector =
    if (isGcash) Icons.Default.PhoneAndroid else Icons.Default.AccountBalanceWallet

internal fun walletBrandColor(isGcash: Boolean): Color =
    if (isGcash) GCashColor else MayaColor
