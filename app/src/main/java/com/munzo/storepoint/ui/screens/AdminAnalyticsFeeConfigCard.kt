package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale

@Composable
internal fun AnalyticsDigitalFeeConfigCard(
    storeConfig: StoreConfig,
    curr: String,
    viewModel: StorePointViewModel?
) {
    val colorScheme = HyperOsTheme.colorScheme
    var showEditFeesDialog by remember { mutableStateOf(false) }
    var editLoadFee by remember(storeConfig) { mutableStateOf(String.format(Locale.US, "%.2f", storeConfig.loadServiceFee)) }
    var editGcashFee by remember(storeConfig) { mutableStateOf(String.format(Locale.US, "%.2f", storeConfig.gcashServiceFee)) }
    var editMayaFee by remember(storeConfig) { mutableStateOf(String.format(Locale.US, "%.2f", storeConfig.mayaServiceFee)) }
    var editMayaBankFee by remember(storeConfig) { mutableStateOf(String.format(Locale.US, "%.2f", storeConfig.mayaBankFee)) }

    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = HyperOsCardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        shape = HyperOsSquircleShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primary.copy(alpha = 0.15f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PriceChange,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Digital Service Fee Configuration",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Custom fee tuning for GCash tiers, Maya transfers & prepaid load",
                            style = HyperOsTheme.typography.bodySmall,
                            color = colorScheme.outline
                        )
                    }
                }

                HeroButton(
                    onClick = {
                        editLoadFee = String.format(Locale.US, "%.2f", storeConfig.loadServiceFee)
                        editGcashFee = String.format(Locale.US, "%.2f", storeConfig.gcashServiceFee)
                        editMayaFee = String.format(Locale.US, "%.2f", storeConfig.mayaServiceFee)
                        editMayaBankFee = String.format(Locale.US, "%.2f", storeConfig.mayaBankFee)
                        showEditFeesDialog = true
                    },
                    modifier = Modifier.testTag("edit_digital_fees_btn"),
                    text = "Tune Fees",
                    icon = Icons.Default.Edit,
                    color = HeroColor.Primary,
                    variant = HeroButtonVariant.Flat,
                    size = HeroSize.Sm
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeeSummaryPill(
                    title = "Prepaid Load",
                    amount = "$curr${String.format(Locale.US, "%.2f", storeConfig.loadServiceFee)}",
                    caption = "per load transaction",
                    modifier = Modifier.weight(1f)
                )
                FeeSummaryPill(
                    title = "GCash Tier Fee",
                    amount = "$curr${String.format(Locale.US, "%.2f", storeConfig.gcashServiceFee)}",
                    caption = "per ${curr}1,000 bracket",
                    modifier = Modifier.weight(1f)
                )
                FeeSummaryPill(
                    title = "Maya Transfer Fee",
                    amount = "$curr${String.format(Locale.US, "%.2f", storeConfig.mayaServiceFee)}",
                    caption = "Bank: $curr${String.format(Locale.US, "%.2f", storeConfig.mayaBankFee)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showEditFeesDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showEditFeesDialog = false },
            adaptiveSheetOnCompact = true,
            icon = {
                Icon(
                    imageVector = Icons.Default.PriceChange,
                    contentDescription = null,
                    tint = colorScheme.primary
                )
            },
            title = { Text("Tune Digital Service Charges", style = ExpressiveType.headlineSmall, color = colorScheme.onSurface) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Set default store convenience fees for mobile load, GCash brackets, and Maya transfers.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )

                    HeroInput(
                        value = editLoadFee,
                        onValueChange = { editLoadFee = it },
                        label = { Text("Prepaid Load Charge ($curr)") },
                        supportingText = { Text("Default customer surcharge (e.g. ${curr}2.00 on ${curr}20 load)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_load_fee_input")
                    )

                    HeroInput(
                        value = editGcashFee,
                        onValueChange = { editGcashFee = it },
                        label = { Text("GCash Service Charge ($curr)") },
                        supportingText = { Text("Base rate per ${curr}1,000 tier (e.g. ${curr}10.00)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_gcash_fee_input")
                    )

                    HeroInput(
                        value = editMayaFee,
                        onValueChange = { editMayaFee = it },
                        label = { Text("Maya Service Charge ($curr)") },
                        supportingText = { Text("Base store convenience fee (e.g. ${curr}10.00)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_maya_fee_input")
                    )

                    HeroInput(
                        value = editMayaBankFee,
                        onValueChange = { editMayaBankFee = it },
                        label = { Text("Maya Cash-In Bank Fee ($curr)") },
                        supportingText = { Text("Partner bank transfer surcharge (e.g. ${curr}15.00)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_maya_bank_fee_input")
                    )
                }
            },
            confirmButton = {
                HeroButton(
                    onClick = {
                        val lFee = editLoadFee.toDoubleOrNull() ?: 2.0
                        val gFee = editGcashFee.toDoubleOrNull() ?: 10.0
                        val mFee = editMayaFee.toDoubleOrNull() ?: 10.0
                        val mbFee = editMayaBankFee.toDoubleOrNull() ?: 15.0
                        viewModel?.updateDigitalServiceFees(lFee, gFee, mFee, mbFee)
                        showEditFeesDialog = false
                    },
                    modifier = Modifier.testTag("save_service_fees_btn"),
                    text = "Save Charges",
                    color = HeroColor.Primary,
                    variant = HeroButtonVariant.Solid,
                    size = HeroSize.Md
                )
            },
            dismissButton = {
                HeroTextButton(onClick = { showEditFeesDialog = false }, text = "Cancel")
            }
        )
    }
}

@Composable
private fun FeeSummaryPill(
    title: String,
    amount: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = HyperOsTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = HyperOsSquircleShape(16.dp),
        color = colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(
                amount,
                style = ExpressiveType.titleSmall.tabular,
                color = colorScheme.onSurface
            )
            Text(caption, style = HyperOsTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
        }
    }
}
