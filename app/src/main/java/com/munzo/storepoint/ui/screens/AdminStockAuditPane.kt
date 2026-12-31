package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberOffThreadFilteredList
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.glassPanel
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.BarcodeConflictHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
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
            colors = HyperOsCardDefaults.cardColors(containerColor = Color.Transparent),
            shape = HyperOsSquircleShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuditConsoleHeaderRow(
                    hasAuditedItems = auditedItems.isNotEmpty(),
                    onShareReport = shareAuditReport,
                    onSyncAll = syncAllAudited
                )

                AuditScanModeSelectorRow(
                    state = auditEditState,
                    onLaunchScanToEdit = {
                        forceEditNextScan = true
                        showScannerDialog = true
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        val matchedSuggestions = rememberOffThreadFilteredList(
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
                                    },
                                    modifier = Modifier.minTouchTarget()
                                ) {
                                    Icon(Icons.Default.QrCodeScanner, "Launch Audit Scanner", tint = HyperOsTheme.colorScheme.primary)
                                }
                            }
                        )

                        if (isDropdownExpanded && matchedSuggestions.isNotEmpty()) {
                            MiuixDropdownMenu(
                                expanded = isDropdownExpanded,
                                onDismissRequest = { isDropdownExpanded = false },
                                modifier = Modifier.fillMaxWidth(0.92f)
                            ) {
                                matchedSuggestions.forEach { prod ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                tactile.perform(TactileHapticRole.Tap)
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
                                            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = prod.name,
                                            style = HyperOsTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = HyperOsTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    isDropdownExpanded = false
                                                    manualAuditInput = ""
                                                    auditEditState.openQuickBarcodeScanFor(prod)
                                                },
                                                modifier = Modifier
                                                    .minTouchTarget()
                                                    .testTag("audit_search_scan_barcode_btn_${prod.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.QrCodeScanner,
                                                    contentDescription = "Scan Barcode for ${prod.name}",
                                                    tint = HyperOsTheme.colorScheme.primary,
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
                                                    .minTouchTarget()
                                                    .testTag("audit_search_edit_item_btn_${prod.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Edit Details for ${prod.name}",
                                                    tint = HyperOsTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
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
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audit_manual_submit_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) Icons.Default.Edit else Icons.Default.Add,
                                contentDescription = "Search & Process Item",
                                tint = HyperOsTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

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
                        valueColor = HyperOsTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    AuditSummaryCounterCard(
                        label = "In Sync",
                        value = "$perfectMatchSize",
                        popKey = perfectMatchSize,
                        valueColor = HyperOsTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    AuditSummaryCounterCard(
                        label = "Discrepancies",
                        value = "$discrepancySize",
                        popKey = discrepancySize,
                        valueColor = if (discrepancySize > 0) HyperOsTheme.colorScheme.error else HyperOsTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Text(
            text = "Audit Worksheet Progress (${auditedItems.size} items monitored)",
            style = HyperOsTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .hyperOsOverscrollVertical(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (auditedItems.isEmpty()) {
                item(key = "admin_audit_empty_placeholder", contentType = "empty_state") {
                    HeroCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, null, modifier = Modifier.size(48.dp), tint = HyperOsTheme.colorScheme.primary)
                            Text("Empty Audit Worksheet", style = HyperOsTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Scan a product's barcode to count or edit its details, or search an item above to assign a barcode.",
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant,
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
