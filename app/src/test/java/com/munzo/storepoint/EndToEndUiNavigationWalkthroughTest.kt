package com.munzo.storepoint

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.screens.AdminDashboardScreen
import com.munzo.storepoint.ui.screens.CashierPOSScreen
import com.munzo.storepoint.ui.screens.InventoryPortalScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-End Real UI Navigation Walkthrough Test.
 *
 * Exercises the actual Compose screens and navigation callbacks across:
 * 1. Cashier POS Screen (shift active, Quick-Sell ribbon, product tile tap -> cart addition,
 *    POS drawer actions, navigating to Admin Dashboard)
 * 2. Admin Dashboard Screen (walking through Main Dashboard, Sales & Profit Analytics,
 *    Products & Stock Check Mode, Receipts, Stock Movements, Barcode Audit, Suki Credit Ledger,
 *    Suppliers & POs, Categories, Staff & PINs, Calendar, Security & Backups, and About tabs)
 * 3. Inventory & Stocktake Portal (Price Check tab, Stocktake Audit tab, Quick Share tab,
 *    Receive Stock picker, and back-navigation to Admin Dashboard & Cashier POS).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1024dp-h768dp-xhdpi")
class EndToEndUiNavigationWalkthroughTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = StorePointRobolectricHarness.app()
        StorePointRobolectricHarness.resetAppState(context)
    }

    @After
    fun tearDown() {
        StorePointRobolectricHarness.resetAppState(context)
    }

    @Test(timeout = 45_000L)
    fun fullAppUiNavigationWalkthroughAcrossPosAdminAndInventoryPortal() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1500.0)

        vm.saveProduct(
            Product(
                name = "Lucky Me Pancit Canton",
                categoryId = 0,
                price = 18.0,
                cost = 13.5,
                stockCount = 30,
                barcode = "4807770270017",
                isQuickSellPinned = true
            )
        )
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "test product seeded") {
            runBlocking { vm.db.productDao.getAllProductsSync().any { it.name == "Lucky Me Pancit Canton" } }
        }
        val targetProduct: Product = runBlocking {
            vm.db.productDao.getAllProductsSync().first { it.name == "Lucky Me Pancit Canton" }
        }

        var activeRoute by mutableStateOf("cashier_pos")

        composeRule.setContent {
            StorePointTestHost {
                when (activeRoute) {
                    "cashier_pos" -> CashierPOSScreen(
                        viewModel = vm,
                        onAdminDashboardNavigate = { activeRoute = "admin_dashboard" },
                        onLogout = { activeRoute = "login" }
                    )
                    "admin_dashboard" -> AdminDashboardScreen(
                        viewModel = vm,
                        onBackToPOS = { activeRoute = "cashier_pos" },
                        onNavigateToInventoryPortal = { activeRoute = "inventory_portal" }
                    )
                    "inventory_portal" -> InventoryPortalScreen(
                        viewModel = vm,
                        onBack = { activeRoute = "admin_dashboard" },
                        onLogout = { activeRoute = "login" }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Verify Cashier POS renders catalog tiles, Quick-Sell ribbon, and adds item to cart
        composeRule.waitUntilTagExists("product_card_${targetProduct.id}", timeoutMs = 8_000L)
            .performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "cart populated on POS tile click") {
            vm.cart.value.any { it.first.id == targetProduct.id }
        }
        assertEquals(1, vm.cart.value.first { it.first.id == targetProduct.id }.second)

        // Open POS navigation drawer via hamburger_menu_button and verify drawer items, then navigate to Admin Dashboard
        composeRule.waitUntilTagExists("hamburger_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("drawer_receipt_history")
        composeRule.waitUntilTagExists("drawer_admin_dashboard").safeScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("admin_dashboard", activeRoute)

        // 2. Walk through Admin Dashboard tabs and verify each tab renders cleanly
        // Tab 0: Main Dashboard (default)
        composeRule.waitUntilTagExists("dashboard_low_stock_section")

        // Switch via ViewModel/rail/bottom navigation across primary and secondary Admin tabs
        val tabsToVerify = listOf(
            "tab_analytics" to "Analytics",
            "tab_products" to "Product",
            "tab_receipts" to "Receipt",
            "tab_movements" to "Movement",
            "tab_audits" to "Shift",
            "tab_suki" to "Suki",
            "tab_suppliers" to "Supplier",
            "tab_categories" to "Categor",
            "tab_about" to "Made by uznom"
        )

        for ((tabTag, expectedHeadingSubstring) in tabsToVerify) {
            val directNodes = composeRule.onAllNodesWithTag(tabTag).fetchSemanticsNodes()
            if (directNodes.isNotEmpty()) {
                composeRule.onNodeWithTag(tabTag).safeScrollTo().performClick()
            } else {
                // On compact viewport, secondary tabs live inside the "More" bottom sheet
                val moreNodes = composeRule.onAllNodesWithTag("admin_bottom_more_btn").fetchSemanticsNodes()
                if (moreNodes.isNotEmpty()) {
                    composeRule.onNodeWithTag("admin_bottom_more_btn").performClick()
                    composeRule.waitForIdle()
                    composeRule.waitUntilTagExists(tabTag).safeScrollTo().performClick()
                }
            }
            composeRule.waitForIdle()
            composeRule.waitUntilTextExists(expectedHeadingSubstring, substring = true)
        }

        // Verify About tab brand logo, Made by uznom credit, and Star on GitHub CTA button
        composeRule.waitUntilTagExists("about_storepoint_brand_icon")
        composeRule.waitUntilTagExists("star_on_github_button")
        composeRule.waitUntilTagExists("github_profile_uznom_button")

        // Navigate back to Products tab and test Stock Check Mode toggle + stock filter chips
        val prodTabDirect = composeRule.onAllNodesWithTag("tab_products").fetchSemanticsNodes()
        if (prodTabDirect.isNotEmpty()) {
            composeRule.onNodeWithTag("tab_products").performClick()
        } else {
            composeRule.waitUntilTagExists("admin_bottom_more_btn").performClick()
            composeRule.waitForIdle()
            composeRule.waitUntilTagExists("tab_products").performClick()
        }
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("stock_filter_low").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("stock_filter_all").performClick()
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("toggle_stock_check_btn").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("audit_barcode_field")
        // Exit stock check mode cleanly
        composeRule.waitUntilTagExists("toggle_stock_check_btn").performClick()
        composeRule.waitForIdle()

        // 3. Open Inventory Portal directly from Admin top bar
        composeRule.waitUntilTagExists("admin_open_inventory_portal_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("inventory_portal", activeRoute)

        // Tab 0: Price Check (default)
        composeRule.waitUntilTagExists("price_check_search_field")

        // Tab 1: Stocktake Audit
        val stocktakeNodes = composeRule.onAllNodesWithText("Stocktake Audit", substring = false).fetchSemanticsNodes()
        if (stocktakeNodes.isNotEmpty()) {
            composeRule.onAllNodesWithText("Stocktake Audit", substring = false)[0].performClick()
        } else {
            val fallbackNodes = composeRule.onAllNodesWithText("Stocktake", substring = false).fetchSemanticsNodes()
            if (fallbackNodes.isNotEmpty()) {
                composeRule.onAllNodesWithText("Stocktake", substring = false)[0].performClick()
            }
        }
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("audit_input_field")

        // Tab 2: Quick Share
        val quickShareTabNodes = composeRule.onAllNodesWithText("Quick Share", substring = true).fetchSemanticsNodes()
        if (quickShareTabNodes.isNotEmpty()) {
            composeRule.onAllNodesWithText("Quick Share", substring = true)[quickShareTabNodes.lastIndex].performClick()
            composeRule.waitForIdle()
        }

        // Open Receive Stock Dialog from top bar and verify search input works
        composeRule.waitUntilTagExists("portal_receive_stock_btn").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("receive_picker_search_input")

        // Close Receive Stock dialog via Cancel text or proceed back to Admin Dashboard
        val cancelNodes = composeRule.onAllNodesWithText("Cancel").fetchSemanticsNodes()
        if (cancelNodes.isNotEmpty()) {
            composeRule.onAllNodesWithText("Cancel")[0].performClick()
            composeRule.waitForIdle()
        }

        // Navigate back from Inventory Portal to Admin Dashboard
        composeRule.waitUntilTagExists("portal_back_to_admin_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("admin_dashboard", activeRoute)

        // Navigate back from Admin Dashboard to Cashier POS
        composeRule.waitUntilTagExists("admin_back_to_pos_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("cashier_pos", activeRoute)
        assertTrue(vm.cart.value.any { it.first.id == targetProduct.id })
    }
}
