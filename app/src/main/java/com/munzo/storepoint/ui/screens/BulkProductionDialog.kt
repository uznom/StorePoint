package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Transform
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.BillOfMaterials
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HeroSegmentedTabs
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixDropdownMenu
import com.munzo.storepoint.ui.components.MiuixDropdownMenuItem
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.deleteBomRecipe
import com.munzo.storepoint.ui.executeRepackagingProduction
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class RepackagingPreset(
    val title: String,
    val description: String,
    val rawKeyword: String,
    val targetKeyword: String,
    val defaultRawQty: Double,
    val defaultYieldQty: Double,
    val defaultWastePct: Double,
    val packagingSize: String
)

@Composable
fun BulkProductionDialog(
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit,
    preselectedRawProduct: Product? = null
) {
    val context = LocalContext.current
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val allBoms by viewModel.allBOMs.collectAsStateWithLifecycle()
    val allProductionRuns by viewModel.allProductionRuns.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val curr = storeConfig?.currencySymbol ?: "₱"

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    var selectedRawProduct by remember { mutableStateOf(preselectedRawProduct ?: allProducts.firstOrNull()) }
    var selectedTargetProduct by remember { mutableStateOf<Product?>(null) }

    var packagingSizeStr by remember { mutableStateOf("") }
    var rawUsageQtyStr by remember { mutableStateOf("1") }
    var targetYieldQtyStr by remember { mutableStateOf("10") }
    var wasteLossPctStr by remember { mutableStateOf("0") }
    var retailPriceStr by remember { mutableStateOf("") }
    var productionNotes by remember { mutableStateOf("") }
    var saveAsBomRecipe by remember { mutableStateOf(true) }

    var isExecuting by remember { mutableStateOf(false) }

    var rawDropdownExpanded by remember { mutableStateOf(false) }
    var targetDropdownExpanded by remember { mutableStateOf(false) }
    var rawDropdownSearch by remember { mutableStateOf("") }
    var targetDropdownSearch by remember { mutableStateOf("") }
    val productById by viewModel.productById.collectAsStateWithLifecycle()

    val presets = remember {
        listOf(
            RepackagingPreset(
                title = "20L Water ➔ 500ml Ice Bags",
                description = "1 container (20L) produces ~40x 500ml ice water bags",
                rawKeyword = "Water",
                targetKeyword = "Ice",
                defaultRawQty = 1.0,
                defaultYieldQty = 40.0,
                defaultWastePct = 0.0,
                packagingSize = "500ml Ice Bag"
            ),
            RepackagingPreset(
                title = "20L Oil ➔ 375ml Bottles",
                description = "1 container (20L) produces ~50x 375ml bottles with ~2% residue",
                rawKeyword = "Oil",
                targetKeyword = "375ml",
                defaultRawQty = 1.0,
                defaultYieldQty = 50.0,
                defaultWastePct = 2.0,
                packagingSize = "375ml Bottle"
            ),
            RepackagingPreset(
                title = "20L Oil ➔ 187.5ml Pouches",
                description = "1 container (20L) produces ~100x 187.5ml plastic pouches",
                rawKeyword = "Oil",
                targetKeyword = "Pouch",
                defaultRawQty = 1.0,
                defaultYieldQty = 100.0,
                defaultWastePct = 2.5,
                packagingSize = "187.5ml Pouch"
            ),
            RepackagingPreset(
                title = "50kg Rice ➔ 1kg Retail Bags",
                description = "1 wholesale sack (50kg) repacked into 50x 1kg consumer bags",
                rawKeyword = "Rice",
                targetKeyword = "1kg",
                defaultRawQty = 1.0,
                defaultYieldQty = 50.0,
                defaultWastePct = 0.0,
                packagingSize = "1kg Bag"
            ),
            RepackagingPreset(
                title = "50kg Sugar ➔ 500g Packs",
                description = "1 sack (50kg) repacked into 100x 500g half-kilo packs",
                rawKeyword = "Sugar",
                targetKeyword = "500g",
                defaultRawQty = 1.0,
                defaultYieldQty = 100.0,
                defaultWastePct = 1.0,
                packagingSize = "500g Pack"
            )
        )
    }

    fun applyPreset(preset: RepackagingPreset) {
        val raw = allProducts.firstOrNull { it.name.contains(preset.rawKeyword, ignoreCase = true) }
        val target = allProducts.firstOrNull { it.name.contains(preset.targetKeyword, ignoreCase = true) }
        if (raw != null) selectedRawProduct = raw
        if (target != null) {
            selectedTargetProduct = target
            retailPriceStr = String.format(Locale.US, "%.2f", target.price)
        }
        packagingSizeStr = preset.packagingSize
        rawUsageQtyStr = preset.defaultRawQty.toInt().toString()
        targetYieldQtyStr = preset.defaultYieldQty.toInt().toString()
        wasteLossPctStr = String.format(Locale.US, "%.1f", preset.defaultWastePct)
    }

    fun applyBom(bom: BillOfMaterials) {
        val raw = productById[bom.rawMaterialProductId] ?: allProducts.firstOrNull { it.id == bom.rawMaterialProductId }
        val target = productById[bom.targetRetailProductId] ?: allProducts.firstOrNull { it.id == bom.targetRetailProductId }
        if (raw != null) selectedRawProduct = raw
        if (target != null) {
            selectedTargetProduct = target
            retailPriceStr = String.format(Locale.US, "%.2f", target.price)
        }
        rawUsageQtyStr = bom.rawQuantityNeeded.toInt().toString()
        targetYieldQtyStr = bom.producedRetailYield.toInt().toString()
        wasteLossPctStr = String.format(Locale.US, "%.1f", bom.wasteLossPercentage)
        if (bom.notes.isNotBlank()) productionNotes = bom.notes
        selectedTabIndex = 0
    }

    LaunchedEffect(selectedTargetProduct) {
        val target = selectedTargetProduct
        if (target != null && retailPriceStr.isBlank()) {
            retailPriceStr = String.format(Locale.US, "%.2f", target.price)
        }
    }

    val rawUsage = rawUsageQtyStr.toDoubleOrNull() ?: 0.0
    val targetYield = targetYieldQtyStr.toDoubleOrNull() ?: 0.0
    val wastePct = wasteLossPctStr.toDoubleOrNull() ?: 0.0
    val retailPrice = retailPriceStr.toDoubleOrNull() ?: (selectedTargetProduct?.price ?: 0.0)

    val rawUnitCost = selectedRawProduct?.cost ?: 0.0
    val totalBatchRawCost = StorePointRepository.roundMoney(rawUsage * rawUnitCost)
    val wasteLossQty = if (targetYield > 0.0) (targetYield * (wastePct / 100.0)) else 0.0

    val derivedUnitCost = if (targetYield > 0.0) {
        StorePointRepository.roundMoney(totalBatchRawCost / targetYield)
    } else 0.0

    val unitGrossProfit = StorePointRepository.roundMoney(retailPrice - derivedUnitCost)
    val profitMarginPct = if (retailPrice > 0.0) {
        StorePointRepository.roundMoney((unitGrossProfit / retailPrice) * 100.0)
    } else 0.0

    val isRawStockSufficient = selectedRawProduct?.let { it.stockCount >= rawUsage.toInt() } ?: false
    val canExecute = selectedRawProduct != null &&
        selectedTargetProduct != null &&
        selectedRawProduct?.id != selectedTargetProduct?.id &&
        rawUsage > 0.0 &&
        targetYield > 0.0 &&
        isRawStockSufficient &&
        !isExecuting

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    val expressive = expressiveColors()

    ExpressiveAlertDialog(
        onDismissRequest = { if (!isExecuting) onDismiss() },
        scrollable = false,
        icon = {
            Icon(
                Icons.Default.Transform,
                contentDescription = null,
                tint = HyperOsTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                "Bulk-to-Retail Repackaging (BOM Engine)",
                style = ExpressiveType.headlineSmall,
                color = HyperOsTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val tabLabels = listOf(
                    "Repack Batch",
                    "Audit Trail (${allProductionRuns.size})",
                    "BOMs (${allBoms.size})"
                )
                HeroSegmentedTabs(
                    items = listOf(0, 1, 2),
                    selectedItem = selectedTabIndex,
                    onItemSelected = { selectedTabIndex = it },
                    labelProvider = { tabLabels[it] },
                    iconProvider = {
                        when (it) {
                            0 -> Icons.Default.PrecisionManufacturing
                            1 -> Icons.Default.History
                            else -> Icons.Default.Bookmark
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                when (selectedTabIndex) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding()
                                .hyperOsOverscrollVertical()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Transform wholesale bulk stock (e.g., 20L Water/Oil, 50kg Sacks) into retail packaged SKUs with atomic inventory updates and derived unit costing.",
                                style = HyperOsTheme.typography.bodySmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                "Quick Presets (1-Tap Philippine Retail):",
                                style = HyperOsTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hyperOsOverscrollHorizontal()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                presets.forEach { p ->
                                    HeroChip(
                                        text = p.title,
                                        variant = HeroChipVariant.Flat,
                                        color = HeroColor.Default,
                                        onClick = { applyPreset(p) }
                                    )
                                }
                            }

                            // 1. Source Raw Material Product
                            Surface(
                                shape = HyperOsSquircleShape(14.dp),
                                color = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "1. Source Raw Bulk Stock",
                                            fontWeight = FontWeight.Bold,
                                            style = HyperOsTheme.typography.labelLarge,
                                            color = HyperOsTheme.colorScheme.onSurface
                                        )
                                        selectedRawProduct?.let { raw ->
                                            val rawOk = raw.stockCount >= rawUsage.toInt() && raw.stockCount > 0
                                            Surface(
                                                shape = CircleShape,
                                                color = if (rawOk) expressive.successContainer else HyperOsTheme.colorScheme.errorContainer
                                            ) {
                                                Text(
                                                    text = if (rawOk) "IN STOCK" else "LOW/INSUFFICIENT",
                                                    color = if (rawOk) expressive.onSuccessContainer else HyperOsTheme.colorScheme.onErrorContainer,
                                                    style = HyperOsTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        HeroInput(
                                            value = selectedRawProduct?.name ?: "Select Raw Product",
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Raw Bulk Stock SKU") },
                                            trailingIcon = {
                                                IconButton(
                                                    onClick = { rawDropdownExpanded = true },
                                                    modifier = Modifier
                                                        .minTouchTarget()
                                                        .testTag("bom_raw_product_dropdown")
                                                ) {
                                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { rawDropdownExpanded = true }
                                        )
                                        MiuixDropdownMenu(
                                            expanded = rawDropdownExpanded,
                                            onDismissRequest = { rawDropdownExpanded = false },
                                            modifier = Modifier.heightIn(max = 320.dp)
                                        ) {
                                            if (allProducts.size > 20) {
                                                HeroInput(
                                                    value = rawDropdownSearch,
                                                    onValueChange = { rawDropdownSearch = it },
                                                    placeholder = { Text("Filter raw SKU...") },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        .testTag("bom_raw_product_search")
                                                )
                                            }
                                            val rawQuery = rawDropdownSearch.trim()
                                            val rawCandidates = remember(allProducts, rawQuery) {
                                                val seq = if (rawQuery.isEmpty()) {
                                                    allProducts.asSequence()
                                                } else {
                                                    allProducts.asSequence().filter {
                                                        it.name.contains(rawQuery, ignoreCase = true) ||
                                                            it.barcode.contains(rawQuery, ignoreCase = true)
                                                    }
                                                }
                                                seq.take(60).toList()
                                            }
                                            rawCandidates.forEach { prod ->
                                                MiuixDropdownMenuItem(
                                                    text = "${prod.name} (Stock: ${prod.stockCount} ${prod.baseUom} • Cost: $curr${String.format(Locale.US, "%.2f", prod.cost)})",
                                                    onClick = {
                                                        selectedRawProduct = prod
                                                        rawDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    selectedRawProduct?.let { raw ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "On-Hand: ${raw.stockCount} ${raw.baseUom} • Raw Unit Cost: $curr${String.format(Locale.US, "%.2f", raw.cost)}",
                                                style = HyperOsTheme.typography.bodySmall,
                                                color = if (raw.stockCount < rawUsage.toInt()) HyperOsTheme.colorScheme.error else HyperOsTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    HeroInput(
                                        value = rawUsageQtyStr,
                                        onValueChange = { str -> if (str.all { it.isDigit() }) rawUsageQtyStr = str },
                                        label = { Text("Raw Batch Usage (${selectedRawProduct?.baseUom ?: "units"})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("raw_usage_input"),
                                        singleLine = true,
                                        isError = !isRawStockSufficient
                                    )
                                    if (!isRawStockSufficient) {
                                        Text(
                                            "Insufficient stock in inventory for this batch size.",
                                            color = HyperOsTheme.colorScheme.error,
                                            style = HyperOsTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }

                            // 2. Target Retail Output SKU & Packaging Spec
                            Surface(
                                shape = HyperOsSquircleShape(14.dp),
                                color = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "2. Target Packaged Retail SKU",
                                        fontWeight = FontWeight.Bold,
                                        style = HyperOsTheme.typography.labelLarge,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )

                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        HeroInput(
                                            value = selectedTargetProduct?.name ?: "Select Target Retail Product",
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Target Retail Product") },
                                            trailingIcon = {
                                                IconButton(
                                                    onClick = { targetDropdownExpanded = true },
                                                    modifier = Modifier
                                                        .minTouchTarget()
                                                        .testTag("bom_target_product_dropdown")
                                                ) {
                                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { targetDropdownExpanded = true }
                                        )
                                        MiuixDropdownMenu(
                                            expanded = targetDropdownExpanded,
                                            onDismissRequest = { targetDropdownExpanded = false },
                                            modifier = Modifier.heightIn(max = 320.dp)
                                        ) {
                                            if (allProducts.size > 20) {
                                                HeroInput(
                                                    value = targetDropdownSearch,
                                                    onValueChange = { targetDropdownSearch = it },
                                                    placeholder = { Text("Filter target SKU...") },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        .testTag("bom_target_product_search")
                                                )
                                            }
                                            val targetQuery = targetDropdownSearch.trim()
                                            val rawId = selectedRawProduct?.id
                                            val targetCandidates = remember(allProducts, targetQuery, rawId) {
                                                allProducts.asSequence()
                                                    .filter { it.id != rawId }
                                                    .filter {
                                                        targetQuery.isEmpty() ||
                                                            it.name.contains(targetQuery, ignoreCase = true) ||
                                                            it.barcode.contains(targetQuery, ignoreCase = true)
                                                    }
                                                    .take(60)
                                                    .toList()
                                            }
                                            targetCandidates.forEach { prod ->
                                                MiuixDropdownMenuItem(
                                                    text = "${prod.name} (Stock: ${prod.stockCount} ${prod.baseUom} • Price: $curr${String.format(Locale.US, "%.2f", prod.price)})",
                                                    onClick = {
                                                        selectedTargetProduct = prod
                                                        retailPriceStr = String.format(Locale.US, "%.2f", prod.price)
                                                        targetDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    HeroInput(
                                        value = packagingSizeStr,
                                        onValueChange = { packagingSizeStr = it },
                                        label = { Text("Packaging Size / Specification (e.g. 375ml bottle, 500ml bag)") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("packaging_spec_input"),
                                        singleLine = true
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HeroInput(
                                            value = targetYieldQtyStr,
                                            onValueChange = { str -> if (str.all { it.isDigit() }) targetYieldQtyStr = str },
                                            label = { Text("Yield (${selectedTargetProduct?.baseUom ?: "pcs"})") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("target_yield_input"),
                                            singleLine = true
                                        )
                                        HeroInput(
                                            value = wasteLossPctStr,
                                            onValueChange = { wasteLossPctStr = it },
                                            label = { Text("Scrap / Waste %") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("waste_pct_input"),
                                            singleLine = true
                                        )
                                    }

                                    HeroInput(
                                        value = retailPriceStr,
                                        onValueChange = { retailPriceStr = it },
                                        label = { Text("Retail Selling Price ($curr)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("retail_price_input"),
                                        singleLine = true
                                    )
                                }
                            }

                            // 3. Financial & Derived Cost Breakdown
                            Surface(
                                shape = HyperOsSquircleShape(14.dp),
                                color = HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("derived_economics_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "3. Derived Economics & Profit Margin",
                                        fontWeight = FontWeight.Bold,
                                        style = HyperOsTheme.typography.labelLarge,
                                        color = HyperOsTheme.colorScheme.onSurface
                                    )

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Batch Raw Material Cost:", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                                        Text("$curr${String.format(Locale.US, "%.2f", totalBatchRawCost)}", fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Scrap / Loss Factor Deduction:", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                                        Text("${String.format(Locale.US, "%.1f", wasteLossQty)} units (${String.format(Locale.US, "%.1f", wastePct)}%)", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.error)
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Derived Unit Cost (with scrap loss):", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                                        Text("$curr${String.format(Locale.US, "%.2f", derivedUnitCost)} / unit", fontWeight = FontWeight.Bold, color = HyperOsTheme.colorScheme.primary, style = HyperOsTheme.typography.bodySmall)
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Unit Gross Profit:", style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                                        Text("$curr${String.format(Locale.US, "%.2f", unitGrossProfit)}", fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodySmall, color = HyperOsTheme.colorScheme.onSurface)
                                    }

                                    HeroDivider(modifier = Modifier.padding(vertical = 2.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Projected Profit Margin:", style = HyperOsTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = HyperOsTheme.colorScheme.onSurface)
                                        val (marginBg, marginFg) = when {
                                            profitMarginPct >= 30.0 -> expressive.successContainer to expressive.onSuccessContainer
                                            profitMarginPct >= 15.0 -> HyperOsTheme.colorScheme.secondaryContainer to HyperOsTheme.colorScheme.onSecondaryContainer
                                            profitMarginPct >= 0.0 -> HyperOsTheme.colorScheme.tertiaryContainer to HyperOsTheme.colorScheme.onTertiaryContainer
                                            else -> HyperOsTheme.colorScheme.errorContainer to HyperOsTheme.colorScheme.onErrorContainer
                                        }
                                        Surface(shape = CircleShape, color = marginBg) {
                                            Text(
                                                text = "${String.format(Locale.US, "%.1f", profitMarginPct)}% margin",
                                                color = marginFg,
                                                style = HyperOsTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minTouchTarget()
                            ) {
                                HeroCheckbox(
                                    checked = saveAsBomRecipe,
                                    onCheckedChange = { saveAsBomRecipe = it }
                                )
                                Text(
                                    "Save as standard Bill of Materials (BOM) recipe for 1-click repetition",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = HyperOsTheme.colorScheme.onSurface
                                )
                            }

                            HeroInput(
                                value = productionNotes,
                                onValueChange = { productionNotes = it },
                                label = { Text("Batch Notes / Operator Instructions") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2
                            )
                        }
                    }

                    1 -> {
                        if (allProductionRuns.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.outline,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        "No production runs logged yet",
                                        style = HyperOsTheme.typography.bodyMedium,
                                        color = HyperOsTheme.colorScheme.outline
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp)
                                    .hyperOsOverscrollVertical(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(allProductionRuns) { run ->
                                    HeroCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = HyperOsSquircleShape(12.dp),
                                        colors = HyperOsCardDefaults.cardColors(
                                            containerColor = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = HyperOsTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        run.productionCode,
                                                        style = HyperOsTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = HyperOsTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    dateFormat.format(Date(run.timestamp)),
                                                    style = HyperOsTheme.typography.labelSmall,
                                                    color = HyperOsTheme.colorScheme.outline
                                                )
                                            }
                                            Text(
                                                text = "Consumed: ${run.rawMaterialQtyUsed.toInt()}x ${run.rawMaterialName} ➔ Produced: +${run.targetRetailQtyProduced.toInt()}x ${run.targetRetailProductName}",
                                                fontWeight = FontWeight.Bold,
                                                style = HyperOsTheme.typography.bodySmall,
                                                color = HyperOsTheme.colorScheme.onSurface
                                            )
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Derived Cost: $curr${String.format(Locale.US, "%.2f", run.derivedRetailUnitCost)}", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurface)
                                                Text("Price: $curr${String.format(Locale.US, "%.2f", run.retailSellingPrice)}", style = HyperOsTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = HyperOsTheme.colorScheme.onSurface)
                                                Text("Scrap: ${String.format(Locale.US, "%.1f", run.wasteLossQty)} loss", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.error)
                                            }
                                            if (run.notes.isNotBlank()) {
                                                Text("Notes: ${run.notes}", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(
                                                "Operator: @${run.operatorUsername}",
                                                style = HyperOsTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = HyperOsTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (allBoms.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = HyperOsTheme.colorScheme.outline,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        "No preset BOM recipes saved",
                                        style = HyperOsTheme.typography.bodyMedium,
                                        color = HyperOsTheme.colorScheme.outline
                                    )
                                    Text(
                                        "Check 'Save as standard BOM recipe' during a batch run to store it here.",
                                        style = HyperOsTheme.typography.labelSmall,
                                        color = HyperOsTheme.colorScheme.outline
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp)
                                    .hyperOsOverscrollVertical(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(allBoms) { bom ->
                                    val rawName = productById[bom.rawMaterialProductId]?.name
                                        ?: allProducts.firstOrNull { it.id == bom.rawMaterialProductId }?.name
                                        ?: "Raw #${bom.rawMaterialProductId}"
                                    val targetName = productById[bom.targetRetailProductId]?.name
                                        ?: allProducts.firstOrNull { it.id == bom.targetRetailProductId }?.name
                                        ?: "Retail #${bom.targetRetailProductId}"
                                    HeroCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = HyperOsSquircleShape(12.dp),
                                        colors = HyperOsCardDefaults.cardColors(
                                            containerColor = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .padding(10.dp)
                                                .fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    "$rawName ➔ $targetName",
                                                    fontWeight = FontWeight.Bold,
                                                    style = HyperOsTheme.typography.bodySmall,
                                                    color = HyperOsTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    "Usage: ${bom.rawQuantityNeeded.toInt()} ➔ Yield: ${bom.producedRetailYield.toInt()} (Scrap: ${String.format(Locale.US, "%.1f", bom.wasteLossPercentage)}%)",
                                                    style = HyperOsTheme.typography.labelSmall,
                                                    color = HyperOsTheme.colorScheme.outline
                                                )
                                                if (bom.notes.isNotBlank()) {
                                                    Text(
                                                        bom.notes,
                                                        style = HyperOsTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                HeroOutlinedButton(
                                                    onClick = { applyBom(bom) },
                                                    size = HeroSize.Sm,
                                                    text = "Apply"
                                                )
                                                IconButton(
                                                    onClick = {
                                                        viewModel.deleteBomRecipe(bom.id) { success ->
                                                            if (success) Toast.makeText(context, "Recipe deleted", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier.minTouchTarget()
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete",
                                                        tint = HyperOsTheme.colorScheme.error,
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
                }
            }
        },
        confirmButton = {
            if (selectedTabIndex == 0) {
                HeroButton(
                    onClick = {
                        val raw = selectedRawProduct ?: return@HeroButton
                        val target = selectedTargetProduct ?: return@HeroButton

                        val combinedNotes = buildString {
                            if (packagingSizeStr.isNotBlank()) append("[Packaging: ${packagingSizeStr.trim()}] ")
                            if (productionNotes.isNotBlank()) append(productionNotes.trim())
                        }.trim()

                        isExecuting = true
                        viewModel.executeRepackagingProduction(
                            rawMaterialProductId = raw.id,
                            rawMaterialQtyUsed = rawUsage,
                            targetRetailProductId = target.id,
                            targetRetailQtyProduced = targetYield,
                            wasteLossQty = wasteLossQty,
                            retailSellingPrice = retailPrice,
                            saveAsBom = saveAsBomRecipe,
                            notes = combinedNotes
                        ) { success, msg, _ ->
                            isExecuting = false
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            if (success) {
                                onDismiss()
                            }
                        }
                    },
                    text = if (isExecuting) "Processing Batch..." else "Execute Production Run",
                    icon = Icons.Default.PrecisionManufacturing,
                    enabled = canExecute,
                    color = HeroColor.Primary,
                    modifier = Modifier.testTag("execute_production_btn")
                )
            } else {
                HeroTextButton(onClick = { selectedTabIndex = 0 }, text = "Back to Repack Batch")
            }
        },
        dismissButton = {
            HeroTextButton(onClick = onDismiss, enabled = !isExecuting, text = "Close")
        }
    )
}
