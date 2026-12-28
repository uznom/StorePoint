package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.BarcodeConflict
import com.munzo.storepoint.util.BarcodeConflictHelper
import java.util.Locale

enum class AuditScanActionMode {
    COUNT_STOCK,
    SCAN_TO_EDIT
}

/**
 * Shared coordinator state for Audit Mode Scan-to-Edit, Search-to-Assign Barcode,
 * Unrecognized Barcode Resolution, and Duplicate Barcode Conflict Dialogs.
 */
class AuditBarcodeEditState {
    var scanActionMode by mutableStateOf(AuditScanActionMode.COUNT_STOCK)
    var showEditModal by mutableStateOf(false)
    var editingProduct by mutableStateOf<Product?>(null)
    var initialBarcodeForNewProduct by mutableStateOf("")
    var quickScanBarcodeForProduct by mutableStateOf<Product?>(null)
    var unrecognizedScannedBarcode by mutableStateOf<String?>(null)
    var duplicateConflict by mutableStateOf<BarcodeConflict?>(null)
    var duplicateTargetProduct by mutableStateOf<Product?>(null)

    fun openEditForProduct(product: Product) {
        editingProduct = product
        initialBarcodeForNewProduct = ""
        showEditModal = true
    }

    fun openCreateWithBarcode(barcode: String) {
        editingProduct = null
        initialBarcodeForNewProduct = barcode.trim()
        unrecognizedScannedBarcode = null
        showEditModal = true
    }

    fun openQuickBarcodeScanFor(product: Product) {
        quickScanBarcodeForProduct = product
    }

    fun dismissEditModal() {
        showEditModal = false
        editingProduct = null
        initialBarcodeForNewProduct = ""
    }
}

@Composable
fun rememberAuditBarcodeEditState(): AuditBarcodeEditState =
    remember { AuditBarcodeEditState() }

@Composable
fun AuditScanModeSelectorRow(
    state: AuditBarcodeEditState,
    onLaunchScanToEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeroFilterChip(
            selected = state.scanActionMode == AuditScanActionMode.COUNT_STOCK,
            onClick = { state.scanActionMode = AuditScanActionMode.COUNT_STOCK },
            label = "Count Mode (+1)",
            modifier = Modifier.testTag("audit_mode_count_chip")
        )
        HeroFilterChip(
            selected = state.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT,
            onClick = { state.scanActionMode = AuditScanActionMode.SCAN_TO_EDIT },
            icon = Icons.Default.Edit,
            label = "Scan & Edit Mode",
            modifier = Modifier.testTag("audit_mode_scan_edit_chip")
        )
        Spacer(modifier = Modifier.weight(1f))
        HeroButton(
            onClick = onLaunchScanToEdit,
            text = "Scan to Edit",
            icon = Icons.Default.QrCodeScanner,
            color = HeroColor.Primary,
            variant = HeroButtonVariant.Flat,
            size = HeroSize.Sm,
            modifier = Modifier.testTag("audit_scan_to_edit_btn")
        )
    }
}

/**
 * Renders all modal overlays for Audit Mode:
 *  1. ProductCrudDialog (for Scan-to-Edit, Worksheet Edit, or Create New with pre-filled barcode)
 *  2. Quick Camera Barcode Assignment Scanner for a searched product (with duplicate conflict guard)
 *  3. Duplicate Barcode Conflict Dialog (shows conflicting product name + View/Edit action)
 *  4. Unrecognized Scanned Barcode Resolution Sheet (Create New Product vs. Attach to Searched Product)
 */
