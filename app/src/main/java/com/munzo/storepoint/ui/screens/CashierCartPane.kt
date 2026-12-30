package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.layout.ScanSearchField
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.celebratePulse
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import java.util.Locale

@Composable
internal fun CashierCartPane(
    viewModel: StorePointViewModel,
    products: List<Product>,
    categoryNameById: Map<Int, String>,
    cartItems: List<Pair<Product, Int>>,
    activeCartItems: List<Pair<Product, Int>>,
    checkedCartItems: SnapshotStateMap<Int, Boolean>,
    selectedCartUoms: Map<Int, UomOption>,
    cartItemDiscounts: Map<Int, Double>,
    scannerQuantityInput: String,
    onScannerQuantityChange: (String) -> Unit,
    manualBarcodeInput: String,
    onManualBarcodeChange: (String) -> Unit,
    curr: String,
    doubleTaxRate: Double,
    taxLabel: String = "VAT",
    isTaxInclusive: Boolean = true,
    subtotal: Double,
    taxAmount: Double,
    totalAmount: Double,
    hasActiveSession: Boolean,
    checkoutPulseTrigger: Int,
    onOpenScanner: () -> Unit,
    onRequestBulkDelete: () -> Unit,
    onRequestClearCart: () -> Unit,
    onLongPressCartItem: (Product) -> Unit,
    onRequestItemDelete: (Product) -> Unit,
    onRequestItemDiscount: (Product) -> Unit,
    onRequestPark: () -> Unit,
    onRequestCharge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val tactile = rememberTactileFeedback()
    val metrics = LocalAdaptiveMetrics.current

    HeroCard(
        modifier = modifier
            .fillMaxSize()
            .padding(metrics.itemSpacing),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(metrics.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(36.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PointOfSale, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        }
                    }
                    Text("Checkout Register", style = com.munzo.storepoint.ui.theme.ExpressiveType.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                }
                val totalUnits = cartItems.sumOf { it.second }
                if (totalUnits > 0) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = if (totalUnits == 1) "1 item" else "$totalUnits items",
                            style = com.munzo.storepoint.ui.theme.ExpressiveType.labelSmall.tabular,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 1) Inline Quantity + Barcode Scanner Row
            CashierInlineScannerRow(
                viewModel = viewModel,
                products = products,
                categoryNameById = categoryNameById,
                curr = curr,
                scannerQuantityInput = scannerQuantityInput,
                onScannerQuantityChange = onScannerQuantityChange,
                manualBarcodeInput = manualBarcodeInput,
                onManualBarcodeChange = onManualBarcodeChange,
                onOpenScanner = onOpenScanner
            )

            // 2) Transaction Line List
            if (cartItems.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    com.munzo.storepoint.ui.components.ExpressiveEmptyState(
                        icon = Icons.Default.ShoppingCart,
                        title = "Cart Register is empty",
                        subtitle = "Scan items with the barcode reader or tap products from the catalog.",
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        val allChecked = cartItems.all { checkedCartItems[it.first.id] != false }
                        val checkedCount = cartItems.count { checkedCartItems[it.first.id] != false }
                        com.munzo.storepoint.ui.components.ExpressiveFloatingToolbar(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeroCheckbox(
                                    checked = allChecked && cartItems.isNotEmpty(),
                                    onCheckedChange = { allCheckedValue ->
                                        cartItems.forEach { checkedCartItems[it.first.id] = allCheckedValue }
                                    },
                                    modifier = Modifier.testTag("bulk_select_checkbox")
                                )
                                Text(
                                    "Select All",
                                    style = com.munzo.storepoint.ui.theme.ExpressiveType.labelMedium
                                )
                            }

                            if (checkedCount > 0) {
                                HeroTextButton(
                                    onClick = onRequestBulkDelete,
                                    color = HeroColor.Danger,
                                    icon = Icons.Default.Delete,
                                    size = HeroSize.Sm,
                                    text = "Delete Selected ($checkedCount)",
                                    modifier = Modifier.testTag("bulk_delete_button")
                                )
                            }
                        }
                    }

                    items(items = cartItems, key = { it.first.id }) { lineItem ->
                        val product = lineItem.first
                        val qty = lineItem.second
                        val isChecked = checkedCartItems[product.id] ?: true
                        val activeUom = selectedCartUoms[product.id] ?: UomOption("Base Unit", 1, product.price)
                        val itemDiscount = cartItemDiscounts[product.id] ?: 0.0

                        CashierCartLineItemCard(
                            product = product,
                            qty = qty,
                            isChecked = isChecked,
                            activeUom = activeUom,
                            itemDiscount = itemDiscount,
                            curr = curr,
                            viewModel = viewModel,
                            onCheckedChange = { checkedCartItems[product.id] = it },
                            onLongPress = { onLongPressCartItem(product) },
                            onDelete = { onRequestItemDelete(product) },
                            onDiscountClick = { onRequestItemDiscount(product) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }

            // 3) Math Subtotals in M3 1.5.0 Tonal Container
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isTaxExemptCart = doubleTaxRate <= 0.0 ||
                        com.munzo.storepoint.data.RegionCatalog.isTaxNone(taxLabel)
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(
                            text = if (isTaxExemptCart) "Subtotal" else if (taxLabel.equals("VAT", true)) "VATable Sales" else "Taxable Subtotal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "$curr${String.format(currentLocale, "%.2f", subtotal)}",
                            style = com.munzo.storepoint.ui.theme.ExpressiveType.bodyMedium.tabular
                        )
                    }
                    if (!isTaxExemptCart) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(
                                text = "$taxLabel (${String.format(Locale.US, "%.1f", doubleTaxRate)}% ${if (isTaxInclusive) "incl." else "added"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "$curr${String.format(currentLocale, "%.2f", taxAmount)}",
                                style = com.munzo.storepoint.ui.theme.ExpressiveType.bodyMedium.tabular
                            )
                        }
                    }
                    HeroDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Due",
                                style = com.munzo.storepoint.ui.theme.ExpressiveType.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    isTaxExemptCart -> "No tax applied"
                                    isTaxInclusive -> "$taxLabel included"
                                    else -> "Includes $taxLabel"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedContent(
                            targetState = totalAmount,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInVertically { it } + fadeIn()).togetherWith(slideOutVertically { -it } + fadeOut())
                                } else {
                                    (slideInVertically { -it } + fadeIn()).togetherWith(slideOutVertically { it } + fadeOut())
                                }
                            },
                            label = "posTotalAmount",
                            modifier = Modifier.elasticValuePop(totalAmount)
                        ) { targetTotal ->
                            Text(
                                text = "$curr${String.format(currentLocale, "%.2f", targetTotal)}",
                                style = com.munzo.storepoint.ui.theme.ExpressiveType.headlineSmall.tabular,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 4) Clear / Park & Charge Buttons (Fitts's Law & Von Restorff: isolated 56dp Royal Blue primary CTA)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroOutlinedButton(
                    onClick = { tactile.perform(TactileHapticRole.Tap); onRequestClearCart() },
                    enabled = cartItems.isNotEmpty(),
                    color = HeroColor.Danger,
                    modifier = Modifier.size(48.dp).testTag("clear_cart_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear Cart",
                        tint = if (cartItems.isNotEmpty()) HeroUITheme.colors.danger else HeroUITheme.colors.muted.copy(alpha = 0.5f)
                    )
                }
                HeroOutlinedButton(
                    onClick = onRequestPark,
                    enabled = cartItems.isNotEmpty(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    icon = Icons.Default.Pause,
                    text = "Park"
                )
            }

            HeroButton(
                onClick = { tactile.perform(TactileHapticRole.Tap); onRequestCharge() },
                enabled = activeCartItems.isNotEmpty() && hasActiveSession,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).celebratePulse(trigger = checkoutPulseTrigger).testTag("checkout_charge_button"),
                text = "Charge $curr${String.format(currentLocale, "%.2f", totalAmount)}",
                icon = Icons.Default.ShoppingBag,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Lg
            )
        }
    }
}

