package com.munzo.storepoint

import com.munzo.storepoint.util.AppUpdateManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun isVersionNewer_detectsMajorIncrement() {
        assertTrue(AppUpdateManager.isVersionNewer("v3.0.0", "2.4.0"))
        assertTrue(AppUpdateManager.isVersionNewer("3.0.0", "2.9.9"))
    }

    @Test
    fun isVersionNewer_detectsMinorIncrement() {
        assertTrue(AppUpdateManager.isVersionNewer("v2.5.0", "2.4.0"))
        assertTrue(AppUpdateManager.isVersionNewer("2.10.0", "2.9.0"))
    }

    @Test
    fun isVersionNewer_detectsPatchIncrement() {
        assertTrue(AppUpdateManager.isVersionNewer("v2.4.1", "2.4.0"))
        assertTrue(AppUpdateManager.isVersionNewer("2.4.10", "2.4.9"))
    }

    @Test
    fun isVersionNewer_detectsSubPatchIncrement() {
        assertTrue(AppUpdateManager.isVersionNewer("v2.4.0.1", "2.4.0"))
    }

    @Test
    fun isVersionNewer_returnsFalseForIdenticalVersion() {
        assertFalse(AppUpdateManager.isVersionNewer("2.4.0", "2.4.0"))
        assertFalse(AppUpdateManager.isVersionNewer("v2.4.0", "2.4.0"))
        assertFalse(AppUpdateManager.isVersionNewer("V2.4.0", "v2.4.0"))
    }

    @Test
    fun isVersionNewer_returnsFalseForOlderRemoteVersion() {
        assertFalse(AppUpdateManager.isVersionNewer("v2.3.9", "2.4.0"))
        assertFalse(AppUpdateManager.isVersionNewer("1.9.9", "2.0.0"))
        assertFalse(AppUpdateManager.isVersionNewer("2.4.0", "2.4.1"))
    }

    @Test
    fun isVersionNewer_handlesEmptyAndMalformedStringsSafely() {
        assertFalse(AppUpdateManager.isVersionNewer("", "2.4.0"))
        assertFalse(AppUpdateManager.isVersionNewer("invalid", "2.4.0"))
        assertFalse(AppUpdateManager.isVersionNewer("   ", "2.4.0"))
    }

    @Test
    fun appVersion_matchesCurrentReleaseTag() {
        // Guards the in-app updater: `isVersionNewer()` compares the newest GitHub
        // release tag against BuildConfig.VERSION_NAME. If versionName drifts below the
        // shipped tag, a terminal that already installed the latest APK is prompted to
        // update forever. Bump this in lockstep with app/build.gradle.kts and the tag.
        org.junit.Assert.assertEquals("1.0.2.6", com.munzo.storepoint.util.APP_VERSION)
        org.junit.Assert.assertEquals("v1.0.2.6", com.munzo.storepoint.util.APP_VERSION_TAG)
        org.junit.Assert.assertEquals("Version v1.0.2.6", com.munzo.storepoint.util.APP_VERSION_DISPLAY)
    }

    @Test
    fun appVersion_isNotNewerThanItsOwnTag() {
        // A device already running this build must not be told an update is available.
        val current = com.munzo.storepoint.util.APP_VERSION
        assertFalse(AppUpdateManager.isVersionNewer("v$current", current))
    }

    @Test
    fun isValidGitHubIdentifier_acceptsValidAndRejectsPathInjection() {
        assertTrue(AppUpdateManager.isValidGitHubIdentifier("uznom"))
        assertTrue(AppUpdateManager.isValidGitHubIdentifier("StorePoint-POS_1.0"))
        assertFalse(AppUpdateManager.isValidGitHubIdentifier(""))
        assertFalse(AppUpdateManager.isValidGitHubIdentifier(".."))
        assertFalse(AppUpdateManager.isValidGitHubIdentifier("owner/../../evil"))
        assertFalse(AppUpdateManager.isValidGitHubIdentifier("owner?token=1"))
    }

    @Test
    fun isAllowedUpdateUrl_allowsOnlyHttpsGitHubHosts() {
        assertTrue(AppUpdateManager.isAllowedUpdateUrl("https://api.github.com/repos/uznom/StorePoint/releases/latest"))
        assertTrue(AppUpdateManager.isAllowedUpdateUrl("https://github.com/uznom/StorePoint/releases/download/v1.0/app.apk"))
        assertTrue(AppUpdateManager.isAllowedUpdateUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertFalse(AppUpdateManager.isAllowedUpdateUrl("http://github.com/uznom/StorePoint/releases/download/v1.0/app.apk"))
        assertFalse(AppUpdateManager.isAllowedUpdateUrl("https://127.0.0.1/evil.apk"))
        assertFalse(AppUpdateManager.isAllowedUpdateUrl("https://169.254.169.254/latest/meta-data/"))
        assertFalse(AppUpdateManager.isAllowedUpdateUrl("https://evil-github.com/app.apk"))
        assertFalse(AppUpdateManager.isAllowedUpdateUrl("https://github.com@evil.example/app.apk"))
        assertFalse(AppUpdateManager.isAllowedUpdateUrl("https://github.com:8443/app.apk"))
    }

    @Test
    fun resolveSafeDownloadFile_blocksPathTraversal() {
        val tempDir = java.io.File(System.getProperty("java.io.tmpdir"), "sp_update_test").apply { mkdirs() }
        try {
            val ok = AppUpdateManager.resolveSafeDownloadFile(tempDir, "StorePoint-update.apk")
            assertTrue(ok.canonicalPath.startsWith(tempDir.canonicalPath))

            for (badName in listOf("../evil.apk", "../../shared_prefs/a.xml", "sub/app.apk", "..", "", "a\\b.apk")) {
                var threw = false
                try {
                    AppUpdateManager.resolveSafeDownloadFile(tempDir, badName)
                } catch (_: SecurityException) {
                    threw = true
                }
                assertTrue("Expected SecurityException for '$badName'", threw)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
