package com.munzo.storepoint.ui

import androidx.lifecycle.viewModelScope
import com.munzo.storepoint.util.CrashDiagnosticsManager
import com.munzo.storepoint.util.DatabaseBackupManager
import com.munzo.storepoint.util.SecurityHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

// --- System Observability & Crash Diagnostics ---
internal fun StorePointViewModel.backupRefreshCrashLogsImpl() {
    viewModelScope.launch(Dispatchers.IO) {
        try {
            crashLogs.value = CrashDiagnosticsManager.getCrashLogs(context)
        } catch (e: Exception) {
            android.util.Log.w("StorePointViewModel", "Failed reading crash logs: ${e.message}")
        }
    }
}

internal fun StorePointViewModel.backupClearCrashLogsImpl() {
    viewModelScope.launch(Dispatchers.IO) {
        try {
            CrashDiagnosticsManager.clearCrashLogs(context)
            crashLogs.value = emptyList()
        } catch (e: Exception) {
            android.util.Log.w("StorePointViewModel", "Failed clearing crash logs: ${e.message}")
        }
    }
}

internal fun StorePointViewModel.backupGetDiagnosticReportImpl(): String {
    return CrashDiagnosticsManager.generateDiagnosticsReport(context)
}

// --- Disaster Recovery & Database Backup ---
internal fun StorePointViewModel.backupRefreshBackupSnapshotsImpl() {
    viewModelScope.launch(Dispatchers.IO) {
        try {
            backupSnapshots.value = DatabaseBackupManager.listLocalSnapshots(context)
        } catch (e: Exception) {
            android.util.Log.w("StorePointViewModel", "Failed reading backup snapshots: ${e.message}")
        }
    }
}

internal fun StorePointViewModel.backupCheckAndPerformDailyAutoBackupImpl() {
    val lastAutoBackupDate = prefs.getString("last_auto_backup_date", "")
    val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    if (lastAutoBackupDate != today) {
        viewModelScope.launch {
            try {
                DatabaseBackupManager.autoCreateLocalSnapshot(context, db)
                prefs.edit().putString("last_auto_backup_date", today).apply()
                backupRefreshBackupSnapshotsImpl()
                android.util.Log.d("StorePointViewModel", "Automated daily safety snapshot created for $today")
            } catch (e: Exception) {
                android.util.Log.e("StorePointViewModel", "Failed to create automated daily snapshot", e)
            }
        }
    }
}

internal fun StorePointViewModel.backupExportDatabaseBackupImpl(onCompleted: (File?) -> Unit) {
    backupExportDatabaseBackupImpl(
        passphrase = "",
        onSuccess = { file ->
            backupRefreshBackupSnapshotsImpl()
            onCompleted(file)
        },
        onFailure = {
            onCompleted(null)
        }
    )
}

internal fun StorePointViewModel.backupExportDatabaseBackupImpl(passphrase: String, onCompleted: (File?) -> Unit) {
    backupExportDatabaseBackupImpl(
        passphrase = passphrase,
        onSuccess = { file ->
            backupRefreshBackupSnapshotsImpl()
            onCompleted(file)
        },
        onFailure = {
            onCompleted(null)
        }
    )
}

internal fun StorePointViewModel.backupExportDatabaseBackupImpl(onSuccess: (File) -> Unit, onFailure: (String) -> Unit) {
    backupExportDatabaseBackupImpl(passphrase = "", onSuccess = onSuccess, onFailure = onFailure)
}

internal fun StorePointViewModel.backupExportDatabaseBackupImpl(passphrase: String, onSuccess: (File) -> Unit, onFailure: (String) -> Unit) {
    viewModelScope.launch {
        try {
            val file = withContext(Dispatchers.IO) {
                var json = DatabaseBackupManager.exportBackupJson(db)
                if (passphrase.isNotEmpty()) {
                    DatabaseBackupManager.encryptBackupJson(json, passphrase)
                        .onSuccess { envelope -> json = envelope }
                        .onFailure { err -> throw Exception(err.localizedMessage ?: "Encryption failed.") }
                }
                DatabaseBackupManager.saveBackupToFile(context, json)
            }
            backupRefreshBackupSnapshotsImpl()
            onSuccess(file)
        } catch (e: Exception) {
            onFailure("Database backup export failed: ${e.localizedMessage}")
        }
    }
}

