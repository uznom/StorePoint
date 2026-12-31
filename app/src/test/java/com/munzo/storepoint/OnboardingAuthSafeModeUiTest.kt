package com.munzo.storepoint

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.munzo.storepoint.ui.screens.LoginScreen
import com.munzo.storepoint.ui.screens.SetupScreen
import com.munzo.storepoint.ui.screens.StartupSafeModeScreen
import com.munzo.storepoint.util.CrashDiagnosticsManager
import com.munzo.storepoint.util.SecurityHelper
import com.munzo.storepoint.util.StartupBootGuard
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end Robolectric + Compose UI tests for Cold Start, Setup Wizard,
 * 2-Stage Admin Login / PIN verification, and Startup Safe Mode recovery.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingAuthSafeModeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        StorePointRobolectricHarness.resetAppState()
    }

    @After
    fun tearDown() {
        StorePointRobolectricHarness.resetAppState()
    }

    @Test
    fun firstLaunchSetupWizard_persistsStoreProfileAndHashedAdminPin() {
        StorePointRobolectricHarness.grantDeviceAdmin()
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        vm.setOnboardingCompleted(true)

        composeRule.setContent {
            StorePointTestHost {
                SetupScreen(viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        // Stage 1: Store Identity
        composeRule.waitUntilTagExists("store_name_input")
            .performTextInput("Aling Nena Mart")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setup_action_button")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        // Stage 2: Currency & VAT
        composeRule.waitUntilTagExists("currency_chip_PHP").performClick()
        val taxField = composeRule.waitUntilTagExists("tax_percentage_input")
        taxField.performTextClearance()
        taxField.performTextInput("12")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setup_action_button").performClick()
        composeRule.waitForIdle()

        // Stage 3: Digital Services (default enabled)
        composeRule.waitUntilTagExists("setup_has_gcash_checkbox")
        composeRule.onNodeWithTag("setup_action_button").performClick()
        composeRule.waitForIdle()

        // Stage 4: Master Admin Account & 4-Digit PIN
        composeRule.waitUntilTagExists("admin_name_input").performTextInput("Nena Santos")
        composeRule.onNodeWithTag("admin_phone_input").performTextInput("09181112222")
        val userField = composeRule.onNodeWithTag("admin_user_input")
        userField.performTextClearance()
        userField.performTextInput("nena_admin")
        val pinField = composeRule.waitUntilTagExists("otp_pin_text_field")
        pinField.safeScrollTo()
        pinField.performTextInput("4729")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setup_action_button")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        // Stage 5: Security Review & Launch
        composeRule.waitUntilTextExists("Aling Nena Mart")
        composeRule.waitUntilTextExists("ACTIVE")
        composeRule.onNodeWithTag("setup_action_button")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        // Verify Room persisted store config and PBKDF2 hashed admin credentials
        StorePointRobolectricHarness.waitUntilCondition(label = "Setup persisted in Room") {
            runBlocking {
                val cfg = vm.db.storeConfigDao.getStoreConfigSync()
                cfg?.setupCompleted == true && cfg.storeName == "Aling Nena Mart"
            }
        }
        val persistedConfig = runBlocking { vm.db.storeConfigDao.getStoreConfigSync() }
        assertNotNull(persistedConfig)
        assertEquals("Aling Nena Mart", persistedConfig!!.storeName)
        assertEquals("₱", persistedConfig.currencySymbol)
        assertEquals(12.0, persistedConfig.taxPercentage, 0.001)

        val persistedAdmin = runBlocking { vm.db.userDao.getUserSync("nena_admin") }
        assertNotNull(persistedAdmin)
        assertEquals("ADMIN", persistedAdmin!!.role)
        assertNotEquals("4729", persistedAdmin.pinHash)
        assertTrue(SecurityHelper.verifyPin("4729", persistedAdmin.pinHash).isMatch)
    }

    @Test
    fun twoStageLogin_rejectsWrongPin_andAuthenticatesValidAdminPin() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm, logInAdmin = false)

        var loggedInRole: String? = null
        composeRule.setContent {
            StorePointTestHost {
                LoginScreen(
                    viewModel = vm,
                    onAboutNavigate = {},
                    onPinResetNavigate = {},
                    onLoginSuccess = { role -> loggedInRole = role }
                )
            }
        }
        composeRule.waitForIdle()

        // Stage 1: Enter username and continue
        val usernameField = composeRule.waitUntilTagExists("username_input")
        usernameField.performTextClearance()
        usernameField.performTextInput(StorePointRobolectricHarness.DEFAULT_ADMIN_USER)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_continue_button").performClick()
        composeRule.waitForIdle()

        // Stage 2: Enter invalid PIN via on-screen PIN pad -> rejected
        composeRule.waitUntilTagExists("pin_key_9")
        composeRule.enterPinPadDigits("9999")
        composeRule.waitUntilTextExists("Incorrect", substring = true)
        assertEquals(null, loggedInRole)
        assertEquals(null, vm.activeUser.value)

        // Clear and enter valid PIN -> authenticates ADMIN
        composeRule.onNodeWithTag("pin_key_clear").performClick()
        composeRule.waitForIdle()
        composeRule.enterPinPadDigits(StorePointRobolectricHarness.DEFAULT_ADMIN_PIN)

        StorePointRobolectricHarness.waitUntilCondition(label = "Admin login succeeded") {
            loggedInRole == "ADMIN" && vm.activeUser.value?.username == StorePointRobolectricHarness.DEFAULT_ADMIN_USER
        }
        assertEquals("ADMIN", loggedInRole)
        assertEquals(StorePointRobolectricHarness.DEFAULT_ADMIN_USER, vm.activeUser.value?.username)
    }

    @Test
    fun startupSafeMode_displaysCrashDiagnostics_andRecoversOnRetry() {
        val context = StorePointRobolectricHarness.app()
        val syntheticCrash = IllegalStateException("Synthetic Room init crash for safe-mode test")
        CrashDiagnosticsManager.logException(context, syntheticCrash)
        StartupBootGuard.recordUncaughtCrash(
            context = context,
            threadName = "main",
            throwable = syntheticCrash,
            forceSafeMode = true
        )

        val evaluation = StartupBootGuard.evaluateAndBeginLaunch(context)
        assertTrue("Expected boot guard to enter Safe Mode", evaluation.enterSafeMode)

        var retryTriggered = false
        composeRule.setContent {
            StorePointTestHost {
                StartupSafeModeScreen(
                    evaluation = evaluation,
                    onRetryNormalLaunch = { retryTriggered = true },
                    onDatabaseResetComplete = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("startup_safe_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Startup Recovery Console").assertIsDisplayed()
        composeRule.onNodeWithText("IllegalStateException").assertIsDisplayed()

        val retryBtn = composeRule.waitUntilTagExists("safe_mode_retry_btn")
        retryBtn.performScrollTo()
        retryBtn.performClick()
        composeRule.waitForIdle()

        assertTrue("Retry Normal Launch callback must fire", retryTriggered)
        val snapshotAfterRetry = StartupBootGuard.readSnapshot(context)
        assertFalse("Safe mode latch should clear on retry", snapshotAfterRetry.forceSafeMode)
        assertEquals(0, snapshotAfterRetry.consecutiveStartupCrashes)
    }

    @Test
    fun startupSafeMode_rendersCleanlyUnderBareHyperOsTheme() {
        val context = StorePointRobolectricHarness.app()
        val syntheticCrash = RuntimeException("Simulated early crash before StorePointTheme")
        StartupBootGuard.recordUncaughtCrash(
            context = context,
            threadName = "main",
            throwable = syntheticCrash,
            forceSafeMode = true
        )

        val evaluation = StartupBootGuard.evaluateAndBeginLaunch(context)
        assertTrue("Expected boot guard to enter Safe Mode", evaluation.enterSafeMode)

        var retryTriggered = false
        composeRule.setContent {
            // Mirrors MainActivity.kt safe mode host: bare MiuixTheme with NO full ViewModel/HeroUI providers
            top.yukonga.miuix.kmp.theme.MiuixTheme(
                colors = com.munzo.storepoint.ui.theme.hyperOsLightColorScheme(),
                textStyles = com.munzo.storepoint.ui.theme.hyperOsTextStyles()
            ) {
                StartupSafeModeScreen(
                    evaluation = evaluation,
                    onRetryNormalLaunch = { retryTriggered = true },
                    onDatabaseResetComplete = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("startup_safe_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Startup Recovery Console").assertIsDisplayed()

        val retryBtn = composeRule.waitUntilTagExists("safe_mode_retry_btn")
        retryBtn.performScrollTo()
        retryBtn.performClick()
        composeRule.waitForIdle()

        assertTrue("Retry Normal Launch callback must fire under bare HyperOsTheme", retryTriggered)
    }
}
