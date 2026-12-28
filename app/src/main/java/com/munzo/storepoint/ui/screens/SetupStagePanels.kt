package com.munzo.storepoint.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroCardHeader
import com.munzo.storepoint.ui.components.HeroCheckbox
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.DatabaseBackupManager
import java.io.File
import java.util.Locale

/**
 * Stage 1 of Initial Setup: Store Identity & Live Receipt Header Preview.
 */
@Composable
fun SetupStageStorePanel(
    context: Context,
    viewModel: StorePointViewModel,
    formData: SetupFormData,
    onUpdate: (SetupFormData) -> Unit,
    existingBackupFile: File?,
    existingBackupMeta: DatabaseBackupManager.BackupMetadata?,
    showRestoreDismissed: Boolean,
    onDismissRestore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        HeroCardHeader(
            title = stringResource(R.string.setup_stage1_title),
            subtitle = stringResource(R.string.setup_stage1_subtitle),
            icon = Icons.Default.Store,
            iconColor = MaterialTheme.colorScheme.primary
        )

        if (existingBackupMeta != null && !showRestoreDismissed) {
            SetupExistingBackupBanner(
                context = context,
                viewModel = viewModel,
                existingBackupMeta = existingBackupMeta,
                existingBackupFile = existingBackupFile,
                onDismiss = onDismissRestore
            )
        }

        HeroInput(
            value = formData.storeName,
            onValueChange = { onUpdate(formData.copy(storeName = it)) },
            label = { Text(stringResource(R.string.setup_store_name_label)) },
            placeholder = { Text(stringResource(R.string.setup_store_name_placeholder)) },
            supportingText = { Text(stringResource(R.string.setup_store_name_helper)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Store,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("store_name_input"),
            singleLine = true,
            shape = HeroUITheme.radius.md
        )

        // Live miniature customer receipt preview card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveLargeIncreasedShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.setup_receipt_preview_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Text(
                    text = formData.storeName.trim().ifEmpty { stringResource(R.string.setup_store_name_placeholder) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "OFFICIAL RETAIL RECEIPT · TERMINAL #01",
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Sample Item × 1",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formData.currencySymbol}100.00",
                        style = MaterialTheme.typography.bodySmall.tabular,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Stage 2 of Initial Setup: Region, Currency, Tax Label & Inclusive/Exclusive Tax Configuration.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupStageTaxPanel(
    formData: SetupFormData,
    onUpdate: (SetupFormData) -> Unit
) {
    val tactile = rememberTactileFeedback()
    val isTaxNone = com.munzo.storepoint.data.RegionCatalog.isTaxNone(formData.taxLabel)
    val parsedTax = if (isTaxNone) 0.0 else SetupStageValidator.parseNonNegativeDouble(formData.taxPercentageStr)
    val effectiveTax = com.munzo.storepoint.data.RegionCatalog.effectiveTaxRate(parsedTax ?: 0.0, formData.taxLabel)
    val taxInvalid = !isTaxNone && formData.taxPercentageStr.isNotBlank() && (parsedTax == null || parsedTax > 100.0)
    val taxSample = SetupStageValidator.computeTaxSample(
        amount = 100.0,
        taxPercent = effectiveTax,
        isTaxInclusive = formData.isTaxInclusive
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        HeroCardHeader(
            title = "Region, Currency & Tax",
            subtitle = "Choose your country, operating currency, tax label, and pricing mode",
            icon = Icons.Default.Paid,
            iconColor = MaterialTheme.colorScheme.primary
        )

        // Country / Region selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Country / Region",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.munzo.storepoint.data.RegionCatalog.REGIONS.forEach { region ->
                    val selected = formData.countryCode.equals(region.countryCode, ignoreCase = true)
                    com.munzo.storepoint.ui.components.HeroFilterChip(
                        selected = selected,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            val rateText = if (region.defaultTaxRate == 0.0) "0"
                            else String.format(Locale.US, "%.2f", region.defaultTaxRate).removeSuffix(".00")
                            onUpdate(
                                formData.copy(
                                    countryCode = region.countryCode,
                                    currencySymbol = region.defaultCurrencySymbol,
                                    taxLabel = region.defaultTaxLabel,
                                    taxPercentageStr = rateText,
                                    isTaxInclusive = region.defaultTaxInclusive,
                                    hasGCash = if (region.usesLocalDigitalWalletsByDefault) formData.hasGCash else false,
                                    hasMaya = if (region.usesLocalDigitalWalletsByDefault) formData.hasMaya else false,
                                    hasLoad = if (region.usesLocalDigitalWalletsByDefault) formData.hasLoad else false
                                )
                            )
                        },
                        label = { Text(region.displayName, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("region_chip_${region.countryCode}")
                    )
                }
            }
        }

        // Currency selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("currency_selector_input"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.setup_currency_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.munzo.storepoint.data.RegionCatalog.CURRENCIES.forEach { currency ->
                    val selected = formData.currencySymbol == currency.symbol
                    com.munzo.storepoint.ui.components.HeroFilterChip(
                        selected = selected,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            onUpdate(formData.copy(currencySymbol = currency.symbol))
                        },
                        label = {
                            Text(
                                text = "${currency.symbol.trim()} ${currency.code}",
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("currency_chip_${currency.code}")
                    )
                }
            }
        }

        // Tax Label selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Tax Label",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.munzo.storepoint.data.RegionCatalog.TAX_LABELS.forEach { label ->
                    val selected = formData.taxLabel.equals(label, ignoreCase = true)
                    com.munzo.storepoint.ui.components.HeroFilterChip(
                        selected = selected,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            val updatedRate = if (com.munzo.storepoint.data.RegionCatalog.isTaxNone(label)) {
                                "0"
                            } else if (formData.taxPercentageStr == "0" || formData.taxPercentageStr == "0.0") {
                                val r = com.munzo.storepoint.data.RegionCatalog.regionByCode(formData.countryCode).defaultTaxRate
                                if (r > 0.0) String.format(Locale.US, "%.2f", r).removeSuffix(".00") else "10"
                            } else {
                                formData.taxPercentageStr
                            }
                            onUpdate(formData.copy(taxLabel = label, taxPercentageStr = updatedRate))
                        },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tax_label_chip_${label.lowercase(Locale.US).replace(' ', '_')}")
                    )
                }
            }
        }

        // Tax Rate & Mode (hidden / disabled when None)
        if (!isTaxNone) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pricing Tax Mode",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(true to "Inclusive (in tag price)", false to "Exclusive (added at checkout)").forEach { (inclusive, title) ->
                        val selected = formData.isTaxInclusive == inclusive
                        com.munzo.storepoint.ui.components.HeroFilterChip(
                            selected = selected,
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                onUpdate(formData.copy(isTaxInclusive = inclusive))
                            },
                            label = { Text(title, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(if (inclusive) "tax_mode_inclusive" else "tax_mode_exclusive")
                        )
                    }
                }
            }

            HeroInput(
                value = formData.taxPercentageStr,
                onValueChange = { input ->
                    if (input.length <= 6 && input.all { it.isDigit() || it == '.' }) {
                        onUpdate(formData.copy(taxPercentageStr = input))
                    }
                },
                label = { Text("${formData.taxLabel} Rate (%)") },
                supportingText = {
                    Text(
                        text = if (taxInvalid) {
                            "Enter a valid percentage between 0 and 100."
                        } else if (formData.isTaxInclusive) {
                            "Tax embedded inside shelf prices (e.g., 12% PH VAT, 10% AU GST)"
                        } else {
                            "Tax added on top of shelf prices at checkout (e.g., 8% US Sales Tax)"
                        }
                    )
                },
                isError = taxInvalid,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Percent,
                        contentDescription = null,
                        tint = if (taxInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tax_percentage_input"),
                singleLine = true,
                shape = HeroUITheme.radius.md
            )
        }

        // Live Tax Sample Calculation Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveLargeIncreasedShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isTaxNone || effectiveTax <= 0.0 -> "Tax-Exempt Preview (${formData.currencySymbol}100.00 Sale)"
                            formData.isTaxInclusive -> "Inclusive Tax Preview (${formData.currencySymbol}100.00 Tag)"
                            else -> "Exclusive Tax Preview (${formData.currencySymbol}100.00 Tag)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HeroChip(
                        text = if (isTaxNone || effectiveTax <= 0.0) {
                            "No Tax"
                        } else {
                            "${String.format(Locale.US, "%.1f", effectiveTax)}% ${formData.taxLabel}"
                        },
                        color = HeroColor.Primary,
                        variant = HeroChipVariant.Flat
                    )
                }

                VatBreakdownRow(
                    label = if (isTaxNone || effectiveTax <= 0.0) "Non-Taxable Subtotal" else "Net Taxable Amount",
                    value = "${formData.currencySymbol}${String.format(Locale.US, "%.2f", taxSample.netAmount)}"
                )
                if (!isTaxNone && effectiveTax > 0.0) {
                    VatBreakdownRow(
                        label = "${formData.taxLabel} (${if (formData.isTaxInclusive) "Included" else "Added"})",
                        value = "${formData.currencySymbol}${String.format(Locale.US, "%.2f", taxSample.vatAmount)}"
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                VatBreakdownRow(
                    label = "Customer Pays (Total)",
                    value = "${formData.currencySymbol}${String.format(Locale.US, "%.2f", taxSample.grossAmount)}",
                    emphasized = true
                )
            }
        }
    }
}

