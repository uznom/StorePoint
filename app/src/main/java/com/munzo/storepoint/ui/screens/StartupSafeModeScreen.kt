package com.munzo.storepoint.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.munzo.storepoint.data.DatabaseRecoveryManager
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.util.CrashDiagnosticsManager
import com.munzo.storepoint.util.StartupBootGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/**
 * Self-contained Startup Safe-Mode Recovery Screen with built-in Crash Log Viewer.
 *
 * Uses only lightweight Miuix primitives (`Scaffold`, `Surface`, `Text`, `Icon`,
 * `HorizontalDivider`) so that even if ViewModel, Room, or feature subsystems fail,
 * the operator always lands on a readable, actionable HyperOS recovery console.
 */
@Composable
fun StartupSafeModeScreen(
    evaluation: StartupBootGuard.LaunchEvaluation,
    onRetryNormalLaunch: () -> Unit,
    onDatabaseResetComplete: (DatabaseRecoveryManager.DatabaseRecoveryPromptState) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var crashHistory by remember { mutableStateOf<List<CrashDiagnosticsManager.CrashRecord>>(emptyList()) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedHistoryIdx by remember { mutableIntStateOf(0) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var showResetDbDialog by remember { mutableStateOf(false) }
    var isResettingDb by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        crashHistory = withContext(Dispatchers.IO) {
            try {
                CrashDiagnosticsManager.getCrashLogs(context)
            } catch (_: Throwable) {
                emptyList()
            }
        }
    }

    val deviceSummary = remember { StartupBootGuard.getDeviceSummary() }

    val primaryTraceText = remember(evaluation, crashHistory) {
        when {
            evaluation.lastCrashStackTrace.isNotBlank() -> buildString {
                appendLine("Reason: ${evaluation.reason}")
                appendLine("Exception: ${evaluation.lastCrashException}")
                appendLine("Message: ${evaluation.lastCrashMessage}")
                if (evaluation.lastCrashThread.isNotBlank()) {
                    appendLine("Thread: ${evaluation.lastCrashThread}")
                }
                if (evaluation.lastCrashTimestampMs > 0L) {
                    appendLine("Time: ${StartupBootGuard.formatTimestamp(evaluation.lastCrashTimestampMs)}")
                }
                appendLine("Device: $deviceSummary")
                appendLine()
                append(evaluation.lastCrashStackTrace)
            }
            crashHistory.isNotEmpty() -> CrashDiagnosticsManager.formatSingleCrashReport(crashHistory.first())
            else -> buildString {
                appendLine("Reason: ${evaluation.reason}")
                appendLine("Device: $deviceSummary")
                appendLine()
                appendLine("No full Java stack trace was captured before process termination.")
                appendLine("Common causes: native crash, low memory kill, or interrupted initialization.")
            }
        }
    }

    val activeLogText = if (selectedTab == 0 || crashHistory.isEmpty()) {
        primaryTraceText
    } else {
        val safeIdx = selectedHistoryIdx.coerceIn(0, crashHistory.lastIndex)
        CrashDiagnosticsManager.formatSingleCrashReport(crashHistory[safeIdx])
    }

    val cs = HyperOsTheme.colorScheme

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("startup_safe_mode_screen"),
        containerColor = cs.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .hyperOsOverscrollVertical()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = HyperOsSquircleShape(22.dp),
                    color = cs.errorContainer
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = HyperOsSquircleShape(10.dp),
                                color = cs.error.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("safe_mode_status_badge")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Safe Mode Recovery",
                                        tint = cs.onErrorContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = "STOREPOINT SAFE MODE",
                                color = cs.onErrorContainer,
                                style = HyperOsTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }
                        Text(
                            text = "Startup Recovery Console",
                            color = cs.onErrorContainer,
                            style = HyperOsTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = evaluation.reason,
                            color = cs.onErrorContainer.copy(alpha = 0.9f),
                            style = HyperOsTheme.typography.bodyMedium
                        )
                        Text(
                            text = deviceSummary,
                            color = cs.onErrorContainer.copy(alpha = 0.78f),
                            style = HyperOsTheme.typography.labelSmall
                        )
                    }
                }

                statusNotice?.let { notice ->
                    Surface(
                        shape = HyperOsSquircleShape(14.dp),
                        color = cs.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = notice,
                            color = cs.onPrimaryContainer,
                            style = HyperOsTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = HyperOsSquircleShape(20.dp),
                    color = cs.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Triggering Error",
                            color = cs.onSurfaceVariant,
                            style = HyperOsTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = evaluation.lastCrashException.substringAfterLast('.'),
                            color = cs.error,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        if (evaluation.lastCrashMessage.isNotBlank()) {
                            Text(
                                text = evaluation.lastCrashMessage,
                                color = cs.onSurface,
                                style = HyperOsTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = HyperOsSquircleShape(20.dp),
                    color = cs.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Crash Log Viewer",
                                color = cs.onSurface,
                                style = HyperOsTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${crashHistory.size} saved",
                                color = cs.onSurfaceVariant,
                                style = HyperOsTheme.typography.labelSmall
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SafeModeTabButton(
                                label = "Latest Startup Error",
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 }
                            )
                            SafeModeTabButton(
                                label = "History (${crashHistory.size})",
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 }
                            )
                        }

                        if (selectedTab == 1 && crashHistory.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                crashHistory.take(6).forEachIndexed { idx, rec ->
                                    val isSelected = idx == selectedHistoryIdx
                                    Surface(
                                        shape = HyperOsSquircleShape(12.dp),
                                        color = if (isSelected) cs.surfaceContainerHigh else cs.surfaceContainerLowest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minTouchTarget()
                                            .clickable { selectedHistoryIdx = idx }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rec.exceptionName,
                                                color = if (isSelected) cs.error else cs.onSurface,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = rec.dateFormatted,
                                                color = cs.onSurfaceVariant,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 300.dp)
                                .background(cs.surfaceContainerLowest, HyperOsSquircleShape(14.dp))
                                .border(1.dp, cs.outlineVariant, HyperOsSquircleShape(14.dp))
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = activeLogText,
                                color = cs.onSurface,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    try {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("StorePoint Crash Log", activeLogText))
                                        statusNotice = "Crash log copied to clipboard."
                                    } catch (e: Exception) {
                                        statusNotice = "Could not copy log: ${e.message}"
                                    }
                                },
                                shape = HyperOsSquircleShape(14.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        "Copy Log",
                                        style = HyperOsTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    try {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "StorePoint Safe Mode Crash Log")
                                            putExtra(Intent.EXTRA_TEXT, activeLogText)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share Crash Log"))
                                    } catch (e: Exception) {
                                        statusNotice = "Share unavailable on this device: ${e.message}"
                                    }
                                },
                                shape = HyperOsSquircleShape(14.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        "Share Log",
                                        style = HyperOsTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = cs.outlineVariant)

                Surface(
                    onClick = {
                        StartupBootGuard.clearSafeModeForRetry(context)
                        onRetryNormalLaunch()
                    },
                    enabled = !isResettingDb,
                    shape = HyperOsSquircleShape(16.dp),
                    color = cs.primary,
                    contentColor = cs.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("safe_mode_retry_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = "Retry Normal Launch",
                            style = HyperOsTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimary
                        )
                    }
                }

                Surface(
                    onClick = { showResetDbDialog = true },
                    enabled = !isResettingDb,
                    shape = HyperOsSquircleShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.5.dp, cs.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("safe_mode_reset_db_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = if (isResettingDb) "Quarantining Database..." else "Quarantine & Reset Corrupted Database",
                            style = HyperOsTheme.typography.labelLarge,
                            color = cs.error,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showResetDbDialog) {
        Dialog(onDismissRequest = { if (!isResettingDb) showResetDbDialog = false }) {
            Surface(
                shape = HyperOsSquircleShape(24.dp),
                color = cs.surface,
                contentColor = cs.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = HyperOsSquircleShape(12.dp),
                            color = cs.errorContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = cs.error,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = "Quarantine & Reset Database?",
                            style = HyperOsTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                    }
                    Text(
                        text = "StorePoint will move the current SQLite database files into a safe quarantine folder, " +
                            "create a fresh database, and open the Backup Restore prompt so you can restore your latest snapshot.",
                        style = HyperOsTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                    ) {
                        Surface(
                            onClick = { showResetDbDialog = false },
                            shape = HyperOsSquircleShape(12.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text("Cancel", style = HyperOsTheme.typography.labelLarge, color = cs.onSurface)
                            }
                        }
                        Surface(
                            onClick = {
                                isResettingDb = true
                                showResetDbDialog = false
                                scope.launch {
                                    try {
                                        val res = DatabaseRecoveryManager.quarantineAndResetDatabase(
                                            context = context,
                                            reason = "Operator triggered database reset from Safe Mode."
                                        )
                                        StartupBootGuard.clearSafeModeForRetry(context)
                                        val prompt = DatabaseRecoveryManager.buildRecoveryPromptState(
                                            context = context,
                                            reason = res.reason,
                                            quarantinePath = res.quarantinedDir?.absolutePath
                                        )
                                        onDatabaseResetComplete(prompt)
                                    } catch (e: Throwable) {
                                        isResettingDb = false
                                        statusNotice = "Database reset failed: ${e.localizedMessage ?: e.javaClass.simpleName}"
                                    }
                                }
                            },
                            shape = HyperOsSquircleShape(12.dp),
                            color = cs.error,
                            modifier = Modifier.minTouchTarget()
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text("Quarantine & Reset", style = HyperOsTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = cs.onError)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeModeTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = HyperOsTheme.colorScheme
    Surface(
        shape = HyperOsSquircleShape(12.dp),
        color = if (selected) cs.primary else cs.surfaceContainerHigh,
        modifier = Modifier
            .minTouchTarget()
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}
