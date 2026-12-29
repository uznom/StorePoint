package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSwitch
import com.munzo.storepoint.ui.theme.GCashColor
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.MayaColor
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import java.util.Locale

/**
 * Post-Setup Store Profile, Currency, Inclusive VAT Rate & Digital Services Module toggles
 * rendered in Admin Settings.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AdminStoreConfigSection(viewModel: StorePointViewModel) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()

    var storeName by remember { mutableStateOf(storeConfig?.storeName ?: "") }
    var countryCode by remember { mutableStateOf(storeConfig?.countryCode ?: com.munzo.storepoint.data.RegionCatalog.COUNTRY_PH) }
    var currencySymbol by remember { mutableStateOf(storeConfig?.currencySymbol ?: "₱") }
    var taxLabel by remember { mutableStateOf(storeConfig?.taxLabel ?: com.munzo.storepoint.data.RegionCatalog.TAX_LABEL_VAT) }
    var isTaxInclusive by remember { mutableStateOf(storeConfig?.isTaxInclusive ?: true) }
    var taxPercentageText by remember {
        mutableStateOf(
            String.format(Locale.US, "%.2f", storeConfig?.taxPercentage ?: 12.0)
                .removeSuffix(".00")
        )
    }
    var hasGCash by remember { mutableStateOf(storeConfig?.hasGCash ?: true) }
    var hasMaya by remember { mutableStateOf(storeConfig?.hasMaya ?: true) }
    var hasLoad by remember { mutableStateOf(storeConfig?.hasLoad ?: true) }
    var isDirty by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(storeConfig) {
        val cfg = storeConfig ?: return@LaunchedEffect
        if (!isDirty) {
            storeName = cfg.storeName
            countryCode = cfg.countryCode
            currencySymbol = cfg.currencySymbol
            taxLabel = cfg.taxLabel
            isTaxInclusive = cfg.isTaxInclusive
            taxPercentageText = String.format(Locale.US, "%.2f", cfg.taxPercentage).removeSuffix(".00")
            hasGCash = cfg.hasGCash
            hasMaya = cfg.hasMaya
            hasLoad = cfg.hasLoad
        }
    }

    val isTaxNone = com.munzo.storepoint.data.RegionCatalog.isTaxNone(taxLabel)
    val parsedTax = if (isTaxNone) 0.0 else taxPercentageText.replace(',', '.').toDoubleOrNull()
    val effectiveTax = com.munzo.storepoint.data.RegionCatalog.effectiveTaxRate(parsedTax ?: 0.0, taxLabel)
    val sampleAmount = 100.0
    val sampleNet = when {
        effectiveTax <= 0.0 -> sampleAmount
        isTaxInclusive -> sampleAmount / (1.0 + effectiveTax / 100.0)
        else -> sampleAmount
    }
    val sampleTax = when {
        effectiveTax <= 0.0 -> 0.0
        isTaxInclusive -> sampleAmount - sampleNet
        else -> sampleAmount * (effectiveTax / 100.0)
    }
    val sampleTotal = if (isTaxInclusive) sampleAmount else sampleAmount + sampleTax
    val previewCurrency = currencySymbol.ifBlank { "$" }
    val activeRegion = com.munzo.storepoint.data.RegionCatalog.regionByCode(countryCode)

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_store_config_card"),
        backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = MaterialTheme.colorScheme.outlineVariant,
        shape = HeroUITheme.radius.xxl
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Store,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.settings_store_profile_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Configure store name, region, currency, tax rules, and active digital modules",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HeroInput(
                value = storeName,
                onValueChange = {
                    storeName = it
                    isDirty = true
                    feedbackMessage = null
                },
                label = { Text("Store / Business Name") },
                placeholder = { Text("e.g. StorePoint Retail Mart") },
                leadingIcon = { Icon(Icons.Default.Store, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_store_name_input")
            )

            // Country / Region
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Country / Region",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Philippine-specific statutory discounts (SC/PWD), Peso cash drawer counts, and digital services (GCash, Maya, E-Load) are shown only for Philippines.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.munzo.storepoint.data.RegionCatalog.REGIONS.forEach { region ->
                        val selected = countryCode.equals(region.countryCode, ignoreCase = true)
                        HeroFilterChip(
                            selected = selected,
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                countryCode = region.countryCode
                                currencySymbol = region.defaultCurrencySymbol
                                taxLabel = region.defaultTaxLabel
                                isTaxInclusive = region.defaultTaxInclusive
                                taxPercentageText = if (region.defaultTaxRate == 0.0) "0"
                                else String.format(Locale.US, "%.2f", region.defaultTaxRate).removeSuffix(".00")
                                if (!region.isPhilippines) {
                                    hasGCash = false
                                    hasMaya = false
                                    hasLoad = false
                                }
                                isDirty = true
                                feedbackMessage = null
                            },
                            label = { Text(region.displayName, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold) },
                            modifier = Modifier.testTag("store_region_preset_${region.countryCode}")
                        )
                    }
                }
            }

            // Operating Currency
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Operating Currency",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.munzo.storepoint.data.RegionCatalog.CURRENCIES.forEach { currency ->
                        val selected = currencySymbol == currency.symbol
                        HeroFilterChip(
                            selected = selected,
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                currencySymbol = currency.symbol
                                isDirty = true
                                feedbackMessage = null
                            },
                            label = {
                                Text(
                                    "${currency.symbol.trim()} ${currency.code}",
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("store_currency_preset_${currency.symbol.trim()}")
                        )
                    }
                }
            }

            // Tax Label & Mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tax Label & Pricing Mode",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.munzo.storepoint.data.RegionCatalog.TAX_LABELS.forEach { label ->
                        val selected = taxLabel.equals(label, ignoreCase = true)
                        HeroFilterChip(
                            selected = selected,
                            onClick = {
                                tactile.perform(TactileHapticRole.Tap)
                                taxLabel = label
                                if (com.munzo.storepoint.data.RegionCatalog.isTaxNone(label)) {
                                    taxPercentageText = "0"
                                } else if ((taxPercentageText.toDoubleOrNull() ?: 0.0) <= 0.0 && activeRegion.defaultTaxRate > 0.0) {
                                    taxPercentageText = String.format(Locale.US, "%.2f", activeRegion.defaultTaxRate).removeSuffix(".00")
                                }
                                isDirty = true
                                feedbackMessage = null
                            },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("store_tax_label_${label.lowercase(Locale.US).replace(' ', '_')}")
                        )
                    }
                }

                if (!isTaxNone) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(true to "Tax Inclusive", false to "Tax Exclusive").forEach { (inclusive, label) ->
                            HeroFilterChip(
                                selected = isTaxInclusive == inclusive,
                                onClick = {
                                    tactile.perform(TactileHapticRole.Tap)
                                    isTaxInclusive = inclusive
                                    isDirty = true
                                    feedbackMessage = null
                                },
                                label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.testTag(if (inclusive) "store_tax_mode_inclusive" else "store_tax_mode_exclusive")
                            )
                        }
                    }

                    HeroInput(
                        value = taxPercentageText,
                        onValueChange = {
                            taxPercentageText = it
                            isDirty = true
                            feedbackMessage = null
                        },
                        label = { Text("$taxLabel Rate (%) — ${if (isTaxInclusive) "Inclusive" else "Exclusive"}") },
                        leadingIcon = { Icon(Icons.Default.Percent, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_tax_rate_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val defaultPresetRate = if (activeRegion.defaultTaxRate > 0.0) activeRegion.defaultTaxRate else 12.0
                        val defaultPresetStr = String.format(Locale.US, "%.2f", defaultPresetRate).removeSuffix(".00")
                        listOf(
                            "0" to "Tax-Exempt (0%)",
                            defaultPresetStr to "${activeRegion.countryCode} $taxLabel ($defaultPresetStr%)"
                        ).distinctBy { it.first }.forEach { (rate, label) ->
                            HeroFilterChip(
                                selected = parsedTax != null && kotlin.math.abs(parsedTax - rate.toDouble()) < 0.01,
                                onClick = {
                                    tactile.perform(TactileHapticRole.Tap)
                                    taxPercentageText = rate
                                    isDirty = true
                                    feedbackMessage = null
                                },
                                label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.testTag("store_vat_preset_$rate")
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Preview ($previewCurrency${String.format(Locale.US, "%.2f", sampleAmount)} tag)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isTaxNone || effectiveTax <= 0.0) {
                                "No Tax · Total $previewCurrency${String.format(Locale.US, "%.2f", sampleTotal)}"
                            } else {
                                "Net $previewCurrency${String.format(Locale.US, "%.2f", sampleNet)} · $taxLabel $previewCurrency${String.format(Locale.US, "%.2f", sampleTax)} · Total $previewCurrency${String.format(Locale.US, "%.2f", sampleTotal)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (activeRegion.isPhilippines) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Digital Services Modules (Philippines only)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Active Digital Service Modules",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    StoreModuleToggleRow(
                        title = "GCash Cash-In & Cash-Out",
                        subtitle = "Enable GCash digital wallet tracking, fee billing, and Z-reading reconciliation",
                        icon = Icons.Default.PhoneAndroid,
                        iconTint = GCashColor,
                        checked = hasGCash,
                        testTag = "store_toggle_gcash",
                        onCheckedChange = {
                            hasGCash = it
                            isDirty = true
                            feedbackMessage = null
                        }
                    )
                    StoreModuleToggleRow(
                        title = "Maya Wallet & Bank Transfer",
                        subtitle = "Enable Maya wallet balance tracking, Cash-In/Out, and shift variance checks",
                        icon = Icons.Default.AccountBalanceWallet,
                        iconTint = MayaColor,
                        checked = hasMaya,
                        testTag = "store_toggle_maya",
                        onCheckedChange = {
                            hasMaya = it
                            isDirty = true
                            feedbackMessage = null
                        }
                    )
                    StoreModuleToggleRow(
                        title = "Prepaid E-Load (Smart / TNT & Globe / TM)",
                        subtitle = "Enable telecom load wallet floats and automated load deduction",
                        icon = Icons.Default.SimCard,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        checked = hasLoad,
                        testTag = "store_toggle_load",
                        onCheckedChange = {
                            hasLoad = it
                            isDirty = true
                            feedbackMessage = null
                        }
                    )
                }
            }

            if (feedbackMessage != null) {
                Text(
                    text = feedbackMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isErrorFeedback) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            HeroButton(
                onClick = {
                    val taxVal = if (isTaxNone) 0.0 else taxPercentageText.replace(',', '.').toDoubleOrNull()
                    if (storeName.isBlank()) {
                        feedbackMessage = "Store name cannot be empty."
                        isErrorFeedback = true
                        tactile.perform(TactileHapticRole.WarningReject)
                        return@HeroButton
                    }
                    if (taxVal == null || taxVal < 0.0 || taxVal > 100.0) {
                        feedbackMessage = "Tax percentage must be between 0% and 100%."
                        isErrorFeedback = true
                        tactile.perform(TactileHapticRole.WarningReject)
                        return@HeroButton
                    }

                    viewModel.updateStoreProfileAndModules(
                        storeName = storeName,
                        currencySymbol = currencySymbol,
                        taxPercentage = taxVal,
                        hasGCash = activeRegion.isPhilippines && hasGCash,
                        hasMaya = activeRegion.isPhilippines && hasMaya,
                        hasLoad = activeRegion.isPhilippines && hasLoad,
                        countryCode = countryCode,
                        taxLabel = taxLabel,
                        isTaxInclusive = isTaxInclusive
                    ) { ok, message ->
                        isErrorFeedback = !ok
                        feedbackMessage = message
                        if (ok) {
                            isDirty = false
                            tactile.perform(TactileHapticRole.ConfirmSuccess)
                        } else {
                            tactile.perform(TactileHapticRole.WarningReject)
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                },
                text = stringResource(R.string.settings_store_profile_save),
                icon = Icons.Default.Save,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_store_config_btn")
            )
        }
    }
}

@Composable
private fun StoreModuleToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
        else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) iconTint else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HeroSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
