package com.munzo.storepoint.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.munzo.storepoint.data.DatabaseRecoveryManager
import com.munzo.storepoint.ui.StorePointViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Guided recovery prompt displayed immediately after [DatabaseRecoveryManager] detects
 * a corrupted local database, safely quarantines the damaged SQLite files, and initializes
 * a clean v25 database.
 */
@Composable
fun DatabaseRecoveryPromptScreen(
    prompt: DatabaseRecoveryManager.DatabaseRecoveryPromptState,
    viewModel: StorePointViewModel,
    onContinueFresh: () -> Unit,
    onRestoreSucceeded: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var passphrase by remember { mutableStateOf("") }
    var isRestoring by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }
    var pendingImportedJson by remember { mutableStateOf<String?>(null) }
    var pendingImportRequiresPassword by remember { mutableStateOf(false) }

    fun runRestore(jsonContent: String, password: String) {
        isRestoring = true
        feedbackMessage = null
        isErrorFeedback = false
        viewModel.restoreDatabaseBackup(
            jsonContent = jsonContent,
            passphrase = password,
            onResult = { summary ->
                isRestoring = false
                if (summary.success) {
                    feedbackMessage = summary.message
                    isErrorFeedback = false
                    onRestoreSucceeded()
                } else {
                    feedbackMessage = summary.message
                    isErrorFeedback = true
                }
            }
        )
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }
                if (content.isNullOrBlank()) {
                    feedbackMessage = "Selected backup file is empty or unreadable."
                    isErrorFeedback = true
                    return@launch
                }
                val encrypted = try {
                    JSONObject(content).optInt("enc", 0) == 1
                } catch (_: Exception) {
                    false
                }
                if (encrypted && passphrase.isBlank()) {
                    pendingImportedJson = content
                    pendingImportRequiresPassword = true
                    feedbackMessage = "This backup is password-protected. Enter the backup password below and tap Restore Imported File."
                    isErrorFeedback = false
                } else {
                    pendingImportedJson = null
                    pendingImportRequiresPassword = false
                    runRestore(content, passphrase)
                }
            } catch (e: Exception) {
                feedbackMessage = "Could not read backup file: ${e.localizedMessage ?: e.javaClass.simpleName}"
                isErrorFeedback = true
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("database_recovery_prompt_screen"),
        containerColor = HyperOsTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .hyperOsOverscrollVertical()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                com.munzo.storepoint.ui.components.HeroCard(
                    shape = HyperOsSquircleShape(22.dp),
                    colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.errorContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = HyperOsSquircleShape(10.dp),
                                color = HyperOsTheme.colorScheme.error.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .widthIn(min = 36.dp, max = 36.dp)
                                    .height(36.dp)
                                    .testTag("recovery_status_badge")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Database Recovery",
                                        tint = HyperOsTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.widthIn(max = 20.dp).height(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = "DATABASE REPAIRED",
                                style = HyperOsTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = HyperOsTheme.colorScheme.onErrorContainer,
                                letterSpacing = 1.1.sp
                            )
                        }
                        Text(
                            text = "Corrupted Database Was Reset Safely",
                            style = HyperOsTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "StorePoint detected an unreadable database during startup, moved the damaged files into quarantine, and initialized a clean database so the app can run safely.",
                            style = HyperOsTheme.typography.bodyMedium,
                            color = HyperOsTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Diagnostic: ${prompt.reason}",
                            style = HyperOsTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = HyperOsTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                feedbackMessage?.let { msg ->
                    Surface(
                        shape = HyperOsSquircleShape(14.dp),
                        color = if (isErrorFeedback) {
                            HyperOsTheme.colorScheme.errorContainer
                        } else {
                            HyperOsTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = HyperOsTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isErrorFeedback) {
                                HyperOsTheme.colorScheme.onErrorContainer
                            } else {
                                HyperOsTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                val latestBackup = prompt.latestBackup
                if (latestBackup != null) {
                    com.munzo.storepoint.ui.components.HeroCard(
                        shape = HyperOsSquircleShape(20.dp),
                        colors = HyperOsCardDefaults.cardColors(containerColor = HyperOsTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Latest Local Backup Found",
                                style = HyperOsTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HyperOsTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${latestBackup.storeName} · ${latestBackup.dateTime}",
                                style = HyperOsTheme.typography.bodyMedium,
                                color = HyperOsTheme.colorScheme.onSurfaceVariant
                            )
                            if (!latestBackup.isEncrypted) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    com.munzo.storepoint.ui.components.HeroChip(
                                        text = "${latestBackup.productsCount} products",
                                        color = com.munzo.storepoint.ui.components.HeroColor.Primary,
                                        variant = com.munzo.storepoint.ui.components.HeroChipVariant.Flat
                                    )
                                    com.munzo.storepoint.ui.components.HeroChip(
                                        text = "${latestBackup.transactionsCount} sales",
                                        color = com.munzo.storepoint.ui.components.HeroColor.Primary,
                                        variant = com.munzo.storepoint.ui.components.HeroChipVariant.Flat
                                    )
                                    com.munzo.storepoint.ui.components.HeroChip(
                                        text = "${latestBackup.usersCount} staff",
                                        color = com.munzo.storepoint.ui.components.HeroColor.Primary,
                                        variant = com.munzo.storepoint.ui.components.HeroChipVariant.Flat
                                    )
                                }
                            }

                            if (latestBackup.isEncrypted || pendingImportRequiresPassword) {
                                com.munzo.storepoint.ui.components.HeroInput(
                                    value = passphrase,
                                    onValueChange = { passphrase = it },
                                    label = { Text("Backup Password") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            com.munzo.storepoint.ui.components.HeroButton(
                                onClick = {
                                    scope.launch {
                                        val content = withContext(Dispatchers.IO) {
                                            try {
                                                latestBackup.file.readText(Charsets.UTF_8)
                                            } catch (_: Exception) {
                                                null
                                            }
                                        }
                                        if (content.isNullOrBlank()) {
                                            feedbackMessage = "Local snapshot could not be read."
                                            isErrorFeedback = true
                                        } else {
                                            runRestore(content, passphrase)
                                        }
                                    }
                                },
                                enabled = !isRestoring,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_restore_latest_btn"),
                                text = if (isRestoring) "Restoring Backup..." else "Restore Latest Backup",
                                color = com.munzo.storepoint.ui.components.HeroColor.Primary,
                                variant = com.munzo.storepoint.ui.components.HeroButtonVariant.Solid,
                                size = com.munzo.storepoint.ui.components.HeroSize.Lg
                            )
                        }
                    }
                } else if (pendingImportRequiresPassword) {
                    com.munzo.storepoint.ui.components.HeroInput(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Backup Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (pendingImportedJson != null) {
                    com.munzo.storepoint.ui.components.HeroButton(
                        onClick = {
                            val raw = pendingImportedJson ?: return@HeroButton
                            runRestore(raw, passphrase)
                        },
                        enabled = !isRestoring && passphrase.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        text = "Restore Imported File",
                        color = com.munzo.storepoint.ui.components.HeroColor.Primary,
                        variant = com.munzo.storepoint.ui.components.HeroButtonVariant.Solid,
                        size = com.munzo.storepoint.ui.components.HeroSize.Lg
                    )
                }

                com.munzo.storepoint.ui.components.HeroButton(
                    onClick = { openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    enabled = !isRestoring,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_import_file_btn"),
                    text = "Import Backup File (.json)",
                    color = com.munzo.storepoint.ui.components.HeroColor.Primary,
                    variant = com.munzo.storepoint.ui.components.HeroButtonVariant.Bordered,
                    size = com.munzo.storepoint.ui.components.HeroSize.Lg
                )

                com.munzo.storepoint.ui.components.HeroButton(
                    onClick = onContinueFresh,
                    enabled = !isRestoring,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_start_fresh_btn"),
                    text = "Start Fresh (Keep Clean Database)",
                    color = com.munzo.storepoint.ui.components.HeroColor.Default,
                    variant = com.munzo.storepoint.ui.components.HeroButtonVariant.Light,
                    size = com.munzo.storepoint.ui.components.HeroSize.Md
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
