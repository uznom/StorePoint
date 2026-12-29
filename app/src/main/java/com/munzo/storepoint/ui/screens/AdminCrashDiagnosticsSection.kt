package com.munzo.storepoint.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.*
import com.munzo.storepoint.util.APP_VERSION


@Composable
fun AdminCrashDiagnosticsSection(viewModel: StorePointViewModel) {
    val context = LocalContext.current
    val crashLogs by viewModel.crashLogs.collectAsStateWithLifecycle()
    var showCrashLogsDialog by remember { mutableStateOf(false) }

        // --- OBSERVABILITY & CRASH DIAGNOSTICS CARD ---
        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Software Updates",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Terminal Software Updates",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Automated GitHub Releases distribution & OTA updates. (Installed: v$APP_VERSION)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Text(
                    text = "StorePoint can check the official GitHub Releases pipeline for compiled APK assets, download new release binaries over Wi-Fi, and initiate system package updates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = "Diagnostics",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = "System Observability & Diagnostics",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Crash logging, device telemetry, and operational observability.",
                            style = MaterialTheme.typography.labelSmall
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
                        val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                        val isLargeHeap = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_LARGE_HEAP) != 0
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
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("App RAM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${usedMb}MB / ${maxMb}MB", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = if (isLargeHeap && largeClassMb > 0) "Large heap · OS cap ${largeClassMb}MB" else if (isLargeHeap) "Large heap enabled" else "Standard heap",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HeroCard(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Crash Incidents", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${crashLogs.size} Logged", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = if (crashLogs.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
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
            icon = { Icon(Icons.Default.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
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
                        modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(crashLogs) { entry ->
                            HeroCard(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(entry.dateFormatted, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text("Cashier: ${entry.activeCashier}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(
                                        text = "${entry.exceptionName}: ${entry.message}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = entry.stackTrace.take(300) + if (entry.stackTrace.length > 300) "..." else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
