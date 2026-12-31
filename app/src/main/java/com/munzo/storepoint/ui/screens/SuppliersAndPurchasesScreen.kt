package com.munzo.storepoint.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.PurchaseOrder
import com.munzo.storepoint.data.Supplier
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSegmentedTabs
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.ExpressivePillBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveCard
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tactileBounce
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SuppliersAndPurchasesTab(
    viewModel: StorePointViewModel
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val tactile = rememberTactileFeedback()
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val suppliers by viewModel.allSuppliers.collectAsStateWithLifecycle()
    val purchaseOrders by viewModel.allPurchaseOrders.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val curr = storeConfig?.currencySymbol ?: "₱"

    var subTab by remember { mutableStateOf(0) } // 0 = Suppliers, 1 = Purchase Orders
    var supplierSearchQuery by remember { mutableStateOf("") }
    var poStatusFilter by remember { mutableStateOf("All") }

    var showSupplierDialog by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }

    var showCreatePoDialog by remember { mutableStateOf(false) }
    var receivingPo by remember { mutableStateOf<PurchaseOrder?>(null) }
    var poToCancel by remember { mutableStateOf<PurchaseOrder?>(null) }

    val pendingPoCount = remember(purchaseOrders) {
        purchaseOrders.count { it.status.equals("PENDING", ignoreCase = true) }
    }
    val receivedPoCount = remember(purchaseOrders) {
        purchaseOrders.count { it.status.equals("RECEIVED", ignoreCase = true) }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KPI Summary Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .hyperOsOverscrollHorizontal()
                .horizontalScroll(rememberScrollState())
                .testTag("suppliers_po_kpi_strip"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroChip(
                text = "${suppliers.size} Active Suppliers",
                color = HeroColor.Primary,
                variant = HeroChipVariant.Flat,
                icon = Icons.Default.Business
            )
            HeroChip(
                text = "$pendingPoCount Pending POs",
                color = if (pendingPoCount > 0) HeroColor.Warning else HeroColor.Default,
                variant = HeroChipVariant.Flat,
                icon = Icons.Default.LocalShipping
            )
            HeroChip(
                text = "$receivedPoCount Received POs",
                color = HeroColor.Success,
                variant = HeroChipVariant.Flat,
                icon = Icons.Default.CheckCircle
            )
        }

        // Sub-tabs & Action Row
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompact = maxWidth < 600.dp
            if (isCompact) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroSegmentedTabs(
                        modifier = Modifier.fillMaxWidth(),
                        items = listOf(
                            "Suppliers (${suppliers.size})",
                            "Purchase Orders (${purchaseOrders.size})"
                        ),
                        selectedItem = if (subTab == 0) "Suppliers (${suppliers.size})" else "Purchase Orders (${purchaseOrders.size})",
                        onItemSelected = { selected ->
                            tactile.perform(TactileHapticRole.Tap)
                            subTab = if (selected.startsWith("Suppliers")) 0 else 1
                        },
                        labelProvider = { it },
                        iconProvider = { if (it.startsWith("Suppliers")) Icons.Default.Business else Icons.Default.ShoppingCart }
                    )

                    if (subTab == 0) {
                        HeroButton(
                            onClick = {
                                editingSupplier = null
                                showSupplierDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_supplier_btn"),
                            text = "Add Supplier / Distributor",
                            icon = Icons.Default.Add,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Md
                        )
                    } else {
                        HeroButton(
                            onClick = {
                                if (suppliers.isEmpty()) {
                                    Toast.makeText(context, "Please add at least one supplier first.", Toast.LENGTH_SHORT).show()
                                } else {
                                    showCreatePoDialog = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_po_btn"),
                            text = "Create Purchase Order",
                            icon = Icons.Default.NoteAdd,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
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
                    HeroSegmentedTabs(
                        modifier = Modifier.weight(1f, fill = false),
                        items = listOf(
                            "Suppliers (${suppliers.size})",
                            "Purchase Orders (${purchaseOrders.size})"
                        ),
                        selectedItem = if (subTab == 0) "Suppliers (${suppliers.size})" else "Purchase Orders (${purchaseOrders.size})",
                        onItemSelected = { selected ->
                            subTab = if (selected.startsWith("Suppliers")) 0 else 1
                        },
                        labelProvider = { it },
                        iconProvider = { if (it.startsWith("Suppliers")) Icons.Default.Business else Icons.Default.ShoppingCart }
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    if (subTab == 0) {
                        HeroButton(
                            onClick = {
                                editingSupplier = null
                                showSupplierDialog = true
                            },
                            modifier = Modifier.testTag("add_supplier_btn"),
                            text = "Add Supplier / Distributor",
                            icon = Icons.Default.Add,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Md
                        )
                    } else {
                        HeroButton(
                            onClick = {
                                if (suppliers.isEmpty()) {
                                    Toast.makeText(context, "Please add at least one supplier first.", Toast.LENGTH_SHORT).show()
                                } else {
                                    showCreatePoDialog = true
                                }
                            },
                            modifier = Modifier.testTag("create_po_btn"),
                            text = "Create Purchase Order",
                            icon = Icons.Default.NoteAdd,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Md
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = subTab,
            transitionSpec = { ExpressiveMotion.tabTransition(reduceMotion, intensity) },
            label = "suppliersSubTab"
        ) { activeSubTab ->
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeSubTab == 0) {
                    HeroInput(
                        value = supplierSearchQuery,
                        onValueChange = { supplierSearchQuery = it },
                        label = { Text("Search Vendors, Distributors & Agents") },
                        placeholder = { Text("Filter by supplier name, phone, delivery day, terms...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (supplierSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { supplierSearchQuery = "" },
                                    modifier = Modifier.minTouchTarget()
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supplier_search_input"),
                        singleLine = true
                    )

                    val q = supplierSearchQuery.trim().lowercase()
                    val filteredSuppliers = suppliers.filter { s ->
                        q.isEmpty() ||
                            s.name.lowercase().contains(q) ||
                            s.contactPerson.lowercase().contains(q) ||
                            s.phone.lowercase().contains(q) ||
                            s.deliverySchedule.lowercase().contains(q) ||
                            s.paymentTerms.lowercase().contains(q) ||
                            s.notes.lowercase().contains(q)
                    }

                    if (filteredSuppliers.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            ExpressiveEmptyState(
                                icon = Icons.Default.LocalShipping,
                                title = if (suppliers.isEmpty()) "No Suppliers Yet" else "No Matching Suppliers",
                                subtitle = "Add your direct distributors, market stalls, and beverage delivery agents."
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .hyperOsOverscrollVertical(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredSuppliers) { sup ->
                                HeroCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .expressiveCard(cornerRadius = 24.dp)
                                        .tactileBounce(),
                                    shape = HyperOsSquircleShape(24.dp),
                                    colors = HyperOsCardDefaults.cardColors(
                                        containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    sup.name,
                                                    fontWeight = FontWeight.Bold,
                                                    style = HyperOsTheme.typography.titleMedium,
                                                    color = HyperOsTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (sup.deliverySchedule.isNotBlank()) {
                                                    ExpressivePillBadge(
                                                        text = sup.deliverySchedule,
                                                        containerColor = HyperOsTheme.colorScheme.primaryContainer,
                                                        contentColor = HyperOsTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (sup.contactPerson.isNotBlank()) {
                                                    Text(
                                                        "Agent: ${sup.contactPerson}",
                                                        style = HyperOsTheme.typography.bodySmall,
                                                        color = HyperOsTheme.colorScheme.outline
                                                    )
                                                }
                                                if (sup.phone.isNotBlank()) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .clickable {
                                                                try {
                                                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${sup.phone}"))
                                                                    context.startActivity(intent)
                                                                } catch (e: Exception) {
                                                                    Toast.makeText(context, "Call: ${sup.phone}", Toast.LENGTH_SHORT).show()
                                                                }
                                                            }
                                                            .background(
                                                                HyperOsTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                                                CircleShape
                                                            )
                                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Phone,
                                                            contentDescription = "Dial",
                                                            modifier = Modifier.size(14.dp),
                                                            tint = HyperOsTheme.colorScheme.secondary
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            sup.phone,
                                                            style = HyperOsTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = HyperOsTheme.colorScheme.secondary
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (sup.paymentTerms.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = HyperOsTheme.colorScheme.tertiaryContainer
                                                    ) {
                                                        Text(
                                                            "Terms: ${sup.paymentTerms}",
                                                            style = HyperOsTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = HyperOsTheme.colorScheme.onTertiaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                if (sup.notes.isNotBlank()) {
                                                    Text(
                                                        sup.notes,
                                                        style = HyperOsTheme.typography.labelSmall,
                                                        color = HyperOsTheme.colorScheme.outline,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    editingSupplier = sup
                                                    showSupplierDialog = true
                                                },
                                                modifier = Modifier
                                                    .minTouchTarget()
                                                    .testTag("edit_supplier_${sup.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Edit Supplier",
                                                    tint = HyperOsTheme.colorScheme.onSurface
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    viewModel.deleteSupplier(sup.id) {
                                                        Toast.makeText(context, "Supplier removed.", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .minTouchTarget()
                                                    .testTag("delete_supplier_${sup.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete Supplier",
                                                    tint = HyperOsTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperOsOverscrollHorizontal()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("All", "Pending", "Received", "Canceled").forEach { filter ->
                            val isSelected = poStatusFilter.equals(filter, ignoreCase = true)
                            HeroChip(
                                text = filter,
                                variant = if (isSelected) HeroChipVariant.Solid else HeroChipVariant.Flat,
                                color = if (isSelected) HeroColor.Primary else HeroColor.Default,
                                onClick = {
                                    tactile.perform(TactileHapticRole.Tap)
                                    poStatusFilter = filter
                                },
                                modifier = Modifier.testTag("po_filter_$filter")
                            )
                        }
                    }

                    val filteredPOs = purchaseOrders.filter { po ->
                        when (poStatusFilter) {
                            "Pending" -> po.status.equals("PENDING", ignoreCase = true) || po.status.equals("ORDERED", ignoreCase = true)
                            "Received" -> po.status.equals("RECEIVED", ignoreCase = true)
                            "Canceled" -> po.status.equals("CANCELED", ignoreCase = true) || po.status.equals("CANCELLED", ignoreCase = true)
                            else -> true
                        }
                    }

                    if (filteredPOs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            ExpressiveEmptyState(
                                icon = Icons.Default.Receipt,
                                title = if (purchaseOrders.isEmpty()) "No Purchase Orders Yet" else "No POs Match '$poStatusFilter'",
                                subtitle = "Create purchase orders to track expected deliveries and lock in accurate COGS."
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .hyperOsOverscrollVertical(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredPOs) { po ->
                                val dateStr = SimpleDateFormat("MMM dd, yyyy", currentLocale).format(Date(po.orderDate))
                                val isPending = po.status.equals("PENDING", ignoreCase = true) || po.status.equals("ORDERED", ignoreCase = true)
                                val isReceived = po.status.equals("RECEIVED", ignoreCase = true)

                                HeroCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .expressiveCard(cornerRadius = 24.dp)
                                        .tactileBounce(),
                                    shape = HyperOsSquircleShape(24.dp),
                                    colors = HyperOsCardDefaults.cardColors(
                                        containerColor = if (isPending) HyperOsTheme.colorScheme.surfaceContainerHigh else HyperOsTheme.colorScheme.surfaceContainerLow
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    po.poNumber,
                                                    fontWeight = FontWeight.Bold,
                                                    style = HyperOsTheme.typography.titleMedium,
                                                    color = HyperOsTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                HeroChip(
                                                    text = if (isPending) "PENDING" else if (isReceived) "RECEIVED" else "CANCELED",
                                                    variant = HeroChipVariant.Flat,
                                                    color = when {
                                                        isReceived -> HeroColor.Primary
                                                        isPending -> HeroColor.Warning
                                                        else -> HeroColor.Danger
                                                    }
                                                )
                                            }

                                            Text(
                                                "$curr${String.format(currentLocale, "%.2f", po.totalCost)}",
                                                fontWeight = FontWeight.Black,
                                                style = HyperOsTheme.typography.titleLarge,
                                                color = HyperOsTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Supplier: ${po.supplierName}",
                                                style = HyperOsTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HyperOsTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                "Ordered: $dateStr",
                                                style = HyperOsTheme.typography.bodySmall,
                                                color = HyperOsTheme.colorScheme.outline,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        if (po.expectedDeliveryDate != null) {
                                            val expStr = SimpleDateFormat("MMM dd, yyyy", currentLocale).format(Date(po.expectedDeliveryDate))
                                            Text(
                                                "Expected Delivery: $expStr",
                                                style = HyperOsTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HyperOsTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            HeroChip(
                                                text = "Payment: ${po.paymentStatus}",
                                                variant = HeroChipVariant.Flat,
                                                color = if (po.paymentStatus == "PAID") HeroColor.Success else HeroColor.Danger
                                            )

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (isPending) {
                                                    HeroButton(
                                                        onClick = { receivingPo = po },
                                                        modifier = Modifier.testTag("receive_po_btn_${po.id}"),
                                                        text = "Receive Shipment",
                                                        icon = Icons.Default.Check,
                                                        color = HeroColor.Primary,
                                                        variant = HeroButtonVariant.Solid,
                                                        size = HeroSize.Sm
                                                    )

                                                    HeroButton(
                                                        onClick = { poToCancel = po },
                                                        modifier = Modifier.testTag("cancel_po_btn_${po.id}"),
                                                        text = "Cancel PO",
                                                        color = HeroColor.Danger,
                                                        variant = HeroButtonVariant.Bordered,
                                                        size = HeroSize.Sm
                                                    )
                                                }

                                                if (isReceived && po.paymentStatus == "UNPAID") {
                                                    HeroTextButton(
                                                        onClick = {
                                                            val dueDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() + 86400000L * 7))
                                                            viewModel.addPaymentSchedule(
                                                                title = "${po.supplierName} (${po.poNumber})",
                                                                amount = po.totalCost,
                                                                dueDate = dueDateStr,
                                                                category = "Distributor Credit",
                                                                priority = "Medium",
                                                                paymentMethod = "CASH"
                                                            )
                                                            Toast.makeText(context, "Added to Payment Calendar (Due in 7 days).", Toast.LENGTH_SHORT).show()
                                                        },
                                                        modifier = Modifier.testTag("schedule_bill_btn_${po.id}"),
                                                        icon = Icons.Default.CalendarMonth,
                                                        text = "Add to Calendar",
                                                        size = HeroSize.Sm
                                                    )
                                                }

                                                IconButton(
                                                    onClick = {
                                                        viewModel.deletePurchaseOrder(po.id) {
                                                            Toast.makeText(context, "Purchase order deleted.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier.minTouchTarget()
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete PO",
                                                        tint = HyperOsTheme.colorScheme.outline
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
    }

    if (showSupplierDialog) {
        SupplierCrudDialog(
            editingSupplier = editingSupplier,
            viewModel = viewModel,
            onDismiss = { showSupplierDialog = false }
        )
    }

    val po = poToCancel
    if (po != null) {
        ExpressiveAlertDialog(
            onDismissRequest = { poToCancel = null },
            title = { Text("Cancel Purchase Order") },
            text = { Text("Are you sure you want to cancel purchase order ${po.poNumber} for ${po.supplierName}? This will mark it as CANCELED.") },
            confirmButton = {
                HeroButton(
                    onClick = {
                        viewModel.cancelPurchaseOrder(po.id) {
                            Toast.makeText(context, "PO ${po.poNumber} marked as Canceled.", Toast.LENGTH_SHORT).show()
                            poToCancel = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_cancel_po_btn"),
                    text = "Cancel PO",
                    color = HeroColor.Danger,
                    variant = HeroButtonVariant.Solid,
                    size = HeroSize.Md
                )
            },
            dismissButton = {
                HeroTextButton(onClick = { poToCancel = null }, text = "Dismiss")
            }
        )
    }

    if (showCreatePoDialog) {
        CreatePurchaseOrderDialog(
            suppliers = suppliers,
            products = products,
            curr = curr,
            viewModel = viewModel,
            onDismiss = { showCreatePoDialog = false }
        )
    }

    val poToReceive = receivingPo
    if (poToReceive != null) {
        ReceivePurchaseOrderDialog(
            po = poToReceive,
            curr = curr,
            viewModel = viewModel,
            onDismiss = { receivingPo = null }
        )
    }
}
