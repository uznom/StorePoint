package com.munzo.storepoint.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroSpinner
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixTintedIconChip
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.util.APP_VERSION
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun AdminCrashDiagnosticsSection(viewModel: StorePointViewModel) {
    val context = LocalContext.current
    val crashLogs by viewModel.crashLogs.collectAsStateWithLifecycle()
    var showCrashLogsDialog by remember { mutableStateOf(false) }

    // --- SOFTWARE UPDATES CARD ---
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiuixTintedIconChip(
                    icon = Icons.Default.SystemUpdate,
                    tint = HyperOsTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Terminal Software Updates",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium
                    )
                    Text(
                        text = "Automated GitHub Releases distribution & OTA updates. (Installed: v$APP_VERSION)",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "StorePoint can check the official GitHub Releases pipeline for compiled APK assets, download new release binaries over Wi-Fi, and initiate system package updates.",
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )

            val isCheckingUpdates by viewModel.updateCheckInProgress.collectAsStateWithLifecycle()
            HeroButton(
                onClick = {
                    viewModel.checkForAppUpdates(APP_VERSION) { info ->
                        if (info != null && info.isNewer) {
                            Toast.makeText(context, "New update available: ${info.latestVersionTag}! Open 'About StorePoint' to install.", Toast.LENGTH_LONG).show()
                        } else if (info != null) {
                            Toast.makeText(context, "StorePoint is already running the latest version.", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Unable to check updates: check internet connection.", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("security_check_updates_btn"),
                enabled = !isCheckingUpdates
            ) {
                if (isCheckingUpdates) {
                    HeroSpinner(size = 16.dp, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking GitHub Releases...")
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Check for OTA Releases")
                }
            }
        }
    }

    // --- OBSERVABILITY & CRASH DIAGNOSTICS CARD ---
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiuixTintedIconChip(
                    icon = Icons.Default.BugReport,
                    tint = HyperOsTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "System Observability & Diagnostics",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium
                    )
                    Text(
                        text = "Crash logging, device telemetry, and operational observability.",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Telemetry summary badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val memorySnapshot = remember(context) {
                    val rt = Runtime.getRuntime()
                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                    val isLargeHeap = (context.applicationInfo.flags and ApplicationInfo.FLAG_LARGE_HEAP) != 0
                    Triple(
                        (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024),
                        rt.maxMemory() / (1024 * 1024),
                        Pair(isLargeHeap, am?.largeMemoryClass ?: 0)
                    )
                }
                val usedMb = memorySnapshot.first
                val maxMb = memorySnapshot.second
                val (isLargeHeap, largeClassMb) = memorySnapshot.third
                HeroCard(
                    modifier = Modifier.weight(1f),
                    colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("App RAM", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                        Text("${usedMb}MB / ${maxMb}MB", fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodySmall)
                        Text(
                            text = if (isLargeHeap && largeClassMb > 0) "Large heap · OS cap ${largeClassMb}MB" else if (isLargeHeap) "Large heap enabled" else "Standard heap",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HeroCard(
                    modifier = Modifier.weight(1f),
                    colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Crash Incidents", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${crashLogs.size} Logged",
                            fontWeight = FontWeight.Bold,
                            style = HyperOsTheme.typography.bodySmall,
                            color = if (crashLogs.isEmpty()) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroButton(
                    onClick = { showCrashLogsDialog = true },
                    modifier = Modifier.weight(1f).testTag("view_crash_logs_btn"),
                    variant = HeroButtonVariant.Bordered,
                    color = HeroColor.Default,
                    text = "Crash Logs (${crashLogs.size})",
                    icon = Icons.Default.Visibility
                )

                HeroButton(
                    onClick = {
                        val report = viewModel.getDiagnosticReport()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "StorePoint Diagnostics")
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Diagnostics"))
                    },
                    modifier = Modifier.weight(1f).testTag("share_diagnostics_report_btn"),
                    text = "Share Report",
                    icon = Icons.Default.Share
                )
            }
        }
    }

    // --- CRASH DIAGNOSTICS & INCIDENT VIEWER MODAL ---
    if (showCrashLogsDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showCrashLogsDialog = false },
            adaptiveSheetOnCompact = true,
            scrollable = false,
            icon = { Icon(Icons.Default.BugReport, contentDescription = null, tint = HyperOsTheme.colorScheme.error) },
            title = { Text("Crash Diagnostics Logs (${crashLogs.size})") },
            text = {
                if (crashLogs.isEmpty()) {
                    ExpressiveEmptyState(
                        icon = Icons.Default.CheckCircle,
                        title = "All Clear",
                        subtitle = "No crashes recorded. System is operating stably."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .hyperOsOverscrollVertical(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(crashLogs) { entry ->
                            HeroCard(
                                modifier = Modifier.fillMaxWidth(),
                                colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(entry.dateFormatted, style = HyperOsTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text("Cashier: ${entry.activeCashier}", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.primary)
                                    }
                                    Text(
                                        text = "${entry.exceptionName}: ${entry.message}",
                                        style = HyperOsTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = HyperOsTheme.colorScheme.error
                                    )
                                    Text(
                                        text = entry.stackTrace.take(300) + if (entry.stackTrace.length > 300) "..." else "",
                                        style = HyperOsTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (crashLogs.isNotEmpty()) {
                    HeroTextButton(
                        onClick = {
                            viewModel.clearCrashLogs()
                            Toast.makeText(context, "Crash diagnostics cleared.", Toast.LENGTH_SHORT).show()
                        },
                        color = HeroColor.Danger,
                        text = "Clear Logs"
                    )
                }
            },
            dismissButton = {
                HeroButton(
                    onClick = { showCrashLogsDialog = false },
                    text = "Done"
                )
            }
        )
    }
}
