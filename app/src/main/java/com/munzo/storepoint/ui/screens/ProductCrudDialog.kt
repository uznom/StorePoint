package com.munzo.storepoint.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroSwitch
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.MiuixDropdownMenuItem
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.util.BarcodeConflictHelper
import com.munzo.storepoint.util.ScannerAudioHelper
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ProductCrudDialog(
    editingProduct: Product?,
    categories: List<Category>,
    allProducts: List<Product> = emptyList(),
    initialBarcode: String = "",
    onSwitchEditingProduct: ((Product) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        categoryId: Int,
        price: Double,
        stock: Int,
        barcode: String,
        expirationDate: String?,
        hasStick10s: Boolean,
        priceStick10s: Double,
        hasStick20s: Boolean,
        priceStick20s: Double,
        hasReam: Boolean,
        priceReam: Double,
        hasMasterCase: Boolean,
        priceMasterCase: Double,
        hasCustomUom: Boolean,
        customUomName: String,
        customUomMultiplier: Int,
        customUomPrice: Double,
        barcode10s: String,
        barcode20s: String,
        barcodeReam: String,
        barcodeMasterCase: String,
        barcodeCustomUom: String,
        cost: Double,
        baseUom: String,
        trackInventory: Boolean,
        isBnpcEligible: Boolean,
        isVatExempt: Boolean
    ) -> Unit
) {
    val colorScheme = HyperOsTheme.colorScheme
    var activeEditingProduct by remember(editingProduct) { mutableStateOf(editingProduct) }
    val seedBarcode = remember(activeEditingProduct, initialBarcode) {
        activeEditingProduct?.barcode?.ifBlank { initialBarcode } ?: initialBarcode
    }

    var pName by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.name ?: "") }
    var pBaseUom by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.baseUom ?: "pc") }
    var pPriceStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.price?.toString() ?: "") }
    var pStockStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.stockCount?.toString() ?: "") }
    var pTrackInventory by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.trackInventory ?: true) }
    var pIsBnpcEligible by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.isBnpcEligible ?: false) }
    var pIsVatExempt by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.isVatExempt ?: false) }
    var pBarcode by remember(activeEditingProduct, seedBarcode) { mutableStateOf(seedBarcode) }
    var pExpirationDate by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.expirationDate ?: "") }
    var pCostStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.cost?.toString() ?: "") }

    var barcode10s by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.barcode10s ?: "") }
    var barcode20s by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.barcode20s ?: "") }
    var barcodeReam by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.barcodeReam ?: "") }
    var barcodeMasterCase by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.barcodeMasterCase ?: "") }
    var barcodeCustomUom by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.barcodeCustomUom ?: "") }

    var activeScanningTarget by remember { mutableStateOf<String?>(null) }

    var pCategoryId by remember(activeEditingProduct, categories) {
        mutableIntStateOf(activeEditingProduct?.categoryId ?: (categories.firstOrNull()?.id ?: 0))
    }
    var categoriesExpanded by remember { mutableStateOf(false) }

    val categoryName = categories.find { it.id == pCategoryId }?.name ?: ""
    val isPerishableByDefault = categoryName.equals("Groceries", ignoreCase = true) || categoryName.contains("Food", ignoreCase = true)
    var hasExpiration by remember(activeEditingProduct, pCategoryId) {
        mutableStateOf(isPerishableByDefault || pExpirationDate.isNotBlank())
    }

    var hasStick10s by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.hasStick10s ?: false) }
    var priceStick10sStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.priceStick10s?.toString() ?: "") }

    var hasStick20s by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.hasStick20s ?: false) }
    var priceStick20sStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.priceStick20s?.toString() ?: "") }

    var hasReam by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.hasReam ?: false) }
    var priceReamStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.priceReam?.toString() ?: "") }

    var hasMasterCase by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.hasMasterCase ?: false) }
    var priceMasterCaseStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.priceMasterCase?.toString() ?: "") }

    var hasCustomUom by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.hasCustomUom ?: false) }
    var customUomName by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.customUomName ?: "Pack") }
    var customUomMultiplierStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.customUomMultiplier?.toString() ?: "1") }
    var customUomPriceStr by remember(activeEditingProduct) { mutableStateOf(activeEditingProduct?.customUomPrice?.toString() ?: "") }

    val activeBarcodesWithLabels = remember(
        pBarcode,
        hasStick10s, barcode10s,
        hasStick20s, barcode20s,
        hasReam, barcodeReam,
        hasMasterCase, barcodeMasterCase,
        hasCustomUom, barcodeCustomUom, customUomName
    ) {
        buildList {
            add(pBarcode to "Base Barcode")
            if (hasStick10s) add(barcode10s to "10s Pack Barcode")
            if (hasStick20s) add(barcode20s to "20s Pack Barcode")
            if (hasReam) add(barcodeReam to "Ream Barcode")
            if (hasMasterCase) add(barcodeMasterCase to "Master Case Barcode")
            if (hasCustomUom) add(barcodeCustomUom to "${customUomName.ifBlank { "Custom UOM" }} Barcode")
        }
    }

    val barcodeConflict = remember(activeBarcodesWithLabels, allProducts, activeEditingProduct) {
        BarcodeConflictHelper.findFirstConflictForProductBarcodes(
            barcodesWithLabels = activeBarcodesWithLabels,
            products = allProducts,
            excludingProductId = activeEditingProduct?.id ?: 0
        )
    }

    val selfBarcodeCollision = remember(activeBarcodesWithLabels) {
        BarcodeConflictHelper.findSelfCollision(activeBarcodesWithLabels)
    }

    val hasAnyBarcodeError = barcodeConflict != null || selfBarcodeCollision != null

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        confirmButton = {
            HeroButton(
                onClick = {
                    if (hasAnyBarcodeError) return@HeroButton
                    val price = pPriceStr.toDoubleOrNull() ?: 0.0
                    val stock = pStockStr.toIntOrNull() ?: 0
                    val cost = pCostStr.toDoubleOrNull() ?: 0.0
                    if (pName.isNotBlank()) {
                        onSubmit(
                            pName.trim(),
                            pCategoryId,
                            price,
                            stock,
                            pBarcode.trim(),
                            if (hasExpiration && pExpirationDate.isNotBlank()) pExpirationDate.trim() else null,
                            hasStick10s,
                            priceStick10sStr.toDoubleOrNull() ?: 0.0,
                            hasStick20s,
                            priceStick20sStr.toDoubleOrNull() ?: 0.0,
                            hasReam,
                            priceReamStr.toDoubleOrNull() ?: 0.0,
                            hasMasterCase,
                            priceMasterCaseStr.toDoubleOrNull() ?: 0.0,
                            hasCustomUom,
                            customUomName.trim(),
                            customUomMultiplierStr.toIntOrNull() ?: 1,
                            customUomPriceStr.toDoubleOrNull() ?: 0.0,
                            barcode10s.trim(),
                            barcode20s.trim(),
                            barcodeReam.trim(),
                            barcodeMasterCase.trim(),
                            barcodeCustomUom.trim(),
                            cost,
                            pBaseUom.trim().ifBlank { "pc" },
                            pTrackInventory,
                            pIsBnpcEligible,
                            pIsVatExempt
                        )
                    }
                },
                text = "Save Item",
                modifier = Modifier.testTag("product_submit_button"),
                enabled = pName.isNotBlank() &&
                    pPriceStr.toDoubleOrNull() != null &&
                    pStockStr.toIntOrNull() != null &&
                    !hasAnyBarcodeError
            )
        },
        dismissButton = {
            HeroTextButton(onClick = onDismiss, text = "Cancel")
        },
        title = {
            Text(
                if (activeEditingProduct == null) "Create Store Product Registry" else "Modify Product Details",
                color = colorScheme.onSurface
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeroInput(
                    value = pName,
                    onValueChange = { pName = it },
                    label = { Text("Product Label/Name") },
                    modifier = Modifier.fillMaxWidth().testTag("add_pname_input"),
                    singleLine = true
                )

                // Category Miuix dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    val categoryLabel = categories.find { it.id == pCategoryId }?.name ?: "Assign Category"
                    Surface(
                        onClick = { categoriesExpanded = !categoriesExpanded },
                        shape = HyperOsSquircleShape(14.dp),
                        color = colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minTouchTarget()
                            .testTag("add_pcategory_input")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Product Category",
                                    style = HyperOsTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Text(
                                    categoryLabel,
                                    style = HyperOsTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurface
                                )
                            }
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = "Select category",
                                tint = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    MiuixDropdownMenu(
                        expanded = categoriesExpanded,
                        onDismissRequest = { categoriesExpanded = false }
                    ) {
                        categories.forEach { selection ->
                            MiuixDropdownMenuItem(
                                text = selection.name,
                                onClick = {
                                    pCategoryId = selection.id
                                    categoriesExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroInput(
                        value = pPriceStr,
                        onValueChange = { pPriceStr = it },
                        label = { Text("Selling Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("add_pprice_input"),
                        singleLine = true
                    )

                    HeroInput(
                        value = pCostStr,
                        onValueChange = { pCostStr = it },
                        label = { Text("Dealer's Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("add_pcost_input"),
                        singleLine = true
                    )
                }

                HeroInput(
                    value = pStockStr,
                    onValueChange = { pStockStr = it },
                    label = { Text("Open Inventory Stock Count") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("add_pstock_input"),
                    singleLine = true
                )

                HeroCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
                    shape = HyperOsSquircleShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Track Inventory",
                                style = HyperOsTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                "Decrement stock upon sale & alert when low",
                                style = HyperOsTheme.typography.bodySmall,
                                color = colorScheme.outline
                            )
                        }
                        HeroSwitch(
                            checked = pTrackInventory,
                            onCheckedChange = { pTrackInventory = it },
                            modifier = Modifier.testTag("add_ptrack_inventory_switch")
                        )
                    }
                }

                HeroCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
                    shape = HyperOsSquircleShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    stringResource(R.string.product_bnpc_eligible_title),
                                    style = HyperOsTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    stringResource(R.string.product_bnpc_eligible_subtitle),
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = colorScheme.outline
                                )
                            }
                            HeroSwitch(
                                checked = pIsBnpcEligible,
                                onCheckedChange = { pIsBnpcEligible = it },
                                modifier = Modifier.testTag("add_pbnpc_switch")
                            )
                        }
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    stringResource(R.string.product_vat_exempt_title),
                                    style = HyperOsTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    stringResource(R.string.product_vat_exempt_subtitle),
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = colorScheme.outline
                                )
                            }
                            HeroSwitch(
                                checked = pIsVatExempt,
                                onCheckedChange = { pIsVatExempt = it },
                                modifier = Modifier.testTag("add_pvat_exempt_switch")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Base Unit of Measure (UOM):", style = HyperOsTheme.typography.labelMedium, color = colorScheme.onSurface)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperOsOverscrollHorizontal()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("pc", "kg", "liters", "pack", "bottle", "can", "box").forEach { uom ->
                            HeroFilterChip(
                                selected = pBaseUom.equals(uom, ignoreCase = true),
                                onClick = { pBaseUom = uom },
                                label = uom
                            )
                        }
                    }
                    HeroInput(
                        value = pBaseUom,
                        onValueChange = { pBaseUom = it },
                        label = { Text("Base UOM (pc, kg, liters, pack, etc.)") },
                        modifier = Modifier.fillMaxWidth().testTag("add_base_uom_input"),
                        singleLine = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroInput(
                        value = pBarcode,
                        onValueChange = { pBarcode = it },
                        label = { Text("SKU / Barcode Lookup") },
                        isError = hasAnyBarcodeError,
                        modifier = Modifier.weight(1f).testTag("add_pbarcode_input"),
                        singleLine = true,
                        placeholder = { Text("e.g. 123456") },
                        trailingIcon = {
                            if (pBarcode.isNotEmpty()) {
                                IconButton(
                                    onClick = { pBarcode = "" },
                                    modifier = Modifier.minTouchTarget()
                                ) {
                                    Icon(Icons.Default.Clear, "Clear")
                                }
                            }
                        }
                    )

                    Surface(
                        onClick = { activeScanningTarget = "base" },
                        shape = CircleShape,
                        color = colorScheme.primary,
                        modifier = Modifier
                            .minTouchTarget()
                            .testTag("add_pbarcode_scan_button")
                    ) {
                        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan with Camera", tint = colorScheme.onPrimary)
                        }
                    }
                }

                AnimatedVisibility(visible = barcodeConflict != null || selfBarcodeCollision != null) {
                    val conflict = barcodeConflict
                    HeroCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("duplicate_barcode_conflict_card"),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = colorScheme.errorContainer
                        ),
                        shape = HyperOsSquircleShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (conflict != null) "Duplicate Barcode Detected" else "Duplicate Pack Barcode",
                                style = HyperOsTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onErrorContainer
                            )
                            Text(
                                text = if (conflict != null) {
                                    "Barcode '${conflict.candidateBarcode}' is already assigned to '${conflict.conflictingProduct.name}' (${conflict.matchedFieldLabel}, Price: ${String.format(Locale.US, "%.2f", conflict.conflictingProduct.price)}, Stock: ${conflict.conflictingProduct.stockCount})."
                                } else {
                                    selfBarcodeCollision.orEmpty()
                                },
                                style = HyperOsTheme.typography.bodySmall,
                                color = colorScheme.onErrorContainer
                            )
                            if (conflict != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    HeroButton(
                                        onClick = {
                                            activeEditingProduct = conflict.conflictingProduct
                                            onSwitchEditingProduct?.invoke(conflict.conflictingProduct)
                                        },
                                        text = "View / Edit '${conflict.conflictingProduct.name}'",
                                        color = HeroColor.Danger,
                                        variant = HeroButtonVariant.Solid,
                                        size = HeroSize.Sm,
                                        modifier = Modifier.testTag("edit_conflicting_product_btn")
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeScanningTarget != null) {
                    val currentTarget = activeScanningTarget
                    BarcodeScannerDialog(
                        title = "Scan Product Barcode",
                        instruction = "Scan the UPC/EAN/QR barcode package labels to retrieve its numeric serial instantly.",
                        onBarcodeScanned = { code ->
                            when (currentTarget) {
                                "base" -> pBarcode = code
                                "10s" -> barcode10s = code
                                "20s" -> barcode20s = code
                                "ream" -> barcodeReam = code
                                "master" -> barcodeMasterCase = code
                                "custom" -> barcodeCustomUom = code
                            }
                            activeScanningTarget = null
                            ScannerAudioHelper.playScanBeep("ProductCrudDialog")
                        },
                        onDismiss = { activeScanningTarget = null }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clickable { hasExpiration = !hasExpiration }
                ) {
                    HeroCheckbox(
                        checked = hasExpiration,
                        onCheckedChange = { hasExpiration = it }
                    )
                    Text("This product has an expiration date", style = HyperOsTheme.typography.bodyMedium, color = colorScheme.onSurface)
                }

                if (hasExpiration) {
                    HeroInput(
                        value = pExpirationDate,
                        onValueChange = { pExpirationDate = it },
                        label = { Text("Expiration Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth().testTag("add_pexpiration_input"),
                        singleLine = true,
                        placeholder = { Text("e.g. 2026-12-31") },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val future = Calendar.getInstance()
                                    future.add(Calendar.DAY_OF_YEAR, 90)
                                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                    pExpirationDate = sdf.format(future.time)
                                },
                                modifier = Modifier.minTouchTarget()
                            ) {
                                Icon(Icons.Default.Event, "Set 90 days from now")
                            }
                        }
                    )
                }

                val isCigaretteOrCigar = categoryName.contains("Cigarette", ignoreCase = true) || categoryName.contains("Cigar", ignoreCase = true)
                ProductCrudUomSection(
                    isCigaretteOrCigar = isCigaretteOrCigar,
                    hasStick10s = hasStick10s,
                    onHasStick10sChange = { hasStick10s = it },
                    priceStick10sStr = priceStick10sStr,
                    onPriceStick10sChange = { priceStick10sStr = it },
                    barcode10s = barcode10s,
                    onBarcode10sChange = { barcode10s = it },
                    hasStick20s = hasStick20s,
                    onHasStick20sChange = { hasStick20s = it },
                    priceStick20sStr = priceStick20sStr,
                    onPriceStick20sChange = { priceStick20sStr = it },
                    barcode20s = barcode20s,
                    onBarcode20sChange = { barcode20s = it },
                    hasReam = hasReam,
                    onHasReamChange = { hasReam = it },
                    priceReamStr = priceReamStr,
                    onPriceReamChange = { priceReamStr = it },
                    barcodeReam = barcodeReam,
                    onBarcodeReamChange = { barcodeReam = it },
                    hasMasterCase = hasMasterCase,
                    onHasMasterCaseChange = { hasMasterCase = it },
                    priceMasterCaseStr = priceMasterCaseStr,
                    onPriceMasterCaseChange = { priceMasterCaseStr = it },
                    barcodeMasterCase = barcodeMasterCase,
                    onBarcodeMasterCaseChange = { barcodeMasterCase = it },
                    hasCustomUom = hasCustomUom,
                    onHasCustomUomChange = { hasCustomUom = it },
                    customUomName = customUomName,
                    onCustomUomNameChange = { customUomName = it },
                    customUomMultiplierStr = customUomMultiplierStr,
                    onCustomUomMultiplierChange = { customUomMultiplierStr = it },
                    customUomPriceStr = customUomPriceStr,
                    onCustomUomPriceChange = { customUomPriceStr = it },
                    barcodeCustomUom = barcodeCustomUom,
                    onBarcodeCustomUomChange = { barcodeCustomUom = it },
                    onRequestBarcodeScan = { target -> activeScanningTarget = target }
                )
            }
        }
    )
}
