package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.Supplier
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.MiuixDropdownMenuItem
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberOffThreadFilteredList
import com.munzo.storepoint.ui.components.rememberPaginatedList
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CreatePurchaseOrderDialog(
    suppliers: List<Supplier>,
    products: List<Product>,
    curr: String,
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    var selectedSupplier by remember { mutableStateOf(suppliers.firstOrNull()) }
    var poNotes by remember { mutableStateOf("") }
    var expectedDeliveryDaysOffset by remember { mutableStateOf(3) }
    val orderItems = remember { mutableStateMapOf<Int, Pair<Int, Double>>() }
    val qtyInputs = remember { mutableStateMapOf<Int, String>() }
    val costInputs = remember { mutableStateMapOf<Int, String>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.9f),
            shape = HyperOsSquircleShape(22.dp),
            color = HyperOsTheme.colorScheme.surface
        ) {
            Scaffold(
                containerColor = HyperOsTheme.colorScheme.surface,
                topBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.minTouchTarget()
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = HyperOsTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                "Create Purchase Order",
                                style = HyperOsTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(color = HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            ) { pValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    var supplierDropdownExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        HeroOutlinedButton(
                            onClick = { supplierDropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            text = "Supplier: ${selectedSupplier?.name ?: "Select Supplier"}"
                        )
                        MiuixDropdownMenu(
                            expanded = supplierDropdownExpanded,
                            onDismissRequest = { supplierDropdownExpanded = false }
                        ) {
                            suppliers.forEach { sup ->
                                MiuixDropdownMenuItem(
                                    text = sup.name,
                                    onClick = {
                                        selectedSupplier = sup
                                        supplierDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    val targetExpectedDeliveryDate = System.currentTimeMillis() + 86400000L * expectedDeliveryDaysOffset
                    val expectedDateFormatted = SimpleDateFormat("EEE, MMM dd, yyyy", currentLocale).format(Date(targetExpectedDeliveryDate))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Expected Delivery Date:",
                                style = HyperOsTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                            Text(
                                expectedDateFormatted,
                                style = HyperOsTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hyperOsOverscrollHorizontal()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                1 to "Tomorrow (+1d)",
                                3 to "3 Days",
                                7 to "7 Days",
                                15 to "15 Days",
                                30 to "30 Days"
                            ).forEach { (days, label) ->
                                HeroFilterChip(
                                    selected = expectedDeliveryDaysOffset == days,
                                    onClick = { expectedDeliveryDaysOffset = days },
                                    label = label,
                                    modifier = Modifier.testTag("delivery_preset_${days}d")
                                )
                            }
                        }
                    }

                    var productSearchQuery by remember { mutableStateOf("") }
                    HeroInput(
                        value = productSearchQuery,
                        onValueChange = { productSearchQuery = it },
                        label = { Text("Search Products to Order") },
                        placeholder = { Text("Type product name or barcode...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("po_product_search_input")
                    )

                    val filteredProducts = rememberOffThreadFilteredList(
                        source = products,
                        query = productSearchQuery
                    ) { list, query ->
                        val q = query.trim()
                        if (q.isEmpty()) {
                            list
                        } else {
                            list.filter { p ->
                                p.name.contains(q, ignoreCase = true) || p.barcode.contains(q, ignoreCase = true)
                            }
                        }
                    }
                    val poLazyListState = rememberLazyListState()
                    val paginatedProducts = rememberPaginatedList(
                        items = filteredProducts,
                        listState = poLazyListState,
                        pageSize = 60,
                        resetKey = productSearchQuery
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Select Products to Order:",
                            fontWeight = FontWeight.Bold,
                            style = HyperOsTheme.typography.titleSmall,
                            color = HyperOsTheme.colorScheme.onSurface
                        )
                        Text(
                            "${orderItems.size} selected • ${filteredProducts.size} found",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyColumn(
                        state = poLazyListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(HyperOsSquircleShape(14.dp))
                            .background(HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                            .hyperOsOverscrollVertical()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(paginatedProducts.visibleItems, key = { it.id }) { prod ->
                            val selection = orderItems[prod.id]
                            val isSelected = selection != null
                            val currentQty = selection?.first ?: 1
                            val currentCost = selection?.second ?: prod.cost

                            HeroCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = HyperOsSquircleShape(14.dp),
                                colors = HyperOsCardDefaults.cardColors(
                                    containerColor = if (isSelected) HyperOsTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f) else HyperOsTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HeroCheckbox(
                                                checked = isSelected,
                                                onCheckedChange = { checked ->
                                                    if (checked) {
                                                        val initialQty = 10
                                                        val initialCost = if (prod.cost > 0) prod.cost else prod.price * 0.8
                                                        orderItems[prod.id] = Pair(initialQty, initialCost)
                                                        qtyInputs[prod.id] = initialQty.toString()
                                                        costInputs[prod.id] = String.format(Locale.US, "%.2f", initialCost)
                                                    } else {
                                                        orderItems.remove(prod.id)
                                                        qtyInputs.remove(prod.id)
                                                        costInputs.remove(prod.id)
                                                    }
                                                }
                                            )
                                            Column {
                                                Text(
                                                    prod.name,
                                                    fontWeight = FontWeight.Bold,
                                                    color = HyperOsTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    "Current Stock: ${prod.stockCount} ${prod.baseUom}",
                                                    style = HyperOsTheme.typography.labelSmall,
                                                    color = HyperOsTheme.colorScheme.outline
                                                )
                                            }
                                        }

                                        if (isSelected) {
                                            Text(
                                                "$curr${String.format(currentLocale, "%.2f", currentQty * currentCost)}",
                                                fontWeight = FontWeight.Bold,
                                                color = HyperOsTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 40.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val currentQtyStr = qtyInputs[prod.id] ?: currentQty.toString()
                                            HeroInput(
                                                value = currentQtyStr,
                                                onValueChange = { text ->
                                                    qtyInputs[prod.id] = text
                                                    val q = text.toIntOrNull() ?: 1
                                                    orderItems[prod.id] = Pair(q, currentCost)
                                                },
                                                label = { Text("Qty") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f),
                                                singleLine = true
                                            )
                                            val currentCostStr = costInputs[prod.id] ?: String.format(Locale.US, "%.2f", currentCost)
                                            HeroInput(
                                                value = currentCostStr,
                                                onValueChange = { text ->
                                                    costInputs[prod.id] = text
                                                    val c = text.replace(',', '.').toDoubleOrNull() ?: 0.0
                                                    orderItems[prod.id] = Pair(currentQty, c)
                                                },
                                                label = { Text("Unit Cost") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier.weight(1.2f),
                                                singleLine = true
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val totalPoCost = orderItems.entries.sumOf { it.value.first * it.value.second }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Total PO Cost:",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onSurface
                        )
                        Text(
                            "$curr${String.format(currentLocale, "%.2f", totalPoCost)}",
                            style = HyperOsTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.primary
                        )
                    }

                    HeroButton(
                        onClick = {
                            val supplierToOrder = selectedSupplier
                            if (supplierToOrder == null || orderItems.isEmpty()) {
                                viewModel.emitUiMessage("Select at least 1 product to order.")
                                return@HeroButton
                            }
                            val productLookup = viewModel.productById.value
                            val itemsList = orderItems.mapNotNull { (pId, details) ->
                                val p = productLookup[pId] ?: products.find { it.id == pId }
                                if (p != null) Pair(p, details) else null
                            }

                            viewModel.createPurchaseOrder(
                                supplier = supplierToOrder,
                                expectedDeliveryDate = targetExpectedDeliveryDate,
                                items = itemsList,
                                notes = poNotes,
                                onSuccess = {
                                    viewModel.emitUiMessage("PO ${it.poNumber} created successfully!")
                                    onDismiss()
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_po_btn"),
                        enabled = orderItems.isNotEmpty(),
                        text = "Place Purchase Order (Pending)",
                        icon = Icons.AutoMirrored.Filled.Send,
                        color = HeroColor.Primary,
                        variant = HeroButtonVariant.Solid,
                        size = HeroSize.Lg
                    )
                }
            }
        }
    }
}