@Composable
private fun VatBreakdownRow(
    label: String,
    value: String,
    emphasized: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal,
            color = if (emphasized) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabular,
            fontWeight = if (emphasized) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (emphasized) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

/**
 * Stage 3 of Initial Setup: Digital Services (GCash, Maya, Prepaid Load) & Fee Tuning.
 */
@Composable
fun SetupStageServicesPanel(
    formData: SetupFormData,
    isExpanded: Boolean,
    onUpdate: (SetupFormData) -> Unit
) {
    val currency = formData.currencySymbol
    val reduceMotion = LocalReduceMotion.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HeroCardHeader(
            title = stringResource(R.string.setup_stage3_title),
            subtitle = stringResource(R.string.setup_stage3_subtitle),
            icon = Icons.Default.AccountBalanceWallet,
            iconColor = MaterialTheme.colorScheme.primary
        )

        ServiceToggleCard(
            title = "GCash Retailing",
            subtitle = "Cash In & Cash Out ledger with tiered service fees",
            icon = Icons.Default.AccountBalanceWallet,
            checked = formData.hasGCash,
            checkboxTag = "setup_has_gcash_checkbox",
            onCheckedChange = { onUpdate(formData.copy(hasGCash = it)) }
        ) {
            HeroInput(
                value = formData.gcashFeeStr,
                onValueChange = { v ->
                    if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                        onUpdate(formData.copy(gcashFeeStr = v))
                    }
                },
                label = { Text("GCash Service Fee ($currency)") },
                supportingText = { Text("Base rate per ${currency}1,000 tier (e.g. ${currency}10.00)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_gcash_fee_input"),
                shape = HeroUITheme.radius.md,
                singleLine = true
            )
        }

        ServiceToggleCard(
            title = "Maya Services",
            subtitle = "Digital payments and bank transfer surcharges",
            icon = Icons.Default.Payment,
            checked = formData.hasMaya,
            checkboxTag = "setup_has_maya_checkbox",
            onCheckedChange = { onUpdate(formData.copy(hasMaya = it)) }
        ) {
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroInput(
                        value = formData.mayaFeeStr,
                        onValueChange = { v ->
                            if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(mayaFeeStr = v))
                            }
                        },
                        label = { Text("Maya Fee ($currency)") },
                        supportingText = { Text("Store fee") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_maya_fee_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                    HeroInput(
                        value = formData.mayaBankFeeStr,
                        onValueChange = { v ->
                            if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(mayaBankFeeStr = v))
                            }
                        },
                        label = { Text("Bank Fee ($currency)") },
                        supportingText = { Text("Transfer fee") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_maya_bank_fee_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroInput(
                        value = formData.mayaFeeStr,
                        onValueChange = { v ->
                            if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(mayaFeeStr = v))
                            }
                        },
                        label = { Text("Maya Store Fee ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_maya_fee_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                    HeroInput(
                        value = formData.mayaBankFeeStr,
                        onValueChange = { v ->
                            if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(mayaBankFeeStr = v))
                            }
                        },
                        label = { Text("Maya Bank Transfer Fee ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_maya_bank_fee_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                }
            }
        }

        ServiceToggleCard(
            title = "Prepaid Mobile Load",
            subtitle = "Smart, TNT, Globe, and TM e-loading wallets (2% rebate)",
            icon = Icons.Default.PhoneAndroid,
            checked = formData.hasLoad,
            checkboxTag = "setup_has_load_checkbox",
            onCheckedChange = { onUpdate(formData.copy(hasLoad = it)) }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroInput(
                        value = formData.smartLoadBalStr,
                        onValueChange = { v ->
                            if (v.length <= 12 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(smartLoadBalStr = v))
                            }
                        },
                        label = { Text("Smart/TNT ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_smart_load_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                    HeroInput(
                        value = formData.globeLoadBalStr,
                        onValueChange = { v ->
                            if (v.length <= 12 && v.all { it.isDigit() || it == '.' }) {
                                onUpdate(formData.copy(globeLoadBalStr = v))
                            }
                        },
                        label = { Text("Globe/TM ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_globe_load_input"),
                        shape = HeroUITheme.radius.md,
                        singleLine = true
                    )
                }
                HeroInput(
                    value = formData.loadFeeStr,
                    onValueChange = { v ->
                        if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) {
                            onUpdate(formData.copy(loadFeeStr = v))
                        }
                    },
                    label = { Text("Prepaid Load Charge ($currency)") },
                    supportingText = { Text("Default customer surcharge (e.g. ${currency}2.00)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_load_fee_input"),
                    shape = HeroUITheme.radius.md,
                    singleLine = true
                )
            }
        }

        if (!formData.hasGCash && !formData.hasMaya && !formData.hasLoad) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveLargeIncreasedShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = stringResource(R.string.setup_services_none_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ServiceToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    checkboxTag: String,
    onCheckedChange: (Boolean) -> Unit,
    expandedContent: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val containerColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else ExpressiveMotion.fastEffects(),
        label = "serviceCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else ExpressiveMotion.fastEffects(),
        label = "serviceCardBorder"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveLargeIncreasedShape,
        color = containerColor,
        border = BorderStroke(if (checked) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCheckedChange(!checked) }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (checked) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HeroCheckbox(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(checkboxTag)
                )
            }

            AnimatedVisibility(
                visible = checked,
                enter = expandVertically(ExpressiveMotion.defaultSpatial()) + fadeIn(ExpressiveMotion.fastEffects()),
                exit = shrinkVertically(ExpressiveMotion.defaultSpatial()) + fadeOut(ExpressiveMotion.fastEffects())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    expandedContent()
                }
            }
        }
    }
}
