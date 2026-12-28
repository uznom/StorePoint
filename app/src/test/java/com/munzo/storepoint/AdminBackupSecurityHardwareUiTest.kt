package com.munzo.storepoint

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.ui.screens.AdminCrashDiagnosticsSection
import com.munzo.storepoint.ui.screens.AdminDatabaseMaintenanceSection
import com.munzo.storepoint.ui.screens.AdminHardwareSection
import com.munzo.storepoint.ui.screens.AdminKioskLockdownSection
import com.munzo.storepoint.util.CrashDiagnosticsManager
import com.munzo.storepoint.util.DatabaseBackupManager
import com.munzo.storepoint.util.EscPosHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end Robolectric + Compose UI + real Room SQLite tests for:
 * - AES-256 encrypted backup export, wrong-passphrase rejection, and full DB restore round-trip
 * - Kiosk 2-step PIN setup, lockdown activation, rate-limited unlock failures, and admin PIN fallback
 * - Thermal printer connection modes, receipt branding/TIN persistence across VM recreation, and ESC/POS output
 * - Crash diagnostics viewer display and log clearing
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminBackupSecurityHardwareUiTest {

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
    fun encryptedBackupExport_rejectsWrongPassphrase_andRestoresFullDatabaseRoundTrip() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        vm.saveProduct(
            Product(
                name = "Signature Brew 250g",
                categoryId = 0,
                price = 185.0,
                cost = 120.0,
                stockCount = 18,
                barcode = "480777888999"
            )
        )
        vm.saveCustomerAccount(
            CustomerAccount(
                name = "Aling Lita",
                phone = "09170001111",
                creditLimit = 600.0,
                currentBalance = 125.0
            )
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Product & Suki customer persisted") {
            runBlocking {
                vm.db.productDao.getAllProductsSync().any { it.name == "Signature Brew 250g" } &&
                    vm.db.customerCreditDao.getAllCustomersSync().any { it.name == "Aling Lita" }
            }
        }

        // Render AdminDatabaseMaintenanceSection & trigger passphrase-encrypted backup via UI
        composeRule.setContent {
            StorePointTestHost {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    AdminDatabaseMaintenanceSection(viewModel = vm)
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("db_connection_health_card").assertIsDisplayed()
        composeRule.waitUntilTagExists("export_full_db_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("backup_passphrase_input").performTextInput("StoreVault#2026")
        composeRule.onNodeWithTag("backup_passphrase_confirm_input").performTextInput("StoreVault#2026")
        composeRule.onNodeWithTag("confirm_export_backup_btn").performClick()
        composeRule.waitForIdle()

        // Wait for encrypted backup snapshot file to appear
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 8_000L, label = "Encrypted backup created") {
            vm.getLatestPersistentBackup()?.let { it.exists() && it.length() > 0 } == true
        }
        val backupFile = vm.getLatestPersistentBackup()!!
        val encryptedPayload = backupFile.readText(Charsets.UTF_8)
        assertFalse(
            "Encrypted backup must not expose plaintext product name",
            encryptedPayload.contains("Signature Brew 250g")
        )

        // Wipe database records cleanly
        var wipeSucceeded = false
        vm.clearAllDatabaseData(
            adminPass = StorePointRobolectricHarness.DEFAULT_ADMIN_PIN,
            onSuccess = { wipeSucceeded = true },
            onFailure = {}
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Database wiped") {
            wipeSucceeded && runBlocking {
                vm.db.productDao.getAllProductsSync().none { it.name == "Signature Brew 250g" } &&
                    vm.db.customerCreditDao.getAllCustomersSync().isEmpty()
            }
        }

        // Wrong passphrase must fail cleanly without restoring data
        var badRestore: DatabaseBackupManager.RestoreSummary? = null
        vm.restoreDatabaseBackup(encryptedPayload, passphrase = "WrongPassword!") { badRestore = it }
        StorePointRobolectricHarness.waitUntilCondition(label = "Wrong passphrase restore rejected") {
            badRestore != null
        }
        assertFalse("Wrong passphrase must be rejected", badRestore!!.success)
        assertTrue(runBlocking { vm.db.productDao.getAllProductsSync().none { it.name == "Signature Brew 250g" } })

        // Correct passphrase restores all entities atomically
        var goodRestore: DatabaseBackupManager.RestoreSummary? = null
        vm.restoreDatabaseBackup(encryptedPayload, passphrase = "StoreVault#2026") { goodRestore = it }
        StorePointRobolectricHarness.waitUntilCondition(label = "Encrypted backup restored") {
            goodRestore != null
        }
        assertTrue("Expected encrypted restore to succeed: ${goodRestore!!.message}", goodRestore!!.success)

        val restoredProducts = runBlocking { vm.db.productDao.getAllProductsSync() }
        val restoredCustomers = runBlocking { vm.db.customerCreditDao.getAllCustomersSync() }
        assertTrue(restoredProducts.any { it.name == "Signature Brew 250g" && it.stockCount == 18 })
        assertTrue(restoredCustomers.any { it.name == "Aling Lita" && it.currentBalance == 125.0 })
    }

    @Test
    fun kioskTwoStepPinSetup_lockdownActivation_rateLimitedUnlock_andAdminFallbackFlow() {
        StorePointRobolectricHarness.grantDeviceAdmin()
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        composeRule.setContent {
            StorePointTestHost {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    AdminKioskLockdownSection(viewModel = vm)
                }
            }
        }
        composeRule.waitForIdle()

        // Step 1: Toggle Kiosk Lockdown -> opens 2-step PIN Setup Dialog
        composeRule.waitUntilTagExists("toggle_kiosk_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTextExists("Set Secure Kiosk PIN - Step 1 of 2")

        composeRule.enterPinPadDigits("4927")
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitForIdle()

        // Step 2: Confirm matching PIN -> activates Kiosk Mode
        composeRule.waitUntilTextExists("Confirm Kiosk PIN - Step 2 of 2")
        composeRule.enterPinPadDigits("4927")
        composeRule.onNodeWithText("Confirm & Enter Lockdown").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Kiosk mode engaged") {
            vm.isKioskModeActive.value && vm.hasKioskPin()
        }
        assertTrue(vm.isKioskModeActive.value)
        assertTrue(vm.isKioskPinValid("4927"))

        // Rate-limiting verification: repeated wrong kiosk PINs trigger lockout
        var lastError = ""
        repeat(5) {
            var done = false
            vm.verifyKioskPinUnlock(
                pin = "9999",
                onSuccess = { done = true },
                onFailure = { msg ->
                    lastError = msg
                    done = true
                }
            )
            StorePointRobolectricHarness.waitUntilCondition { done }
        }
        assertTrue(
            "Expected lockout notice after repeated wrong kiosk PINs, got: $lastError",
            lastError.contains("lock", ignoreCase = true) || lastError.contains("wait", ignoreCase = true) || lastError.contains("second", ignoreCase = true)
        )

        // Admin PIN fallback verification still succeeds via verifyKioskUnlock
        var adminFallbackUnlocked = false
        vm.verifyKioskUnlock(
            pin = StorePointRobolectricHarness.DEFAULT_ADMIN_PIN,
            onSuccess = { adminFallbackUnlocked = true },
            onFailure = {}
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Admin fallback unlock") {
            adminFallbackUnlocked
        }
        assertTrue(adminFallbackUnlocked)
    }

    @Test
    fun receiptBranding_printerModePersistence_andEscPosPayloadFlow() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        composeRule.setContent {
            StorePointTestHost {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    AdminHardwareSection(viewModel = vm)
                }
            }
        }
        composeRule.waitForIdle()

        // Switch printer mode to Network LAN and configure IP/Port
        composeRule.waitUntilTagExists("printer_mode_NETWORK_ESCPOS").performScrollTo().performClick()
        composeRule.waitForIdle()

        val ipField = composeRule.waitUntilTagExists("printer_ip_input")
        ipField.performScrollTo()
        ipField.performTextClearance()
        ipField.performTextInput("10.0.0.55")

        val portField = composeRule.onNodeWithTag("printer_port_input")
        portField.performScrollTo()
        portField.performTextClearance()
        portField.performTextInput("9105")

        // Update receipt branding & TIN fields and save
        val tinField = composeRule.waitUntilTagExists("edit_store_tin_input")
        tinField.performScrollTo()
        tinField.performTextClearance()
        tinField.performTextInput("TIN: 111-222-333-000")

        val addressField = composeRule.onNodeWithTag("edit_store_address_input")
        addressField.performScrollTo()
        addressField.performTextClearance()
        addressField.performTextInput("123 Rizal Ave, Manila")

        val headerField = composeRule.onNodeWithTag("edit_receipt_header_input")
        headerField.performScrollTo()
        headerField.performTextClearance()
        headerField.performTextInput("OPEN 24 HOURS")

        val footerField = composeRule.onNodeWithTag("edit_receipt_footer_input")
        footerField.performScrollTo()
        footerField.performTextClearance()
        footerField.performTextInput("Salamat Suki!")

        composeRule.onNodeWithTag("save_receipt_branding_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Recreate StorePointViewModel to verify persistence across cold restarts
        val reloadedVm = StorePointRobolectricHarness.createFreshViewModel()
        assertEquals(EscPosHelper.PrinterType.NETWORK_ESCPOS.name, reloadedVm.printerType.value)
        assertEquals("10.0.0.55", reloadedVm.printerIpAddress.value)
        assertEquals(9105, reloadedVm.printerPort.value)
        assertEquals("TIN: 111-222-333-000", reloadedVm.storeTin.value)
        assertEquals("123 Rizal Ave, Manila", reloadedVm.storeAddress.value)
        assertEquals("OPEN 24 HOURS", reloadedVm.receiptHeader.value)
        assertEquals("Salamat Suki!", reloadedVm.receiptFooter.value)

        // Verify real ESC/POS receipt byte generation reflects updated branding
        val cfg = runBlocking { reloadedVm.db.storeConfigDao.getStoreConfigSync()!! }
        val escPosBytes = EscPosHelper.buildReceiptEscPos(
            storeConfig = cfg,
            transaction = Transaction(
                id = 42,
                timestamp = System.currentTimeMillis(),
                cashierUsername = StorePointRobolectricHarness.DEFAULT_ADMIN_USER,
                subtotal = 89.29,
                taxAmount = 10.71,
                totalAmount = 100.0,
                paymentMethod = "CASH",
                cashPaid = 100.0,
                changeAmount = 0.0
            ),
            items = listOf(
                TransactionItem(
                    transactionId = 42,
                    productId = 1,
                    productName = "Test Soda",
                    price = 50.0,
                    quantity = 2,
                    cost = 35.0
                )
            ),
            customHeader = reloadedVm.receiptHeader.value,
            customFooter = reloadedVm.receiptFooter.value,
            storeTin = reloadedVm.storeTin.value,
            storeAddress = reloadedVm.storeAddress.value
        )
        val escPosText = String(escPosBytes, Charsets.ISO_8859_1)
        assertTrue(escPosText.contains("TIN: 111-222-333-000"))
        assertTrue(escPosText.contains("123 Rizal Ave, Manila"))
        assertTrue(escPosText.contains("OPEN 24 HOURS"))
        assertTrue(escPosText.contains("Salamat Suki!"))
    }

    @Test
    fun crashDiagnosticsViewer_rendersLoggedCrash_andClearsLogsFlow() {
        val context = StorePointRobolectricHarness.app()
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        CrashDiagnosticsManager.logException(context, RuntimeException("Printer buffer overflow"))
        vm.refreshCrashLogs()
        StorePointRobolectricHarness.waitUntilCondition(label = "Crash log loaded in ViewModel") {
            vm.crashLogs.value.isNotEmpty()
        }

        composeRule.setContent {
            StorePointTestHost {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    AdminCrashDiagnosticsSection(viewModel = vm)
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("view_crash_logs_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.waitUntilTextExists("Printer buffer overflow", substring = true)
        composeRule.onNodeWithText("Clear Logs").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Crash logs cleared") {
            vm.crashLogs.value.isEmpty()
        }
        composeRule.waitUntilTextExists("All Clear")
        assertNotNull(vm.getDiagnosticReport())
    }
}
