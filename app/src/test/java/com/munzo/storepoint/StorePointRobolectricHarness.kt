package com.munzo.storepoint

import android.app.Application
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Looper
import top.yukonga.miuix.kmp.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.munzo.storepoint.data.AppDatabase
import com.munzo.storepoint.data.User
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.StorePointTheme
import com.munzo.storepoint.util.DigitalServicesHelper
import com.munzo.storepoint.util.StartupBootGuard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.robolectric.Shadows
import java.io.File

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Shared local-JVM Robolectric + Jetpack Compose + real Room SQLite test harness.
 *
 * Isolates database files, SharedPreferences, persistent backup folders, and crash logs
 * before/after each test so every Critical User Journey runs against a real, clean stack.
 */
object StorePointRobolectricHarness {

    const val DEFAULT_STORE_NAME = "Munzo Sari-Sari"
    const val DEFAULT_ADMIN_USER = "owner"
    const val DEFAULT_ADMIN_PIN = "4729"
    const val DEFAULT_ADMIN_NAME = "Juan Dela Cruz"
    const val DEFAULT_ADMIN_PHONE = "09171234567"

    private val activeViewModels = CopyOnWriteArrayList<StorePointViewModel>()

    private val PREF_NAMES = listOf(
        "storepoint_sys_prefs",
        "storepoint_admin_prefs",
        DigitalServicesHelper.PREFS_NAME,
        StartupBootGuard.PREFS_NAME,
        "storepoint_session_state"
    )

    fun app(): Application = ApplicationProvider.getApplicationContext()

    fun resetAppState(context: Context = app()) {
        activeViewModels.forEach { vm ->
            runCatching { vm.viewModelScope.cancel() }
        }
        activeViewModels.clear()
        runCatching { Shadows.shadowOf(Looper.getMainLooper()).idle() }

        AppDatabase.resetInstance()

        // Delete Room SQLite database + WAL/SHM journal sidecars.
        context.deleteDatabase(AppDatabase.DATABASE_NAME)
        listOf(
            AppDatabase.DATABASE_NAME,
            "${AppDatabase.DATABASE_NAME}-wal",
            "${AppDatabase.DATABASE_NAME}-shm"
        ).forEach { name ->
            val f = context.getDatabasePath(name)
            if (f.exists()) f.delete()
        }

        // Clear all SharedPreferences files.
        PREF_NAMES.distinct().forEach { prefName ->
            context.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().clear().commit()
        }

        // Clear local backup snapshots, quarantine folders, and crash log files.
        File(context.filesDir, "backups").deleteRecursively()
        File(context.filesDir, "db_quarantine").deleteRecursively()
        File(context.filesDir, "crash_logs.json").delete()
        context.getExternalFilesDir(null)?.let { ext ->
            File(ext, "backups").deleteRecursively()
        }
    }

    fun grantDeviceAdmin(context: Context = app()) {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
        val adminComponent = StorePointDeviceAdminReceiver.getComponentName(context)
        Shadows.shadowOf(dpm).setActiveAdmin(adminComponent)
    }

    fun createFreshViewModel(application: Application = app()): StorePointViewModel {
        val vm = StorePointViewModel(application)
        activeViewModels.add(vm)
        waitUntilCondition(timeoutMs = 8_000L, label = "StorePointViewModel.isDatabaseReady") {
            vm.isDatabaseReady.value
        }
        return vm
    }

