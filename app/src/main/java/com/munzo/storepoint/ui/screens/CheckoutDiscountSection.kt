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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.CartItemDetails
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.domain.PosCheckoutCoordinator
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale

/**
 * Editable order-level discount draft held inside the Cashier checkout payment dialog.
 */
data class OrderDiscountDraft(
    val type: PosCheckoutCoordinator.DiscountType = PosCheckoutCoordinator.DiscountType.NONE,
    val rawValueInput: String = "",
    val beneficiaryId: String = "",
    val beneficiaryName: String = ""
)

/**
 * Evaluated totals + receipt audit annotation produced by [OrderDiscountEvaluator].
 */
data class OrderDiscountEvaluation(
    val totals: PosCheckoutCoordinator.CheckoutTotals,
    val receiptAnnotation: String,
    val effectiveSubtotalForTransaction: Double
)

/**
 * Single source of truth connecting the Cashier payment dialog to [PosCheckoutCoordinator].
 */
object OrderDiscountEvaluator {

    fun evaluate(
        grossCartTotal: Double,
        draft: OrderDiscountDraft,
        vatRate: Double,
        currencySymbol: String,
        cartItems: List<CartItemDetails> = emptyList(),
        isTaxInclusive: Boolean = true
    ): OrderDiscountEvaluation {
        if (grossCartTotal <= 0.0 && cartItems.isEmpty()) {
            return OrderDiscountEvaluation(
                totals = PosCheckoutCoordinator.CheckoutTotals(
                    subtotal = grossCartTotal,
                    discountAmount = 0.0,
                    netTotal = grossCartTotal,
                    vatableSales = grossCartTotal,
                    vatAmount = 0.0,
                    vatExemptSales = 0.0
                ),
                receiptAnnotation = "",
                effectiveSubtotalForTransaction = grossCartTotal
            )
        }

        val parsedValue = draft.rawValueInput.replace(',', '.').trim().toDoubleOrNull() ?: 0.0
        val itemsForEval = if (cartItems.isNotEmpty()) {
            cartItems
        } else {
            listOf(
                CartItemDetails(
                    product = Product(
                        id = 0,
                        name = "Order",
                        categoryId = 0,
                        price = grossCartTotal,
                        stockCount = 1,
                        barcode = ""
                    ),
                    quantity = 1,
                    uomName = "Order",
                    multiplier = 1,
                    selectedPrice = grossCartTotal
                )
            )
        }

        val totals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = itemsForEval,
            type = draft.type,
            discountValue = parsedValue,
            isVatInclusive = isTaxInclusive,
            vatRate = vatRate
        )

        val cleanId = draft.beneficiaryId.trim()
        val cleanName = draft.beneficiaryName.trim()
        val idPart = buildString {
            if (cleanName.isNotEmpty()) append(" $cleanName")
            if (cleanId.isNotEmpty()) append(" ID:$cleanId")
        }
        val annotation = when (draft.type) {
            PosCheckoutCoordinator.DiscountType.NONE -> ""
            PosCheckoutCoordinator.DiscountType.SENIOR_PWD -> {
                "[SC/PWD 20% VAT-Exempt$idPart · -$currencySymbol${String.format(Locale.US, "%.2f", totals.discountAmount)}]"
            }
            PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5 -> {
                "[SC/PWD 5% BNPC$idPart · -$currencySymbol${String.format(Locale.US, "%.2f", totals.discountAmount)}]"
            }
            PosCheckoutCoordinator.DiscountType.PERCENTAGE -> {
                if (totals.discountAmount > 0.0) {
                    val pct = parsedValue.coerceIn(0.0, 100.0)
                    "[Order Disc ${String.format(Locale.US, "%.1f", pct)}%: -$currencySymbol${String.format(Locale.US, "%.2f", totals.discountAmount)}]"
                } else ""
            }
            PosCheckoutCoordinator.DiscountType.FIXED -> {
                if (totals.discountAmount > 0.0) {
                    "[Order Disc: -$currencySymbol${String.format(Locale.US, "%.2f", totals.discountAmount)}]"
                } else ""
            }
        }

        val txSubtotal = if (draft.type == PosCheckoutCoordinator.DiscountType.SENIOR_PWD && totals.vatableSales <= 0.0) {
            totals.vatExemptSales
        } else {
            totals.vatableSales
        }

        return OrderDiscountEvaluation(
            totals = totals,
            receiptAnnotation = annotation,
            effectiveSubtotalForTransaction = StorePointRepository.roundMoney(txSubtotal)
        )
    }

    fun buildCartGrossTotal(
        cartItems: List<Pair<Product, Int>>,
        selectedUoms: Map<Int, UomOption>,
        itemDiscounts: Map<Int, Double>
    ): Double {
        return StorePointRepository.roundMoney(
            cartItems.sumOf { (product, qty) ->
                val uom = selectedUoms[product.id] ?: UomOption("Base Unit", 1, product.price)
                val disc = itemDiscounts[product.id] ?: 0.0
                (uom.price - disc).coerceAtLeast(0.0) * qty
            }
        )
    }
}

