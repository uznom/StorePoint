package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import java.util.Locale

@Composable
fun CashierVariantPickerDialog(
    product: Product,
    curr: String,
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val allProductVariants by viewModel.allProductVariants.collectAsState()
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.variant_picker_title),
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Stock & Quantity Stepper bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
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
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (product.trackInventory) {
                                    "Stock: ${product.stockCount} $baseUnitLabel"
                                } else {
                                    "Non-tracked service item"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    if (selectedQty > 1) {
                                        tactile.perform(TactileHapticRole.CartAdjust)
                                        selectedQty--
                                    }
                                },
                                enabled = selectedQty > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("variant_qty_dec")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                            }
                            Text(
                                text = "$selectedQty",
                                style = MaterialTheme.typography.titleMedium.tabular,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .testTag("variant_qty_value")
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    tactile.perform(TactileHapticRole.CartAdjust)
                                    selectedQty++
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("variant_qty_inc")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                            }
                        }
                    }
                }

                // Variant / UOM Option Cards
                for (opt in uomOptions) {
                    val matchedVariant = productVariants.find {
                        it.variantName == opt.name && it.multiplier == opt.multiplier
                    }
                    val neededBaseUnits = opt.multiplier * selectedQty
                    val hasEnoughStock = !product.trackInventory || product.stockCount >= neededBaseUnits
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
                        colors = CardDefaults.cardColors(
                            containerColor = if (!hasEnoughStock) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            } else if (matchedVariant?.isDefault == true) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = BorderStroke(
                            width = if (matchedVariant?.isDefault == true && hasEnoughStock) 1.5.dp else 1.dp,
                            color = when {
                                !hasEnoughStock -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                                matchedVariant?.isDefault == true -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        )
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
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (hasEnoughStock) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (matchedVariant?.isDefault == true) {
                                        HeroChip(
                                            text = "Default",
                                            color = HeroColor.Primary,
                                            variant = HeroChipVariant.Flat
                                        )
                                    }
                                }
                                if (opt.multiplier > 1 || selectedQty > 1) {
                                    Text(
                                        text = "Deducts $neededBaseUnits $baseUnitLabel (${opt.multiplier}x × $selectedQty)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (matchedVariant?.barcode?.isNotBlank() == true) {
                                    Text(
                                        text = "SKU/Barcode: ${matchedVariant.barcode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                if (!hasEnoughStock) {
                                    Text(
                                        text = "Insufficient stock (needs $neededBaseUnits $baseUnitLabel)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$curr${String.format(Locale.getDefault(), "%.2f", opt.price)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleMedium.tabular,
                                    color = if (hasEnoughStock) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                                if (selectedQty > 1) {
                                    Text(
                                        text = "Total $curr${String.format(Locale.getDefault(), "%.2f", totalLinePrice)}",
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