    fun seedConfiguredStore(
        vm: StorePointViewModel,
        storeName: String = DEFAULT_STORE_NAME,
        currency: String = "₱",
        taxPercent: Double = 12.0,
        adminUser: String = DEFAULT_ADMIN_USER,
        adminPin: String = DEFAULT_ADMIN_PIN,
        hasGCash: Boolean = true,
        hasMaya: Boolean = true,
        hasLoad: Boolean = true,
        smartLoadBalance: Double = 500.0,
        globeLoadBalance: Double = 500.0,
        gcashInitialBalance: Double = 2000.0,
        mayaInitialBalance: Double = 1500.0,
        logInAdmin: Boolean = true
    ): User {
        vm.setOnboardingCompleted(true)
        vm.completeInitialSetup(
            storeName = storeName,
            currency = currency,
            taxPercent = taxPercent,
            adminUser = adminUser,
            adminPass = adminPin,
            adminName = DEFAULT_ADMIN_NAME,
            adminPhone = DEFAULT_ADMIN_PHONE,
            hasGCash = hasGCash,
            hasMaya = hasMaya,
            hasLoad = hasLoad,
            smartLoadBalance = smartLoadBalance,
            globeLoadBalance = globeLoadBalance
        )
        waitUntilCondition(timeoutMs = 8_000L, label = "storeConfig.setupCompleted + admin activeUser") {
            runBlocking {
                val cfg = vm.db.storeConfigDao.getStoreConfigSync()
                cfg != null && cfg.setupCompleted && cfg.storeName == storeName &&
                    vm.activeUser.value?.username == adminUser
            }
        }
        if (hasGCash && gcashInitialBalance > 0.0) {
            vm.reloadWallet("GCash", gcashInitialBalance, reference = "INIT-GCASH", notes = "Initial float")
            waitUntilCondition(timeoutMs = 5_000L, label = "GCash float reload") {
                runBlocking { vm.getSystemDerivedWalletBalance("GCash") >= gcashInitialBalance }
            }
        }
        if (hasMaya && mayaInitialBalance > 0.0) {
            vm.reloadWallet("Maya", mayaInitialBalance, reference = "INIT-MAYA", notes = "Initial float")
            waitUntilCondition(timeoutMs = 5_000L, label = "Maya float reload") {
                runBlocking { vm.getSystemDerivedWalletBalance("Maya") >= mayaInitialBalance }
            }
        }

        val admin = runBlocking {
            withTimeout(5_000L) {
                vm.repository.allUsers.first { users -> users.any { it.username == adminUser } }
                    .first { it.username == adminUser }
            }
        }
        if (logInAdmin) {
            vm.activeUser.value = admin
        } else {
            vm.activeUser.value = null
        }
        // Wait for StateFlows backed by Room to populate.
        waitUntilCondition(timeoutMs = 5_000L, label = "storeConfig StateFlow") {
            runBlocking { vm.repository.storeConfig.filterNotNull().first().setupCompleted }
        }
        return admin
    }

    fun openDefaultShift(vm: StorePointViewModel, startingCash: Double = 1000.0) {
        vm.startCashierShift(startingCash = startingCash)
        waitUntilCondition(timeoutMs = 5_000L, label = "activeSession open") {
            runBlocking { vm.db.cashierSessionDao.getActiveSessionSync() != null }
        }
    }

    fun waitUntilCondition(
        timeoutMs: Long = 5_000L,
        pollIntervalMs: Long = 20L,
        label: String = "condition",
        condition: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(pollIntervalMs)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Timed out after ${timeoutMs}ms waiting for $label", condition())
    }
}

@Composable
fun StorePointTestHost(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    StorePointTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            Surface {
                content()
            }
        }
    }
}

fun SemanticsNodeInteraction.safeScrollTo(): SemanticsNodeInteraction {
    try {
        performScrollTo()
    } catch (_: Throwable) {
        // Node may already be visible inside a non-scrollable container (e.g., dialog footer button).
    }
    return this
}

fun ComposeContentTestRule.waitUntilTagExists(
    tag: String,
    timeoutMs: Long = 5_000L,
    useUnmergedTree: Boolean = false
): SemanticsNodeInteraction {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        mainClock.advanceTimeBy(50L)
        if (onAllNodesWithTag(tag, useUnmergedTree = useUnmergedTree).fetchSemanticsNodes().isNotEmpty()) {
            waitForIdle()
            return onNodeWithTag(tag, useUnmergedTree = useUnmergedTree)
        }
        Thread.sleep(20L)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue(
        "Timed out after ${timeoutMs}ms waiting for tag '$tag'",
        onAllNodesWithTag(tag, useUnmergedTree = useUnmergedTree).fetchSemanticsNodes().isNotEmpty()
    )
    return onNodeWithTag(tag, useUnmergedTree = useUnmergedTree)
}

fun ComposeContentTestRule.waitUntilTextExists(
    text: String,
    substring: Boolean = true,
    timeoutMs: Long = 5_000L,
    useUnmergedTree: Boolean = false
) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        mainClock.advanceTimeBy(50L)
        if (onAllNodesWithText(text, substring = substring, useUnmergedTree = useUnmergedTree).fetchSemanticsNodes().isNotEmpty()) {
            waitForIdle()
            return
        }
        Thread.sleep(20L)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue(
        "Timed out after ${timeoutMs}ms waiting for text '$text'",
        onAllNodesWithText(text, substring = substring, useUnmergedTree = useUnmergedTree).fetchSemanticsNodes().isNotEmpty()
    )
}

fun ComposeContentTestRule.enterPinPadDigits(pin: String) {
    pin.forEach { digit ->
        waitUntilTagExists("pin_key_$digit")
            .safeScrollTo()
            .performClick()
        waitForIdle()
    }
}
