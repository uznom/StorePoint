package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun CashierVariantPickerDialog(
    product: Product,
    curr: String,
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val currentLocale = LocalLocale.current.platformLocale
    val allProductVariants by viewModel.allProductVariants.collectAsStateWithLifecycle()
    val productVariants = remember(allProductVariants, product.id) {
        allProductVariants.filter { it.productId == product.id }
    }
    val uomOptions = remember(
        product.id, product.price, product.hasCustomUom, product.hasStick10s,
        product.hasStick20s, product.hasReam, product.hasMasterCase, productVariants
    ) {
        viewModel.getActiveUomsForProduct(product)
    }

    var selectedQty by remember(product.id) { mutableIntStateOf(1) }
    val baseUnitLabel = product.baseUom.ifBlank { "pcs" }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.variant_picker_title)
                )
                Text(
                    text = product.name,
                    style = HyperOsTheme.typography.bodySmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Stock & Quantity Stepper bar
                Surface(
                    shape = HyperOsSquircleShape(16.dp),
                    color = HyperOsTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quantity to Add",
                                style = HyperOsTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (product.trackInventory) {
                                    "Stock: ${product.stockCount} $baseUnitLabel"
                                } else {
                                    "Non-tracked service item"
                                },
                                style = HyperOsTheme.typography.labelSmall,
                                color = HyperOsTheme.colorScheme.primary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (selectedQty > 1) {
                                        tactile.perform(TactileHapticRole.CartAdjust)
                                        selectedQty--
                                    }
                                },
                                enabled = selectedQty > 1,
                                shape = CircleShape,
                                color = if (selectedQty > 1) {
                                    HyperOsTheme.colorScheme.secondaryContainer
                                } else {
                                    HyperOsTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .minTouchTarget()
                                    .testTag("variant_qty_dec")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease quantity",
                                    tint = if (selectedQty > 1) {
                                        HyperOsTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        HyperOsTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Text(
                                text = "$selectedQty",
                                style = HyperOsTheme.typography.titleMedium.tabular,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .testTag("variant_qty_value")
                            )
                            Surface(
                                onClick = {
                                    tactile.perform(TactileHapticRole.CartAdjust)
                                    selectedQty++
                                },
                                shape = CircleShape,
                                color = HyperOsTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .minTouchTarget()
                                    .testTag("variant_qty_inc")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase quantity",
                                    tint = HyperOsTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // Variant / UOM Option Cards
                for (opt in uomOptions) {
                    val matchedVariant = opt.variantId?.let { id ->
                        productVariants.find { it.id == id }
                    } ?: productVariants.find {
                        it.variantName == opt.name && it.multiplier == opt.multiplier
                    }
                    val tracksOwnStock = (opt.variantStock ?: matchedVariant?.stockCount ?: 0) > 0
                    val variantStockAvailable = opt.variantStock ?: matchedVariant?.stockCount ?: 0
                    val neededBaseUnits = opt.multiplier * selectedQty
                    val hasEnoughStock = !product.trackInventory || if (tracksOwnStock) {
                        variantStockAvailable >= selectedQty
                    } else {
                        product.stockCount >= neededBaseUnits
                    }
                    val totalLinePrice = opt.price * selectedQty

                    HeroCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasEnoughStock) {
                                tactile.perform(TactileHapticRole.ScanSuccess)
                                viewModel.selectCartUom(product.id, opt)
                                viewModel.addToCart(product, selectedQty)
                                viewModel.playBeep()
                                onDismiss()
                            }
                            .testTag("variant_pick_${opt.name.replace(" ", "_")}"),
                        colors = HyperOsCardDefaults.cardColors(
                            containerColor = if (!hasEnoughStock) {
                                HyperOsTheme.colorScheme.surfaceContainer
                            } else if (matchedVariant?.isDefault == true) {
                                HyperOsTheme.colorScheme.primaryContainer
                            } else {
                                HyperOsTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = if (!hasEnoughStock || matchedVariant?.isDefault == true) {
                            BorderStroke(
                                width = if (matchedVariant?.isDefault == true && hasEnoughStock) 1.5.dp else 1.dp,
                                color = if (!hasEnoughStock) HyperOsTheme.colorScheme.error.copy(alpha = 0.4f)
                                else HyperOsTheme.colorScheme.primary
                            )
                        } else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = opt.name,
                                        fontWeight = FontWeight.Bold,
                                        style = HyperOsTheme.typography.bodyMedium,
                                        color = if (hasEnoughStock) HyperOsTheme.colorScheme.onSurface
                                        else HyperOsTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (matchedVariant?.isDefault == true) {
                                        HeroChip(
                                            text = "Default",
                                            color = HeroColor.Primary,
                                            variant = HeroChipVariant.Flat
                                        )
                                    }
                                    if (tracksOwnStock) {
                                        HeroChip(
                                            text = "Stock: $variantStockAvailable",
                                            color = if (hasEnoughStock) HeroColor.Success else HeroColor.Danger,
                                            variant = HeroChipVariant.Flat
                                        )
                                    }
                                }
                                if (tracksOwnStock) {
                                    Text(
                                        text = "Deducts $selectedQty from variant stock ($variantStockAvailable available)",
                                        style = HyperOsTheme.typography.labelSmall,
                                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (opt.multiplier > 1 || selectedQty > 1) {
                                    Text(
                                        text = "Deducts $neededBaseUnits $baseUnitLabel (${opt.multiplier}x × $selectedQty)",
                                        style = HyperOsTheme.typography.labelSmall,
                                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (matchedVariant?.barcode?.isNotBlank() == true) {
                                    Text(
                                        text = "SKU/Barcode: ${matchedVariant.barcode}",
                                        style = HyperOsTheme.typography.labelSmall,
                                        color = HyperOsTheme.colorScheme.outline
                                    )
                                }
                                if (!hasEnoughStock) {
                                    Text(
                                        text = if (tracksOwnStock) {
                                            "Insufficient variant stock (needs $selectedQty, have $variantStockAvailable)"
                                        } else {
                                            "Insufficient stock (needs $neededBaseUnits $baseUnitLabel)"
                                        },
                                        style = HyperOsTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = HyperOsTheme.colorScheme.error
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$curr${String.format(currentLocale, "%.2f", opt.price)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = HyperOsTheme.typography.titleMedium.tabular,
                                    color = if (hasEnoughStock) HyperOsTheme.colorScheme.primary
                                    else HyperOsTheme.colorScheme.outline
                                )
                                if (selectedQty > 1) {
                                    Text(
                                        text = "Total $curr${String.format(currentLocale, "%.2f", totalLinePrice)}",
                                        style = HyperOsTheme.typography.labelSmall.tabular,
                                        fontWeight = FontWeight.SemiBold,
                                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            HeroTextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
