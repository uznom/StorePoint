package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveSectionHeader
import com.munzo.storepoint.ui.theme.HyperOsTheme
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun ProductCrudUomSection(
    isCigaretteOrCigar: Boolean,
    hasStick10s: Boolean,
    onHasStick10sChange: (Boolean) -> Unit,
    priceStick10sStr: String,
    onPriceStick10sChange: (String) -> Unit,
    barcode10s: String,
    onBarcode10sChange: (String) -> Unit,
    hasStick20s: Boolean,
    onHasStick20sChange: (Boolean) -> Unit,
    priceStick20sStr: String,
    onPriceStick20sChange: (String) -> Unit,
    barcode20s: String,
    onBarcode20sChange: (String) -> Unit,
    hasReam: Boolean,
    onHasReamChange: (Boolean) -> Unit,
    priceReamStr: String,
    onPriceReamChange: (String) -> Unit,
    barcodeReam: String,
    onBarcodeReamChange: (String) -> Unit,
    hasMasterCase: Boolean,
    onHasMasterCaseChange: (Boolean) -> Unit,
    priceMasterCaseStr: String,
    onPriceMasterCaseChange: (String) -> Unit,
    barcodeMasterCase: String,
    onBarcodeMasterCaseChange: (String) -> Unit,
    hasCustomUom: Boolean,
    onHasCustomUomChange: (Boolean) -> Unit,
    customUomName: String,
    onCustomUomNameChange: (String) -> Unit,
    customUomMultiplierStr: String,
    onCustomUomMultiplierChange: (String) -> Unit,
    customUomPriceStr: String,
    onCustomUomPriceChange: (String) -> Unit,
    barcodeCustomUom: String,
    onBarcodeCustomUomChange: (String) -> Unit,
    onRequestBarcodeScan: (target: String) -> Unit
) {
    val colorScheme = HyperOsTheme.colorScheme
    HeroDivider(modifier = Modifier.padding(vertical = 8.dp))

    ExpressiveSectionHeader(
        title = "Unit of Measurement Setup",
        icon = Icons.Default.Straighten
    )

    if (isCigaretteOrCigar) {
        Text(
            text = "Specify pricing for optional multi-unit packaging of Cigarettes/Cigars. Base unit is Stick/Piece.",
            style = HyperOsTheme.typography.bodySmall,
            color = colorScheme.outline
        )

        PackUomOptionCard(
            checked = hasStick10s,
            onCheckedChange = onHasStick10sChange,
            title = "Available in 10s Pack (10 sticks)",
            price = priceStick10sStr,
            onPriceChange = onPriceStick10sChange,
            priceLabel = "Price for 10s Pack",
            priceTestTag = "price_10s_input",
            barcode = barcode10s,
            onBarcodeChange = onBarcode10sChange,
            barcodeLabel = "10s Barcode Scanner Lookup",
            barcodeTestTag = "barcode_10s_input",
            scanContentDescription = "Scan 10s Barcode",
            onScanClick = { onRequestBarcodeScan("10s") }
        )

        Spacer(modifier = Modifier.height(4.dp))
        PackUomOptionCard(
            checked = hasStick20s,
            onCheckedChange = onHasStick20sChange,
            title = "Available in 20s Pack (20 sticks)",
            price = priceStick20sStr,
            onPriceChange = onPriceStick20sChange,
            priceLabel = "Price for 20s Pack",
            priceTestTag = "price_20s_input",
            barcode = barcode20s,
            onBarcodeChange = onBarcode20sChange,
            barcodeLabel = "20s Barcode Scanner Lookup",
            barcodeTestTag = "barcode_20s_input",
            scanContentDescription = "Scan 20s Barcode",
            onScanClick = { onRequestBarcodeScan("20s") }
        )

        Spacer(modifier = Modifier.height(4.dp))
        PackUomOptionCard(
            checked = hasReam,
            onCheckedChange = onHasReamChange,
            title = "Available in Ream / Carton (200 sticks)",
            price = priceReamStr,
            onPriceChange = onPriceReamChange,
            priceLabel = "Price for Ream",
            priceTestTag = "price_ream_input",
            barcode = barcodeReam,
            onBarcodeChange = onBarcodeReamChange,
            barcodeLabel = "Ream Barcode Scanner Lookup",
            barcodeTestTag = "barcode_ream_input",
            scanContentDescription = "Scan Ream Barcode",
            onScanClick = { onRequestBarcodeScan("ream") }
        )

        Spacer(modifier = Modifier.height(4.dp))
        PackUomOptionCard(
            checked = hasMasterCase,
            onCheckedChange = onHasMasterCaseChange,
            title = "Available in Master Case (10,000 sticks)",
            price = priceMasterCaseStr,
            onPriceChange = onPriceMasterCaseChange,
            priceLabel = "Price for Master Case",
            priceTestTag = "price_mastercase_input",
            barcode = barcodeMasterCase,
            onBarcodeChange = onBarcodeMasterCaseChange,
            barcodeLabel = "Master Case Barcode Scanner Lookup",
            barcodeTestTag = "barcode_master_input",
            scanContentDescription = "Scan Master Case Barcode",
            onScanClick = { onRequestBarcodeScan("master") }
        )
    } else {
        Text(
            text = "Optionally set up a custom bulk unit option (e.g. Box, Pack, Case, Case of 12) for this item.",
            style = HyperOsTheme.typography.bodySmall,
            color = colorScheme.outline
        )

        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeroCheckbox(checked = hasCustomUom, onCheckedChange = onHasCustomUomChange)
                    Text("Enable Custom Unit Option", style = HyperOsTheme.typography.bodyMedium, color = colorScheme.onSurface)
                }
                if (hasCustomUom) {
                    HeroInput(
                        value = customUomName,
                        onValueChange = onCustomUomNameChange,
                        label = { Text("UOM Name (e.g., Box, Case of 6)") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag("custom_uom_name_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HeroInput(
                        value = customUomMultiplierStr,
                        onValueChange = onCustomUomMultiplierChange,
                        label = { Text("Pieces Multiplier (e.g. 6 or 12)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag("custom_uom_multiplier_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HeroInput(
                        value = customUomPriceStr,
                        onValueChange = onCustomUomPriceChange,
                        label = { Text("Price for this Custom UOM") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag("custom_uom_price_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroInput(
                            value = barcodeCustomUom,
                            onValueChange = onBarcodeCustomUomChange,
                            label = { Text("Custom UOM Barcode Scanner") },
                            modifier = Modifier.weight(1f).testTag("barcode_custom_input"),
                            singleLine = true
                        )
                        IconButton(
                            onClick = { onRequestBarcodeScan("custom") },
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Custom UOM Barcode", tint = colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackUomOptionCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    price: String,
    onPriceChange: (String) -> Unit,
    priceLabel: String,
    priceTestTag: String,
    barcode: String,
    onBarcodeChange: (String) -> Unit,
    barcodeLabel: String,
    barcodeTestTag: String,
    scanContentDescription: String,
    onScanClick: () -> Unit
) {
    val colorScheme = HyperOsTheme.colorScheme
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeroCheckbox(checked = checked, onCheckedChange = onCheckedChange)
                Text(title, style = HyperOsTheme.typography.bodyMedium, color = colorScheme.onSurface)
            }
            if (checked) {
                HeroInput(
                    value = price,
                    onValueChange = onPriceChange,
                    label = { Text(priceLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).testTag(priceTestTag),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroInput(
                        value = barcode,
                        onValueChange = onBarcodeChange,
                        label = { Text(barcodeLabel) },
                        modifier = Modifier.weight(1f).testTag(barcodeTestTag),
                        singleLine = true
                    )
                    IconButton(
                        onClick = onScanClick,
                        modifier = Modifier.minTouchTarget()
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = scanContentDescription, tint = colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