@Composable
private fun CashierInlineScannerRow(
    viewModel: StorePointViewModel,
    products: List<Product>,
    categoryNameById: Map<Int, String>,
    curr: String,
    scannerQuantityInput: String,
    onScannerQuantityChange: (String) -> Unit,
    manualBarcodeInput: String,
    onManualBarcodeChange: (String) -> Unit,
    onOpenScanner: () -> Unit
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val tactile = rememberTactileFeedback()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeroInput(
            value = scannerQuantityInput,
            onValueChange = onScannerQuantityChange,
            label = { Text("Qty") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .width(74.dp)
                .testTag("scanner_qty_field"),
            singleLine = true
        )

        Box(modifier = Modifier.weight(1f)) {
            var isDropdownExpanded by remember { mutableStateOf(false) }
            val matchedSuggestions = remember(manualBarcodeInput, products, categoryNameById) {
                val query = manualBarcodeInput.trim()
                if (query.isBlank()) {
                    emptyList()
                } else {
                    products.asSequence().filter {
                        val catName = categoryNameById[it.categoryId] ?: ""
                        it.name.contains(query, ignoreCase = true) ||
                            it.barcode.contains(query, ignoreCase = true) ||
                            catName.contains(query, ignoreCase = true)
                    }.take(5).toList()
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val searchCopy = ScanSearchField.copyFor(maxWidth, hasSiblingField = true)
                HeroInput(
                    value = manualBarcodeInput,
                    onValueChange = {
                        onManualBarcodeChange(it)
                        isDropdownExpanded = true
                    },
                    label = { Text(searchCopy.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text(searchCopy.placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = {
                        IconButton(onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onOpenScanner()
                        }) {
                            Icon(Icons.Default.QrCodeScanner, "Launch camera")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_barcode_field"),
                    singleLine = true,
                    keyboardActions = KeyboardActions(onDone = {
                        if (manualBarcodeInput.isNotBlank()) {
                            val scanQty = scannerQuantityInput.toIntOrNull() ?: 1
                            tactile.perform(TactileHapticRole.ScanSuccess)
                            viewModel.handleBarcodeScan(manualBarcodeInput, scanQty)
                            onManualBarcodeChange("")
                            isDropdownExpanded = false
                        }
                    })
                )
            }

            if (isDropdownExpanded && matchedSuggestions.isNotEmpty()) {
                DropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false },
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .heightIn(max = 280.dp)
                ) {
                    matchedSuggestions.forEach { prod ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "Code: ${prod.barcode.ifEmpty { "None" }} • Stock: ${prod.stockCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                    Text(
                                        text = "$curr${String.format(currentLocale, "%.2f", prod.price)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            },
                            onClick = {
                                val scanQty = scannerQuantityInput.toIntOrNull() ?: 1
                                tactile.perform(TactileHapticRole.ScanSuccess)
                                viewModel.addToCart(prod, scanQty)
                                viewModel.playBeep()
                                Toast.makeText(context, "Added: $scanQty x ${prod.name}", Toast.LENGTH_SHORT).show()
                                onManualBarcodeChange("")
                                isDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        IconButton(
            onClick = {
                if (manualBarcodeInput.isNotBlank()) {
                    val scanQty = scannerQuantityInput.toIntOrNull() ?: 1
                    tactile.perform(TactileHapticRole.ScanSuccess)
                    viewModel.handleBarcodeScan(manualBarcodeInput, scanQty)
                    onManualBarcodeChange("")
                } else {
                    tactile.perform(TactileHapticRole.WarningReject)
                    Toast.makeText(context, "Please scan or enter a barcode first", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
        ) {
            Icon(Icons.Default.Add, "Add barcode item")
        }
    }
}

@Composable
private fun CashierCartLineItemCard(
    product: Product,
    qty: Int,
    isChecked: Boolean,
    activeUom: UomOption,
    itemDiscount: Double,
    curr: String,
    viewModel: StorePointViewModel,
    onCheckedChange: (Boolean) -> Unit,
    onLongPress: () -> Unit,
    onDelete: () -> Unit,
    onDiscountClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tactile = rememberTactileFeedback()
    val currentLocale = LocalLocale.current.platformLocale
    val effectivePrice = (activeUom.price - itemDiscount).coerceAtLeast(0.0)
    val linePriceTotal = effectivePrice * qty
    val stepperFill = MaterialTheme.colorScheme.surfaceContainerHigh
    val stepperBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val contentTint = if (isChecked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline

    HeroCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .pointerInput(product.id) { detectTapGestures(onLongPress = { onLongPress() }) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isChecked) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(
            1.dp,
            if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Header: checkbox + title & unit metadata + subtle delete button
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HeroCheckbox(
                    checked = isChecked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag("item_check_${product.id}")
                )
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        style = ExpressiveType.bodyMedium,
                        color = contentTint,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (itemDiscount > 0.0) {
                            Text(
                                text = "$curr${String.format(currentLocale, "%.2f", activeUom.price)}",
                                style = MaterialTheme.typography.labelSmall.tabular.copy(textDecoration = TextDecoration.LineThrough),
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = "$curr${String.format(currentLocale, "%.2f", effectivePrice)} ea",
                                style = MaterialTheme.typography.labelSmall.tabular,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "$curr${String.format(currentLocale, "%.2f", activeUom.price)} ea",
                                style = MaterialTheme.typography.labelSmall.tabular,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val uomsList = viewModel.getActiveUomsForProduct(product)
                        if (uomsList.size > 1) {
                            var showUomMenu by remember { mutableStateOf(false) }
                            Box {
                                Surface(
                                    onClick = { showUomMenu = true },
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(activeUom.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                        Icon(Icons.Default.ArrowDropDown, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                }
                                DropdownMenu(expanded = showUomMenu, onDismissRequest = { showUomMenu = false }) {
                                    uomsList.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text("${option.name} ($curr${String.format(currentLocale, "%.2f", option.price)})") },
                                            onClick = {
                                                tactile.perform(TactileHapticRole.CartAdjust)
                                                viewModel.selectCartUom(product.id, option)
                                                showUomMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                IconButton(onClick = { tactile.perform(TactileHapticRole.Tap); onDelete() }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete item",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Footer: sleek visual stepper + pill discount control on left, bold line total on right
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.drawBehind {
                            val pillH = 34.dp.toPx()
                            val r = 11.dp.toPx()
                            val top = (size.height - pillH) / 2f
                            drawRoundRect(color = stepperFill, topLeft = Offset(0f, top), size = Size(size.width, pillH), cornerRadius = CornerRadius(r, r))
                            drawRoundRect(color = stepperBorder, topLeft = Offset(0f, top), size = Size(size.width, pillH), cornerRadius = CornerRadius(r, r), style = Stroke(width = 1.dp.toPx()))
                        }
                    ) {
                        IconButton(onClick = { tactile.perform(TactileHapticRole.CartAdjust); viewModel.updateCartQuantity(product, qty - 1) }) {
                            Icon(Icons.Default.Remove, "Less", modifier = Modifier.size(16.dp), tint = contentTint)
                        }
                        Text(
                            text = "$qty",
                            style = ExpressiveType.titleSmall.tabular,
                            fontWeight = FontWeight.ExtraBold,
                            color = contentTint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 24.dp).elasticValuePop(qty)
                        )
                        IconButton(onClick = { tactile.perform(TactileHapticRole.CartAdjust); viewModel.updateCartQuantity(product, qty + 1) }) {
                            Icon(Icons.Default.Add, "Add", modifier = Modifier.size(16.dp), tint = contentTint)
                        }
                    }

                    val hasDiscount = itemDiscount > 0.0
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { tactile.perform(TactileHapticRole.Tap); onDiscountClick() }
                            .testTag(if (hasDiscount) "cart_discount_chip_${product.id}" else "cart_discount_btn_${product.id}")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hasDiscount) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (hasDiscount) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Default.Percent,
                                    contentDescription = if (hasDiscount) null else "Add Discount",
                                    modifier = Modifier.size(13.dp),
                                    tint = if (hasDiscount) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (hasDiscount) "-$curr${String.format(currentLocale, "%.2f", itemDiscount)}" else "Disc",
                                    style = MaterialTheme.typography.labelSmall.tabular,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasDiscount) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = linePriceTotal,
                    transitionSpec = {
                        if (targetState >= initialState) {
                            (slideInVertically { it } + fadeIn()).togetherWith(slideOutVertically { -it } + fadeOut())
                        } else {
                            (slideInVertically { -it } + fadeIn()).togetherWith(slideOutVertically { it } + fadeOut())
                        }
                    },
                    label = "cartLineTotal",
                    modifier = Modifier.elasticValuePop(linePriceTotal)
                ) { targetLineTotal ->
                    Text(
                        text = "$curr${String.format(currentLocale, "%.2f", targetLineTotal)}",
                        fontWeight = FontWeight.Black,
                        style = ExpressiveType.titleMedium.tabular,
                        color = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}
