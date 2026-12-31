package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ProductVariant
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.expressiveCard
import com.munzo.storepoint.ui.theme.expressiveGlassCard
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.tactileBounce
import com.munzo.storepoint.util.ScannerAudioHelper
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale

@Composable
fun ProductVariantsDialog(
    product: Product,
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val colorScheme = HyperOsTheme.colorScheme
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val allVariants by viewModel.allProductVariants.collectAsStateWithLifecycle()
    val curr = storeConfig?.currencySymbol ?: "₱"

    val productVariants = remember(allVariants, product.id) {
        allVariants.filter { it.productId == product.id }
    }

    var isAddingOrEditing by remember { mutableStateOf(false) }
    var editingVariantId by remember { mutableIntStateOf(0) }
    var variantNameInput by remember { mutableStateOf("") }
    var uomNameInput by remember { mutableStateOf("pc") }
    var multiplierInput by remember { mutableStateOf("1") }
    var priceInput by remember { mutableStateOf("") }
    var costInput by remember { mutableStateOf("") }
    var barcodeInput by remember { mutableStateOf("") }
    var stockCountInput by remember { mutableStateOf("0") }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    fun resetForm() {
        editingVariantId = 0
        variantNameInput = ""
        uomNameInput = "pc"
        multiplierInput = "1"
        priceInput = ""
        costInput = ""
        barcodeInput = ""
        stockCountInput = "0"
        isAddingOrEditing = false
        showBarcodeScanner = false
    }

    fun startEdit(variant: ProductVariant) {
        editingVariantId = variant.id
        variantNameInput = variant.variantName
        uomNameInput = variant.uomName
        multiplierInput = variant.multiplier.toString()
        priceInput = String.format(Locale.US, "%.2f", variant.price)
        costInput = String.format(Locale.US, "%.2f", variant.cost)
        barcodeInput = variant.barcode
        stockCountInput = variant.stockCount.toString()
        isAddingOrEditing = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f)
                .imePadding()
                .expressiveGlassCard(cornerRadius = 28.dp),
            shape = HyperOsSquircleShape(28.dp),
            color = colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.minTouchTarget()) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = colorScheme.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            "Variants & UOM",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${product.name} (Base: $curr${String.format(currentLocale, "%.2f", product.price)})",
                            style = HyperOsTheme.typography.bodySmall,
                            color = colorScheme.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isAddingOrEditing) {
                        HeroButton(
                            onClick = {
                                resetForm()
                                isAddingOrEditing = true
                            },
                            text = "Add Variant",
                            icon = Icons.Default.Add,
                            modifier = Modifier.padding(end = 8.dp).testTag("add_variant_btn")
                        )
                    }
                }
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    if (isAddingOrEditing) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hyperOsOverscrollVertical()
                                .verticalScroll(rememberScrollState())
                                .background(colorScheme.surfaceVariant.copy(alpha = 0.3f), HyperOsSquircleShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                if (editingVariantId == 0) "Create New Product Variant" else "Edit Product Variant",
                                style = HyperOsTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Packaging Size Presets:", style = HyperOsTheme.typography.labelSmall, color = colorScheme.outline)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .hyperOsOverscrollHorizontal()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        Triple("Tingi (1s)", "tingi", "1"),
                                        Triple("6-Pack", "pack", "6"),
                                        Triple("12-Pack (Dozen)", "pack", "12"),
                                        Triple("Box (24s)", "box", "24")
                                    ).forEach { (label, uom, mult) ->
                                        HeroChip(
                                            text = label,
                                            color = HeroColor.Default,
                                            variant = HeroChipVariant.Flat,
                                            onClick = {
                                                variantNameInput = if (label == "Box (24s)") "Case / Box (24s)" else label
                                                uomNameInput = uom
                                                multiplierInput = mult
                                            }
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Volume & Portion Sizing Presets:", style = HyperOsTheme.typography.labelSmall, color = colorScheme.outline)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .hyperOsOverscrollHorizontal()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        Triple("Small", "pc", 1),
                                        Triple("Medium", "pc", 1),
                                        Triple("Large", "pc", 1),
                                        Triple("250ml", "bottle", 1),
                                        Triple("500ml", "bottle", 1),
                                        Triple("1 Liter", "bottle", 1),
                                        Triple("1.5L", "bottle", 1)
                                    ).forEach { (sizeLabel, uom, mult) ->
                                        HeroChip(
                                            text = sizeLabel,
                                            color = HeroColor.Default,
                                            variant = HeroChipVariant.Flat,
                                            onClick = {
                                                variantNameInput = sizeLabel
                                                uomNameInput = uom
                                                multiplierInput = mult.toString()
                                            }
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Flavor Presets:", style = HyperOsTheme.typography.labelSmall, color = colorScheme.outline)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .hyperOsOverscrollHorizontal()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Original", "Spicy", "Cheese", "BBQ", "Sour Cream", "Sweet Chili").forEach { flavor ->
                                        HeroChip(
                                            text = flavor,
                                            color = HeroColor.Default,
                                            variant = HeroChipVariant.Flat,
                                            onClick = {
                                                variantNameInput = flavor
                                                uomNameInput = "pc"
                                                multiplierInput = "1"
                                            }
                                        )
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                HeroInput(
                                    value = variantNameInput,
                                    onValueChange = { variantNameInput = it },
                                    label = { Text("Variant Name (e.g. 1L Bottle, Spicy, 6-Pack)") },
                                    modifier = Modifier.weight(1.5f).testTag("variant_name_input"),
                                    singleLine = true
                                )
                                HeroInput(
                                    value = uomNameInput,
                                    onValueChange = { uomNameInput = it },
                                    label = { Text("UOM (pc, pack, kg, bottle)") },
                                    modifier = Modifier.weight(1f).testTag("variant_uom_input"),
                                    singleLine = true
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                HeroInput(
                                    value = multiplierInput,
                                    onValueChange = { multiplierInput = it },
                                    label = { Text("Stock Multiplier") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("variant_multiplier_input"),
                                    singleLine = true
                                )
                                HeroInput(
                                    value = stockCountInput,
                                    onValueChange = { stockCountInput = it },
                                    label = { Text("Variant Stock Count") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("variant_stock_input"),
                                    singleLine = true
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                HeroInput(
                                    value = priceInput,
                                    onValueChange = { priceInput = it },
                                    label = { Text("Selling Price ($curr)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("variant_price_input"),
                                    singleLine = true
                                )
                                HeroInput(
                                    value = costInput,
                                    onValueChange = { costInput = it },
                                    label = { Text("Cost Price ($curr)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("variant_cost_input"),
                                    singleLine = true
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HeroInput(
                                    value = barcodeInput,
                                    onValueChange = { barcodeInput = it },
                                    label = { Text("Variant Barcode (Optional - scan directly on POS)") },
                                    modifier = Modifier.weight(1f).testTag("variant_barcode_input"),
                                    singleLine = true
                                )
                                Surface(
                                    onClick = { showBarcodeScanner = true },
                                    shape = CircleShape,
                                    color = colorScheme.primary,
                                    modifier = Modifier
                                        .minTouchTarget()
                                        .testTag("variant_barcode_scan_btn")
                                ) {
                                    Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Variant Barcode", tint = colorScheme.onPrimary)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeroTextButton(onClick = { resetForm() }, text = "Cancel")
                                Spacer(modifier = Modifier.width(8.dp))
                                HeroButton(
                                    onClick = {
                                        val vName = variantNameInput.trim()
                                        val mult = multiplierInput.toIntOrNull() ?: 1
                                        val prc = priceInput.toDoubleOrNull() ?: 0.0
                                        val cst = costInput.toDoubleOrNull() ?: 0.0
                                        val stk = stockCountInput.toIntOrNull() ?: 0
                                        if (vName.isBlank() || prc <= 0.0) {
                                            Toast.makeText(context, "Please enter a variant name and valid price.", Toast.LENGTH_SHORT).show()
                                            return@HeroButton
                                        }

                                        val variant = ProductVariant(
                                            id = editingVariantId,
                                            productId = product.id,
                                            variantName = vName,
                                            uomName = uomNameInput.trim().ifBlank { "pc" },
                                            multiplier = mult.coerceAtLeast(1),
                                            price = prc,
                                            cost = cst,
                                            barcode = barcodeInput.trim(),
                                            stockCount = stk
                                        )

                                        viewModel.saveProductVariant(variant) {
                                            Toast.makeText(context, "Variant saved successfully!", Toast.LENGTH_SHORT).show()
                                            resetForm()
                                        }
                                    },
                                    text = "Save Variant",
                                    modifier = Modifier.testTag("save_variant_submit_btn")
                                )
                            }
                        }
                    } else {
                        if (productVariants.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Layers, contentDescription = null, tint = colorScheme.outline, modifier = Modifier.size(56.dp))
                                    Text("No custom variants configured for this product.", style = HyperOsTheme.typography.bodyMedium, color = colorScheme.outline)
                                    Text("Tap '+ Add Variant' to configure tingi, flavors, multi-packs, or sizing.", style = HyperOsTheme.typography.bodySmall, color = colorScheme.outline)
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .hyperOsOverscrollVertical(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(productVariants) { variant ->
                                    HeroCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .expressiveCard(cornerRadius = 20.dp)
                                            .tactileBounce(),
                                        shape = HyperOsSquircleShape(20.dp),
                                        colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
                                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(
                                                        variant.variantName,
                                                        fontWeight = FontWeight.Bold,
                                                        style = HyperOsTheme.typography.bodyLarge,
                                                        color = colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = colorScheme.secondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = "Stock: ${variant.stockCount}",
                                                            style = HyperOsTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    "Deducts ${variant.multiplier} base units • UOM: ${variant.uomName}",
                                                    style = HyperOsTheme.typography.bodySmall,
                                                    color = colorScheme.outline,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (variant.barcode.isNotBlank()) {
                                                    Text(
                                                        "Barcode: ${variant.barcode}",
                                                        style = HyperOsTheme.typography.labelSmall,
                                                        color = colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .background(colorScheme.surfaceVariant.copy(alpha = 0.5f), CircleShape)
                                                        .padding(horizontal = 2.dp)
                                                ) {
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.updateVariantStock(variant.id, (variant.stockCount - 1).coerceAtLeast(0))
                                                        },
                                                        modifier = Modifier
                                                            .minTouchTarget()
                                                            .testTag("variant_stock_dec_${variant.id}")
                                                    ) {
                                                        Icon(Icons.Default.Remove, contentDescription = "Decrease stock", tint = colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                                    }
                                                    Text(
                                                        "${variant.stockCount}",
                                                        fontWeight = FontWeight.Bold,
                                                        style = HyperOsTheme.typography.bodyMedium,
                                                        color = colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 2.dp)
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.updateVariantStock(variant.id, variant.stockCount + 1)
                                                        },
                                                        modifier = Modifier
                                                            .minTouchTarget()
                                                            .testTag("variant_stock_inc_${variant.id}")
                                                    ) {
                                                        Icon(Icons.Default.Add, contentDescription = "Increase stock", tint = colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                                    }
                                                }

                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        "$curr${String.format(currentLocale, "%.2f", variant.price)}",
                                                        fontWeight = FontWeight.Black,
                                                        style = HyperOsTheme.typography.titleMedium,
                                                        color = colorScheme.primary,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                    if (variant.cost > 0.0) {
                                                        Text(
                                                            "Cost: $curr${String.format(currentLocale, "%.2f", variant.cost)}",
                                                            style = HyperOsTheme.typography.labelSmall,
                                                            color = colorScheme.outline
                                                        )
                                                    }
                                                }

                                                IconButton(onClick = { startEdit(variant) }, modifier = Modifier.minTouchTarget()) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Variant", tint = colorScheme.outline)
                                                }

                                                IconButton(
                                                    onClick = {
                                                        viewModel.deleteProductVariant(variant.id) {
                                                            Toast.makeText(context, "Variant deleted.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier.minTouchTarget()
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete Variant", tint = colorScheme.error)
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

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "Scan Variant Barcode",
            instruction = "Align the variant product barcode in the scanner window.",
            onBarcodeScanned = { code ->
                barcodeInput = code
                showBarcodeScanner = false
                ScannerAudioHelper.playScanBeep("VariantsDialog")
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}
