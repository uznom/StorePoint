package com.munzo.storepoint.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.*
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.GCashColor
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.MayaColor
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.glassPanel
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.shakeOnTrigger
import com.munzo.storepoint.util.DigitalServicesHelper
import com.munzo.storepoint.util.PendingDigitalService
import java.util.Locale

@Composable
fun CashierPaymentDialog(
    totalAmount: Double,
    subtotal: Double,
    taxAmount: Double,
    activeCartItems: List<Pair<Product, Int>>,
    curr: String,
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit,
    onCheckoutSuccess: (Transaction, List<TransactionItem>, List<PendingDigitalService>) -> Unit
) {
    var selectedPaymentMethod by remember { mutableStateOf("CASH") } // "CASH", "GCASH", "MAYA", "CARD", "SPLIT", "SUKI_CREDIT"
    var selectedCardSubtype by remember { mutableStateOf("CARD") } // "CARD", "QRPH", "BANK_TRANSFER"
    var selectedSplitWallet by remember { mutableStateOf("GCash") }
    var amountPaidInput by remember { mutableStateOf("") }
    var splitCashPaidInput by remember { mutableStateOf("") }
    var ewalletRefNumber by remember { mutableStateOf("") }
    var customerNameInput by remember { mutableStateOf("") }
    var sukiSearchQuery by remember { mutableStateOf("") }
    var selectedSukiCustomer by remember { mutableStateOf<CustomerAccount?>(null) }
    var showQuickAddSukiDialog by remember { mutableStateOf(false) }
    val activeSukiCustomers by viewModel.allActiveCustomers.collectAsState()
    var isSubmitting by remember { mutableStateOf(false) }
    var orderDiscountDraft by remember { mutableStateOf(OrderDiscountDraft()) }
    val storeConfig by viewModel.storeConfig.collectAsState()
    val vatRate = storeConfig?.taxPercentage ?: 12.0
    val discountEval = remember(totalAmount, orderDiscountDraft, vatRate, curr) {
        OrderDiscountEvaluator.evaluate(
            grossCartTotal = totalAmount,
            draft = orderDiscountDraft,
            vatRate = vatRate,
            currencySymbol = curr
        )
    }
    val effectiveTotal = if (totalAmount < 0.0) totalAmount else discountEval.totals.netTotal
    val effectiveSubtotal = if (totalAmount < 0.0) subtotal else discountEval.effectiveSubtotalForTransaction
    val effectiveTax = if (totalAmount < 0.0) taxAmount else discountEval.totals.vatAmount

    val reduceMotion = LocalReduceMotion.current
    val metrics = LocalAdaptiveMetrics.current
    val tactile = rememberTactileFeedback()
    var shakeTrigger by remember { mutableIntStateOf(0) }

    val parsedPayAmount = amountPaidInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val calculatedChange = if (effectiveTotal < 0.0) -effectiveTotal else (parsedPayAmount - effectiveTotal).coerceAtLeast(0.0)

    val parsedSplitCash = splitCashPaidInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val splitWalletBalance = (effectiveTotal - parsedSplitCash).coerceAtLeast(0.0)
    val splitCashChange = (parsedSplitCash - effectiveTotal).coerceAtLeast(0.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HeroCard(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = metrics.dialogMaxWidth)
                .heightIn(max = metrics.heightDp * metrics.dialogMaxHeightFraction)
                .fillMaxWidth()
                .glassPanel(cornerRadius = 24.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(metrics.cardPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Multi-Tender Payment Settlement",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Payment Methods selectable row (Cash, GCash, Maya, Split Tender)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroFilterChip(
                        selected = selectedPaymentMethod == "CASH",
                        onClick = { selectedPaymentMethod = "CASH" },
                        label = { Text("Cash", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.AttachMoney, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pay_cash_method")
                    )
                    HeroFilterChip(
                        selected = selectedPaymentMethod == "GCASH",
                        onClick = { selectedPaymentMethod = "GCASH" },
                        label = { Text("GCash", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, tint = GCashColor, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pay_gcash_method")
                    )
                    HeroFilterChip(
                        selected = selectedPaymentMethod == "MAYA",
                        onClick = { selectedPaymentMethod = "MAYA" },
                        label = { Text("Maya", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, null, tint = MayaColor, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pay_maya_method")
                    )
                    HeroFilterChip(
                        selected = selectedPaymentMethod == "CARD",
                        onClick = { selectedPaymentMethod = "CARD" },
                        label = { Text("Card / QRPh", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.CreditCard, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pay_card_method")
                    )
                    HeroFilterChip(
                        selected = selectedPaymentMethod == "SPLIT",
                        onClick = { selectedPaymentMethod = "SPLIT" },
                        label = { Text("Split Tender", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingFlat, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pay_split_method")
                    )
                    HeroFilterChip(
                        selected = selectedPaymentMethod == "SUKI_CREDIT",
                        onClick = { selectedPaymentMethod = "SUKI_CREDIT" },
                        label = { Text("Suki Tab", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pay_suki_credit_method")
                    )
                }

                // Order-Level & Senior Citizen / PWD VAT-Exempt Discount Selector
                if (totalAmount > 0.0) {
                    CheckoutDiscountPanel(
                        draft = orderDiscountDraft,
                        evaluation = discountEval,
                        currencySymbol = curr,
                        vatRate = vatRate,
                        onDraftChange = { orderDiscountDraft = it }
                    )
                }

                // Total Due Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Amount Due:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (discountEval.totals.discountAmount > 0.0 || discountEval.totals.vatExemptSales > 0.0) {
                                Text(
                                    text = "Original: $curr${String.format(Locale.getDefault(), "%.2f", totalAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            "$curr${String.format(Locale.getDefault(), "%.2f", effectiveTotal)}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("payment_effective_total_value")
                        )
                    }
                }

                // Mode-specific Payment Content
                AnimatedContent(
                    targetState = selectedPaymentMethod,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))
                        } else {
                            (slideInHorizontally { width -> width / 4 } + fadeIn())
                                .togetherWith(slideOutHorizontally { width -> -width / 4 } + fadeOut())
                        }
                    },
                    label = "paymentMethodTransition",
                    modifier = Modifier.fillMaxWidth()
                ) { method ->
                    when (method) {
                        "CASH" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                // Common Denomination Quick-Pay Buttons
                                Text("Quick-Pay Cash Denominations:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    HeroChip(
                                        text = "Exact",
                                        variant = HeroChipVariant.Flat,
                                        onClick = {
                                            amountPaidInput = String.format(Locale.US, "%.2f", if (effectiveTotal < 0.0) 0.0 else effectiveTotal)
                                        },
                                        modifier = Modifier.testTag("denom_exact_btn")
                                    )
                                    for (denom in listOf(20, 50, 100, 200, 500, 1000)) {
                                        HeroChip(
                                            text = "+$curr$denom",
                                            variant = HeroChipVariant.Flat,
                                            onClick = {
                                                val current = amountPaidInput.replace(',', '.').toDoubleOrNull() ?: 0.0
                                                amountPaidInput = if (current == 0.0) {
                                                    String.format(Locale.US, "%.2f", denom.toDouble())
                                                } else {
                                                    String.format(Locale.US, "%.2f", current + denom)
                                                }
                                            },
                                            modifier = Modifier.testTag("denom_${denom}_btn")
                                        )
                                    }
                                }

                                HeroInput(
                                    value = amountPaidInput,
                                    onValueChange = { amountPaidInput = it },
                                    label = { Text("Tendered Cash Paid Amount ($curr)") },
                                    placeholder = { Text(String.format(Locale.getDefault(), "%.2f", if (effectiveTotal < 0.0) 0.0 else effectiveTotal)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shakeOnTrigger(shakeTrigger)
                                        .testTag("tendered_cash_input"),
                                    trailingIcon = {
                                        if (amountPaidInput.isNotEmpty()) {
                                            IconButton(onClick = { amountPaidInput = "" }) {
                                                Icon(Icons.Default.Clear, "Clear")
                                            }
                                        }
                                    }
                                )

                                // Instant Change Calculation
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
                                            Text(changeLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                            Text(
                                                text = "$curr${String.format(Locale.getDefault(), "%.2f", calculatedChange)}",
                                                fontWeight = FontWeight.ExtraBold,
                                                style = MaterialTheme.typography.titleLarge,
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
                                        "Insufficient tender cash paid (Short by $curr${String.format(Locale.getDefault(), "%.2f", effectiveTotal - parsedPayAmount)}).",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    "GCASH" -> {
                        HeroCard(
                            colors = CardDefaults.cardColors(containerColor = GCashColor.copy(alpha = 0.12f)),
                            border = BorderStroke(1.5.dp, GCashColor.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.PhoneAndroid, null, tint = GCashColor)
                                    Text("GCash Digital Payment Settlement", fontWeight = FontWeight.Bold, color = GCashColor)
                                }
                                Text(
                                    "Collect exact amount $curr${String.format(Locale.getDefault(), "%.2f", effectiveTotal)} via customer GCash transfer or QR code.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        HeroInput(
                            value = ewalletRefNumber,
                            onValueChange = { ewalletRefNumber = it },
                            label = { Text("GCash Reference Number (Optional)") },
                            placeholder = { Text("e.g. 100234567890") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("ewallet_ref_input")
                        )
                    }
                    "MAYA" -> {
                        HeroCard(
                            colors = CardDefaults.cardColors(containerColor = MayaColor.copy(alpha = 0.12f)),
                            border = BorderStroke(1.5.dp, MayaColor.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.AccountBalanceWallet, null, tint = MayaColor)
                                    Text("Maya Digital Payment Settlement", fontWeight = FontWeight.Bold, color = MayaColor)
                                }
                                Text(
                                    "Collect exact amount $curr${String.format(Locale.getDefault(), "%.2f", effectiveTotal)} via customer Maya transfer or QR code.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        HeroInput(
                            value = ewalletRefNumber,
                            onValueChange = { ewalletRefNumber = it },
                            label = { Text("Maya Reference Number (Optional)") },
                            placeholder = { Text("e.g. 987654321") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("ewallet_ref_input")
                        )
                    }
                    "CARD" -> {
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
                                        "Charge exact amount $curr${String.format(Locale.getDefault(), "%.2f", effectiveTotal)} on your card terminal, QRPh standee, or bank transfer.",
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
                                listOf(
                                    "CARD" to "Card",
                                    "QRPH" to "QRPh",
                                    "BANK_TRANSFER" to "Bank Transfer"
                                ).forEach { (code, label) ->
                                    HeroFilterChip(
                                        selected = selectedCardSubtype == code,
                                        onClick = { selectedCardSubtype = code },
                                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                        modifier = Modifier.testTag("card_subtype_${code.lowercase()}")
                                    )
                                }
                            }

                            HeroInput(
                                value = ewalletRefNumber,
                                onValueChange = { ewalletRefNumber = it },
                                label = { Text("Approval / Trace / Ref # (Optional)") },
                                placeholder = { Text("e.g. APPR-482910 or last 4 digits") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("card_ref_input")
                            )
                        }
                    }
                    "SPLIT" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Split Bill: Part Cash + Part E-Wallet", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)

                            // Quick presets for cash portion
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (denom in listOf(20, 50, 100, 200, 500)) {
                                    if (denom < effectiveTotal) {
                                        HeroChip(
                                            text = "Cash $curr$denom",
                                            variant = HeroChipVariant.Flat,
                                            onClick = { splitCashPaidInput = String.format(Locale.US, "%.2f", denom.toDouble()) }
                                        )
                                    }
                                }
                            }

                            HeroInput(
                                value = splitCashPaidInput,
                                onValueChange = { splitCashPaidInput = it },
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
                                HeroFilterChip(
                                    selected = selectedSplitWallet == "GCash",
                                    onClick = { selectedSplitWallet = "GCash" },
                                    label = { Text("GCash") },
                                    modifier = Modifier.testTag("split_wallet_gcash")
                                )
                                HeroFilterChip(
                                    selected = selectedSplitWallet == "Maya",
                                    onClick = { selectedSplitWallet = "Maya" },
                                    label = { Text("Maya") },
                                    modifier = Modifier.testTag("split_wallet_maya")
                                )
                                HeroFilterChip(
                                    selected = selectedSplitWallet == "Card",
                                    onClick = { selectedSplitWallet = "Card" },
                                    label = { Text("Card") },
                                    modifier = Modifier.testTag("split_wallet_card")
                                )
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Cash Paid:", style = MaterialTheme.typography.bodySmall)
                                        Text("$curr${String.format(Locale.getDefault(), "%.2f", parsedSplitCash)}", fontWeight = FontWeight.Bold)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Balance via $selectedSplitWallet:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text("$curr${String.format(Locale.getDefault(), "%.2f", splitWalletBalance)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (splitCashChange > 0.0) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Cash Change:", style = MaterialTheme.typography.bodySmall)
                                            Text("$curr${String.format(Locale.getDefault(), "%.2f", splitCashChange)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }

                            HeroInput(
                                value = ewalletRefNumber,
                                onValueChange = { ewalletRefNumber = it },
                                label = { Text("$selectedSplitWallet Ref # (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    "SUKI_CREDIT" -> {
                        val filteredSuki = remember(activeSukiCustomers, sukiSearchQuery) {
                            val q = sukiSearchQuery.trim()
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
                                    onValueChange = { sukiSearchQuery = it },
                                    placeholder = { Text("Search Suki customer...") },
                                    leadingIcon = { Icon(Icons.Default.Search, null) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                HeroButton(
                                    onClick = { showQuickAddSukiDialog = true },
                                    text = "+ New",
                                    icon = Icons.Default.PersonAdd,
                                    color = HeroColor.Primary,
                                    variant = HeroButtonVariant.Flat,
                                    size = HeroSize.Sm
                                )
                            }

                            if (filteredSuki.isEmpty()) {
                                Text(
                                    "No Suki accounts found. Tap '+ New' to register a Suki credit customer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    filteredSuki.take(6).forEach { acct ->
                                        val isChosen = currentPicked?.id == acct.id
                                        Surface(
                                            onClick = { selectedSukiCustomer = acct },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isChosen) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(
                                                width = if (isChosen) 1.5.dp else 1.dp,
                                                color = if (isChosen) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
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
                                                        "Bal: $curr${String.format(Locale.getDefault(), "%.2f", acct.currentBalance)}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        "Limit: $curr${String.format(Locale.getDefault(), "%.2f", acct.creditLimit)}",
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
                                            Text("$curr${String.format(Locale.getDefault(), "%.2f", currentPicked.currentBalance)}", fontWeight = FontWeight.Bold)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("New Projected Balance:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "$curr${String.format(Locale.getDefault(), "%.2f", projectedBalance)}",
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (limitExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (limitExceeded) {
                                            Text(
                                                "Exceeds credit limit ($curr${String.format(Locale.getDefault(), "%.2f", currentPicked.creditLimit)}). Increase limit or record a payment first.",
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
                }
                }

                HeroInput(
                    value = customerNameInput,
                    onValueChange = { customerNameInput = it },
                    label = { Text("Customer Name (Optional)") },
                    placeholder = { Text("e.g. Walk-in or Juan Dela Cruz") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                )

                // Submit Checkout Actions
                val resolvedSuki = selectedSukiCustomer?.let { sel ->
                    activeSukiCustomers.find { it.id == sel.id } ?: sel
                }
                val isSubmitEnabled = when (selectedPaymentMethod) {
                    "CASH" -> effectiveTotal <= 0.0 || (amountPaidInput.isNotBlank() && parsedPayAmount >= effectiveTotal)
                    "SPLIT" -> splitCashPaidInput.isNotBlank() && parsedSplitCash > 0.0 && parsedSplitCash < effectiveTotal
                    "SUKI_CREDIT" -> resolvedSuki != null && effectiveTotal > 0.0 &&
                        (resolvedSuki.currentBalance + effectiveTotal) <= (resolvedSuki.creditLimit + 0.009)
                    else -> true // GCASH or MAYA exact digital payment
                }

                HeroButton(
                    onClick = {
                        if (isSubmitting) return@HeroButton
                        if (!isSubmitEnabled) {
                            tactile.perform(TactileHapticRole.WarningReject)
                            shakeTrigger++
                            return@HeroButton
                        }
                        isSubmitting = true
                        val finalMethod = when (selectedPaymentMethod) {
                            "SPLIT" -> "SPLIT ($selectedSplitWallet)"
                            "CARD" -> selectedCardSubtype
                            else -> selectedPaymentMethod
                        }
                        val finalCash = when (selectedPaymentMethod) {
                            "CASH" -> parsedPayAmount
                            "SPLIT" -> parsedSplitCash
                            "SUKI_CREDIT" -> 0.0
                            else -> effectiveTotal
                        }
                        val baseFinalCustomer = when {
                            selectedPaymentMethod == "SUKI_CREDIT" -> resolvedSuki?.name ?: customerNameInput
                            selectedPaymentMethod == "SPLIT" -> {
                                val base = customerNameInput.ifBlank { "Walk-in" }
                                val refStr = if (ewalletRefNumber.isNotBlank()) " Ref:$ewalletRefNumber" else ""
                                "$base [Cash: $curr${String.format(Locale.US, "%.2f", parsedSplitCash)}, $selectedSplitWallet: $curr${String.format(Locale.US, "%.2f", splitWalletBalance)}$refStr]"
                            }
                            selectedPaymentMethod != "CASH" && ewalletRefNumber.isNotBlank() -> {
                                val base = customerNameInput.ifBlank { "Walk-in" }
                                "$base [Ref: $ewalletRefNumber]"
                            }
                            else -> customerNameInput
                        }
                        val finalCustomer = if (discountEval.receiptAnnotation.isNotBlank()) {
                            "${baseFinalCustomer.ifBlank { "Walk-in" }} ${discountEval.receiptAnnotation}".trim()
                        } else {
                            baseFinalCustomer
                        }

                        executePaymentSubmission(
                            viewModel = viewModel,
                            paymentMethod = finalMethod,
                            cashPaid = finalCash,
                            subtotal = effectiveSubtotal,
                            taxAmount = effectiveTax,
                            totalAmount = effectiveTotal,
                            cartLineItems = activeCartItems,
                            customerName = finalCustomer,
                            customerId = if (selectedPaymentMethod == "SUKI_CREDIT") resolvedSuki?.id else null,
                            onError = { _ ->
                                isSubmitting = false
                                tactile.perform(TactileHapticRole.WarningReject)
                                shakeTrigger++
                            },
                            onComplete = { tx, items ->
                                isSubmitting = false
                                val pendingServices = DigitalServicesHelper.parseDigitalServiceItems(items)
                                onCheckoutSuccess(tx, items, pendingServices)
                                if ((selectedPaymentMethod == "CASH" || selectedPaymentMethod == "SPLIT") && viewModel.isAutoKickDrawerEnabled.value) {
                                    viewModel.kickCashDrawer { _, _ -> }
                                }
                            }
                        )
                    },
                    enabled = isSubmitEnabled && !isSubmitting,
                    modifier = Modifier.fillMaxWidth().testTag("payment_submit_button"),
                    text = if (isSubmitting) "Processing..." else "Complete Checkout",
                    icon = if (isSubmitting) null else Icons.Filled.CheckCircle,
                    color = HeroColor.Primary,
                    variant = HeroButtonVariant.Solid,
                    size = HeroSize.Lg
                )
            }
        }
    }

    if (showQuickAddSukiDialog) {
        SukiCustomerFormDialog(
            editingCustomer = null,
            curr = curr,
            onSave = { account ->
                viewModel.saveCustomerAccount(account) { ok, _, newId ->
                    if (ok) {
                        if (newId != null) {
                            selectedSukiCustomer = account.copy(id = newId.toInt())
                        }
                        showQuickAddSukiDialog = false
                    }
                }
            },
            onDismiss = { showQuickAddSukiDialog = false }
        )
    }
}

private fun executePaymentSubmission(
    viewModel: StorePointViewModel,
    paymentMethod: String,
    cashPaid: Double,
    subtotal: Double,
    taxAmount: Double,
    totalAmount: Double,
    cartLineItems: List<Pair<Product, Int>>,
    customerName: String = "",
    customerId: Int? = null,
    onError: (String) -> Unit = {},
    onComplete: (Transaction, List<TransactionItem>) -> Unit
) {
    val selectedUoms = viewModel.selectedCartUoms.value
    val currentDiscounts = viewModel.cartItemDiscounts.value
    val itemsToSave = cartLineItems.map { lineItem ->
        val prod = lineItem.first
        val uom = selectedUoms[prod.id] ?: com.munzo.storepoint.data.UomOption("Base Unit", 1, prod.price)
        val discount = currentDiscounts[prod.id] ?: 0.0
        val effectivePrice = (uom.price - discount).coerceAtLeast(0.0)
        val baseName = if (uom.name.equals("Base Unit", ignoreCase = true) || uom.name.equals("Piece", ignoreCase = true) || uom.name.equals("Stick", ignoreCase = true)) {
            prod.name
        } else {
            "${prod.name} (${uom.name})"
        }
        val nameWithUom = if (discount > 0.0) {
            val currSym = viewModel.storeConfig.value?.currencySymbol ?: "$"
            "$baseName (Disc -$currSym${String.format(Locale.US, "%.2f", discount)})"
        } else {
            baseName
        }
        TransactionItem(
            transactionId = 0,
            productId = prod.id,
            productName = nameWithUom,
            price = StorePointRepository.roundMoney(effectivePrice),
            quantity = lineItem.second,
            cost = prod.cost * uom.multiplier,
            uomName = uom.name,
            discountAmount = StorePointRepository.roundMoney(discount * lineItem.second)
        )
    }

    viewModel.executeCheckout(
        paymentMethod = paymentMethod,
        cashPaid = if (paymentMethod == "CARD" || paymentMethod == "QRPH" || paymentMethod == "BANK_TRANSFER" || paymentMethod == "GCASH" || paymentMethod == "MAYA") totalAmount else cashPaid,
        subtotal = subtotal,
        taxAmount = taxAmount,
        totalAmount = totalAmount,
        checkoutItems = cartLineItems,
        customerName = customerName,
        customerId = customerId,
        onError = onError,
        onSuccess = { createdTransaction ->
            val finalItems = itemsToSave.map { it.copy(transactionId = createdTransaction.id) }
            onComplete(createdTransaction, finalItems)
        }
    )
}