/**
 * HyperOS / Miuix Order Discount & Philippine BIR/DTI Statutory Exemption selector embedded
 * directly inside [CashierPaymentDialog].
 */
@Composable
fun CheckoutDiscountPanel(
    draft: OrderDiscountDraft,
    evaluation: OrderDiscountEvaluation,
    currencySymbol: String,
    vatRate: Double,
    taxLabel: String = "VAT",
    isTaxInclusive: Boolean = true,
    showPhilippinesStatutoryDiscounts: Boolean = true,
    onDraftChange: (OrderDiscountDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val tactile = rememberTactileFeedback()
    val hasDiscount = draft.type != PosCheckoutCoordinator.DiscountType.NONE

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveLargeIncreasedShape,
        color = if (hasDiscount) {
            HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
        } else {
            HyperOsTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (hasDiscount) 1.5.dp else 1.dp,
            color = if (hasDiscount) {
                HyperOsTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                HyperOsTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.checkout_order_discount_title),
                    style = HyperOsTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
                when {
                    draft.type == PosCheckoutCoordinator.DiscountType.SENIOR_PWD -> {
                        HeroChip(
                            text = stringResource(R.string.checkout_vat_exempt_badge),
                            color = HeroColor.Success,
                            variant = HeroChipVariant.Flat
                        )
                    }
                    draft.type == PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5 -> {
                        HeroChip(
                            text = stringResource(R.string.checkout_bnpc_5_badge),
                            color = HeroColor.Primary,
                            variant = HeroChipVariant.Flat
                        )
                    }
                    evaluation.totals.discountAmount > 0.0 -> {
                        HeroChip(
                            text = "-$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.discountAmount)}",
                            color = HeroColor.Primary,
                            variant = HeroChipVariant.Flat
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hyperOsOverscrollHorizontal()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroFilterChip(
                    selected = draft.type == PosCheckoutCoordinator.DiscountType.NONE,
                    onClick = {
                        tactile.perform(TactileHapticRole.Tap)
                        onDraftChange(OrderDiscountDraft())
                    },
                    label = { Text("None", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("discount_type_none")
                )
                if (showPhilippinesStatutoryDiscounts || draft.type == PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5) {
                    HeroFilterChip(
                        selected = draft.type == PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5,
                        onClick = {
                            tactile.perform(TactileHapticRole.CartAdjust)
                            onDraftChange(
                                draft.copy(
                                    type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5,
                                    rawValueInput = "5"
                                )
                            )
                        },
                        label = { Text("SC/PWD 5% BNPC", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.ShoppingCart, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("discount_type_senior_pwd_bnpc_5")
                    )
                }
                if (showPhilippinesStatutoryDiscounts || draft.type == PosCheckoutCoordinator.DiscountType.SENIOR_PWD) {
                    HeroFilterChip(
                        selected = draft.type == PosCheckoutCoordinator.DiscountType.SENIOR_PWD,
                        onClick = {
                            tactile.perform(TactileHapticRole.CartAdjust)
                            onDraftChange(
                                draft.copy(
                                    type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD,
                                    rawValueInput = "20"
                                )
                            )
                        },
                        label = { Text("SC/PWD 20%", fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.VerifiedUser, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("discount_type_senior_pwd")
                    )
                }
                HeroFilterChip(
                    selected = draft.type == PosCheckoutCoordinator.DiscountType.PERCENTAGE,
                    onClick = {
                        tactile.perform(TactileHapticRole.CartAdjust)
                        onDraftChange(
                            draft.copy(
                                type = PosCheckoutCoordinator.DiscountType.PERCENTAGE,
                                rawValueInput = if (draft.type == PosCheckoutCoordinator.DiscountType.PERCENTAGE) draft.rawValueInput else "10"
                            )
                        )
                    },
                    label = { Text("% Off", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Default.Percent, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("discount_type_percent")
                )
                HeroFilterChip(
                    selected = draft.type == PosCheckoutCoordinator.DiscountType.FIXED,
                    onClick = {
                        tactile.perform(TactileHapticRole.CartAdjust)
                        onDraftChange(
                            draft.copy(
                                type = PosCheckoutCoordinator.DiscountType.FIXED,
                                rawValueInput = if (draft.type == PosCheckoutCoordinator.DiscountType.FIXED) draft.rawValueInput else ""
                            )
                        )
                    },
                    label = { Text("Fixed", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Default.AttachMoney, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("discount_type_fixed")
                )
            }

            AnimatedVisibility(
                visible = hasDiscount,
                enter = expandVertically(ExpressiveMotion.defaultSpatial()) + fadeIn(ExpressiveMotion.fastEffects()),
                exit = shrinkVertically(ExpressiveMotion.defaultSpatial()) + fadeOut(ExpressiveMotion.fastEffects())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (draft.type) {
                        PosCheckoutCoordinator.DiscountType.SENIOR_PWD,
                        PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5 -> {
                            HeroInput(
                                value = draft.beneficiaryName,
                                onValueChange = { onDraftChange(draft.copy(beneficiaryName = it.take(64))) },
                                label = { Text(stringResource(R.string.checkout_senior_pwd_name_label)) },
                                placeholder = { Text(stringResource(R.string.checkout_senior_pwd_name_placeholder)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("senior_pwd_name_input"),
                                shape = HeroUITheme.radius.md
                            )
                            HeroInput(
                                value = draft.beneficiaryId,
                                onValueChange = { onDraftChange(draft.copy(beneficiaryId = it.take(32))) },
                                label = { Text(stringResource(R.string.checkout_senior_pwd_id_label)) },
                                placeholder = { Text(stringResource(R.string.checkout_senior_pwd_id_placeholder)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Badge,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("senior_pwd_id_input"),
                                shape = HeroUITheme.radius.md
                            )
                        }
                        PosCheckoutCoordinator.DiscountType.PERCENTAGE -> {
                            HeroInput(
                                value = draft.rawValueInput,
                                onValueChange = { input ->
                                    if (input.length <= 6 && input.all { it.isDigit() || it == '.' }) {
                                        onDraftChange(draft.copy(rawValueInput = input))
                                    }
                                },
                                label = { Text("Order Discount Percentage (%)") },
                                placeholder = { Text("e.g. 10") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("order_discount_value_input"),
                                shape = HeroUITheme.radius.md
                            )
                        }
                        PosCheckoutCoordinator.DiscountType.FIXED -> {
                            HeroInput(
                                value = draft.rawValueInput,
                                onValueChange = { input ->
                                    if (input.length <= 10 && input.all { it.isDigit() || it == '.' }) {
                                        onDraftChange(draft.copy(rawValueInput = input))
                                    }
                                },
                                label = { Text("Fixed Order Discount ($currencySymbol)") },
                                placeholder = { Text("e.g. 25.00") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("order_discount_value_input"),
                                shape = HeroUITheme.radius.md
                            )
                        }
                        PosCheckoutCoordinator.DiscountType.NONE -> Unit
                    }

                    HorizontalDivider(color = HyperOsTheme.colorScheme.outlineVariant)

                    DiscountSummaryRow(
                        label = "Original Gross",
                        value = "$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.subtotal)}"
                    )
                    val isTaxNone = vatRate <= 0.0 || com.munzo.storepoint.data.RegionCatalog.isTaxNone(taxLabel)
                    val modeWord = if (isTaxInclusive) "Included" else "Added"
                    val taxLineLabel = "$modeWord $taxLabel (${String.format(Locale.US, "%.1f", vatRate).removeSuffix(".0")}%)"
                    when (draft.type) {
                        PosCheckoutCoordinator.DiscountType.SENIOR_PWD -> {
                            DiscountSummaryRow(
                                label = if (isTaxNone) "Tax-Exempt Base" else "$taxLabel-Exempt Base (less ${String.format(Locale.US, "%.0f", vatRate)}% $taxLabel)",
                                value = "$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.vatExemptSales + evaluation.totals.discountAmount)}"
                            )
                            DiscountSummaryRow(
                                label = "Statutory 20% Discount",
                                value = "-$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.discountAmount)}",
                                highlight = true
                            )
                            DiscountSummaryRow(
                                label = if (isTaxNone) "Tax Payable" else "$taxLabel Payable",
                                value = if (evaluation.totals.vatAmount > 0.0) {
                                    "$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.vatAmount)}"
                                } else {
                                    "${currencySymbol}0.00 (Exempt)"
                                }
                            )
                        }
                        PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5 -> {
                            DiscountSummaryRow(
                                label = "BNPC Eligible Subtotal",
                                value = "$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.bnpcEligibleSubtotal)}"
                            )
                            DiscountSummaryRow(
                                label = "Statutory 5% BNPC Discount",
                                value = "-$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.discountAmount)}",
                                highlight = true
                            )
                            if (!isTaxNone) {
                                DiscountSummaryRow(
                                    label = taxLineLabel,
                                    value = "$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.vatAmount)}"
                                )
                            }
                            if (evaluation.totals.bnpcCapApplied) {
                                Text(
                                    text = stringResource(R.string.checkout_bnpc_cap_notice),
                                    style = HyperOsTheme.typography.labelSmall,
                                    color = HyperOsTheme.colorScheme.tertiary
                                )
                            }
                        }
                        else -> {
                            DiscountSummaryRow(
                                label = "Order Discount",
                                value = "-$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.discountAmount)}",
                                highlight = true
                            )
                            if (!isTaxNone) {
                                DiscountSummaryRow(
                                    label = taxLineLabel,
                                    value = "$currencySymbol${String.format(Locale.US, "%.2f", evaluation.totals.vatAmount)}"
                                )
                            }
                        }
                    }

                    if (evaluation.totals.promoAntiStackingApplied) {
                        Text(
                            text = stringResource(R.string.checkout_anti_stacking_notice),
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscountSummaryRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = HyperOsTheme.typography.bodySmall,
            color = HyperOsTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = HyperOsTheme.typography.bodySmall.tabular,
            fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (highlight) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.onSurface
        )
    }
}
