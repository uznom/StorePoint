package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.munzo.storepoint.ui.components.ExpressiveWidthClass
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberExpressiveWidthClass
import com.munzo.storepoint.ui.components.rememberOffThreadFilteredList
import com.munzo.storepoint.ui.layout.ScanSearchField
import com.munzo.storepoint.ui.theme.ExpressiveMetricCard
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

/**
 * Tab 2: Interactive Stocktake Audit Console (Inventory & Audit Portal)
 */
@Composable
fun InventoryStocktakeAuditTab(
    products: List<Product>,
    categories: List<Category>,
    curr: String,
    viewModel: StorePointViewModel,
    onReceiveProduct: (Product) -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val auditedItems = remember { mutableStateMapOf<Int, Int>() }
    val auditEditState = rememberAuditBarcodeEditState()
    val catalogSnapshot by viewModel.catalogIndexSnapshot.collectAsStateWithLifecycle()
    val sharedProductById by viewModel.productById.collectAsStateWithLifecycle()
    val barcodeIndex by viewModel.productBarcodeIndex.collectAsStateWithLifecycle()

    var auditQuery by remember { mutableStateOf("") }
    var isDropdownExpanded by remember { mutableStateOf(false) }
    var showAuditScanner by remember { mutableStateOf(false) }
    var forceEditNextScan by remember { mutableStateOf(false) }

    val handleScannedBarcode: (String, Boolean) -> Unit = { scanned, openEditOnMatch ->
        val trimmed = scanned.trim()
        if (trimmed.isNotEmpty()) {
            val match = barcodeIndex[trimmed.lowercase(Locale.ROOT)]
                ?: BarcodeConflictHelper.findProductByAnyBarcode(trimmed, products)
            if (match != null) {
                tactile.perform(TactileHapticRole.ScanSuccess)
                viewModel.playBeep()
                if (openEditOnMatch || auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) {
                    auditEditState.openEditForProduct(match)
                } else {
                    val cur = auditedItems[match.id] ?: 0
                    auditedItems[match.id] = cur + 1
                    Toast.makeText(context, "${match.name}: Scanned count ${cur + 1}", Toast.LENGTH_SHORT).show()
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

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Audit Metrics Summary Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val totalAudited = auditedItems.size
            val matches = auditedItems.count { (id, count) -> productById[id]?.stockCount == count }
            val discrepancies = totalAudited - matches

            ExpressiveMetricCard(
                title = "Audited",
                value = "$totalAudited",
                subtitle = "of ${products.size} items",
                icon = Icons.Default.Checklist,
                accentColor = HyperOsTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )

            ExpressiveMetricCard(
                title = "In Sync",
                value = "$matches",
                subtitle = "DB matched",
                icon = Icons.Default.CheckCircle,
                accentColor = HyperOsTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )

            ExpressiveMetricCard(
                title = "Discrepancies",
                value = "$discrepancies",
                subtitle = if (discrepancies > 0) "Needs sync" else "All balanced",
                icon = Icons.Default.Warning,
                accentColor = if (discrepancies > 0) HyperOsTheme.colorScheme.error else HyperOsTheme.colorScheme.outline,
                modifier = Modifier.weight(1f)
            )
        }

        // Scan Mode Selector
        AuditScanModeSelectorRow(
            state = auditEditState,
            onLaunchScanToEdit = {
                forceEditNextScan = true
                showAuditScanner = true
            }
        )

        // Action Toolbar with live search suggestions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val searchCopy = ScanSearchField.copyFor(maxWidth, hasSiblingField = true)
                val matchedSuggestions = rememberOffThreadFilteredList(
                    source = catalogSnapshot.items,
                    query = auditQuery,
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

                Box(modifier = Modifier.fillMaxWidth()) {
                    HeroInput(
                        value = auditQuery,
                        onValueChange = {
                            auditQuery = it
                            isDropdownExpanded = true
                        },
                        label = { Text(searchCopy.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text(searchCopy.placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audit_input_field"),
                        singleLine = true,
                        shape = HyperOsSquircleShape(16.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    forceEditNextScan = false
                                    showAuditScanner = true
                                },
                                modifier = Modifier.minTouchTarget()
                            ) {
                                Icon(
                                    Icons.Default.QrCodeScanner,
                                    contentDescription = "Camera Scanner",
                                    tint = HyperOsTheme.colorScheme.primary
                                )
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
                                        .minTouchTarget()
                                        .clickable {
                                            isDropdownExpanded = false
                                            auditQuery = ""
                                            if (auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) {
                                                auditEditState.openEditForProduct(prod)
                                            } else {
                                                val cur = auditedItems[prod.id] ?: 0
                                                auditedItems[prod.id] = cur + 1
                                                viewModel.playBeep()
                                                Toast.makeText(context, "Audited: ${prod.name} (+1)", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            prod.name,
                                            fontWeight = FontWeight.Bold,
                                            style = HyperOsTheme.typography.bodyMedium,
                                            color = HyperOsTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "Barcode: ${prod.barcode.ifEmpty { "None" }} • Stock: ${prod.stockCount}",
                                            style = HyperOsTheme.typography.labelSmall,
                                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = {
                                                isDropdownExpanded = false
                                                auditQuery = ""
                                                auditEditState.openQuickBarcodeScanFor(prod)
                                            },
                                            modifier = Modifier
                                                .minTouchTarget()
                                                .testTag("portal_audit_search_scan_barcode_btn_${prod.id}")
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
                                                auditQuery = ""
                                                auditEditState.openEditForProduct(prod)
                                            },
                                            modifier = Modifier
                                                .minTouchTarget()
                                                .testTag("portal_audit_search_edit_item_btn_${prod.id}")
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
            }

            HeroButton(
                onClick = {
                    if (auditQuery.isNotBlank()) {
                        val trimmed = auditQuery.trim()
                        val match = barcodeIndex[trimmed.lowercase(Locale.ROOT)]
                            ?: BarcodeConflictHelper.findProductByAnyBarcode(trimmed, products)
                            ?: products.find { it.name.contains(trimmed, ignoreCase = true) }
                        if (match != null) {
                            auditQuery = ""
                            isDropdownExpanded = false
                            if (auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) {
                                auditEditState.openEditForProduct(match)
                            } else {
                                val cur = auditedItems[match.id] ?: 0
                                auditedItems[match.id] = cur + 1
                                viewModel.playBeep()
                                Toast.makeText(context, "Audited: ${match.name} (+1)", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            if (trimmed.all { it.isDigit() || it == '-' } && trimmed.length >= 4) {
                                auditQuery = ""
                                isDropdownExpanded = false
                                auditEditState.unrecognizedScannedBarcode = trimmed
                            } else {
                                Toast.makeText(context, "Item not found in catalog.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .height(56.dp)
                    .testTag("audit_add_btn"),
                text = if (auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) "Edit" else "Count",
                icon = if (auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT) Icons.Default.Edit else Icons.Default.Add,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Md
            )
        }

        // Scanner Dialog
        if (showAuditScanner) {
            val editOnScan = forceEditNextScan || auditEditState.scanActionMode == AuditScanActionMode.SCAN_TO_EDIT
            BarcodeScannerDialog(
                products = products,
                title = if (editOnScan) "Scan Item to Edit Details" else "Stocktake Camera Scanner",
                instruction = if (editOnScan) {
                    "Scan an item's barcode to open its details immediately without changing its physical audit count."
                } else {
                    "Scan barcodes continuously to increment audited counts."
                },
                onBarcodeScanned = { scanned ->
                    showAuditScanner = false
                    val shouldEdit = forceEditNextScan
                    forceEditNextScan = false
                    handleScannedBarcode(scanned, shouldEdit)
                },
                onDismiss = {
                    showAuditScanner = false
                    forceEditNextScan = false
                }
            )
        }

        // Audit Worksheet Header & Bulk Actions
        val worksheetCompact = rememberExpressiveWidthClass() == ExpressiveWidthClass.COMPACT
        if (auditedItems.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Audit Worksheet (${auditedItems.size} items monitored)",
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (worksheetCompact) Arrangement.spacedBy(8.dp)
                    else Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroButton(
                        onClick = {
                            val pendingAdjustments = buildMap {
                                auditedItems.forEach { (id, physicalCount) ->
                                    val p = productById[id]
                                    if (p != null && p.stockCount != physicalCount) {
                                        put(id, physicalCount)
                                    }
                                }
                            }
                            if (pendingAdjustments.isNotEmpty()) {
                                viewModel.batchSyncStockAudit(pendingAdjustments) { synced ->
                                    Toast.makeText(context, "Corrected $synced product counts in database!", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                Toast.makeText(context, "All audited items match system counts.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("audit_sync_btn"),
                        text = "Sync All",
                        icon = Icons.Default.Sync,
                        color = HeroColor.Success,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Md
                    )

                    HeroButton(
                        onClick = { auditedItems.clear() },
                        modifier = Modifier.testTag("audit_clear_btn"),
                        text = "Clear",
                        icon = Icons.Default.Clear,
                        color = HeroColor.Danger,
                        variant = HeroButtonVariant.Bordered,
                        size = HeroSize.Md
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Audit Worksheet (0 items monitored)",
                    style = HyperOsTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )
            }
        }

        // Worksheet List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .hyperOsOverscrollVertical(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (auditedItems.isEmpty()) {
                item(key = "empty_worksheet_placeholder", contentType = "empty_state") {
                    HeroCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = HyperOsSquircleShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = HyperOsTheme.colorScheme.primary
                            )
                            Text(
                                "Worksheet Empty",
                                fontWeight = FontWeight.Bold,
                                style = HyperOsTheme.typography.titleSmall,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Scan or search items above to count physical inventory, edit product details, or assign barcodes.",
                                style = HyperOsTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = HyperOsTheme.colorScheme.outline
                            )
                        }
                    }
                }
            } else {
                items(
                    items = auditedItems.keys.toList(),
                    key = { it },
                    contentType = { "audit_worksheet_row" }
                ) { productId ->
                    val item = productById[productId]
                    val physicalCount = auditedItems[productId] ?: 0
                    if (item != null) {
                        val systemCount = item.stockCount
                        val variance = physicalCount - systemCount
                        val isMatch = variance == 0

                        HeroCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanel(cornerRadius = 16.dp),
                            colors = HyperOsCardDefaults.cardColors(
                                containerColor = if (isMatch) Color.Transparent else HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                            ),
                            shape = HyperOsSquircleShape(16.dp)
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
                                        item.name,
                                        fontWeight = FontWeight.Bold,
                                        style = HyperOsTheme.typography.bodyMedium,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "System Stock: $systemCount • Barcode: ${item.barcode.ifEmpty { "N/A" }}",
                                        style = HyperOsTheme.typography.labelSmall,
                                        color = HyperOsTheme.colorScheme.outline
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = when {
                                                isMatch -> HyperOsTheme.colorScheme.primaryContainer
                                                variance > 0 -> HyperOsTheme.colorScheme.secondaryContainer
                                                else -> HyperOsTheme.colorScheme.errorContainer
                                            }
                                        ) {
                                            Text(
                                                text = when {
                                                    isMatch -> "Matched"
                                                    variance > 0 -> "Surplus (+$variance)"
                                                    else -> "Shortage ($variance)"
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = HyperOsTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = HyperOsTheme.colorScheme.onSurface
                                            )
                                        }

                                        IconButton(
                                            onClick = { auditEditState.openQuickBarcodeScanFor(item) },
                                            modifier = Modifier
                                                .minTouchTarget()
                                                .testTag("portal_audit_row_scan_barcode_btn_${item.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.QrCodeScanner,
                                                contentDescription = "Scan Barcode for ${item.name}",
                                                tint = HyperOsTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { auditEditState.openEditForProduct(item) },
                                            modifier = Modifier
                                                .minTouchTarget()
                                                .testTag("portal_audit_row_edit_btn_${item.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit Details for ${item.name}",
                                                tint = HyperOsTheme.colorScheme.secondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                // Physical quantity controls with accessible >=48dp touch targets
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (physicalCount > 0) auditedItems[productId] = physicalCount - 1
                                        },
                                        modifier = Modifier.minTouchTarget()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(
                                                    HyperOsTheme.colorScheme.secondaryContainer,
                                                    HyperOsSquircleShape(8.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "Decrease",
                                                tint = HyperOsTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "$physicalCount",
                                        fontWeight = FontWeight.Bold,
                                        style = HyperOsTheme.typography.titleMedium,
                                        color = HyperOsTheme.colorScheme.onSurface,
                                        modifier = Modifier.widthIn(min = 24.dp),
                                        textAlign = TextAlign.Center
                                    )

                                    IconButton(
                                        onClick = { auditedItems[productId] = physicalCount + 1 },
                                        modifier = Modifier.minTouchTarget()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(
                                                    HyperOsTheme.colorScheme.secondaryContainer,
                                                    HyperOsSquircleShape(8.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Increase",
                                                tint = HyperOsTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(2.dp))

                                    if (!isMatch) {
                                        IconButton(
                                            onClick = {
                                                viewModel.saveProduct(item.copy(stockCount = physicalCount))
                                                Toast.makeText(context, "${item.name} stock updated to $physicalCount!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.minTouchTarget()
                                        ) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Sync",
                                                tint = HyperOsTheme.colorScheme.primary
                                            )
                                        }

                                        IconButton(
                                            onClick = { onReceiveProduct(item) },
                                            modifier = Modifier.minTouchTarget()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .background(
                                                        HyperOsTheme.colorScheme.tertiaryContainer,
                                                        HyperOsSquircleShape(8.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.AddBusiness,
                                                    contentDescription = "Restock",
                                                    tint = HyperOsTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    AuditBarcodeEditOverlays(
        state = auditEditState,
        products = products,
        categories = categories,
        viewModel = viewModel
    )
}
