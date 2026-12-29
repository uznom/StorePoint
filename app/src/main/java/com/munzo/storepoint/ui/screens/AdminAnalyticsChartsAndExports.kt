package com.munzo.storepoint.ui.screens

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.util.PdfExportUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AnalyticsExportEngineCard(
    context: Context,
    storeConfig: StoreConfig?,
    transactions: List<Transaction>,
    sessions: List<CashierSession>,
    products: List<Product>
) {
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "PDF & CSV Financial Export Engine",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Export print-ready audit PDFs and spreadsheet CSV sheets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }

            ExportEngineRow(
                title = "Sales Summaries",
                subtitle = "Daily transactions, payment methods & tax breakdown",
                pdfTestTag = "export_sales_pdf_btn",
                csvTestTag = "export_sales_csv_btn",
                onPdf = {
                    storeConfig?.let { cfg ->
                        PdfExportUtil.exportSalesAndInventoryReportPdf(context, cfg, transactions, products)
                    }
                },
                onCsv = {
                    storeConfig?.let { cfg ->
                        PdfExportUtil.exportSalesSummaryCsv(context, cfg, transactions)
                    }
                }
            )

            HeroDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            ExportEngineRow(
                title = "Daily Register Journals",
                subtitle = "Cashier shift sessions, starting floats, drawer cash counts",
                pdfTestTag = "export_journal_pdf_btn",
                csvTestTag = "export_journal_csv_btn",
                onPdf = {
                    storeConfig?.let { cfg ->
                        PdfExportUtil.exportDailyRegisterJournalPdf(context, cfg, sessions)
                    }
                },
                onCsv = {
                    storeConfig?.let { cfg ->
                        PdfExportUtil.exportDailyRegisterJournalCsv(context, cfg, sessions)
                    }
                }
            )

            HeroDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            ExportEngineRow(
                title = "Inventory Valuation Reports",
                subtitle = "Asset valuation (COGS vs Retail), stock quantities & profit margins",
                pdfTestTag = "export_inventory_pdf_btn",
                csvTestTag = "export_inventory_csv_btn",
                onPdf = {
                    storeConfig?.let { cfg ->
                        PdfExportUtil.exportInventoryValuationPdf(context, cfg, products)
                    }
                },
                onCsv = {
                    storeConfig?.let { cfg ->
                        PdfExportUtil.exportInventoryValuationCsv(context, cfg, products)
                    }
                }
            )
        }
    }
}

@Composable
private fun ExportEngineRow(
    title: String,
    subtitle: String,
    pdfTestTag: String,
    csvTestTag: String,
    onPdf: () -> Unit,
    onCsv: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroButton(
                onClick = onPdf,
                modifier = Modifier.testTag(pdfTestTag),
                text = "PDF",
                icon = Icons.Default.PictureAsPdf,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Bordered,
                size = HeroSize.Sm
            )
            HeroButton(
                onClick = onCsv,
                modifier = Modifier.testTag(csvTestTag),
                text = "CSV",
                icon = Icons.Default.Description,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Sm
            )
        }
    }
}

@Composable
internal fun AnalyticsShiftSessionsCard(
    sessions: List<CashierSession>,
    curr: String,
    currentLocale: Locale
) {
    var visibleShiftCount by remember(sessions.size) { mutableIntStateOf(6) }
    val visibleSessions = remember(sessions, visibleShiftCount) {
        sessions.take(visibleShiftCount)
    }

    Text("Staff Register Shift Sessions Log (${sessions.size})", style = ExpressiveType.titleMedium)
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (sessions.isEmpty()) {
                Text(
                    "No shifts recorded in local database yet.",
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(12.dp)
                )
            } else {
                visibleSessions.forEach { session ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Cashier: ${session.cashierUsername.uppercase()}", fontWeight = FontWeight.Bold)
                            val stTime = SimpleDateFormat("MM-dd HH:mm", currentLocale).format(Date(session.startTime))
                            val edTime = if (session.endTime != null) {
                                SimpleDateFormat("HH:mm", currentLocale).format(Date(session.endTime))
                            } else {
                                "Active shift"
                            }
                            Text("Time frame: $stTime - $edTime", style = MaterialTheme.typography.labelSmall)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (session.status == "ACTIVE") "SHIFT ACTIVE" else "CLOSED",
                                color = if (session.status == "ACTIVE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Float start: $curr${session.startingCash}", style = MaterialTheme.typography.labelSmall)
                            if (session.endingCash != null) {
                                Text("Drawer end: $curr${session.endingCash}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    HeroDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
                if (visibleSessions.size < sessions.size) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HeroTextButton(
                        onClick = { visibleShiftCount = (visibleShiftCount + 20).coerceAtMost(sessions.size) },
                        text = "Load More Shift Sessions (${visibleSessions.size} / ${sessions.size})",
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

// Canvas-drawn sales trend diagram
@Composable
fun InteractiveSalesTrendChart(transactions: List<Transaction>, curr: String) {
    val rawPrices = transactions.map { it.totalAmount }
    val dataPoints = if (rawPrices.isEmpty()) {
        listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
    } else if (rawPrices.size < 5) {
        rawPrices.map { it.toFloat() } + List(5 - rawPrices.size) { 0f }
    } else {
        rawPrices.take(10).map { it.toFloat() }
    }

    val maxVal = (dataPoints.maxOrNull() ?: 100f).coerceAtLeast(10f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            val chartAccent = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val spacing = width / (dataPoints.size - 1).coerceAtLeast(1)

                val path = Path()
                val points = mutableListOf<Offset>()

                dataPoints.forEachIndexed { i, value ->
                    val x = i * spacing
                    val y = height - (value / maxVal) * (height - 30f) - 15f
                    points.add(Offset(x, y))

                    if (i == 0) {
                        path.moveTo(x, y)
                    } else {
                        val prev = points[i - 1]
                        val controlX = (prev.x + x) / 2
                        path.cubicTo(controlX, prev.y, controlX, y, x, y)
                    }
                }

                if (dataPoints.isNotEmpty()) {
                    points.forEach { (x, y) ->
                        drawCircle(
                            color = chartAccent,
                            radius = 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }

                    drawPath(
                        path = path,
                        color = chartAccent,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            Text(
                "Max plot value: $curr${Math.round(maxVal)}",
                modifier = Modifier.align(Alignment.TopEnd),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                "Time ->",
                modifier = Modifier.align(Alignment.BottomEnd),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
