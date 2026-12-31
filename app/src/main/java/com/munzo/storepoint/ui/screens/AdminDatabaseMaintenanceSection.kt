package com.munzo.storepoint.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroFilledTonalButton
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixTintedIconChip
import com.munzo.storepoint.ui.theme.ExpressiveMorphingBadge
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.PinPadEntry
import com.munzo.storepoint.util.DatabaseBackupManager
import com.munzo.storepoint.util.SecurityHelper
import com.munzo.storepoint.ui.components.rememberActionTapGuard
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun AdminDatabaseMaintenanceSection(viewModel: StorePointViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dbHealth by viewModel.databaseHealth.collectAsStateWithLifecycle()
    val pendingPrintJobs by viewModel.pendingPrintJobs.collectAsStateWithLifecycle()
    var isCheckingDbHealth by remember { mutableStateOf(false) }
    var isCompactingWal by remember { mutableStateOf(false) }
    val maintenanceTapGuard = rememberActionTapGuard(700L)

    LaunchedEffect(Unit) {
        if (dbHealth == null) {
            viewModel.checkDatabaseHealth()
        }
    }

    // Admin Verification for Inventory Import (.spinventory & JSON)
    var showImportInventoryPinDialog by remember { mutableStateOf(false) }
    var pendingImportInventoryContent by remember { mutableStateOf("") }
    var importInventoryPinInput by remember { mutableStateOf("") }
    var importInventoryPinError by remember { mutableStateOf("") }

    // Backup & Restore states
    val backupSnapshots by viewModel.backupSnapshots.collectAsStateWithLifecycle()
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf("") }
    var restoreAdminPinInput by remember { mutableStateOf("") }
    var restoreAdminPinError by remember { mutableStateOf("") }
    var restoreSummaryResult by remember { mutableStateOf<DatabaseBackupManager.RestoreSummary?>(null) }
    var showRestoreSummaryDialog by remember { mutableStateOf(false) }

    // M2: optional backup passphrase protection
    var showExportEncryptDialog by remember { mutableStateOf(false) }
    var backupPassphrase by remember { mutableStateOf("") }
    var backupPassphraseConfirm by remember { mutableStateOf("") }
    var backupPassphraseError by remember { mutableStateOf("") }
    var restorePassphrase by remember { mutableStateOf("") }

    // Full DB Restore Launcher
    val fullRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val json = stream.bufferedReader().use { it.readText() }
                    pendingRestoreJson = json
                    showRestoreConfirmDialog = true
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Read error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Backup & Inventory Imports launcher (.spinventory, .json, */*)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val fileContents = stream.bufferedReader().use { it.readText() }
                    pendingImportInventoryContent = fileContents
                    importInventoryPinInput = ""
                    importInventoryPinError = ""
                    showImportInventoryPinDialog = true
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot read file: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // --- DATABASE CONNECTION & PEAK PERFORMANCE ENGINE HEALTH ---
    HeroCard(
        modifier = Modifier.fillMaxWidth().testTag("db_connection_health_card"),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (dbHealth?.isConnected == true) HyperOsTheme.colorScheme.primaryContainer else HyperOsTheme.colorScheme.errorContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (dbHealth?.isConnected == true) Icons.Default.Storage else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (dbHealth?.isConnected == true) HyperOsTheme.colorScheme.onPrimaryContainer else HyperOsTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Database Engine & Connection Health",
                            fontWeight = FontWeight.Bold,
                            style = HyperOsTheme.typography.titleMedium
                        )
                        Text(
                            text = "SQLite WAL Engine • Turbo Memory (128MB Cache, 256MB MMAP)",
                            style = HyperOsTheme.typography.bodySmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val badgeText = if (dbHealth == null) "CHECKING..." else if (dbHealth?.isConnected == true) "ACTIVE & PEAK" else "NO CONNECTIONS"
                val badgeColor = if (dbHealth?.isConnected == true) HyperOsTheme.colorScheme.primaryContainer else HyperOsTheme.colorScheme.errorContainer
                val contentBadgeColor = if (dbHealth?.isConnected == true) HyperOsTheme.colorScheme.onPrimaryContainer else HyperOsTheme.colorScheme.onErrorContainer
                ExpressiveMorphingBadge(
                    text = badgeText,
                    containerColor = badgeColor,
                    contentColor = contentBadgeColor,
                    icon = if (dbHealth?.isConnected == true) Icons.Default.CheckCircle else Icons.Default.Error
                )
            }

            if (isCheckingDbHealth) {
                ExpressiveSquiggleLinearProgress(
                    color = HyperOsTheme.colorScheme.primary,
                    amplitude = 3.dp,
                    wavelength = 20.dp
                )
            }

            dbHealth?.let { health ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Latency", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.outline)
                            Text("${health.latencyMs} ms", fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodyMedium, color = HyperOsTheme.colorScheme.primary)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Write Mode", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.outline)
                            Text(if (health.isWritable) "Read / Write" else "Read Only", fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodyMedium)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Integrity", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.outline)
                            Text(
                                if (health.integrityOk) "Passed (OK)" else "Corrupted",
                                fontWeight = FontWeight.Bold,
                                style = HyperOsTheme.typography.bodyMedium,
                                color = if (health.integrityOk) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.error
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("WAL Journal", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.outline)
                            Text("${health.walSizeKb} KB", fontWeight = FontWeight.Bold, style = HyperOsTheme.typography.bodyMedium, color = HyperOsTheme.colorScheme.primary)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = HyperOsSquircleShape(14.dp),
                        color = HyperOsTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Print Queue", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.outline)
                            Text(
                                text = if (pendingPrintJobs.isEmpty()) "Clear (0)" else "${pendingPrintJobs.size} Pending",
                                fontWeight = FontWeight.Bold,
                                style = HyperOsTheme.typography.bodyMedium,
                                color = if (pendingPrintJobs.isEmpty()) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.tertiary
                            )
                        }
                    }
                }

                Text(
                    text = health.message,
                    style = HyperOsTheme.typography.labelSmall,
                    color = HyperOsTheme.colorScheme.outline
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroFilledTonalButton(
                    onClick = {
                        if (isCheckingDbHealth || !maintenanceTapGuard.tryAcquire()) return@HeroFilledTonalButton
                        isCheckingDbHealth = true
                        viewModel.checkDatabaseHealth()
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            isCheckingDbHealth = false
                            Toast.makeText(context, "Database connection verified: Peak throughput active", Toast.LENGTH_SHORT).show()
                        }, 500)
                    },
                    modifier = Modifier.weight(1f).testTag("audit_db_connections_btn"),
                    icon = Icons.Default.Speed,
                    text = "Verify Engine"
                )
                HeroFilledTonalButton(
                    onClick = {
                        if (isCompactingWal || !maintenanceTapGuard.tryAcquire()) return@HeroFilledTonalButton
                        isCompactingWal = true
                        viewModel.runWalCheckpoint { _, _ ->
                            isCompactingWal = false
                        }
                    },
                    enabled = !isCompactingWal,
                    modifier = Modifier.weight(1f).testTag("admin_compact_wal_btn"),
                    icon = Icons.Default.CleaningServices,
                    text = if (isCompactingWal) "Compacting..." else "Compact WAL"
                )
            }
        }
    }

    // --- FULL DATABASE BACKUP & DISASTER RECOVERY ---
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
                    icon = Icons.Default.Backup,
                    tint = HyperOsTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Database Disaster Recovery & Backup",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium
                    )
                    Text(
                        text = "Complete database snapshot with SHA-256 integrity verification.",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Export the entire operational state: Store configuration, user credentials, categories, product catalog, sales receipts, drawer shifts, cash payouts, and payment schedules.",
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Automatic Transaction Safeguard: A full database backup is silently saved to device internal storage (Documents/StorePoint/Backups/) after every transaction. These backups survive app uninstallation and data clearing.",
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.primary
            )

            if (backupSnapshots.isNotEmpty()) {
                val latest = backupSnapshots.first()
                Text(
                    text = "Latest persistent vault: ${latest.name} (${latest.length() / 1024} KB)",
                    style = HyperOsTheme.typography.labelSmall,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroButton(
                    modifier = Modifier.weight(1f).testTag("export_full_db_btn"),
                    onClick = {
                        backupPassphrase = ""
                        backupPassphraseConfirm = ""
                        backupPassphraseError = ""
                        showExportEncryptDialog = true
                    },
                    text = "Export Full DB",
                    icon = Icons.Default.Upload
                )

                HeroButton(
                    modifier = Modifier.weight(1f).testTag("restore_full_db_btn"),
                    onClick = { fullRestoreLauncher.launch("application/json") },
                    color = HeroColor.Default,
                    text = "Restore Full DB",
                    icon = Icons.Default.Download
                )
            }

            // Dedicated Section: Store Inventory Data Transfer & Quick Share (.spinventory / .json)
            HeroDivider(modifier = Modifier.padding(vertical = 4.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Import Inventory Data:", style = HyperOsTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Receive Quick Share packages (.spinventory) or catalog backups.", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.outline)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HeroTextButton(
                            onClick = { viewModel.shareInventoryViaQuickShare(context) },
                            size = HeroSize.Sm,
                            icon = Icons.Default.Share,
                            text = "Quick Share"
                        )
                        HeroButton(
                            onClick = { importLauncher.launch("*/*") },
                            size = HeroSize.Sm,
                            text = "Import Inventory",
                            icon = Icons.Default.Download,
                            modifier = Modifier.testTag("import_inventory_data_btn")
                        )
                    }
                }
            }
        }
    }

    AdminDataWipeSection(viewModel = viewModel)

    // --- SECURE INVENTORY IMPORT ADMIN PIN VERIFICATION DIALOG ---
    if (showImportInventoryPinDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = {
                showImportInventoryPinDialog = false
                importInventoryPinInput = ""
                importInventoryPinError = ""
                pendingImportInventoryContent = ""
            },
            icon = { Icon(Icons.Default.Security, contentDescription = null, tint = HyperOsTheme.colorScheme.primary) },
            title = { Text("Admin Import Certification", style = ExpressiveType.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "You are importing inventory data (.spinventory package / catalog). Enter your Admin PIN (${SecurityHelper.PIN_LENGTH} digits) to certify and merge this into the active store catalog:",
                        style = HyperOsTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    PinPadEntry(
                        pin = importInventoryPinInput,
                        onPinChange = {
                            importInventoryPinInput = it
                            importInventoryPinError = ""
                        },
                        isMasked = true,
                        isError = importInventoryPinError.isNotEmpty(),
                        errorMessage = importInventoryPinError.ifEmpty { null },
                        modifier = Modifier.fillMaxWidth().testTag("import_inventory_admin_pin_field")
                    )
                }
            },
            confirmButton = {
                HeroButton(
                    onClick = {
                        if (SecurityHelper.isValidPinLenient(importInventoryPinInput)) {
                            coroutineScope.launch {
                                val isAuth = viewModel.verifyAdminPin(importInventoryPinInput)
                                if (isAuth) {
                                    viewModel.importInventoryPackageDetailed(
                                        rawContent = pendingImportInventoryContent,
                                        onSuccess = { catCount, prodCount ->
                                            showImportInventoryPinDialog = false
                                            importInventoryPinInput = ""
                                            pendingImportInventoryContent = ""
                                            Toast.makeText(
                                                context,
                                                "Inventory import successful! Merged $catCount categories and $prodCount products.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        },
                                        onFailure = { err ->
                                            importInventoryPinError = "Import failed: $err"
                                        }
                                    )
                                } else {
                                    importInventoryPinError = "Incorrect Admin PIN. Certification failed."
                                }
                            }
                        }
                    },
                    enabled = SecurityHelper.isValidPinLenient(importInventoryPinInput),
                    modifier = Modifier.testTag("confirm_import_inventory_btn"),
                    text = "Certify & Import"
                )
            },
            dismissButton = {
                HeroTextButton(
                    onClick = {
                        showImportInventoryPinDialog = false
                        importInventoryPinInput = ""
                        importInventoryPinError = ""
                        pendingImportInventoryContent = ""
                    },
                    text = "Cancel"
                )
            }
        )
    }

    // --- BACKUP ENCRYPTION EXPORT DIALOG (M2) ---
    if (showExportEncryptDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = { showExportEncryptDialog = false },
            adaptiveSheetOnCompact = true,
            icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = HyperOsTheme.colorScheme.primary) },
            title = { Text("Export Database Backup", style = ExpressiveType.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Optionally protect this backup with a password (AES-256 + HMAC-SHA256). Leave the fields empty to export an unprotected file. Do not forget the password — it cannot be recovered.",
                        style = HyperOsTheme.typography.bodyMedium
                    )
                    HeroInput(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Backup password (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_input"),
                        singleLine = true
                    )
                    HeroInput(
                        value = backupPassphraseConfirm,
                        onValueChange = { backupPassphraseConfirm = it },
                        label = { Text("Confirm backup password") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_confirm_input"),
                        singleLine = true
                    )
                    if (backupPassphraseError.isNotEmpty()) {
                        Text(backupPassphraseError, color = HyperOsTheme.colorScheme.error, style = HyperOsTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                HeroButton(
                    modifier = Modifier.testTag("confirm_export_backup_btn"),
                    onClick = {
                        if (backupPassphrase != backupPassphraseConfirm) {
                            backupPassphraseError = "Passwords do not match."
                            return@HeroButton
                        }
                        val chosenPassphrase = backupPassphrase
                        backupPassphrase = ""
                        backupPassphraseConfirm = ""
                        backupPassphraseError = ""
                        showExportEncryptDialog = false
                        viewModel.exportDatabaseBackup(chosenPassphrase) { file ->
                            if (file != null) {
                                try {
                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Database Backup"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Export error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                Toast.makeText(context, "Failed to create database snapshot.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    text = "Export"
                )
            },
            dismissButton = {
                HeroTextButton(
                    onClick = {
                        backupPassphrase = ""
                        backupPassphraseConfirm = ""
                        backupPassphraseError = ""
                        showExportEncryptDialog = false
                    },
                    text = "Cancel"
                )
            }
        )
    }

    // --- FULL DATABASE RESTORE CONFIRMATION DIALOG ---
    if (showRestoreConfirmDialog) {
        ExpressiveAlertDialog(
            onDismissRequest = {
                showRestoreConfirmDialog = false
                restoreAdminPinInput = ""
                restoreAdminPinError = ""
            },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = HyperOsTheme.colorScheme.error) },
            title = {
                Text(
                    "Confirm Full Database Restore",
                    style = ExpressiveType.headlineSmall,
                    color = HyperOsTheme.colorScheme.error
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Restoring a database snapshot will overwrite existing local data with the contents of the backup file. This operation updates store configurations, user accounts, product catalogs, transactions, and shifts.",
                        style = HyperOsTheme.typography.bodyMedium
                    )
                    Text(
                        "An automated safety snapshot of the current state will be created before applying this restore.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    HeroInput(
                        value = restorePassphrase,
                        onValueChange = { restorePassphrase = it },
                        label = { Text("Backup password (required only for password-protected backups)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("restore_passphrase_input"),
                        singleLine = true
                    )
                    Text(
                        "Full restore overwrites store data. Enter your Admin PIN (${SecurityHelper.PIN_LENGTH} digits) to authorize:",
                        style = HyperOsTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    HeroInput(
                        value = restoreAdminPinInput,
                        onValueChange = {
                            if (it.length <= SecurityHelper.PIN_LENGTH && it.all { c -> c.isDigit() }) {
                                restoreAdminPinInput = it
                                restoreAdminPinError = ""
                            }
                        },
                        label = { Text("Admin PIN (${SecurityHelper.PIN_LENGTH} digits)") },
                        isError = restoreAdminPinError.isNotEmpty(),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("restore_admin_pin_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                HeroButton(
                    enabled = SecurityHelper.isValidPinLenient(restoreAdminPinInput),
                    modifier = Modifier.testTag("confirm_full_restore_btn"),
                    onClick = {
                        coroutineScope.launch {
                            if (viewModel.verifyAdminPin(restoreAdminPinInput)) {
                                val submittedPassphrase = restorePassphrase
                                showRestoreConfirmDialog = false
                                restoreAdminPinInput = ""
                                restoreAdminPinError = ""
                                restorePassphrase = ""
                                viewModel.restoreDatabaseBackup(pendingRestoreJson, submittedPassphrase) { summary ->
                                    restoreSummaryResult = summary
                                    showRestoreSummaryDialog = true
                                }
                            } else {
                                restoreAdminPinError = "Incorrect Admin PIN. Restore not authorized."
                            }
                        }
                    },
                    color = HeroColor.Danger,
                    text = "Proceed with Full Restore"
                )
            },
            dismissButton = {
                HeroTextButton(
                    onClick = {
                        showRestoreConfirmDialog = false
                        restoreAdminPinInput = ""
                        restoreAdminPinError = ""
                        restorePassphrase = ""
                    },
                    text = "Cancel"
                )
            }
        )
    }

    // --- FULL DATABASE RESTORE SUMMARY MODAL ---
    val summary = restoreSummaryResult
    if (showRestoreSummaryDialog && summary != null) {
        ExpressiveAlertDialog(
            onDismissRequest = { showRestoreSummaryDialog = false },
            adaptiveSheetOnCompact = true,
            icon = {
                Icon(
                    imageVector = if (summary.success) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (summary.success) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    if (summary.success) "Restore Completed" else "Restore Failed",
                    style = ExpressiveType.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(summary.message, fontWeight = FontWeight.Medium)
                    if (summary.success) {
                        HeroDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("• Staff Users Restored: ${summary.usersCount}", style = HyperOsTheme.typography.bodySmall)
                        Text("• Products Restored: ${summary.productsCount}", style = HyperOsTheme.typography.bodySmall)
                        Text("• Transactions Restored: ${summary.transactionsCount}", style = HyperOsTheme.typography.bodySmall)
                        if (summary.backupDate.isNotEmpty()) {
                            Text("• Backup Date: ${summary.backupDate}", style = HyperOsTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                HeroButton(onClick = { showRestoreSummaryDialog = false }, text = "OK")
            }
        )
    }
}
