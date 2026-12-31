package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.data.ShiftXReadingSummary
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleCircularProgress
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.ui.theme.tabular
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Non-resetting Mid-Shift X-Reading dialog showing live shift totals, tender breakdown,
 * and expected drawer cash formula with 1-tap thermal printing.
 */
@Composable
fun ShiftXReadingDialog(
    viewModel: StorePointViewModel,
    curr: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val isPhilippinesRegion = storeConfig?.countryCode?.equals(RegionCatalog.COUNTRY_PH, ignoreCase = true) ?: true
    val tactile = rememberTactileFeedback()
    var summary by remember { mutableStateOf<ShiftXReadingSummary?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isPrinting by remember { mutableStateOf(false) }
    val dateFmt = remember(currentLocale) { SimpleDateFormat("MMM dd, HH:mm", currentLocale) }

    fun loadReading() {
        isLoading = true
        viewModel.computeActiveShiftXReading { result ->
            summary = result
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadReading() }

    ExpressiveDialog(
        onDismissRequest = onDismiss,
        title = "Mid-Shift X-Reading",
        subtitle = "Live audit preview • Does NOT close shift",
        icon = Icons.Default.ReceiptLong,
        adaptiveSheetOnCompact = true,
        dismissButton = {
            if (!isLoading && summary != null) {
                HeroTextButton(
                    onClick = { loadReading() },
                    text = "Refresh",
                    icon = Icons.Default.Refresh
                )
            }
        },
        confirmButton = {
            val activeSummary = summary
            if (!isLoading && activeSummary != null) {
                HeroButton(
                    onClick = {
                        if (isPrinting) return@HeroButton
                        isPrinting = true
                        viewModel.printXReadingHardware(activeSummary) { ok, msg ->
                            isPrinting = false
                            tactile.perform(if (ok) TactileHapticRole.ConfirmSuccess else TactileHapticRole.WarningReject)
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !isPrinting,
                    text = if (isPrinting) "Printing..." else "Print X-Reading",
                    icon = Icons.Default.Print,
                    color = HeroColor.Primary,
                    variant = HeroButtonVariant.Solid,
                    size = HeroSize.Md,
                    modifier = Modifier.testTag("print_x_reading_btn")
                )
            }
        },
        content = {
            val currentSummary = summary
            when {
                isLoading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        ExpressiveSquiggleCircularProgress()
                    }
                }
                currentSummary == null -> {
                    Surface(
                        shape = HyperOsSquircleShape(16.dp),
                        color = HyperOsTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No active shift session found. Start a shift to generate a live X-Reading.",
                            style = HyperOsTheme.typography.bodySmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                else -> {
                    val s = currentSummary
                    Surface(
                        shape = HyperOsSquircleShape(16.dp),
                        color = HyperOsTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            XReadingRow("Session #", "SES-${s.sessionId}")
                            XReadingRow("Cashier", s.cashierUsername)
                            XReadingRow("Shift Started", dateFmt.format(Date(s.shiftStartTime)))
                            XReadingRow("Transactions", "${s.transactionCount}")
                        }
                    }

                    Surface(
                        shape = HyperOsSquircleShape(16.dp),
                        color = HyperOsTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "SALES & TENDERS",
                                style = ExpressiveType.labelSmall,
                                color = HyperOsTheme.colorScheme.primary
                            )
                            XReadingRow("Gross Sales", "$curr${fmt2(s.grossSales)}", bold = true)
                            if (s.totalRefunds > 0.0) {
                                XReadingRow("Returns / Refunds", "-$curr${fmt2(s.totalRefunds)}")
                                XReadingRow("Net Sales", "$curr${fmt2(s.netSales)}", bold = true)
                            }
                            XReadingRow("Total Discounts", "-$curr${fmt2(s.totalDiscounts)}")
                            val cfgTaxLabel = storeConfig?.taxLabel ?: RegionCatalog.TAX_LABEL_VAT
                            val isNoneTax = RegionCatalog.isTaxNone(cfgTaxLabel)
                            if (s.vatExemptSales > 0.0) {
                                XReadingRow(
                                    label = if (cfgTaxLabel.equals("VAT", ignoreCase = true)) "VAT-Exempt Sales" else "Tax-Exempt Sales",
                                    value = "$curr${fmt2(s.vatExemptSales)}"
                                )
                            }
                            if (!isNoneTax || s.totalTax > 0.0) {
                                XReadingRow(
                                    label = "$cfgTaxLabel (${if (storeConfig?.isTaxInclusive != false) "Included" else "Added"})",
                                    value = "$curr${fmt2(s.totalTax)}"
                                )
                            }
                            HeroDivider(modifier = Modifier.padding(vertical = 4.dp))
                            XReadingRow("Cash Sales", "$curr${fmt2(s.cashSales, currentLocale)}")
                            if (isPhilippinesRegion || s.gcashSales > 0.0) {
                                XReadingRow("GCash Sales", "$curr${fmt2(s.gcashSales, currentLocale)}")
                            }
                            if (isPhilippinesRegion || s.mayaSales > 0.0) {
                                XReadingRow("Maya Sales", "$curr${fmt2(s.mayaSales, currentLocale)}")
                            }
                            if (s.cardSales > 0.0) XReadingRow("Card Sales", "$curr${fmt2(s.cardSales, currentLocale)}")
                            XReadingRow(RegionCatalog.creditTabLabel(isPhilippinesRegion), "$curr${fmt2(s.sukiCreditSales, currentLocale)}")
                            if (s.otherDigitalSales > 0.0) XReadingRow("Other Digital", "$curr${fmt2(s.otherDigitalSales, currentLocale)}")
                        }
                    }

                    Surface(
                        shape = HyperOsSquircleShape(16.dp),
                        color = HyperOsTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "CASH DRAWER RECONCILIATION",
                                style = ExpressiveType.labelSmall,
                                color = HyperOsTheme.colorScheme.onPrimaryContainer
                            )
                            XReadingRow("Starting Float", "$curr${fmt2(s.startingCash, currentLocale)}")
                            XReadingRow("+ Cash Sales", "$curr${fmt2(s.cashSales, currentLocale)}")
                            XReadingRow(
                                if (isPhilippinesRegion) "+ Cash-In / Suki Repay" else "+ Cash-In / Credit Repay",
                                "$curr${fmt2(s.drawerCashIn, currentLocale)}"
                            )
                            XReadingRow("- Cash Payouts", "-$curr${fmt2(s.drawerPayouts, currentLocale)}")
                            XReadingRow("- Cash Refunds", "-$curr${fmt2(s.cashRefunds, currentLocale)}")
                            HeroDivider(modifier = Modifier.padding(vertical = 4.dp))
                            XReadingRow(
                                label = "EXPECTED CASH IN DRAWER",
                                value = "$curr${fmt2(s.expectedCashInDrawer)}",
                                bold = true,
                                highlight = true
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun XReadingRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (highlight) ExpressiveType.titleSmall else HyperOsTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = (if (highlight) ExpressiveType.titleMedium else HyperOsTheme.typography.bodySmall).tabular,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (highlight) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.onSurface
        )
    }
}

private fun fmt2(value: Double, locale: Locale = Locale.US): String = String.format(locale, "%.2f", value)
