package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.rememberActionTapGuard
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.GCashColor
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.MayaColor
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.glassPanel
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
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
    val currentLocale = LocalLocale.current.platformLocale
    val validPaymentMethods = remember { setOf("CASH", "GCASH", "MAYA", "CARD", "SPLIT", "SUKI_CREDIT") }
    val initialPaymentMethod = remember {
        viewModel.sessionCache.lastPaymentMethod
            ?.takeIf { it in validPaymentMethods }
            ?: "CASH"
    }
    var selectedPaymentMethod by remember { mutableStateOf(initialPaymentMethod) } // "CASH", "GCASH", "MAYA", "CARD", "SPLIT", "SUKI_CREDIT"
    var selectedCardSubtype by remember { mutableStateOf("CARD") } // "CARD", "QRPH", "BANK_TRANSFER"
    var selectedSplitWallet by remember { mutableStateOf("GCash") }
    var amountPaidInput by remember { mutableStateOf("") }
    var splitCashPaidInput by remember { mutableStateOf("") }
    var ewalletRefNumber by remember { mutableStateOf("") }
    var customerNameInput by remember { mutableStateOf("") }
    var sukiSearchQuery by remember { mutableStateOf("") }
    var selectedSukiCustomer by remember { mutableStateOf<CustomerAccount?>(null) }
    var showQuickAddSukiDialog by remember { mutableStateOf(false) }
    val activeSukiCustomers by viewModel.allActiveCustomers.collectAsStateWithLifecycle()
    var isSubmitting by remember { mutableStateOf(false) }
    val submitTapGuard = rememberActionTapGuard(700L)
    var orderDiscountDraft by remember { mutableStateOf(OrderDiscountDraft()) }
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val selectedCartUoms by viewModel.selectedCartUoms.collectAsStateWithLifecycle()
    val cartItemDiscounts by viewModel.cartItemDiscounts.collectAsStateWithLifecycle()
    val vatRate = com.munzo.storepoint.data.RegionCatalog.effectiveTaxRate(
        storeConfig?.taxPercentage ?: 12.0,
        storeConfig?.taxLabel
    )
    val taxLabel = storeConfig?.let { com.munzo.storepoint.data.RegionCatalog.normalizeTaxLabel(it.taxLabel) }
        ?: com.munzo.storepoint.data.RegionCatalog.TAX_LABEL_VAT
    val isTaxInclusive = storeConfig?.isTaxInclusive ?: true
    val isPhilippinesRegion = storeConfig?.countryCode?.equals(com.munzo.storepoint.data.RegionCatalog.COUNTRY_PH, ignoreCase = true) ?: true
    val cartDetailsForDiscount = remember(activeCartItems, selectedCartUoms, cartItemDiscounts) {
        activeCartItems.map { (prod, qty) ->
            val uom = selectedCartUoms[prod.id] ?: UomOption("Base Unit", 1, prod.price)
            val disc = cartItemDiscounts[prod.id] ?: 0.0
            com.munzo.storepoint.data.CartItemDetails(
                product = prod,
                quantity = qty,
                uomName = uom.name,
                multiplier = uom.multiplier,
                selectedPrice = uom.price,
                discountPerUnit = disc,
                variantId = uom.variantId,
                variantCost = uom.variantCost
            )
        }
    }
    val discountEval = remember(totalAmount, orderDiscountDraft, vatRate, isTaxInclusive, curr, cartDetailsForDiscount) {
        OrderDiscountEvaluator.evaluate(
            grossCartTotal = totalAmount,
            draft = orderDiscountDraft,
            vatRate = vatRate,
            currencySymbol = curr,
            cartItems = cartDetailsForDiscount,
            isTaxInclusive = isTaxInclusive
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Multi-Tender Payment Settlement",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    com.munzo.storepoint.ui.components.HeroChip(
                        text = "${activeCartItems.sumOf { it.second }} items",
                        color = HeroColor.Primary,
                        variant = com.munzo.storepoint.ui.components.HeroChipVariant.Flat
                    )
                }

                // Primary Tenders Row (Hick's & Jakob's Law: most-used PH payment channels immediately reachable)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroFilterChip(
                            selected = selectedPaymentMethod == "CASH",
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                selectedPaymentMethod = "CASH"
                            },
                            label = { Text("Cash", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.AttachMoney, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pay_cash_method")
                        )
                        HeroFilterChip(
                            selected = selectedPaymentMethod == "GCASH",
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                selectedPaymentMethod = "GCASH"
                            },
                            label = { Text("GCash", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, tint = GCashColor, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pay_gcash_method")
                        )
                        HeroFilterChip(
                            selected = selectedPaymentMethod == "MAYA",
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                selectedPaymentMethod = "MAYA"
                            },
                            label = { Text("Maya", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, null, tint = MayaColor, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pay_maya_method")
                        )
                    }

                    // Secondary Tender Options Row (Miller's Law: chunked cleanly below primary tenders)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroFilterChip(
                            selected = selectedPaymentMethod == "CARD",
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                selectedPaymentMethod = "CARD"
                            },
                            label = { Text("Card / QRPh", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.CreditCard, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pay_card_method")
                        )
                        HeroFilterChip(
                            selected = selectedPaymentMethod == "SPLIT",
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                selectedPaymentMethod = "SPLIT"
                            },
                            label = { Text("Split Tender", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingFlat, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pay_split_method")
                        )
                        HeroFilterChip(
                            selected = selectedPaymentMethod == "SUKI_CREDIT",
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                selectedPaymentMethod = "SUKI_CREDIT"
                            },
                            label = { Text("Suki Tab", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pay_suki_credit_method")
                        )
                    }
                }

                if (totalAmount > 0.0) {
                    CheckoutDiscountPanel(
                        draft = orderDiscountDraft,
                        evaluation = discountEval,
                        currencySymbol = curr,
                        vatRate = vatRate,
                        taxLabel = taxLabel,
                        isTaxInclusive = isTaxInclusive,
                        showPhilippinesStatutoryDiscounts = isPhilippinesRegion,
                        onDraftChange = { orderDiscountDraft = it }
                    )
                }

                // Total Due Banner (M3 Expressive v1.5.0 Royal Blue HeroCard)
                HeroCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_total_due_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Total Amount Due:",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (discountEval.totals.discountAmount > 0.0 || discountEval.totals.vatExemptSales > 0.0) {
                                Text(
                                    text = "Original: $curr${String.format(currentLocale, "%.2f", totalAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Text(
                            "$curr${String.format(currentLocale, "%.2f", effectiveTotal)}",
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
                        "CASH" -> CashPaymentPanel(
                            curr = curr,
                            effectiveTotal = effectiveTotal,
                            amountPaidInput = amountPaidInput,
                            parsedPayAmount = parsedPayAmount,
                            calculatedChange = calculatedChange,
                            shakeTrigger = shakeTrigger,
                            onAmountPaidChange = { amountPaidInput = it }
                        )
                        "GCASH" -> DigitalWalletPaymentPanel(
                            brandName = "GCash",
                            brandColor = walletBrandColor(isGcash = true),
                            icon = walletBrandIcon(isGcash = true),
                            placeholderRef = "e.g. 100234567890",
                            curr = curr,
                            effectiveTotal = effectiveTotal,
                            ewalletRefNumber = ewalletRefNumber,
                            onRefChange = { ewalletRefNumber = it }
                        )
                        "MAYA" -> DigitalWalletPaymentPanel(
                            brandName = "Maya",
                            brandColor = walletBrandColor(isGcash = false),
                            icon = walletBrandIcon(isGcash = false),
                            placeholderRef = "e.g. 987654321",
                            curr = curr,
                            effectiveTotal = effectiveTotal,
                            ewalletRefNumber = ewalletRefNumber,
                            onRefChange = { ewalletRefNumber = it }
                        )
                        "CARD" -> CardQrphPaymentPanel(
                            curr = curr,
                            effectiveTotal = effectiveTotal,
                            selectedCardSubtype = selectedCardSubtype,
                            onSubtypeSelected = { selectedCardSubtype = it },
                            refNumber = ewalletRefNumber,
                            onRefChange = { ewalletRefNumber = it }
                        )
                        "SPLIT" -> SplitTenderPaymentPanel(
                            curr = curr,
                            effectiveTotal = effectiveTotal,
                            splitCashPaidInput = splitCashPaidInput,
                            parsedSplitCash = parsedSplitCash,
                            splitWalletBalance = splitWalletBalance,
                            splitCashChange = splitCashChange,
                            selectedSplitWallet = selectedSplitWallet,
                            ewalletRefNumber = ewalletRefNumber,
                            onSplitCashChange = { splitCashPaidInput = it },
                            onSelectSplitWallet = { selectedSplitWallet = it },
                            onRefChange = { ewalletRefNumber = it }
                        )
                        "SUKI_CREDIT" -> SukiCreditPaymentPanel(
                            curr = curr,
                            effectiveTotal = effectiveTotal,
                            activeSukiCustomers = activeSukiCustomers,
                            sukiSearchQuery = sukiSearchQuery,
                            selectedSukiCustomer = selectedSukiCustomer,
                            shakeTrigger = shakeTrigger,
                            onSearchQueryChange = { sukiSearchQuery = it },
                            onSelectCustomer = { selectedSukiCustomer = it },
                            onRequestQuickAdd = { showQuickAddSukiDialog = true }
                        )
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

                val resolvedSuki = selectedSukiCustomer?.let { sel ->
                    activeSukiCustomers.find { it.id == sel.id } ?: sel
                }
                val isSubmitEnabled = when (selectedPaymentMethod) {
                    "CASH" -> effectiveTotal <= 0.0 || (amountPaidInput.isNotBlank() && parsedPayAmount >= effectiveTotal)
                    "SPLIT" -> splitCashPaidInput.isNotBlank() && parsedSplitCash > 0.0 && parsedSplitCash < effectiveTotal
                    "SUKI_CREDIT" -> resolvedSuki != null && effectiveTotal > 0.0 &&
                        (resolvedSuki.currentBalance + effectiveTotal) <= (resolvedSuki.creditLimit + 0.009)
                    else -> true // GCASH, MAYA, CARD / QRPH / BANK_TRANSFER
                }

                HeroButton(
                    onClick = {
                        if (isSubmitting || !submitTapGuard.tryAcquire()) return@HeroButton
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
                            nonCashPaid = if (selectedPaymentMethod == "SPLIT") splitWalletBalance else 0.0,
                            subtotal = effectiveSubtotal,
                            taxAmount = effectiveTax,
                            totalAmount = effectiveTotal,
                            cartLineItems = activeCartItems,
                            customerName = finalCustomer,
                            customerId = if (selectedPaymentMethod == "SUKI_CREDIT") resolvedSuki?.id else null,
                            discountType = orderDiscountDraft.type.name,
                            discountAmount = discountEval.totals.discountAmount,
                            vatExemptSales = discountEval.totals.vatExemptSales,
                            seniorPwdName = if (orderDiscountDraft.type.isStatutorySeniorPwd) orderDiscountDraft.beneficiaryName.trim() else "",
                            seniorPwdId = if (orderDiscountDraft.type.isStatutorySeniorPwd) orderDiscountDraft.beneficiaryId.trim() else "",
                            onError = { _ ->
                                isSubmitting = false
                                tactile.perform(TactileHapticRole.WarningReject)
                                shakeTrigger++
                            },
                            onComplete = { tx, items ->
                                isSubmitting = false
                                tactile.perform(TactileHapticRole.ConfirmSuccess)
                                viewModel.sessionCache.lastPaymentMethod = selectedPaymentMethod
                                val pendingServices = DigitalServicesHelper.parseDigitalServiceItems(items)
                                onCheckoutSuccess(tx, items, pendingServices)
                                if ((selectedPaymentMethod == "CASH" || selectedPaymentMethod == "SPLIT") && viewModel.isAutoKickDrawerEnabled.value) {
                                    viewModel.kickCashDrawer { _, _ -> }
                                }
                            }
                        )
                    },
                    enabled = isSubmitEnabled && !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("payment_submit_button"),
                    text = if (isSubmitting) "Processing..." else "Complete Checkout · $curr${String.format(currentLocale, "%.2f", effectiveTotal)}",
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
    nonCashPaid: Double = 0.0,
    subtotal: Double,
    taxAmount: Double,
    totalAmount: Double,
    cartLineItems: List<Pair<Product, Int>>,
    customerName: String = "",
    customerId: Int? = null,
    discountType: String = "NONE",
    discountAmount: Double = 0.0,
    vatExemptSales: Double = 0.0,
    seniorPwdName: String = "",
    seniorPwdId: String = "",
    onError: (String) -> Unit = {},
    onComplete: (Transaction, List<TransactionItem>) -> Unit
) {
    val selectedUoms = viewModel.selectedCartUoms.value
    val currentDiscounts = viewModel.cartItemDiscounts.value
    val itemsToSave = cartLineItems.map { lineItem ->
        val prod = lineItem.first
        val uom = selectedUoms[prod.id] ?: UomOption("Base Unit", 1, prod.price)
        val discount = currentDiscounts[prod.id] ?: 0.0
        val effectivePrice = (uom.price - discount).coerceAtLeast(0.0)
        val baseName = if (uom.name.equals("Base Unit", ignoreCase = true) || uom.name.equals("Piece", ignoreCase = true) || uom.name.equals("Stick", ignoreCase = true)) {
            prod.name
        } else {
            "${prod.name} (${uom.name})"
        }
        val nameWithUom = if (discount > 0.0) {
            val currSym = viewModel.storeConfig.value?.currencySymbol ?: "₱"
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
            cost = uom.variantCost ?: (prod.cost * uom.multiplier),
            uomName = uom.name,
            discountAmount = StorePointRepository.roundMoney(discount * lineItem.second),
            variantId = uom.variantId
        )
    }

    val isExactElectronicTender = paymentMethod == "CARD" ||
        paymentMethod == "QRPH" ||
        paymentMethod == "BANK_TRANSFER" ||
        paymentMethod == "GCASH" ||
        paymentMethod == "MAYA"

    viewModel.executeCheckout(
        paymentMethod = paymentMethod,
        cashPaid = if (isExactElectronicTender) totalAmount else cashPaid,
        subtotal = subtotal,
        taxAmount = taxAmount,
        totalAmount = totalAmount,
        checkoutItems = cartLineItems,
        customerName = customerName,
        customerId = customerId,
        nonCashPaid = nonCashPaid,
        discountType = discountType,
        discountAmount = discountAmount,
        vatExemptSales = vatExemptSales,
        seniorPwdName = seniorPwdName,
        seniorPwdId = seniorPwdId,
        onError = onError,
        onSuccess = { createdTransaction ->
            val finalItems = itemsToSave.map { it.copy(transactionId = createdTransaction.id) }
            onComplete(createdTransaction, finalItems)
        }
    )
}
