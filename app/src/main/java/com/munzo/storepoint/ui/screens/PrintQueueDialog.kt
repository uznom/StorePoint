package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.components.rememberActionTapGuard
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressivePillBadge
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.glassPanel
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.EscPosHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import java.text.SimpleDateFormat
import java.util.Date

/**
 * Unified Offline Thermal Print Queue, 1-Tap Reprint Last Receipt (Thermal + System PDF fallback),
 * and Offline Diagnostics card (SQLite WAL health, checkpointing, and last auto-backup snapshot).
 */
@Composable
fun PrintQueueDialog(
    viewModel: StorePointViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val metrics = LocalAdaptiveMetrics.current
    val tactile = rememberTactileFeedback()
    val pendingJobs by viewModel.pendingPrintJobs.collectAsStateWithLifecycle()
    val lastReceipt by viewModel.lastPrintedReceipt.collectAsStateWithLifecycle()
    val latestTransaction by viewModel.latestTransaction.collectAsStateWithLifecycle()
    val printerType by viewModel.printerType.collectAsStateWithLifecycle()
    val dbHealth by viewModel.databaseHealth.collectAsStateWithLifecycle()
    val backupSnapshots by viewModel.backupSnapshots.collectAsStateWithLifecycle()
    var isBusy by remember { mutableStateOf(false) }
    var isCompactingWal by remember { mutableStateOf(false) }
    val actionTapGuard = rememberActionTapGuard(600L)
    val currentLocale = LocalLocale.current.platformLocale
    val timeFmt = remember(currentLocale) { SimpleDateFormat("MMM dd, HH:mm", currentLocale) }

    val canReprint = lastReceipt != null || latestTransaction != null
    val isSystemSpooler = printerType == EscPosHelper.PrinterType.SYSTEM_SPOOLER.name

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HeroCard(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = metrics.dialogMaxWidth)
                .heightIn(max = metrics.heightDp * metrics.dialogMaxHeightFraction)
                .fillMaxWidth()
                .glassPanel(cornerRadius = 24.dp),
            shape = HyperOsSquircleShape(24.dp),
            colors = HyperOsCardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(metrics.cardPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = HyperOsTheme.colorScheme.primary)
                        Column {
                            Text("Print Queue & Offline Diagnostics", style = HyperOsTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${pendingJobs.size} queued offline print job(s) • ${if (isSystemSpooler) "System Print" else "Thermal ESC/POS"}",
                                style = HyperOsTheme.typography.labelSmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minTouchTarget()
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // 1-Tap Reprint Last Receipt Card
                Surface(
                    shape = HyperOsSquircleShape(14.dp),
                    color = HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, HyperOsTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quick Reprint Last Receipt", style = HyperOsTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = lastReceipt?.label
                                    ?: latestTransaction?.let { "Receipt #TX-${it.id}" }
                                    ?: "No recent receipt available",
                                style = HyperOsTheme.typography.labelSmall,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HeroButton(
                            onClick = {
                                if (isBusy || !actionTapGuard.tryAcquire()) return@HeroButton
                                isBusy = true
                                viewModel.reprintLastReceipt { ok, msg ->
                                    isBusy = false
                                    tactile.perform(if (ok) TactileHapticRole.ConfirmSuccess else TactileHapticRole.WarningReject)
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = canReprint && !isBusy,
                            text = if (isSystemSpooler) "PDF Reprint" else "Reprint",
                            icon = Icons.Default.Print,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Sm,
                            modifier = Modifier.testTag("reprint_last_receipt_btn")
                        )
                    }
                }

                // Unified Offline Diagnostics Strip
                Surface(
                    shape = HyperOsSquircleShape(14.dp),
                    color = HyperOsTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_diagnostics_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = if (dbHealth?.isConnected == true) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val healthLabel = dbHealth?.let {
                                    "DB ${if (it.integrityOk) "OK" else "Check"} • WAL ${it.walSizeKb} KB • ${it.latencyMs}ms"
                                } ?: "Checking SQLite WAL..."
                                Text(
                                    text = healthLabel,
                                    style = HyperOsTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val backupLabel = backupSnapshots.firstOrNull()?.let { latest ->
                                    "Last backup: ${timeFmt.format(Date(latest.lastModified()))}"
                                } ?: "No auto-backup snapshot yet"
                                Text(
                                    text = backupLabel,
                                    style = HyperOsTheme.typography.labelSmall,
                                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HeroTextButton(
                            onClick = {
                                if (isCompactingWal || !actionTapGuard.tryAcquire()) return@HeroTextButton
                                isCompactingWal = true
                                viewModel.runWalCheckpoint { _, _ ->
                                    isCompactingWal = false
                                }
                            },
                            enabled = !isCompactingWal,
                            text = if (isCompactingWal) "Compacting..." else "Compact WAL",
                            icon = Icons.Default.CleaningServices,
                            size = HeroSize.Sm,
                            modifier = Modifier.testTag("compact_wal_btn")
                        )
                    }
                }

                HeroDivider()

                if (pendingJobs.isEmpty()) {
                    Surface(
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Print queue is clear. Failed Bluetooth, USB, or Network ESC/POS receipts will automatically appear here for offline retry.",
                            style = HyperOsTheme.typography.bodySmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .hyperOsOverscrollVertical(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pendingJobs, key = { it.id }) { job ->
                            Surface(
                                shape = HyperOsSquircleShape(14.dp),
                                color = HyperOsTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ExpressivePillBadge(
                                                text = job.jobType,
                                                containerColor = HyperOsTheme.colorScheme.secondaryContainer,
                                                contentColor = HyperOsTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = job.label,
                                                style = HyperOsTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${timeFmt.format(Date(job.createdAt))} • Retries: ${job.retryCount}",
                                            style = HyperOsTheme.typography.labelSmall,
                                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (job.lastError.isNotBlank()) {
                                            Text(
                                                text = job.lastError,
                                                style = HyperOsTheme.typography.labelSmall,
                                                color = HyperOsTheme.colorScheme.error,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = {
                                                if (isBusy || !actionTapGuard.tryAcquire()) return@IconButton
                                                isBusy = true
                                                viewModel.retryPrintJob(job) { ok, msg ->
                                                    isBusy = false
                                                    tactile.perform(if (ok) TactileHapticRole.ConfirmSuccess else TactileHapticRole.WarningReject)
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier.minTouchTarget()
                                        ) {
                                            Icon(Icons.Default.Refresh, "Retry", tint = HyperOsTheme.colorScheme.primary)
                                        }
                                        IconButton(
                                            onClick = { viewModel.deletePrintJob(job.id) },
                                            enabled = !isBusy,
                                            modifier = Modifier.minTouchTarget()
                                        ) {
                                            Icon(Icons.Default.Delete, "Remove", tint = HyperOsTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroTextButton(
                            onClick = { viewModel.clearPrintQueue() },
                            text = "Clear Queue",
                            enabled = !isBusy
                        )
                        HeroButton(
                            onClick = {
                                if (isBusy || !actionTapGuard.tryAcquire()) return@HeroButton
                                isBusy = true
                                viewModel.retryAllPendingPrintJobs { okCount, failCount ->
                                    isBusy = false
                                    tactile.perform(if (failCount == 0) TactileHapticRole.ConfirmSuccess else TactileHapticRole.WarningReject)
                                    Toast.makeText(
                                        context,
                                        "Retried queue: $okCount printed, $failCount remaining.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            enabled = !isBusy,
                            text = if (isBusy) "Printing..." else "Retry All (${pendingJobs.size})",
                            icon = Icons.Default.Refresh,
                            color = HeroColor.Primary,
                            variant = HeroButtonVariant.Solid,
                            size = HeroSize.Md
                        )
                    }
                }
            }
        }
    }
}
