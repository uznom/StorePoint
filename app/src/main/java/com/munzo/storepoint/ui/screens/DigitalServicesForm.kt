package com.munzo.storepoint.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.ui.components.ExpressiveButtonGroup
import com.munzo.storepoint.ui.components.ExpressiveChip
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.ExpressiveSplitButton
import com.munzo.storepoint.ui.theme.GCashColor
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LoadColor
import com.munzo.storepoint.ui.theme.MayaColor
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.util.DigitalServicesHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.floor

fun calculateTieredStoreFee(amount: Double, baseFeePerThousand: Double = 10.0): Double {
    if (amount <= 0.0) return 0.0
    val k = floor(amount / 1000.0).toInt()
    val baseMultiplier = if (baseFeePerThousand > 0.0) baseFeePerThousand else 10.0
    val baseFee = k * baseMultiplier
    val r = amount % 1000.0
    return if (amount >= 1000.0 && r == 0.0) {
        baseFee
    } else if (r <= 500.0) {
        baseFee + (baseMultiplier * 0.5).coerceAtLeast(5.0)
    } else {
        baseFee + baseMultiplier
    }
}

@Composable
fun DigitalServicesForm(
    curr: String,
    initialService: String = "GCash",
    initialNetwork: String = "Smart",
    onAddProductToCart: (Product) -> Unit,
    modifier: Modifier = Modifier,
    initialGCashBalance: Double,
    mayaBalance: Double = 0.0,
    smartLoadBalance: Double = 0.0,
    globeLoadBalance: Double = 0.0,
    isSensitiveDataVisible: Boolean = false,
    hasGCash: Boolean = true,
    hasMaya: Boolean = true,
    hasLoad: Boolean = true,
    digitalCategoryId: Int = 1,
    defaultLoadFee: Double = 2.0,
    defaultGcashFee: Double = 10.0,
    defaultMayaFee: Double = 10.0,
    defaultMayaBankFee: Double = 15.0
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val defaultService = when {
        hasGCash -> "GCash"
        hasMaya -> "Maya"
        hasLoad -> "Load"
        else -> "GCash"
    }
    var selectedService by remember(initialService, hasGCash, hasMaya, hasLoad) {
        val initialFound = when (initialService) {
            "GCash" -> if (hasGCash) "GCash" else null
            "Maya" -> if (hasMaya) "Maya" else null
            "Load" -> if (hasLoad) "Load" else null
            else -> null
        }
        mutableStateOf(initialFound ?: defaultService)
    }
    var selectedAction by remember { mutableStateOf("Cash In") }
    var selectedNetwork by remember(initialNetwork) { mutableStateOf(initialNetwork) }
    var mobileNumber by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var customFeeInput by remember(selectedService, selectedAction) { mutableStateOf("") }
    var customBankFeeInput by remember(selectedService, selectedAction) { mutableStateOf("") }

    val amount = amountStr.toDoubleOrNull() ?: 0.0

    val computedDefaultFee = when (selectedService) {
        "Load" -> defaultLoadFee
        "GCash" -> calculateTieredStoreFee(amount, defaultGcashFee)
        "Maya" -> calculateTieredStoreFee(amount, defaultMayaFee)
        else -> calculateTieredStoreFee(amount, defaultGcashFee)
    }

    val storeFee = customFeeInput.toDoubleOrNull() ?: computedDefaultFee

    val computedBankFee = if (selectedService == "Maya" && selectedAction == "Cash In") {
        defaultMayaBankFee
    } else {
        0.0
    }
    val bankFee = if (selectedService == "Maya" && selectedAction == "Cash In") {
        customBankFeeInput.toDoubleOrNull() ?: computedBankFee
    } else {
        0.0
    }

    val totalToPay = if (selectedService == "Load") {
        amount + storeFee
    } else if (selectedAction == "Cash In") {
        amount + storeFee + bankFee
    } else {
        amount - storeFee
    }

    HeroCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("digital_services_card"),
        shape = HyperOsSquircleShape(18.dp),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hyperOsOverscrollVertical()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Sari-Sari Digital Services",
                        style = HyperOsTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Surcharge fees & accounting calculated automatically",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                val stackServices = maxWidth < 360.dp
                val services = listOf("GCash", "Maya", "Load").filter { service ->
                    when (service) {
                        "GCash" -> hasGCash
                        "Maya" -> hasMaya
                        "Load" -> hasLoad
                        else -> true
                    }
                }

                @Composable
                fun ServiceCard(service: String, modifier: Modifier) {
                    val isSelected = selectedService == service
                    val color = when (service) {
                        "GCash" -> GCashColor
                        "Maya" -> MayaColor
                        else -> LoadColor
                    }
                    val shapeCorner by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 12.dp,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 250f),
                        label = "CornerShift"
                    )
                    val scaleFactor by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.97f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f),
                        label = "ScaleShift"
                    )

                    HeroCard(
                        onClick = {
                            selectedService = service
                            if (service == "Load") {
                                selectedAction = "Cash In"
                            }
                        },
                        modifier = modifier
                            .height(52.dp)
                            .graphicsLayer {
                                scaleX = scaleFactor
                                scaleY = scaleFactor
                            },
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = if (isSelected) color.copy(alpha = 0.15f)
                            else HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = HyperOsSquircleShape(shapeCorner),
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) color else HyperOsTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            val icon = when (service) {
                                "GCash" -> Icons.Default.AccountBalanceWallet
                                "Maya" -> Icons.Default.CreditCard
                                else -> Icons.Default.Phone
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) color else HyperOsTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = service,
                                style = HyperOsTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) color else HyperOsTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (stackServices) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        services.forEach { service ->
                            ServiceCard(service, Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        services.forEach { service ->
                            ServiceCard(service, Modifier.weight(1f))
                        }
                    }
                }
            }

            HeroCard(
                modifier = Modifier.fillMaxWidth(),
                colors = HyperOsCardDefaults.cardColors(
                    containerColor = HyperOsTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                ),
                shape = HyperOsSquircleShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = HyperOsTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Pay-First Flow: Customer pays first. App launcher will open post-checkout.",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (selectedService != "Load") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Transaction Type:",
                        style = HyperOsTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    ExpressiveButtonGroup(
                        options = listOf(
                            Icons.Default.ArrowUpward to "Cash In",
                            Icons.Default.ArrowDownward to "Cash Out"
                        ),
                        selectedIndex = if (selectedAction == "Cash In") 0 else 1,
                        onSelected = { index -> selectedAction = if (index == 0) "Cash In" else "Cash Out" },
                        connected = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("digital_action_group")
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Load Mobile Network:",
                        style = HyperOsTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperOsOverscrollHorizontal()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Smart", "TNT", "Globe", "TM", "DITO").forEach { net ->
                            val isSelected = selectedNetwork == net
                            ExpressiveChip(
                                label = net,
                                selected = isSelected,
                                onClick = { selectedNetwork = net }
                            )
                        }
                    }
                }
            }

            HeroInput(
                value = amountStr,
                onValueChange = { amountStr = it },
                label = { Text("Retailing Amount ($curr)") },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("digital_amount_input"),
                leadingIcon = { Icon(Icons.Default.Payments, null, modifier = Modifier.size(16.dp)) }
            )

            HeroInput(
                value = mobileNumber,
                onValueChange = { input ->
                    if (input.length <= 13 && input.all { it.isDigit() || it == '+' }) {
                        mobileNumber = input
                    }
                },
                label = {
                    Text(
                        when (selectedService) {
                            "Load" -> "Recipient Mobile Number"
                            else -> if (selectedAction == "Cash Out") "Customer GCash/Maya Number" else "Recipient GCash/Maya Number"
                        }
                    )
                },
                placeholder = { Text("e.g. 09171234567") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("digital_mobile_input"),
                leadingIcon = { Icon(Icons.Default.Phone, null, modifier = Modifier.size(16.dp)) },
                supportingText = {
                    Text(
                        if (selectedAction == "Cash Out" && selectedService != "Load")
                            "Customer sends funds to store; verify receipt before payout"
                        else
                            "Pay-first flow: Customer pays first; app launcher opens post-checkout"
                    )
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroInput(
                    value = customFeeInput,
                    onValueChange = { customFeeInput = it },
                    label = { Text("Store Service Charge ($curr)") },
                    placeholder = { Text(String.format(currentLocale, "%.2f", computedDefaultFee)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("digital_fee_input"),
                    leadingIcon = { Icon(Icons.Default.PriceCheck, null, modifier = Modifier.size(16.dp)) },
                    supportingText = {
                        val defStr = String.format(currentLocale, "%.2f", computedDefaultFee)
                        val feeDesc = if (selectedService == "Load") "Retailer markup" else "Tiered ₱1k brackets"
                        Text(if (customFeeInput.isEmpty()) "$feeDesc default: $curr$defStr" else "Custom charge active")
                    }
                )

                if (selectedService == "Maya" && selectedAction == "Cash In") {
                    HeroInput(
                        value = customBankFeeInput,
                        onValueChange = { customBankFeeInput = it },
                        label = { Text("Maya Bank Fee ($curr)") },
                        placeholder = { Text(String.format(currentLocale, "%.2f", defaultMayaBankFee)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("digital_bank_fee_input"),
                        supportingText = {
                            val bankStr = String.format(currentLocale, "%.2f", defaultMayaBankFee)
                            Text(if (customBankFeeInput.isEmpty()) "Owner default: $curr$bankStr" else "Custom bank fee")
                        }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Quick Cash Presets:",
                    style = HyperOsTheme.typography.labelSmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hyperOsOverscrollHorizontal()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = if (selectedService == "Load") listOf("20", "50", "100", "200") else listOf("100", "300", "500", "1000", "1500")
                    presets.forEach { preset ->
                        HeroChip(
                            text = "$curr$preset",
                            variant = HeroChipVariant.Flat,
                            color = if (amountStr == preset) HeroColor.Primary else HeroColor.Default,
                            onClick = { amountStr = preset }
                        )
                    }
                }
            }

            HeroCard(
                modifier = Modifier.fillMaxWidth(),
                shape = HyperOsSquircleShape(14.dp),
                colors = HyperOsCardDefaults.cardColors(
                    containerColor = HyperOsTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TRANSACTION BREAKDOWN",
                        style = HyperOsTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.outline
                    )

                    HeroDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Base Retailing Amount:", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                        Text("$curr${String.format(currentLocale, "%.2f", amount)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.onSurface)
                    }

                    if (selectedService != "Load") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Store Service Fee:", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.secondary)
                            Text("$curr${String.format(currentLocale, "%.2f", storeFee)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.secondary)
                        }
                        if (bankFee > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Maya Transfer Bank Fee (via GCash):", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.tertiary)
                                Text("$curr${String.format(currentLocale, "%.2f", bankFee)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.tertiary)
                            }
                        }
                    } else {
                        val loadWalletCost = StorePointRepository.roundMoney(amount * 0.98)
                        val loadProfit = StorePointRepository.roundMoney(storeFee + (amount * 0.02))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Customer Surcharge (Store Fee):", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.secondary)
                            Text("$curr${String.format(currentLocale, "%.2f", storeFee)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.secondary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Retailer Wallet Cost (2% Rebate):", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.tertiary)
                            Text("$curr${String.format(currentLocale, "%.2f", loadWalletCost)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.tertiary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Net Retailer Profit (Fee + 2%):", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.primary)
                            Text("+$curr${String.format(currentLocale, "%.2f", loadProfit)}", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = HyperOsTheme.colorScheme.primary)
                        }
                    }

                    HeroDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val totalLabel = if (selectedService == "Load" || selectedAction == "Cash In") {
                            "Total Collected from Customer:"
                        } else {
                            "Disbursed Cash to Customer:"
                        }
                        val finalCostStyle = if (selectedAction == "Cash In" || selectedService == "Load") HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.error

                        Text(totalLabel, style = HyperOsTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = HyperOsTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text(
                            text = "$curr${String.format(currentLocale, "%.2f", totalToPay)}",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = finalCostStyle
                        )
                    }

                    if (selectedService == "GCash" || selectedService == "Maya") {
                        Spacer(modifier = Modifier.height(4.dp))
                        val isMaya = selectedService == "Maya"
                        val balLabel = if (isMaya) "Maya Wallet Balance:" else "GCash Wallet Balance:"
                        val currentBal = if (isMaya) mayaBalance else initialGCashBalance
                        val calculatedBal = if (selectedAction == "Cash In") {
                            currentBal - (amount + bankFee)
                        } else {
                            currentBal + amount
                        }
                        val displayedBal = if (isSensitiveDataVisible) "$curr${String.format(currentLocale, "%.2f", calculatedBal.coerceAtLeast(0.0))}" else "$curr••••"
                        Text(
                            text = "Estimated final $balLabel $displayedBal",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.outline
                        )
                    } else if (selectedService == "Load") {
                        Spacer(modifier = Modifier.height(4.dp))
                        val isSmartOrDito = selectedNetwork.equals("Smart", ignoreCase = true) ||
                            selectedNetwork.equals("TNT", ignoreCase = true) ||
                            selectedNetwork.equals("DITO", ignoreCase = true)
                        val walletName = if (isSmartOrDito) "$selectedNetwork Load" else "Globe Load"
                        val currentWalletBal = if (isSmartOrDito) smartLoadBalance else globeLoadBalance
                        val loadWalletCost = StorePointRepository.roundMoney(amount * 0.98)
                        val calculatedBal = (currentWalletBal - loadWalletCost).coerceAtLeast(0.0)
                        val displayedBal = if (isSensitiveDataVisible) "$curr${String.format(currentLocale, "%.2f", calculatedBal)}" else "$curr••••"
                        Text(
                            text = "Estimated final $walletName Wallet: $displayedBal (Cost: $curr${String.format(currentLocale, "%.2f", loadWalletCost)})",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.outline
                        )
                    }
                }
            }

            if (amount > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hyperOsOverscrollHorizontal()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedService == "Load") {
                        val ussdCode = DigitalServicesHelper.getUssdCodeForNetwork(selectedNetwork)
                        HeroChip(
                            text = "USSD ($ussdCode)",
                            icon = Icons.Default.Call,
                            variant = HeroChipVariant.Flat,
                            color = HeroColor.Primary,
                            onClick = { DigitalServicesHelper.launchDialer(context, ussdCode) }
                        )
                        if (mobileNumber.isNotBlank()) {
                            val smsCmd = DigitalServicesHelper.getSmsCommand(selectedService, selectedNetwork, mobileNumber, amount)
                            HeroChip(
                                text = "Direct SMS",
                                icon = Icons.AutoMirrored.Filled.Send,
                                variant = HeroChipVariant.Flat,
                                color = HeroColor.Default,
                                onClick = { DigitalServicesHelper.launchSms(context, mobileNumber, smsCmd) }
                            )
                        }
                    } else if (selectedService == "GCash") {
                        HeroChip(
                            text = "Open GCash",
                            icon = Icons.Default.Launch,
                            variant = HeroChipVariant.Flat,
                            color = HeroColor.Primary,
                            onClick = { DigitalServicesHelper.launchGCash(context) }
                        )
                        if (mobileNumber.isNotBlank()) {
                            val smsMsg = "GCash $selectedAction: ₱${String.format(currentLocale, "%.2f", amount)}"
                            HeroChip(
                                text = "SMS Notice",
                                icon = Icons.AutoMirrored.Filled.Send,
                                variant = HeroChipVariant.Flat,
                                color = HeroColor.Default,
                                onClick = { DigitalServicesHelper.launchSms(context, mobileNumber, smsMsg) }
                            )
                        }
                    } else if (selectedService == "Maya") {
                        HeroChip(
                            text = "Open Maya",
                            icon = Icons.Default.Launch,
                            variant = HeroChipVariant.Flat,
                            color = HeroColor.Primary,
                            onClick = { DigitalServicesHelper.launchMaya(context) }
                        )
                        if (mobileNumber.isNotBlank()) {
                            val smsMsg = "Maya $selectedAction: ₱${String.format(currentLocale, "%.2f", amount)}"
                            HeroChip(
                                text = "SMS Notice",
                                icon = Icons.AutoMirrored.Filled.Send,
                                variant = HeroChipVariant.Flat,
                                color = HeroColor.Default,
                                onClick = { DigitalServicesHelper.launchSms(context, mobileNumber, smsMsg) }
                            )
                        }
                    }
                    if (mobileNumber.isNotBlank()) {
                        HeroChip(
                            text = "Copy Number",
                            icon = Icons.Default.ContentCopy,
                            variant = HeroChipVariant.Flat,
                            color = HeroColor.Default,
                            onClick = { DigitalServicesHelper.copyToClipboard(context, "Mobile Number", mobileNumber) }
                        )
                    }
                }
            }

            ExpressiveSplitButton(
                mainLabel = "Add Digital Retailing to Cart",
                mainIcon = { Icon(Icons.Default.ShoppingCart, null, modifier = Modifier.size(18.dp)) },
                onMainClick = {
                    if (amount <= 0.0) return@ExpressiveSplitButton

                    val serviceName = selectedService
                    val actionName = if (selectedService == "Load") "Top-Up" else selectedAction
                    val networkSuffix = if (selectedService == "Load") " ($selectedNetwork)" else ""
                    val numSuffix = if (mobileNumber.isNotBlank()) " for $mobileNumber" else ""
                    val prodName = "$serviceName $actionName$networkSuffix$numSuffix (Amt: $amount, Fee: $storeFee, BankFee: $bankFee)"

                    val dynamicProduct = Product(
                        id = -100 - (System.currentTimeMillis() % 100000).toInt() - (1..999).random(),
                        name = prodName,
                        categoryId = digitalCategoryId,
                        price = if (selectedAction == "Cash Out") -totalToPay else totalToPay,
                        stockCount = 9999,
                        barcode = ""
                    )
                    onAddProductToCart(dynamicProduct)

                    amountStr = ""
                    mobileNumber = ""
                },
                onSecondaryClick = {
                    Toast.makeText(context, "Retailing Form Quick-Checked!", Toast.LENGTH_SHORT).show()
                },
                containerColor = if (amount > 0.0) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                contentColor = if (amount > 0.0) HyperOsTheme.colorScheme.onPrimary else HyperOsTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_digital_to_cart_btn")
            )

            val adminPrefs = remember { context.getSharedPreferences(DigitalServicesHelper.PREFS_NAME, Context.MODE_PRIVATE) }
            val allowedApps = remember(adminPrefs) { DigitalServicesHelper.getAllowedApps(adminPrefs) }
            val pm = context.packageManager
            val launchableAllowedApps = remember(allowedApps) {
                allowedApps.mapNotNull { pkg ->
                    try {
                        val appInfo = pm.getApplicationInfo(pkg, 0)
                        val label = pm.getApplicationLabel(appInfo).toString()
                        pkg to label
                    } catch (e: Exception) {
                        null
                    }
                }
            }

            if (launchableAllowedApps.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Authorized Terminal Apps (Quick Launch)",
                        style = HyperOsTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HyperOsTheme.colorScheme.outline
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperOsOverscrollHorizontal()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        launchableAllowedApps.forEach { (pkg, label) ->
                            HeroChip(
                                text = label,
                                icon = Icons.Default.Launch,
                                variant = HeroChipVariant.Flat,
                                color = HeroColor.Default,
                                onClick = { DigitalServicesHelper.launchAppByPackage(context, pkg) }
                            )
                        }
                    }
                }
            }
        }
    }
}
