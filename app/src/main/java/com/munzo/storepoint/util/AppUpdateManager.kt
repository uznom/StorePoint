package com.munzo.storepoint.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val latestVersionTag: String,
    val releaseName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val isNewer: Boolean,
    val publishedAt: String,
    val assetSize: Long,
    val sha256Checksum: String = ""
)

sealed class UpdateDownloadState {
    object Idle : UpdateDownloadState()
    data class Downloading(val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : UpdateDownloadState()
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState()
    data class Error(val message: String) : UpdateDownloadState()
}

object AppUpdateManager {

    // Default GitHub repository for checking releases.
    // Users or admins can override this in StorePoint Settings if they host on their own GitHub fork.
    var githubRepoOwner: String = "uznom"
    var githubRepoName: String = "StorePoint"

    // SECURITY (audit M3): kept private so the token can never be read back into logs,
    // crash reports, or UI state. It lives only in memory (never persisted to prefs/disk)
    // and is attached exclusively to HTTPS request headers inside this object.
    private var githubToken: String = ""

    /** Sets an optional GitHub token for private-repository update checks. Never logged or persisted. */
    fun setGithubToken(token: String) {
        githubToken = token.trim()
    }

    private val GITHUB_IDENT_REGEX = Regex("^[A-Za-z0-9_.-]{1,100}$")
    private const val MAX_APK_BYTES = 200L * 1024 * 1024 // 200 MB safety ceiling
    private const val MAX_CHECKSUM_BYTES = 1024 * 1024 // 1 MB safety ceiling

    internal fun isValidGitHubIdentifier(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isNotEmpty() &&
            trimmed != "." &&
            trimmed != ".." &&
            GITHUB_IDENT_REGEX.matches(trimmed)
    }

    internal fun isAllowedUpdateUrl(urlStr: String): Boolean {
        return try {
            val u = URL(urlStr)
            if (!u.protocol.equals("https", ignoreCase = true)) return false
            if (!u.userInfo.isNullOrEmpty()) return false
            if (u.port != -1 && u.port != 443) return false
            val host = u.host?.lowercase()?.trimEnd('.') ?: return false
            if (host.isEmpty()) return false
            host == "github.com" ||
                host == "api.github.com" ||
                (host.endsWith(".githubusercontent.com") && host.length > ".githubusercontent.com".length)
        } catch (_: Exception) {
            false
        }
    }

    internal fun resolveSafeDownloadFile(targetDir: File, fileName: String): File {
        val trimmed = fileName.trim()
        if (trimmed.isEmpty() ||
            trimmed.contains('/') ||
            trimmed.contains('\\') ||
            trimmed.contains("..") ||
            trimmed == "."
        ) {
            throw SecurityException("Invalid download filename.")
        }
        val canonicalDir = targetDir.canonicalFile
        val candidate = File(canonicalDir, trimmed).canonicalFile
        val expectedPrefix = canonicalDir.path.trimEnd(File.separatorChar) + File.separatorChar
        if (!candidate.path.startsWith(expectedPrefix)) {
            throw SecurityException("Download path escapes cache directory.")
        }
        return candidate
    }

    private fun isSecureGitHubApiUrl(urlStr: String): Boolean {
        return try {
            val u = URL(urlStr)
            u.protocol.equals("https", ignoreCase = true) &&
                u.userInfo.isNullOrEmpty() &&
                (u.port == -1 || u.port == 443) &&
                u.host.equals("api.github.com", ignoreCase = true)
        } catch (_: Exception) {
            false
        }
    }

