package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.ui.components.HeroCardHeader
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import java.util.Locale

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
    val isTaxNone = RegionCatalog.isTaxNone(formData.taxLabel)
    val parsedTax = if (isTaxNone) 0.0 else SetupStageValidator.parseNonNegativeDouble(formData.taxPercentageStr)
    val effectiveTax = RegionCatalog.effectiveTaxRate(parsedTax ?: 0.0, formData.taxLabel)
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
                RegionCatalog.REGIONS.forEach { region ->
                    val selected = formData.countryCode.equals(region.countryCode, ignoreCase = true)
                    HeroFilterChip(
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
                RegionCatalog.CURRENCIES.forEach { currency ->
                    val selected = formData.currencySymbol == currency.symbol
                    HeroFilterChip(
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
                RegionCatalog.TAX_LABELS.forEach { label ->
                    val selected = formData.taxLabel.equals(label, ignoreCase = true)
                    HeroFilterChip(
                        selected = selected,
                        onClick = {
                            tactile.perform(TactileHapticRole.Tap)
                            val updatedRate = if (RegionCatalog.isTaxNone(label)) {
                                "0"
                            } else if (formData.taxPercentageStr == "0" || formData.taxPercentageStr == "0.0") {
                                val r = RegionCatalog.regionByCode(formData.countryCode).defaultTaxRate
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
                        HeroFilterChip(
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
