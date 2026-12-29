package com.munzo.storepoint

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.munzo.storepoint.data.AppDatabase
import com.munzo.storepoint.data.DatabaseRecoveryManager
import com.munzo.storepoint.util.CrashDiagnosticsManager
import com.munzo.storepoint.util.StartupBootGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Full-stack real-MainActivity manual-flow debug suite running with GraphicsMode.NATIVE
 * and real animations enabled (LocalReduceMotion = false — matching physical Android devices).
 * Uses createEmptyComposeRule() + explicit ActivityScenario.launch() so each test controls
 * exact cold-start state before MainActivity and its StorePointViewModel initialize.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class LiveManualDebugWalkthroughTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun setUp() {
        StorePointRobolectricHarness.resetAppState()
    }

    @After
    fun tearDown() {
        StorePointRobolectricHarness.resetAppState()
    }

    private fun pumpFrames(count: Int = 4, stepMs: Long = 64L) {
        composeRule.mainClock.autoAdvance = false
        repeat(count) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeBy(stepMs)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun pumpAndWaitForTag(tag: String, timeoutMs: Long = 12_000L) {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        composeRule.mainClock.autoAdvance = false
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeBy(100L)
            if (composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()) {
                return
            }
            Thread.sleep(25L)
        }
        val tree = runCatching { composeRule.onRoot().printToString() }.getOrElse { "tree error: $it" }
        val snap = StartupBootGuard.readSnapshot(ctx)
        val crashes = CrashDiagnosticsManager.getCrashLogs(ctx)
        throw AssertionError("Timed out waiting for tag '$tag'\nsnap=$snap\ncrashes=$crashes\ntree=\n$tree")
    }

    private fun pumpAndWaitForAnyTag(tags: List<String>, timeoutMs: Long = 12_000L): String {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        composeRule.mainClock.autoAdvance = false
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeBy(100L)
            for (tag in tags) {
                if (composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()) {
                    return tag
                }
            }
            Thread.sleep(25L)
        }
        val tree = runCatching { composeRule.onRoot().printToString() }.getOrElse { "tree error: $it" }
        val snap = StartupBootGuard.readSnapshot(ctx)
        val crashes = CrashDiagnosticsManager.getCrashLogs(ctx)
        throw AssertionError("Timed out waiting for any of $tags\nsnap=$snap\ncrashes=$crashes\ntree=\n$tree")
    }

    @Test(timeout = 90_000L)
    fun fullColdStart_onboardingTermsAndSetupWizard_withLiveMotion() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        StorePointRobolectricHarness.grantDeviceAdmin()

        ActivityScenario.launch(MainActivity::class.java).use {
            try {
                // 1. Cold start MainActivity -> Preflight -> Onboarding Slide 0
                pumpAndWaitForTag("onboarding_next_btn", timeoutMs = 15_000L)
                pumpFrames(4)
                assertTrue("No crashes on cold start", CrashDiagnosticsManager.getCrashLogs(ctx).isEmpty())

                // 2. Tap Next through all 4 onboarding slides -> Terms & Conditions
                repeat(4) {
                    composeRule.onNodeWithTag("onboarding_next_btn").performClick()
                    pumpFrames(6, stepMs = 80L)
                }

                // 3. Scroll Terms to bottom -> unlock checkbox -> complete onboarding
                pumpAndWaitForTag("terms_scroll_container", timeoutMs = 8_000L)
                pumpAndWaitForTag("expressive_squiggle_progress", timeoutMs = 5_000L)
                repeat(12) {
                    composeRule.onNodeWithTag("terms_scroll_container").performTouchInput {
                        swipeUp(startY = bottom * 0.85f, endY = top + 10f, durationMillis = 120L)
                    }
                    pumpFrames(3, stepMs = 50L)
                }
                pumpAndWaitForTag("terms_cb", timeoutMs = 5_000L)
                composeRule.onNodeWithTag("terms_cb").performClick()
                pumpFrames(4)
                composeRule.onNodeWithTag("onboarding_finish_btn").performClick()
                pumpFrames(6)

                // 4. Setup Wizard Stage 1: Store Identity
                pumpAndWaitForTag("store_name_input", timeoutMs = 10_000L)
                composeRule.onNodeWithTag("store_name_input").performTextInput("Debug Sari Mart")
                pumpFrames(3)
                composeRule.onNodeWithTag("setup_action_button").performClick()
                pumpFrames(5)

                // 5. Setup Wizard Stage 2: Currency & VAT
                pumpAndWaitForTag("currency_chip_PHP", timeoutMs = 8_000L)
                composeRule.onNodeWithTag("currency_chip_PHP").performClick()
                composeRule.onNodeWithTag("tax_percentage_input").performTextClearance()
                composeRule.onNodeWithTag("tax_percentage_input").performTextInput("12")
                pumpFrames(3)
                composeRule.onNodeWithTag("setup_action_button").performClick()
                pumpFrames(5)

                // 6. Setup Wizard Stage 3: Digital Services
                pumpAndWaitForTag("setup_has_gcash_checkbox", timeoutMs = 8_000L)
                composeRule.onNodeWithTag("setup_action_button").performClick()
                pumpFrames(5)

                // 7. Setup Wizard Stage 4: Master Admin Account & 4-Digit PIN
                pumpAndWaitForTag("admin_name_input", timeoutMs = 8_000L)
                composeRule.onNodeWithTag("admin_name_input").performTextInput("Maria Debug")
                composeRule.onNodeWithTag("admin_phone_input").performTextInput("09171234567")
                composeRule.onNodeWithTag("admin_user_input").performTextClearance()
                composeRule.onNodeWithTag("admin_user_input").performTextInput("maria_admin")
                pumpAndWaitForTag("otp_pin_text_field", timeoutMs = 5_000L)
                composeRule.onNodeWithTag("otp_pin_text_field").performTextInput("4729")
                pumpFrames(4)
                composeRule.onNodeWithTag("setup_action_button").performClick()
                pumpFrames(5)

                // 8. Setup Wizard Stage 5: Review & Launch
                pumpFrames(4)
                composeRule.onNodeWithTag("setup_action_button").performClick()

                // 9. Should transition cleanly out of Setup into Login or POS
                val landingTag = pumpAndWaitForAnyTag(
                    listOf("username_input", "hamburger_menu_button", "shift_start_confirm"),
                    timeoutMs = 15_000L
                )
                pumpFrames(6)
                assertTrue("Expected Login or POS after Setup, landed on $landingTag", landingTag.isNotEmpty())
                assertTrue(
                    "Zero crash logs after full cold start -> onboarding -> setup",
                    CrashDiagnosticsManager.getCrashLogs(ctx).isEmpty()
                )
            } finally {
                composeRule.mainClock.autoAdvance = true
            }
        }
    }

    @Test(timeout = 90_000L)
    fun returningUser_realColdLaunch_loginPosCheckoutAdminInventory_withLiveMotion() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // Seed completed store, admin user, categories, and products BEFORE launching MainActivity
        val seededVm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(seededVm, logInAdmin = false)
        val firstProduct = runBlocking {
            seededVm.db.productDao.getAllProductsSync()
                .filter { !it.isArchived && it.trackInventory && it.stockCount > 0 }
                .minBy { it.id }
        }
        AppDatabase.resetInstance()

        ActivityScenario.launch(MainActivity::class.java).use {
            try {
                // 1. Cold start -> Preflight -> LoginScreen
                pumpAndWaitForTag("username_input", timeoutMs = 15_000L)
                pumpFrames(8)

                // 2. Two-stage login with username + PIN pad
                composeRule.onNodeWithTag("username_input").performTextClearance()
                composeRule.onNodeWithTag("username_input").performTextInput(StorePointRobolectricHarness.DEFAULT_ADMIN_USER)
                pumpFrames(3)
                composeRule.onNodeWithTag("login_continue_button").performClick()
                pumpAndWaitForTag("pin_key_4", timeoutMs = 8_000L)
                for (d in StorePointRobolectricHarness.DEFAULT_ADMIN_PIN) {
                    composeRule.onNodeWithTag("pin_key_$d").performClick()
                    pumpFrames(3, stepMs = 60L)
                }

                // 3. Cashier POS -> open shift dialog if shown (assert strictly 1 dialog — no duplicate backstack)
                val posOrShift = pumpAndWaitForAnyTag(
                    listOf("shift_start_confirm", "hamburger_menu_button"),
                    timeoutMs = 15_000L
                )
                pumpFrames(5)
                if (posOrShift == "shift_start_confirm") {
                    val cashInputNodes = composeRule.onAllNodesWithTag("starting_cash_input").fetchSemanticsNodes()
                    assertEquals(
                        "Exactly one ShiftStartDialog should exist after login (no duplicate POS route)",
                        1,
                        cashInputNodes.size
                    )
                    composeRule.onNodeWithTag("starting_cash_input").performTextClearance()
                    composeRule.onNodeWithTag("starting_cash_input").performTextInput("1500")
                    pumpFrames(2)
                    composeRule.onNodeWithTag("shift_start_confirm").performClick()
                    pumpAndWaitForTag("hamburger_menu_button", timeoutMs = 10_000L)
                }
                pumpFrames(6)

                // 4. Portrait POS: switch to Catalog tab -> add product -> switch to Cart -> full cash checkout
                pumpAndWaitForTag("tab_standard_products", timeoutMs = 8_000L)
                composeRule.onNodeWithTag("tab_standard_products").performClick()
                pumpFrames(5)

                pumpAndWaitForTag("product_card_${firstProduct.id}", timeoutMs = 10_000L)
                composeRule.onNodeWithTag("product_card_${firstProduct.id}").performClick()
                pumpFrames(5)

                composeRule.onNodeWithTag("tab_checkout_cart").performClick()
                pumpFrames(8, stepMs = 80L)

                pumpAndWaitForTag("checkout_charge_button", timeoutMs = 8_000L)
                composeRule.onNodeWithTag("checkout_charge_button").performClick()
                pumpFrames(6, stepMs = 80L)

                pumpAndWaitForTag("payment_total_due_card", timeoutMs = 8_000L)
                pumpAndWaitForTag("tendered_cash_input", timeoutMs = 8_000L)
                val tenderedText = kotlin.math.ceil(firstProduct.price).toInt().toString()
                composeRule.onNodeWithTag("tendered_cash_input").performTextInput(tenderedText)
                pumpFrames(4, stepMs = 80L)

                // Swipe dialog upward via touch input (never performScrollTo while autoAdvance=false)
                repeat(3) {
                    composeRule.onNodeWithTag("payment_total_due_card").performTouchInput {
                        swipeUp(startY = bottom, endY = top - 300f, durationMillis = 120L)
                    }
                    pumpFrames(3, stepMs = 50L)
                }
                pumpAndWaitForTag("payment_submit_button", timeoutMs = 8_000L)
                composeRule.onNodeWithTag("payment_submit_button").performClick()
                pumpFrames(6, stepMs = 80L)
                pumpAndWaitForTag("receipt_done", timeoutMs = 10_000L)
                pumpFrames(4, stepMs = 80L)
                composeRule.onNodeWithTag("receipt_done").performClick()
                pumpFrames(6, stepMs = 80L)

                // 5. Open drawer -> scroll drawer down -> Admin Dashboard -> verify live animations
                composeRule.onNodeWithTag("hamburger_menu_button").performClick()
                pumpAndWaitForTag("drawer_receipt_history", timeoutMs = 8_000L)
                pumpFrames(6, stepMs = 60L)
                repeat(4) {
                    composeRule.onNodeWithTag("drawer_receipt_history").performTouchInput {
                        swipeUp(startY = bottom, endY = top - 600f, durationMillis = 120L)
                    }
                    pumpFrames(3, stepMs = 50L)
                }
                pumpAndWaitForTag("drawer_admin_dashboard", timeoutMs = 8_000L)
                composeRule.onNodeWithTag("drawer_admin_dashboard").performClick()

                pumpAndWaitForTag("dashboard_daily_sales_card", timeoutMs = 12_000L)
                pumpFrames(8)

                assertTrue(
                    "Zero crash logs across returning-user real cold launch -> Login -> POS -> Checkout -> Admin",
                    CrashDiagnosticsManager.getCrashLogs(ctx).isEmpty()
                )
            } finally {
                composeRule.mainClock.autoAdvance = true
            }
        }
    }

    @Test(timeout = 45_000L)
    fun realV20SchemaDatabase_upgradesCleanlyThroughAllMigrationsToV25() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val schema20File = listOf(
            File("schemas/com.munzo.storepoint.data.AppDatabase/20.json"),
            File("app/schemas/com.munzo.storepoint.data.AppDatabase/20.json")
        ).firstOrNull { it.exists() }
        assertTrue("Expected 20.json schema file to exist", schema20File != null)

        val root = JSONObject(schema20File!!.readText()).getJSONObject("database")
        val identityHash = root.getString("identityHash")
        val entities = root.getJSONArray("entities")

        val dbFile = ctx.getDatabasePath(AppDatabase.DATABASE_NAME)
        dbFile.parentFile?.mkdirs()

        withContext(Dispatchers.IO) {
            val sdb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
            sdb.use { db ->
                for (i in 0 until entities.length()) {
                    val entity = entities.getJSONObject(i)
                    val tableName = entity.getString("tableName")
                    val createSql = entity.getString("createSql").replace("\${TABLE_NAME}", tableName)
                    db.execSQL(createSql)
                    val indices = entity.optJSONArray("indices")
                    if (indices != null) {
                        for (j in 0 until indices.length()) {
                            val idxSql = indices.getJSONObject(j)
                                .getString("createSql")
                                .replace("\${TABLE_NAME}", tableName)
                            db.execSQL(idxSql)
                        }
                    }
                }
                db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$identityHash')")
                db.execSQL(
                    """
                    INSERT INTO store_config (
                        id, storeName, currencySymbol, taxPercentage, setupCompleted,
                        gcashBalance, hasGCash, hasMaya, hasLoad,
                        smartLoadBalance, globeLoadBalance,
                        loadServiceFee, gcashServiceFee, mayaServiceFee, mayaBankFee
                    ) VALUES (1, 'Legacy v20 Store', '₱', 12.0, 1, 500.0, 1, 1, 1, 200.0, 200.0, 2.0, 10.0, 10.0, 15.0)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO categories (id, name, colorAccent, iconBadge, isArchived)
                    VALUES (1, 'Beverages', '#2563EB', 'local_cafe', 0)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO products (
                        id, name, categoryId, price, stockCount, barcode, expirationDate,
                        cost, hasStick10s, priceStick10s, hasStick20s, priceStick20s,
                        hasReam, priceReam, hasMasterCase, priceMasterCase,
                        hasCustomUom, customUomName, customUomMultiplier, customUomPrice,
                        barcode10s, barcode20s, barcodeReam, barcodeMasterCase, barcodeCustomUom,
                        baseUom, trackInventory, isArchived, isQuickSellPinned
                    ) VALUES (
                        1, 'Cobra Energy Drink', 1, 25.0, 40, '4800016644801', NULL,
                        18.0, 0, 0.0, 0, 0.0,
                        0, 0.0, 0, 0.0,
                        0, '', 1, 0.0,
                        '', '', '', '', '',
                        'bottle', 1, 0, 1
                    )
                    """.trimIndent()
                )
                db.execSQL("PRAGMA user_version = 20")
            }

            // Now run real production preflight recovery + Room migration 20->21->22->23->24->25!
            val recoveryPrompt = DatabaseRecoveryManager.verifyOrRecoverDatabase(ctx)
            assertNull("v20->v25 migration MUST NOT quarantine or fail: $recoveryPrompt", recoveryPrompt)

            val upgraded = AppDatabase.getDatabase(ctx)
            val cfg = upgraded.storeConfigDao.getStoreConfigSync()
            assertEquals("Legacy v20 Store", cfg?.storeName)
            assertEquals(0.0, cfg?.mayaBalance ?: -1.0, 0.001)

            val ftsHits = upgraded.productDao.searchProductsFtsPageSync(
                categoryId = null,
                ftsQuery = "cobra*",
                limit = 20,
                offset = 0
            )
            assertEquals("FTS4 index should be populated after v20->v25 upgrade", 1, ftsHits.size)
            assertEquals("Cobra Energy Drink", ftsHits.first().name)
        }
    }
}
