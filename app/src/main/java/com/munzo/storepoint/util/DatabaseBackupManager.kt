package com.munzo.storepoint.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.munzo.storepoint.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object DatabaseBackupManager {

    private const val TAG = "DatabaseBackupManager"
    private const val STREAM_BUFFER_BYTES = 16 * 1024

    data class RestoreSummary(
        val success: Boolean,
        val message: String,
        val productsCount: Int = 0,
        val transactionsCount: Int = 0,
        val usersCount: Int = 0,
        val backupDate: String = ""
    )

    data class BackupMetadata(
        val dateTime: String,
        val storeName: String,
        val productsCount: Int,
        val transactionsCount: Int,
        val usersCount: Int,
        val checksum: String,
        val file: File,
        val isEncrypted: Boolean = false
    )

    private val fileDateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    private const val BACKUP_PBKDF2_ITERATIONS = 120_000

    private fun formatFileDate(date: Date): String = synchronized(fileDateFormat) {
        fileDateFormat.format(date)
    }

    private fun base64Encode(bytes: ByteArray): String =
        BackupIntegrityCodec.encodeBase64(bytes)

    private fun base64Decode(str: String): ByteArray =
        BackupIntegrityCodec.decodeBase64(str)

    private fun deriveBackupKeys(passphrase: String, salt: ByteArray): Pair<ByteArray, ByteArray> {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, BACKUP_PBKDF2_ITERATIONS, 512)
        val material = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Pair(material.copyOfRange(0, 32), material.copyOfRange(32, 64))
    }

    /**
     * Opens [file] as a buffered stream, automatically wrapping in [GZIPInputStream] when
     * the file starts with GZIP magic bytes (`0x1F 0x8B`).
     */
    fun openBackupInputStream(file: File): InputStream {
        val buffered = BufferedInputStream(FileInputStream(file), STREAM_BUFFER_BYTES)
        buffered.mark(2)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()
        return if (b0 == 0x1F && b1 == 0x8B) {
            GZIPInputStream(buffered, STREAM_BUFFER_BYTES)
        } else {
            buffered
        }
    }

    /**
     * Reads UTF-8 backup JSON text from either a plain `.json` or GZIP-compressed `.json.gz` file.
     */
    suspend fun readBackupFileText(file: File): String = withContext(Dispatchers.IO) {
        openBackupInputStream(file).use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        }
    }

    private fun isBackupFileName(file: File): Boolean {
        val lower = file.name.lowercase(Locale.US)
        return lower.endsWith(".json") || lower.endsWith(".json.gz")
    }

    private fun copyFileStreaming(source: File, destination: File) {
        BufferedInputStream(FileInputStream(source), STREAM_BUFFER_BYTES).use { input ->
            BufferedOutputStream(FileOutputStream(destination), STREAM_BUFFER_BYTES).use { output ->
                input.copyTo(output, STREAM_BUFFER_BYTES)
            }
        }
    }

    suspend fun encryptBackupJson(jsonContent: String, passphrase: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                if (passphrase.isEmpty()) {
                    return@withContext Result.failure(Exception("Backup encryption password must not be empty."))
                }
                val random = SecureRandom()
                val salt = ByteArray(16)
                val iv = ByteArray(16)
                random.nextBytes(salt)
                random.nextBytes(iv)
                val (encKey, macKey) = deriveBackupKeys(passphrase, salt)

                val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(encKey, "AES"), IvParameterSpec(iv))
                val plain = jsonContent.toByteArray(Charsets.UTF_8)
                val first = cipher.update(plain, 0, plain.size)
                val tail = cipher.doFinal()
                val ciphertext = ByteArray(first.size + tail.size)
                first.copyInto(ciphertext, 0)
                tail.copyInto(ciphertext, first.size)

                val mac = Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(macKey, "HmacSHA256"))
                mac.update(iv, 0, iv.size)
                mac.update(ciphertext, 0, ciphertext.size)
                val tag = mac.doFinal()

                val envelope = JSONObject().apply {
                    put("enc", 1)
                    put("iterations", BACKUP_PBKDF2_ITERATIONS)
                    put("salt", base64Encode(salt))
                    put("iv", base64Encode(iv))
                    put("mac", base64Encode(tag))
                    put("data", base64Encode(ciphertext))
                }
                Result.success(envelope.toString())
            } catch (e: Exception) {
                Result.failure(Exception("Backup encryption failed: ${e.localizedMessage}"))
            }
        }

    suspend fun decryptBackupJson(envelopeContent: String, passphrase: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val root = JSONObject(envelopeContent)
                if (root.optInt("enc", 0) != 1) {
                    return@withContext Result.failure(Exception("This file does not look like an encrypted StorePoint backup."))
                }
                if (passphrase.isEmpty()) {
                    return@withContext Result.failure(Exception("A backup password is required to restore this file."))
                }

                val salt = base64Decode(root.getString("salt"))
                val iv = base64Decode(root.getString("iv"))
                val expectedTag = base64Decode(root.getString("mac"))
                val ciphertext = base64Decode(root.getString("data"))
                val (encKey, macKey) = deriveBackupKeys(passphrase, salt)

                val mac = Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(macKey, "HmacSHA256"))
                mac.update(iv, 0, iv.size)
                mac.update(ciphertext, 0, ciphertext.size)
                val actualTag = mac.doFinal()
                if (!MessageDigest.isEqual(expectedTag, actualTag)) {
                    return@withContext Result.failure(Exception("Incorrect backup password — MAC verification failed."))
                }

                val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(encKey, "AES"), IvParameterSpec(iv))
                val plain = cipher.doFinal(ciphertext)
                Result.success(String(plain, Charsets.UTF_8))
            } catch (e: Exception) {
                Result.failure(Exception("Failed to decrypt backup: ${e.localizedMessage}"))
            }
        }

    suspend fun exportBackupJson(db: AppDatabase): String =
        BackupJsonExporter.export(db = db, formattedDate = TimestampFormatters.formatIsoDateTime(Date()))

    /**
     * Streams the entire database backup directly to [targetFile] in O(1) heap memory without
     * building an in-memory JSON DOM or full-database String.
     *
     * When [compressGzip] is true, wraps the stream in [GZIPOutputStream] (typically 75–85% smaller).
     */
    suspend fun exportBackupToFile(
        db: AppDatabase,
        targetFile: File,
        compressGzip: Boolean = false
    ): File = withContext(Dispatchers.IO) {
        targetFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        val formattedDate = TimestampFormatters.formatIsoDateTime(Date())
        FileOutputStream(targetFile).use { fileOut ->
            if (compressGzip) {
                GZIPOutputStream(BufferedOutputStream(fileOut, STREAM_BUFFER_BYTES)).use { gzOut ->
                    BackupJsonExporter.exportToStream(db, formattedDate, gzOut)
                    gzOut.finish()
                }
            } else {
                BackupJsonExporter.exportToStream(db, formattedDate, fileOut)
            }
        }
        targetFile
    }

    suspend fun importAndRestoreBackupJson(
        context: Context,
        db: AppDatabase,
        jsonContent: String
    ): RestoreSummary = BackupJsonImporter.importAndRestore(db = db, jsonContent = jsonContent)

    /**
     * Restores a backup directly from [file], transparently supporting both plain `.json` and
     * GZIP-compressed `.json.gz` files.
     */
    suspend fun importAndRestoreFromFile(
        context: Context,
        db: AppDatabase,
        file: File
    ): RestoreSummary = withContext(Dispatchers.IO) {
        try {
            val content = readBackupFileText(file)
            BackupJsonImporter.importAndRestore(db = db, jsonContent = content)
        } catch (e: Exception) {
            RestoreSummary(false, "Failed to read backup file: ${e.localizedMessage}")
        }
    }

    suspend fun saveBackupToFile(context: Context, jsonContent: String): File = withContext(Dispatchers.IO) {
        val backupDir = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }
        val filename = "storepoint_backup_${formatFileDate(Date())}.json"
        val file = File(backupDir, filename)
        BufferedOutputStream(FileOutputStream(file), STREAM_BUFFER_BYTES).use { out ->
            out.write(jsonContent.toByteArray(Charsets.UTF_8))
        }
        file
    }

    /**
     * Streams a fresh unencrypted backup directly into the app's backups directory in O(1) RAM.
     */
    suspend fun exportBackupDirectToAppDir(
        context: Context,
        db: AppDatabase,
        compressGzip: Boolean = false
    ): File = withContext(Dispatchers.IO) {
        val backupDir = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }
        val ext = if (compressGzip) "json.gz" else "json"
        val file = File(backupDir, "storepoint_backup_${formatFileDate(Date())}.$ext")
        exportBackupToFile(db = db, targetFile = file, compressGzip = compressGzip)
    }

    fun shareBackupFile(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        val uri: Uri = FileProvider.getUriForFile(context, authority, file)
        val mimeType = if (file.name.endsWith(".gz", ignoreCase = true)) {
            "application/gzip"
        } else {
            "application/json"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "StorePoint POS Backup - ${file.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export / Share Database Backup"))
    }

    fun getPersistentBackupDirectory(context: Context): File =
        File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }

    /**
     * Streams the live database once directly to a temporary vault file in O(1) RAM, atomically
     * swaps `storepoint_vault_latest.json`, and duplicates via buffered stream copies (eliminating
     * full-database `String` and triple `toByteArray()` heap spikes).
     */
    suspend fun savePersistentSnapshot(context: Context, db: AppDatabase, txId: Int? = null): File? =
        withContext(Dispatchers.IO) {
            try {
                val targetDir = getPersistentBackupDirectory(context)
                if (!targetDir.exists()) targetDir.mkdirs()

                val canonicalFile = File(targetDir, "storepoint_vault_latest.json")
                val tempFile = File(targetDir, "storepoint_vault_latest.tmp")
                exportBackupToFile(db = db, targetFile = tempFile, compressGzip = false)
                if (canonicalFile.exists()) canonicalFile.delete()
                if (!tempFile.renameTo(canonicalFile)) {
                    copyFileStreaming(tempFile, canonicalFile)
                    tempFile.delete()
                }

                val stamp = formatFileDate(Date())
                if (txId != null) {
                    val txFile = File(targetDir, "storepoint_tx_${txId}_$stamp.json")
                    copyFileStreaming(canonicalFile, txFile)
                }

                try {
                    val localDir = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }
                    val localFile = File(localDir, "storepoint_backup_$stamp.json")
                    copyFileStreaming(canonicalFile, localFile)
                } catch (e: Exception) {
                    Log.w(TAG, "Local backup mirror copy skipped: ${e.message}")
                }

                val allTxFiles = targetDir.listFiles { file ->
                    file.name.startsWith("storepoint_tx_") && isBackupFileName(file)
                }?.sortedByDescending { it.lastModified() }

                if (allTxFiles != null && allTxFiles.size > 50) {
                    for (i in 50 until allTxFiles.size) {
                        try {
                            allTxFiles[i].delete()
                        } catch (e: Exception) {
                            Log.w(TAG, "Old transaction backup cleanup skipped: ${e.message}")
                        }
                    }
                }

                canonicalFile
            } catch (e: Exception) {
                Log.e(TAG, "Persistent snapshot error: ${e.message}", e)
                null
            }
        }

    fun getLatestPersistentBackup(context: Context): File? {
        val persistentDir = getPersistentBackupDirectory(context)
        val canonical = File(persistentDir, "storepoint_vault_latest.json")
        if (canonical.exists() && canonical.length() > 0) return canonical

        val persistentFiles = persistentDir.listFiles { file ->
            isBackupFileName(file) && file.length() > 0
        }?.sortedByDescending { it.lastModified() }

        if (!persistentFiles.isNullOrEmpty()) return persistentFiles.first()

        return listLocalSnapshots(context).firstOrNull()
    }

    /**
     * Streams [file] in O(1) memory (< 32 KB buffer) to extract backup metadata without loading
     * the file into a `String` or `JSONObject` DOM. Supports both `.json` and `.json.gz`.
     */
    fun peekBackupMetadata(file: File): BackupMetadata? {
        if (!file.exists() || file.length() == 0L) return null
        val fallbackDate = TimestampFormatters.formatIsoDateTime(Date(file.lastModified()))
        val streamed = StreamingBackupMetadataPeeker.peek(file, fallbackDate)
        if (streamed != null) return streamed
        Log.w(TAG, "Error peeking backup metadata for ${file.name}")
        return null
    }

    suspend fun autoCreateLocalSnapshot(context: Context, db: AppDatabase) = withContext(Dispatchers.IO) {
        try {
            savePersistentSnapshot(context, db)
            val dir = File(context.filesDir, "backups")
            if (dir.exists() && dir.isDirectory) {
                val sevenDaysAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)
                dir.listFiles()?.forEach { file ->
                    if (file.lastModified() < sevenDaysAgo) {
                        file.delete()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("BackupManager", "Auto-snapshot failed", e)
        }
    }

    fun listLocalSnapshots(context: Context): List<File> {
        val persistentFiles = try {
            getPersistentBackupDirectory(context)
                .listFiles()?.filter { isBackupFileName(it) } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        val localFiles = try {
            File(context.filesDir, "backups")
                .listFiles()?.filter { isBackupFileName(it) } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        return (persistentFiles + localFiles)
            .distinctBy { it.name }
            .sortedByDescending { it.lastModified() }
    }
}