internal fun StorePointViewModel.backupRestoreDatabaseBackupImpl(jsonContent: String, passphrase: String = "", onResult: (DatabaseBackupManager.RestoreSummary) -> Unit) {
    viewModelScope.launch {
        // M2: transparently decrypt passphrase-protected backups before import.
        var finalJson = jsonContent
        if (jsonContent.trimStart().startsWith("{")) {
            try {
                val probe = JSONObject(jsonContent)
                if (probe.optInt("enc", 0) == 1) {
                    val decrypted = DatabaseBackupManager.decryptBackupJson(jsonContent, passphrase)
                    decrypted
                        .onSuccess { plain -> finalJson = plain }
                        .onFailure { err ->
                            onResult(DatabaseBackupManager.RestoreSummary(false, err.localizedMessage ?: "Backup decryption failed."))
                            return@launch
                        }
                }
            } catch (_: Exception) {
                // Not an encrypted envelope — fall through and treat as a plain backup.
            }
        }

        val summary = DatabaseBackupManager.importAndRestoreBackupJson(context, db, finalJson)
        if (summary.success) {
            DatabaseBackupManager.autoCreateLocalSnapshot(context, db)
            backupRefreshBackupSnapshotsImpl()
        }
        onResult(summary)
    }
}

internal fun StorePointViewModel.backupRestoreFromPersistentBackupImpl(
    file: File,
    onResult: (DatabaseBackupManager.RestoreSummary) -> Unit
) {
    viewModelScope.launch {
        try {
            val content = withContext(Dispatchers.IO) {
                file.readText(Charsets.UTF_8)
            }
            val summary = DatabaseBackupManager.importAndRestoreBackupJson(context, db, content)
            if (summary.success) {
                val cfg = withContext(Dispatchers.IO) {
                    db.storeConfigDao.getStoreConfigSync()
                }
                if (cfg != null && cfg.setupCompleted) {
                    setOnboardingCompleted(true)
                    val admins = withContext(Dispatchers.IO) {
                        db.userDao.getAllUsersSync().filter { it.role == "ADMIN" }
                    }
                    if (admins.isNotEmpty()) {
                        activeUser.value = admins.first()
                    }
                }
                DatabaseBackupManager.savePersistentSnapshot(context, db)
                backupRefreshBackupSnapshotsImpl()
            }
            onResult(summary)
        } catch (e: Exception) {
            onResult(DatabaseBackupManager.RestoreSummary(false, "Failed to restore backup: ${e.localizedMessage}"))
        }
    }
}

internal fun StorePointViewModel.backupClearAllDatabaseDataImpl(adminPass: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) {
    viewModelScope.launch {
        try {
            val isAuthorized = verifyAdminPin(adminPass)

            if (isAuthorized) {
                withContext(Dispatchers.IO) {
                    // Clear all database tables
                    db.clearAllTables()
                    
                    // Repopulate setup templates
                    repository.prePopulateData()
                }
                
                // Clear all shared preferences
                prefs.edit().clear().apply()
                // The session cache lives in its own preference file, so the wipe above
                // does not reach it. A "wipe everything" must not leave a stale cart
                // draft behind that could reappear on the next sign-in.
                sessionCache.clearAll()
                isAlwaysOnEnabled.value = false
                kioskPin.value = ""
                isOnboardingCompleted.value = false
                isKioskModeActive.value = false

                // Reset ViewModel session/user state
                activeUser.value = null
                clearCart()

                onSuccess()
            } else {
                onFailure("Invalid admin ${SecurityHelper.PIN_LENGTH}-digit PIN.")
            }
        } catch (e: Exception) {
            android.util.Log.e("StorePointViewModel", "Error wiping data", e)
            onFailure(e.localizedMessage ?: "Failed to clean database.")
        }
    }
}