@Composable
fun AuditBarcodeEditOverlays(
    state: AuditBarcodeEditState,
    products: List<Product>,
    categories: List<Category>,
    viewModel: StorePointViewModel
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()

    // 1. Product Edit / Create Sheet
    if (state.showEditModal) {
        ProductCrudDialog(
            editingProduct = state.editingProduct,
            categories = categories,
            allProducts = products,
            initialBarcode = state.initialBarcodeForNewProduct,
            onSwitchEditingProduct = { switched ->
                state.editingProduct = switched
                state.initialBarcodeForNewProduct = ""
            },
            onDismiss = { state.dismissEditModal() },
            onSubmit = { name, categoryId, price, stock, barcode, expirationDate,
                         hasStick10s, priceStick10s, hasStick20s, priceStick20s, hasReam, priceReam, hasMasterCase, priceMasterCase,
                         hasCustomUom, customUomName, customUomMultiplier, customUomPrice,
                         barcode10s, barcode20s, barcodeReam, barcodeMasterCase, barcodeCustomUom, cost, baseUom, trackInventory,
                         isBnpcEligible, isVatExempt ->
                val baseProduct = state.editingProduct ?: Product(
                    name = name,
                    categoryId = categoryId,
                    price = price,
                    stockCount = stock,
                    barcode = barcode,
                    expirationDate = expirationDate,
                    cost = cost,
                    baseUom = baseUom,
                    trackInventory = trackInventory,
                    isBnpcEligible = isBnpcEligible,
                    isVatExempt = isVatExempt
                )
                val updated = baseProduct.copy(
                    name = name,
                    categoryId = categoryId,
                    price = price,
                    stockCount = stock,
                    barcode = barcode,
                    expirationDate = expirationDate,
                    hasStick10s = hasStick10s,
                    priceStick10s = priceStick10s,
                    hasStick20s = hasStick20s,
                    priceStick20s = priceStick20s,
                    hasReam = hasReam,
                    priceReam = priceReam,
                    hasMasterCase = hasMasterCase,
                    priceMasterCase = priceMasterCase,
                    hasCustomUom = hasCustomUom,
                    customUomName = customUomName,
                    customUomMultiplier = customUomMultiplier,
                    customUomPrice = customUomPrice,
                    barcode10s = barcode10s,
                    barcode20s = barcode20s,
                    barcodeReam = barcodeReam,
                    barcodeMasterCase = barcodeMasterCase,
                    barcodeCustomUom = barcodeCustomUom,
                    cost = cost,
                    baseUom = baseUom,
                    trackInventory = trackInventory,
                    isBnpcEligible = isBnpcEligible,
                    isVatExempt = isVatExempt
                )
                viewModel.saveProduct(updated)
                tactile.perform(TactileHapticRole.ConfirmSuccess)
                Toast.makeText(context, "Saved '${updated.name}' details.", Toast.LENGTH_SHORT).show()
                state.dismissEditModal()
            }
        )
    }

    // 2. Quick Camera Barcode Assignment for a Searched/Selected Product
    val targetForQuickBarcode = state.quickScanBarcodeForProduct
    if (targetForQuickBarcode != null) {
        BarcodeScannerDialog(
            products = products,
            title = "Assign Barcode: ${targetForQuickBarcode.name}",
            instruction = "Scan or enter the barcode to assign to '${targetForQuickBarcode.name}'.",
            onBarcodeScanned = { scannedCode ->
                val trimmed = scannedCode.trim()
                state.quickScanBarcodeForProduct = null
                if (trimmed.isNotEmpty()) {
                    val conflict = BarcodeConflictHelper.findConflict(
                        candidateBarcode = trimmed,
                        products = products,
                        excludingProductId = targetForQuickBarcode.id
                    )
                    if (conflict != null) {
                        tactile.perform(TactileHapticRole.WarningReject)
                        state.duplicateTargetProduct = targetForQuickBarcode
                        state.duplicateConflict = conflict
                    } else {
                        viewModel.saveProduct(targetForQuickBarcode.copy(barcode = trimmed))
                        tactile.perform(TactileHapticRole.ScanSuccess)
                        viewModel.playBeep()
                        Toast.makeText(
                            context,
                            "Assigned barcode '$trimmed' to ${targetForQuickBarcode.name}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onDismiss = { state.quickScanBarcodeForProduct = null }
        )
    }

    // 3. Duplicate Barcode Conflict Resolution Dialog
    val activeConflict = state.duplicateConflict
    if (activeConflict != null) {
        val targetProd = state.duplicateTargetProduct
        ExpressiveAlertDialog(
            onDismissRequest = {
                state.duplicateConflict = null
                state.duplicateTargetProduct = null
            },
            adaptiveSheetOnCompact = true,
            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Duplicate Barcode Error") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audit_duplicate_conflict_dialog"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = buildString {
                            if (targetProd != null) {
                                append("Cannot assign barcode '${activeConflict.candidateBarcode}' to '${targetProd.name}'. ")
                            } else {
                                append("Barcode '${activeConflict.candidateBarcode}' is already in use. ")
                            }
                            append("It is already assigned to:")
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )

                    HeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeConflict.conflictingProduct.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "${activeConflict.matchedFieldLabel}: ${activeConflict.candidateBarcode}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Price: ${String.format(Locale.US, "%.2f", activeConflict.conflictingProduct.price)} • Stock: ${activeConflict.conflictingProduct.stockCount} ${activeConflict.conflictingProduct.baseUom}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            },
            confirmButton = {
                HeroButton(
                    onClick = {
                        val conflicting = activeConflict.conflictingProduct
                        state.duplicateConflict = null
                        state.duplicateTargetProduct = null
                        state.openEditForProduct(conflicting)
                    },
                    text = "View / Edit '${activeConflict.conflictingProduct.name}'",
                    icon = Icons.Default.Edit,
                    color = HeroColor.Primary,
                    variant = HeroButtonVariant.Solid,
                    size = HeroSize.Md,
                    modifier = Modifier.testTag("audit_conflict_view_edit_btn")
                )
            },
            dismissButton = {
                HeroTextButton(
                    onClick = {
                        state.duplicateConflict = null
                        state.duplicateTargetProduct = null
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }

    // 4. Unrecognized Scanned Barcode Resolution Sheet (Create New vs. Search & Attach to Existing)
    val unknownBarcode = state.unrecognizedScannedBarcode
    if (unknownBarcode != null) {
        var attachSearchQuery by remember(unknownBarcode) { mutableStateOf("") }
        val attachCandidates = remember(attachSearchQuery, products) {
            val q = attachSearchQuery.trim()
            if (q.isBlank()) {
                val missingBarcodes = products.asSequence().filter { it.barcode.isBlank() }.take(25).toList()
                if (missingBarcodes.size >= 25) {
                    missingBarcodes
                } else {
                    (missingBarcodes + products.asSequence().filter { it.barcode.isNotBlank() }.take(25 - missingBarcodes.size).toList())
                }
            } else {
                products.asSequence().filter { p ->
                    p.name.contains(q, ignoreCase = true) ||
                        p.barcode.contains(q, ignoreCase = true)
                }.take(30).toList()
            }
        }

        ExpressiveAlertDialog(
            onDismissRequest = { state.unrecognizedScannedBarcode = null },
            adaptiveSheetOnCompact = true,
            scrollable = false,
            icon = {
                Icon(
                    Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Unrecognized Barcode Scanned") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .testTag("audit_unrecognized_barcode_sheet"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Scanned Barcode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = unknownBarcode,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            HeroButton(
                                onClick = { state.openCreateWithBarcode(unknownBarcode) },
                                text = "Create New Item",
                                icon = Icons.Default.Add,
                                color = HeroColor.Primary,
                                variant = HeroButtonVariant.Solid,
                                size = HeroSize.Sm,
                                modifier = Modifier.testTag("unrecognized_create_new_btn")
                            )
                        }
                    }

                    Text(
                        "Or search an existing catalog item below to attach this barcode and edit its details:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HeroInput(
                        value = attachSearchQuery,
                        onValueChange = { attachSearchQuery = it },
                        label = { Text("Search existing item to attach barcode") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unrecognized_attach_search_input")
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(attachCandidates, key = { it.id }) { candidate ->
                            HeroCard(
                                onClick = {
                                    val conflict = BarcodeConflictHelper.findConflict(
                                        candidateBarcode = unknownBarcode,
                                        products = products,
                                        excludingProductId = candidate.id
                                    )
                                    if (conflict != null) {
                                        state.unrecognizedScannedBarcode = null
                                        state.duplicateTargetProduct = candidate
                                        state.duplicateConflict = conflict
                                    } else {
                                        val updated = candidate.copy(barcode = unknownBarcode.trim())
                                        viewModel.saveProduct(updated)
                                        tactile.perform(TactileHapticRole.ConfirmSuccess)
                                        Toast.makeText(
                                            context,
                                            "Attached barcode '$unknownBarcode' to ${candidate.name}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        state.unrecognizedScannedBarcode = null
                                        state.openEditForProduct(updated)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("unrecognized_attach_item_${candidate.id}"),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            candidate.name,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            "Current Barcode: ${candidate.barcode.ifBlank { "None" }} • Price: ${String.format(Locale.US, "%.2f", candidate.price)} • Stock: ${candidate.stockCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.QrCodeScanner,
                                            contentDescription = "Attach Barcode",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Icon(
                                            Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                HeroTextButton(onClick = { state.unrecognizedScannedBarcode = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
