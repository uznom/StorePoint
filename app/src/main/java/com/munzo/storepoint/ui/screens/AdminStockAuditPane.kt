package com.munzo.storepoint.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveButton
import com.munzo.storepoint.ui.components.ExpressiveButtonSize
import com.munzo.storepoint.ui.components.ExpressiveButtonVariant
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilledTonalButton
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.elasticValuePop
import com.munzo.storepoint.ui.theme.glassPanel
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.BarcodeConflictHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AdminStockAuditPane(
    products: List<Product>,
    auditedItems: SnapshotStateMap<Int, Int>,
    viewModel: StorePointViewModel,
    categories: List<Category>? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val liveCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val effectiveCategories = categories ?: liveCategories
    val auditEditState = rememberAuditBarcodeEditState()
    val catalogSnapshot by viewModel.catalogIndexSnapshot.collectAsStateWithLifecycle()
    val sharedProductById by viewModel.productById.collectAsStateWithLifecycle()
    val barcodeIndex by viewModel.productBarcodeIndex.collectAsStateWithLifecycle()

    var showScannerDialog by remember { mutableStateOf(false) }
    var forceEditNextScan by remember { mutableStateOf(false) }
    var manualAuditInput by remember { mutableStateOf("") }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    val handleScannedBarcode: (String, Boolean) -> Unit = { rawCode, openEditOnMatch ->
        val trimmed = rawCode.trim()
        if (trimmed.isNotEmpty()) {
            val matched = barcodeIndex[trimmed.lowercase(Locale.ROOT)]
                ?: BarcodeConflictHelper.findProductByAnyBarcode(trimmed, products)
            if (matched != null) {
                tactile.perform(TactileHapticRole.ScanSuccess)
                viewModel.playBeep()
                if (openEditOnMatch || auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) {
                    // Open edit sheet immediately without changing physical audit count
                    auditEditState.openEditForProduct(matched)
                } else {
                    val currentQty = auditedItems[matched.id] ?: 0
                    auditedItems[matched.id] = currentQty + 1
                    Toast.makeText(context, "Matched: ${matched.name}. Prepped in Worksheet.", Toast.LENGTH_SHORT).show()
                }
            } else {
                tactile.perform(TactileHapticRole.WarningReject)
                auditEditState.unrecognizedScannedBarcode = trimmed
            }
        }
    }

    // Listen to USB / Bluetooth HID barcode scans while in Admin Stock Audit Mode
    LaunchedEffect(products, auditEditState.scanActionMode, auditEditState.showEditModal, auditEditState.quickScanBarcodeForProduct) {
        viewModel.hidBarcodeScans.collect { code ->
            val quickTarget = auditEditState.quickScanBarcodeForProduct
            if (quickTarget != null) {
                val trimmed = code.trim()
                auditEditState.quickScanBarcodeForProduct = null
                val conflict = BarcodeConflictHelper.findConflict(trimmed, products, quickTarget.id)
                if (conflict != null) {
                    tactile.perform(TactileHapticRole.WarningReject)
                    auditEditState.duplicateTargetProduct = quickTarget
                    auditEditState.duplicateConflict = conflict
                } else if (trimmed.isNotEmpty()) {
                    viewModel.saveProduct(quickTarget.copy(barcode = trimmed))
                    tactile.perform(TactileHapticRole.ScanSuccess)
                    viewModel.playBeep()
                }
            } else if (!auditEditState.showEditModal) {
                handleScannedBarcode(code, false)
            }
        }
    }

    val productById = remember(sharedProductById, products) {
        if (sharedProductById.size == products.size && sharedProductById.isNotEmpty()) {
            sharedProductById
        } else {
            products.associateBy { it.id }
        }
    }
    val shareAuditReport = {
        shareStocktakeAuditReport(context, productById, auditedItems)
    }
    val syncAllAudited = {
        val pendingAdjustments = buildMap {
            auditedItems.forEach { (id, checkedCount) ->
                val p = productById[id]
                if (p != null && p.stockCount != checkedCount) {
                    put(id, checkedCount)
                }
            }
        }
        if (pendingAdjustments.isNotEmpty()) {
            tactile.perform(TactileHapticRole.ConfirmSuccess)
            viewModel.batchSyncStockAudit(pendingAdjustments) { syncedCount ->
                Toast.makeText(context, "Bulk corrected $syncedCount discrepancy records in database!", Toast.LENGTH_LONG).show()
            }
        } else {
            tactile.perform(TactileHapticRole.Tap)
            Toast.makeText(context, "All audited items are already synchronized!", Toast.LENGTH_SHORT).show()
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroCard(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(cornerRadius = 24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isCompactConsole = maxWidth < 540.dp
                    if (isCompactConsole) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Inventory, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Local Audit Console", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            if (auditedItems.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeroFilledTonalButton(
                                        onClick = shareAuditReport,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("audit_share_report_btn"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.Share, null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Share Report", style = MaterialTheme.typography.labelSmall)
                                    }

                                    HeroButton(
                                        onClick = syncAllAudited,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("audit_sync_all_btn"),
                                        text = "Correct All",
                                        icon = Icons.Default.Sync,
                                        color = HeroColor.Success,
                                        variant = HeroButtonVariant.Solid,
                                        size = HeroSize.Sm
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Inventory, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Local Audit Console", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            if (auditedItems.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HeroFilledTonalButton(
                                        onClick = shareAuditReport,
                                        modifier = Modifier.testTag("audit_share_report_btn"),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.Share, null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Share Report", style = MaterialTheme.typography.labelSmall)
                                    }

                                    ExpressiveButton(
                                        onClick = syncAllAudited,
                                        modifier = Modifier.testTag("audit_sync_all_btn"),
                                        label = "Sync All",
                                        icon = Icons.Default.Sync,
                                        variant = ExpressiveButtonVariant.FILLED,
                                        size = ExpressiveButtonSize.XS
                                    )
                                }
                            }
                        }
                    }
                }

                // Scan Mode Selector (Count Mode vs Scan & Edit Mode + direct Scan to Edit button)
                AuditScanModeSelectorRow(
                    state = auditEditState,
                    onLaunchScanToEdit = {
                        forceEditNextScan = true
                        showScannerDialog = true
                    }
                )

                // Scanner & Manual Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        val matchedSuggestions = com.munzo.storepoint.ui.components.rememberOffThreadFilteredList(
                            source = catalogSnapshot.items,
                            query = manualAuditInput,
                            products.size
                        ) { indexedItems, q ->
                            if (q.isBlank()) {
                                emptyList()
                            } else if (indexedItems.isNotEmpty()) {
                                com.munzo.storepoint.domain.CatalogIndexingEngine.searchTopAutocompleteProducts(
                                    items = indexedItems,
                                    rawQuery = q,
                                    limit = 20
                                )
                            } else {
                                val trimmedQ = q.trim()
                                products.asSequence()
                                    .filter { p ->
                                        p.name.contains(trimmedQ, ignoreCase = true) ||
                                            p.barcode.contains(trimmedQ, ignoreCase = true)
                                    }
                                    .take(20)
                                    .toList()
                            }
                        }

                        HeroInput(
                            value = manualAuditInput,
                            onValueChange = {
                                manualAuditInput = it
                                isDropdownExpanded = true
                            },
                            label = { Text("Search Item / Barcode") },
                            placeholder = { Text("Enter SKU, barcode, or item name") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audit_barcode_field"),
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        forceEditNextScan = false
                                        showScannerDialog = true
                                    }
                                ) {
                                    Icon(Icons.Default.QrCodeScanner, "Launch Audit Scanner", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        )

                        if (isDropdownExpanded && matchedSuggestions.isNotEmpty()) {
                            DropdownMenu(
                                expanded = isDropdownExpanded,
                                onDismissRequest = { isDropdownExpanded = false },
                                modifier = Modifier.fillMaxWidth(0.92f)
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
                                                    Text(prod.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        "Barcode: ${prod.barcode.ifEmpty { "None" }} • Stock: ${prod.stockCount}",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    IconButton(
                                                        onClick = {
                                                            isDropdownExpanded = false
                                                            manualAuditInput = ""
                                                            auditEditState.openQuickBarcodeScanFor(prod)
                                                        },
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .testTag("audit_search_scan_barcode_btn_${prod.id}")
                                                    ) {
                                                        Icon(
                                                            Icons.Default.QrCodeScanner,
                                                            contentDescription = "Scan Barcode for ${prod.name}",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            isDropdownExpanded = false
                                                            manualAuditInput = ""
                                                            auditEditState.openEditForProduct(prod)
                                                        },
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .testTag("audit_search_edit_item_btn_${prod.id}")
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Edit,
                                                            contentDescription = "Edit Details for ${prod.name}",
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onClick = {
                                            if (auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) {
                                                manualAuditInput = ""
                                                isDropdownExpanded = false
                                                auditEditState.openEditForProduct(prod)
                                            } else {
                                                val current = auditedItems[prod.id] ?: 0
                                                auditedItems[prod.id] = current + 1
                                                tactile.perform(TactileHapticRole.ScanSuccess)
                                                viewModel.playBeep()
                                                manualAuditInput = ""
                                                isDropdownExpanded = false
                                                Toast.makeText(context, "${prod.name} registered (+1)", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (manualAuditInput.isNotBlank()) {
                                val trimmedQuery = manualAuditInput.trim()
                                val match = barcodeIndex[trimmedQuery.lowercase(Locale.ROOT)]
                                    ?: BarcodeConflictHelper.findProductByAnyBarcode(trimmedQuery, products)
                                    ?: products.find { it.name.contains(trimmedQuery, ignoreCase = true) }
                                if (match != null) {
                                    manualAuditInput = ""
                                    isDropdownExpanded = false
                                    if (auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) {
                                        auditEditState.openEditForProduct(match)
                                    } else {
                                        val current = auditedItems[match.id] ?: 0
                                        auditedItems[match.id] = current + 1
                                        tactile.perform(TactileHapticRole.ScanSuccess)
                                        viewModel.playBeep()
                                        Toast.makeText(context, "Added ${match.name} to audit sheet (+1)", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    tactile.perform(TactileHapticRole.WarningReject)
                                    if (trimmedQuery.all { it.isDigit() || it == '-' } && trimmedQuery.length >= 4) {
                                        manualAuditInput = ""
                                        isDropdownExpanded = false
                                        auditEditState.unrecognizedScannedBarcode = trimmedQuery
                                    } else {
                                        Toast.makeText(context, "No matching product SKU or name found.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                            .testTag("audit_manual_submit_btn"),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Icon(
                            if (auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) Icons.Default.Edit else Icons.Default.Add,
                            "Search & Process Item"
                        )
                    }
                }

                // Summary Compact Counter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val totalCheckedSize = auditedItems.size
                    val perfectMatchSize = auditedItems.count { (id, checkedQty) ->
                        productById[id]?.stockCount == checkedQty
                    }
                    val discrepancySize = totalCheckedSize - perfectMatchSize

                    AuditSummaryCounterCard(
                        label = "Audited Items",
                        value = "$totalCheckedSize / ${products.size}",
                        popKey = totalCheckedSize,
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    AuditSummaryCounterCard(
                        label = "In Sync",
                        value = "$perfectMatchSize",
                        popKey = perfectMatchSize,
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    AuditSummaryCounterCard(
                        label = "Discrepancies",
                        value = "$discrepancySize",
                        popKey = discrepancySize,
                        valueColor = if (discrepancySize > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Text(
            text = "Audit Worksheet Progress (${auditedItems.size} items monitored)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (auditedItems.isEmpty()) {
                item(key = "admin_audit_empty_placeholder", contentType = "empty_state") {
                    HeroCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Empty Audit Worksheet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Scan a product's barcode to count or edit its details, or search an item above to assign a barcode.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = auditedItems.keys.toList(),
                    key = { it },
                    contentType = { "admin_audit_worksheet_row" }
                ) { productId ->
                    val item = productById[productId]
                    val physicalQty = auditedItems[productId] ?: 0
                    if (item != null) {
                        AuditWorksheetRow(
                            item = item,
                            physicalQty = physicalQty,
                            onDecrement = {
                                if (physicalQty > 0) {
                                    tactile.perform(TactileHapticRole.CartAdjust)
                                    auditedItems[productId] = physicalQty - 1
                                }
                            },
                            onIncrement = {
                                tactile.perform(TactileHapticRole.CartAdjust)
                                auditedItems[productId] = physicalQty + 1
                            },
                            onEditDetails = {
                                auditEditState.openEditForProduct(item)
                            },
                            onQuickScanBarcode = {
                                auditEditState.openQuickBarcodeScanFor(item)
                            },
                            onCorrect = {
                                tactile.perform(TactileHapticRole.ConfirmSuccess)
                                viewModel.saveProduct(item.copy(stockCount = physicalQty))
                                Toast.makeText(context, "${item.name} stocks corrected in DB!", Toast.LENGTH_SHORT).show()
                            },
                            onRemove = {
                                tactile.perform(TactileHapticRole.Tap)
                                auditedItems.remove(productId)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showScannerDialog) {
        val editOnScan = forceEditNextScan || auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT
        BarcodeScannerDialog(
            products = products,
            title = if (editOnScan) "Scan Item to Edit Details" else "Inventory Audit Scanner",
            instruction = if (editOnScan) {
                "Scan an item's barcode to immediately edit its details without changing its physical audit count."
            } else {
                "Scan product barcodes to check if physical stacks match digital store stock counts."
            },
            onBarcodeScanned = { barcode ->
                showScannerDialog = false
                val shouldEdit = forceEditNextScan
                forceEditNextScan = false
                handleScannedBarcode(barcode, shouldEdit)
            },
            onDismiss = {
                showScannerDialog = false
                forceEditNextScan = false
            }
        )
    }

    AuditBarcodeEditOverlays(
        state = auditEditState,
        products = products,
        categories = effectiveCategories,
        viewModel = viewModel
    )
}

@Composable
private fun AuditSummaryCounterCard(
    label: String,
    value: String,
    popKey: Int,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    HeroCard(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                modifier = Modifier.elasticValuePop(popKey)
            )
        }
    }
}

@Composable
private fun AuditWorksheetRow(
    item: Product,
    physicalQty: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onEditDetails: () -> Unit,
    onQuickScanBarcode: () -> Unit,
    onCorrect: () -> Unit,
    onRemove: () -> Unit
) {
    val systemQty = item.stockCount
    val variance = physicalQty - systemQty
    val isMatch = variance == 0

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(cornerRadius = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isMatch) Color.Transparent else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "System Stock: $systemQty • Barcode: ${item.barcode.ifBlank { "None" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )

                val badgeBg = when {
                    isMatch -> MaterialTheme.colorScheme.primaryContainer
                    variance > 0 -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.errorContainer
                }
                val badgeFg = when {
                    isMatch -> MaterialTheme.colorScheme.onPrimaryContainer
                    variance > 0 -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onErrorContainer
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isMatch -> Icons.Default.CheckCircle
                                    variance > 0 -> Icons.Default.ArrowUpward
                                    else -> Icons.Default.Warning
                                },
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = badgeFg
                            )
                            Text(
                                text = when {
                                    isMatch -> "DB Match"
                                    variance > 0 -> "Surplus (+$variance)"
                                    else -> "Shortage ($variance)"
                                },
                                color = badgeFg,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onQuickScanBarcode,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("audit_row_scan_barcode_btn_${item.id}")
                    ) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = "Scan Barcode for ${item.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = onEditDetails,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("audit_row_edit_btn_${item.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Details for ${item.name}",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp))
                ) {
                    Icon(Icons.Default.Remove, "Decrease audited quantity", modifier = Modifier.size(16.dp))
                }

                Text(
                    text = "$physicalQty",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .widthIn(min = 28.dp)
                        .elasticValuePop(physicalQty),
                    textAlign = TextAlign.Center
                )

                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp))
                ) {
                    Icon(Icons.Default.Add, "Increase audited quantity", modifier = Modifier.size(16.dp))
                }
            }

            if (!isMatch) {
                ExpressiveButton(
                    onClick = onCorrect,
                    modifier = Modifier.testTag("correct_stock_btn_${item.id}"),
                    label = "Correct",
                    icon = Icons.Default.Sync,
                    variant = ExpressiveButtonVariant.TONAL,
                    size = ExpressiveButtonSize.XS,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            } else {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, "Remove from monitor list", tint = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

private fun shareStocktakeAuditReport(
    context: Context,
    productById: Map<Int, Product>,
    auditedItems: Map<Int, Int>
) {
    val report = StringBuilder()
    report.append("--- STOREPOINT STOCKTAKE AUDIT ---\n")
    report.append("Date Conducted: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}\n\n")

    var totalChecked = 0
    var discrepancies = 0
    auditedItems.forEach { (id, checkedCount) ->
        val p = productById[id]
        if (p != null) {
            totalChecked++
            val variance = checkedCount - p.stockCount
            if (variance != 0) {
                discrepancies++
                report.append("• ${p.name}\n")
                report.append("  System: ${p.stockCount} | Scanned: $checkedCount\n")
                report.append("  Variance: ${if (variance > 0) "+$variance" else "$variance"}\n\n")
            }
        }
    }

    report.append("Summary metrics:\n")
    report.append("- Items Checked: $totalChecked\n")
    report.append("- Discrepancy Alerts: $discrepancies\n")
    report.append("-----------------------------\n")

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Inventory Audit Log")
        putExtra(Intent.EXTRA_TEXT, report.toString())
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Inventory Audit Report"))
}
