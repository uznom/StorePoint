package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonOutline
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
import com.munzo.storepoint.data.CartItemDetails
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberActionTapGuard
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.glassPanel
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.DigitalServicesHelper
import com.munzo.storepoint.util.PendingDigitalService
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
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
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val isPhilippinesRegion = storeConfig?.countryCode?.equals(RegionCatalog.COUNTRY_PH, ignoreCase = true) ?: true

    var amountPaidInput by remember { mutableStateOf("") }
    var customerNameInput by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    val submitTapGuard = rememberActionTapGuard(700L)
    var orderDiscountDraft by remember { mutableStateOf(OrderDiscountDraft()) }
    val selectedCartUoms by viewModel.selectedCartUoms.collectAsStateWithLifecycle()
    val cartItemDiscounts by viewModel.cartItemDiscounts.collectAsStateWithLifecycle()
    val vatRate = RegionCatalog.effectiveTaxRate(
        storeConfig?.taxPercentage ?: 12.0,
        storeConfig?.taxLabel
    )
    val taxLabel = storeConfig?.let { RegionCatalog.normalizeTaxLabel(it.taxLabel) }
        ?: RegionCatalog.TAX_LABEL_VAT
    val isTaxInclusive = storeConfig?.isTaxInclusive ?: true
    val cartDetailsForDiscount = remember(activeCartItems, selectedCartUoms, cartItemDiscounts) {
        activeCartItems.map { (prod, qty) ->
            val uom = selectedCartUoms[prod.id] ?: UomOption("Base Unit", 1, prod.price)
            val disc = cartItemDiscounts[prod.id] ?: 0.0
            CartItemDetails(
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

    val metrics = LocalAdaptiveMetrics.current
    val tactile = rememberTactileFeedback()
    var shakeTrigger by remember { mutableIntStateOf(0) }

    val parsedPayAmount = amountPaidInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val calculatedChange = if (effectiveTotal < 0.0) -effectiveTotal else (parsedPayAmount - effectiveTotal).coerceAtLeast(0.0)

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
            shape = HyperOsSquircleShape(24.dp),
            colors = HyperOsCardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .hyperOsOverscrollVertical()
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
                        "Cash Checkout",
                        style = ExpressiveType.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = HyperOsTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val totalItems = activeCartItems.sumOf { it.second }
                        HeroChip(
                            text = if (totalItems == 1) "1 item" else "$totalItems items",
                            color = HeroColor.Primary,
                            variant = HeroChipVariant.Flat
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

                // High-contrast Total Due hero display (visually distinct from semantic green Change Return)
                HeroCard(
                    shape = HyperOsSquircleShape(20.dp),
                    colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.surfaceContainerHighest),
                    border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_total_due_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "TOTAL DUE",
                                style = HyperOsTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                            if (discountEval.totals.discountAmount > 0.0 || discountEval.totals.vatExemptSales > 0.0) {
                                Text(
                                    text = "Was $curr${String.format(currentLocale, "%.2f", totalAmount)}",
                                    style = HyperOsTheme.typography.labelSmall.tabular,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Text(
                            "$curr${String.format(currentLocale, "%.2f", effectiveTotal)}",
                            style = ExpressiveType.headlineMedium.tabular,
                            fontWeight = FontWeight.Black,
                            color = HyperOsTheme.colorScheme.primary,
                            modifier = Modifier.testTag("payment_effective_total_value")
                        )
                    }
                }

                CashPaymentPanel(
                    curr = curr,
                    effectiveTotal = effectiveTotal,
                    amountPaidInput = amountPaidInput,
                    parsedPayAmount = parsedPayAmount,
                    calculatedChange = calculatedChange,
                    shakeTrigger = shakeTrigger,
                    onAmountPaidChange = { amountPaidInput = it }
                )

                HeroInput(
                    value = customerNameInput,
                    onValueChange = { customerNameInput = it },
                    label = { Text("Customer Name (Optional)") },
                    placeholder = { Text("e.g. Walk-in") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = null,
                            tint = HyperOsTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                )

                val isSubmitEnabled = effectiveTotal <= 0.0 || (amountPaidInput.isNotBlank() && parsedPayAmount >= effectiveTotal)

                HeroButton(
                    onClick = {
                        if (isSubmitting || !submitTapGuard.tryAcquire()) return@HeroButton
                        if (!isSubmitEnabled) {
                            tactile.perform(TactileHapticRole.WarningReject)
                            shakeTrigger++
                            return@HeroButton
                        }
                        isSubmitting = true
                        val finalCustomer = if (discountEval.receiptAnnotation.isNotBlank()) {
                            "${customerNameInput.ifBlank { "Walk-in" }} ${discountEval.receiptAnnotation}".trim()
                        } else {
                            customerNameInput
                        }

                        executePaymentSubmission(
                            viewModel = viewModel,
                            cashPaid = parsedPayAmount,
                            subtotal = effectiveSubtotal,
                            taxAmount = effectiveTax,
                            totalAmount = effectiveTotal,
                            cartLineItems = activeCartItems,
                            customerName = finalCustomer,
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
                                viewModel.sessionCache.lastPaymentMethod = "CASH"
                                val pendingServices = DigitalServicesHelper.parseDigitalServiceItems(items)
                                onCheckoutSuccess(tx, items, pendingServices)
                                if (viewModel.isAutoKickDrawerEnabled.value) {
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
}

private fun executePaymentSubmission(
    viewModel: StorePointViewModel,
    cashPaid: Double,
    subtotal: Double,
    taxAmount: Double,
    totalAmount: Double,
    cartLineItems: List<Pair<Product, Int>>,
    customerName: String = "",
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

    viewModel.executeCheckout(
        paymentMethod = "CASH",
        cashPaid = cashPaid,
        subtotal = subtotal,
        taxAmount = taxAmount,
        totalAmount = totalAmount,
        checkoutItems = cartLineItems,
        customerName = customerName,
        customerId = null,
        nonCashPaid = 0.0,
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