    private fun openSafeRedirectedConnection(
        initialUrl: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): HttpURLConnection {
        var targetUrl = initialUrl.trim()
        var redirects = 0
        while (true) {
            if (!isAllowedUpdateUrl(targetUrl)) {
                throw SecurityException("Blocked untrusted update URL.")
            }
            val connection = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "StorePoint-POS-App")
                if (isSecureGitHubApiUrl(targetUrl)) {
                    setRequestProperty("Accept", "application/octet-stream")
                    if (githubToken.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer $githubToken")
                    }
                }
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
            }
            val code = connection.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank() || redirects >= 5) {
                    throw java.io.IOException("Too many or invalid redirects while fetching update.")
                }
                targetUrl = URL(URL(targetUrl), location).toString()
                redirects++
                continue
            }
            return connection
        }
    }

    private fun createConnection(urlStr: String, accept: String = "application/vnd.github.v3+json"): HttpURLConnection {
        if (!isSecureGitHubApiUrl(urlStr)) {
            throw SecurityException("Blocked non-GitHub API URL.")
        }
        return (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "StorePoint-POS-App")
            if (githubToken.isNotBlank() && isSecureGitHubApiUrl(urlStr)) {
                setRequestProperty("Authorization", "Bearer $githubToken")
            }
            connectTimeout = 12000
            readTimeout = 12000
        }
    }

    /**
     * Checks the GitHub Releases API for the latest published release.
     * Supports both public and private GitHub repositories with automated bearer token auth,
     * and falls back to listing all releases if the latest tag alias returns HTTP 404.
     */
    suspend fun checkForUpdates(
        currentVersionName: String,
        owner: String = githubRepoOwner,
        repo: String = githubRepoName
    ): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val cleanOwner = owner.trim()
            val cleanRepo = repo.trim()
            if (!isValidGitHubIdentifier(cleanOwner) || !isValidGitHubIdentifier(cleanRepo)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Invalid GitHub repository owner or name.")
                )
            }
            val apiUrl = "https://api.github.com/repos/$cleanOwner/$cleanRepo/releases/latest"
            connection = createConnection(apiUrl)

            var responseCode = connection.responseCode
            val responseBody: String

            // Fallback: If releases/latest returns 404, check releases list (handles pre-releases or newly published releases)
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                connection.disconnect()
                val listUrl = "https://api.github.com/repos/$cleanOwner/$cleanRepo/releases"
                connection = createConnection(listUrl)
                responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val listBody = connection.inputStream.bufferedReader().use { it.readText() }
                    val array = JSONArray(listBody)
                    if (array.length() > 0) {
                        responseBody = array.getJSONObject(0).toString()
                    } else {
                        return@withContext Result.failure(
                            Exception("No releases found on GitHub for repository $cleanOwner/$cleanRepo.")
                        )
                    }
                } else {
                    return@withContext Result.failure(
                        Exception("GitHub repository or release not found (HTTP $responseCode). If repository is private, ensure access token is valid.")
                    )
                }
            } else if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(
                    Exception("Failed to check for updates. GitHub returned HTTP $responseCode")
                )
            } else {
                responseBody = connection.inputStream.bufferedReader().use { it.readText() }
            }
            connection.disconnect()
            connection = null

            val json = JSONObject(responseBody)
            val info = parseReleaseJsonSuspending(
                json = json,
                currentVersion = currentVersionName,
                fetchChecksum = { chkUrl, sUrl, apkName ->
                    when {
                        chkUrl.isNotEmpty() -> fetchSha256(chkUrl)
                        sUrl.isNotEmpty() && apkName.isNotEmpty() -> fetchChecksumFromSums(sUrl, apkName)
                        else -> ""
                    }
                }
            )
            Result.success(info)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Parses a GitHub release JSON object into [AppUpdateInfo] without blocking threads.
     * For remote SHA-256 fetching from a coroutine, use [parseReleaseJsonSuspending].
     */
    fun parseReleaseJson(
        json: JSONObject,
        currentVersion: String,
        explicitChecksum: String = ""
    ): AppUpdateInfo = buildUpdateInfo(extractReleaseMetadata(json), currentVersion, explicitChecksum)

    /**
     * Suspending variant of [parseReleaseJson] that resolves remote SHA-256 checksums without `runBlocking`.
     */
    suspend fun parseReleaseJsonSuspending(
        json: JSONObject,
        currentVersion: String,
        explicitChecksum: String = "",
        fetchChecksum: (suspend (checksumUrl: String, sumsUrl: String, apkAssetName: String) -> String)? = null
    ): AppUpdateInfo {
        val meta = extractReleaseMetadata(json)
        val sha256Checksum = if (explicitChecksum.isNotEmpty()) {
            explicitChecksum
        } else if (fetchChecksum != null) {
            fetchChecksum(meta.checksumUrl, meta.sumsUrl, meta.apkAssetName)
        } else {
            ""
        }
        return buildUpdateInfo(meta, currentVersion, sha256Checksum)
    }

    private data class ReleaseMetadata(
        val tagName: String,
        val releaseName: String,
        val releaseNotes: String,
        val publishedAt: String,
        val downloadUrl: String,
        val apkAssetName: String,
        val assetSize: Long,
        val checksumUrl: String,
        val sumsUrl: String
    )

    private fun extractReleaseMetadata(json: JSONObject): ReleaseMetadata {
        val tagName = json.optString("tag_name", "")
        val releaseName = json.optString("name", tagName)
        val releaseNotes = json.optString("body", "No release notes provided.")
        val publishedAt = json.optString("published_at", "")

        var downloadUrl = ""
        var apkAssetName = ""
        var assetSize: Long = 0
        var checksumUrl = ""
        var sumsUrl = ""

        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                val browserUrl = asset.optString("browser_download_url", "")
                val apiUrl = asset.optString("url", "")
                val effectiveUrl = if (githubToken.isNotBlank() && apiUrl.isNotBlank()) apiUrl else browserUrl

                if (name.endsWith(".apk", ignoreCase = true)) {
                    val candidateIsSigned = name.contains("signed-release", ignoreCase = true)
                    val currentIsSigned = apkAssetName.contains("signed-release", ignoreCase = true)
                    if (downloadUrl.isEmpty() || (!currentIsSigned && candidateIsSigned)) {
                        downloadUrl = effectiveUrl
                        apkAssetName = name
                        assetSize = asset.optLong("size", 0)
                    }
                } else if (name.endsWith(".sha256", ignoreCase = true)) {
                    checksumUrl = effectiveUrl
                } else if (name.equals("SHA256SUMS.txt", ignoreCase = true)) {
                    sumsUrl = effectiveUrl
                }
            }
        }

        if (downloadUrl.isEmpty()) {
            downloadUrl = json.optString("html_url", "")
        }

        return ReleaseMetadata(
            tagName = tagName,
            releaseName = releaseName,
            releaseNotes = releaseNotes,
            publishedAt = publishedAt,
            downloadUrl = downloadUrl,
            apkAssetName = apkAssetName,
            assetSize = assetSize,
            checksumUrl = checksumUrl,
            sumsUrl = sumsUrl
        )
    }

    private fun buildUpdateInfo(
        meta: ReleaseMetadata,
        currentVersion: String,
        sha256Checksum: String
    ): AppUpdateInfo {
        val isNewer = isVersionNewer(latestTag = meta.tagName, currentVersion = currentVersion)
        return AppUpdateInfo(
            latestVersionTag = meta.tagName,
            releaseName = meta.releaseName,
            releaseNotes = meta.releaseNotes,
            downloadUrl = meta.downloadUrl,
            isNewer = isNewer,
            publishedAt = meta.publishedAt,
            assetSize = meta.assetSize,
            sha256Checksum = sha256Checksum
        )
    }

    /**
     * SemVer-aware comparison between remote version tag (e.g., "v2.5.0") and current local version (e.g., "2.4.0").
     */
    fun isVersionNewer(latestTag: String, currentVersion: String): Boolean {
        val cleanLatest = latestTag.trim().removePrefix("v").removePrefix("V")
        val cleanCurrent = currentVersion.trim().removePrefix("v").removePrefix("V")

        if (cleanLatest.isEmpty()) return false
        if (cleanLatest.equals(cleanCurrent, ignoreCase = true)) return false

        val latestParts = cleanLatest.split('.').mapNotNull { it.filter { c -> c.isDigit() }.toIntOrNull() }
        val currentParts = cleanCurrent.split('.').mapNotNull { it.filter { c -> c.isDigit() }.toIntOrNull() }

        val length = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until length) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    /**
     * Downloads the APK file to the app's external or internal cache directory,
     * emitting download progress updates. Correctly handles GitHub API asset redirects.
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String = "StorePoint-update.apk",
        expectedSha256: String = "",
        onProgress: (UpdateDownloadState) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val outputFile = resolveSafeDownloadFile(context.cacheDir, fileName)
            connection = openSafeRedirectedConnection(
                initialUrl = downloadUrl,
                connectTimeoutMs = 15000,
                readTimeoutMs = 30000
            )

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_PARTIAL) {
                val errorMsg = try {
                    connection.errorStream?.bufferedReader()?.use { it.readText() }
                } catch (_: Exception) { null }
                throw java.io.IOException("Server returned HTTP $responseCode during package download${if (!errorMsg.isNullOrBlank()) ": $errorMsg" else ""}")
            }

            val fileLength = connection.contentLengthLong
            if (fileLength > MAX_APK_BYTES) {
                throw java.io.IOException("Update package exceeds maximum allowed size.")
            }
            if (outputFile.exists()) {
                outputFile.delete()
            }

            connection.inputStream.use { input ->
                FileOutputStream(outputFile).use { output ->
                    val buffer = ByteArray(8192)
                    var totalRead: Long = 0
                    var bytesRead: Int

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        totalRead += bytesRead
                        if (totalRead > MAX_APK_BYTES) {
                            output.flush()
                            outputFile.delete()
                            throw java.io.IOException("Update package exceeded maximum allowed size.")
                        }
                        output.write(buffer, 0, bytesRead)
                        val progress = if (fileLength > 0) totalRead.toFloat() / fileLength else -1f
                        withContext(Dispatchers.Main) {
                            onProgress(
                                UpdateDownloadState.Downloading(
                                    progress = progress,
                                    downloadedBytes = totalRead,
                                    totalBytes = fileLength
                                )
                            )
                        }
                    }
                    output.flush()
                }
            }

            // Verify the SHA-256 checksum or package validity of the downloaded package (fail-closed).
            if (expectedSha256.isNotBlank()) {
                val actualSha256 = sha256HexOfFile(outputFile)
                if (!actualSha256.equals(expectedSha256.trim(), ignoreCase = true)) {
                    outputFile.delete()
                    throw Exception("Checksum verification failed. Update package rejected (expected $expectedSha256, got $actualSha256).")
                }
            } else {
                // Fail-safe validation: Ensure the downloaded file is a valid Android package with matching package name
                val pkgInfo = context.packageManager.getPackageArchiveInfo(outputFile.absolutePath, 0)
                if (pkgInfo == null || pkgInfo.packageName != context.packageName) {
                    outputFile.delete()
                    throw Exception("Downloaded package validation failed: invalid APK or package name mismatch.")
                }
            }

            withContext(Dispatchers.Main) {
                onProgress(UpdateDownloadState.ReadyToInstall(outputFile))
            }
            Result.success(outputFile)
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                onProgress(UpdateDownloadState.Error(e.localizedMessage ?: "Download failed"))
            }
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Computes the lowercase SHA-256 hex digest of a file.
     */
    fun sha256HexOfFile(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(65536)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun readBoundedText(connection: HttpURLConnection, maxBytes: Int): String {
        val bytes = java.io.ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buf = ByteArray(4096)
            var total = 0
            var read: Int
            while (input.read(buf).also { read = it } != -1) {
                total += read
                if (total > maxBytes) {
                    throw java.io.IOException("Checksum manifest exceeded maximum allowed size.")
                }
                bytes.write(buf, 0, read)
            }
        }
        return bytes.toString(Charsets.UTF_8.name())
    }

    /**
     * Fetches a release-sidecar SHA-256 file ("<hex>  <filename>\n") and returns the hex digest,
     * or "" when the sidecar is missing/unreadable.
     */
    private suspend fun fetchSha256(checksumUrl: String): String = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = openSafeRedirectedConnection(
                initialUrl = checksumUrl,
                connectTimeoutMs = 10000,
                readTimeoutMs = 10000
            )
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext ""
            val body = readBoundedText(connection, MAX_CHECKSUM_BYTES).trim()
            body.split(' ').map { it.trim() }.filter { it.isNotEmpty() }.firstOrNull() ?: ""
        } catch (_: Exception) {
            ""
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Fetches a combined SHA256SUMS.txt manifest ("<hex>  <filename>" per line) and returns the
     * hex digest of the line matching [fileName], or "" when the manifest/entry is missing.
     */
    private suspend fun fetchChecksumFromSums(sumsUrl: String, fileName: String): String =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = openSafeRedirectedConnection(
                    initialUrl = sumsUrl,
                    connectTimeoutMs = 10000,
                    readTimeoutMs = 10000
                )
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext ""
                val body = readBoundedText(connection, MAX_CHECKSUM_BYTES)
                body.lineSequence()
                    .map { it.trim().split(Regex("\\s+")) }
                    .firstOrNull { it.size >= 2 && it[1].equals(fileName, ignoreCase = true) }
                    ?.firstOrNull() ?: ""
            } catch (_: Exception) {
                ""
            } finally {
                connection?.disconnect()
            }
        }

    /**
     * Prompts the Android OS package installer to install the downloaded APK.
     */
    fun installApk(context: Context, apkFile: File) {
        if (!apkFile.exists()) return

        // On Android 8.0+ check for unknown app sources permission if required
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val settingsIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                return
            }
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}
