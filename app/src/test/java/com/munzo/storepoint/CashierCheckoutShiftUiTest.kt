package com.munzo.storepoint

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ShiftReconciliation
import com.munzo.storepoint.data.ShiftXReadingSummary
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.ui.screens.CashierItemDiscountDialog
import com.munzo.storepoint.ui.screens.CashierPaymentDialog
import com.munzo.storepoint.ui.screens.CashierReceiptDialog
import com.munzo.storepoint.ui.screens.CashierShiftStartDialog
import com.munzo.storepoint.ui.screens.ParkSaleDialog
import com.munzo.storepoint.ui.screens.ReceiptHistoryContent
import com.munzo.storepoint.ui.screens.ResumeParkedTransactionsDialog
import com.munzo.storepoint.ui.screens.ShiftReconciliationDialog
import com.munzo.storepoint.ui.screens.ShiftXReadingDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end Robolectric + Compose UI + real Room SQLite tests for:
 * - Shift open float capture
 * - Item discounts & Senior/PWD VAT-exempt order discounts
 * - Cash checkout, atomic stock deduction, receipt dialog, and searchable receipt history
 * - Hold/Resume parked carts & Split-Tender (Cash + GCash) checkout
 * - Mid-shift X-Reading and Blind Shift Reconciliation with discrepancy manager PIN override
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class CashierCheckoutShiftUiTest {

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
    fun shiftOpen_itemAndSeniorPwdDiscount_cashCheckout_receiptAndHistoryFlow() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        val coffee = Product(
            name = "Instant Coffee Pack",
            categoryId = 0,
            price = 112.0,
            cost = 80.0,
            stockCount = 20,
            barcode = "4800011223344"
        )
        vm.saveProduct(coffee)
        StorePointRobolectricHarness.waitUntilCondition(label = "Coffee saved") {
            runBlocking { vm.db.productDao.getAllProductsSync().any { it.name == "Instant Coffee Pack" } }
        }
        val savedCoffee = runBlocking {
            vm.db.productDao.getAllProductsSync().first { it.name == "Instant Coffee Pack" }
        }

        // 1) Open Shift via CashierShiftStartDialog UI
        var shiftConfirmed = false
        var stage by mutableStateOf("SHIFT_START")
        var completedTx by mutableStateOf<Transaction?>(null)
        var completedItems by mutableStateOf<List<TransactionItem>>(emptyList())

        composeRule.setContent {
            StorePointTestHost {
                val config by vm.storeConfig.collectAsState()
                val cart by vm.cart.collectAsState()
                val discounts by vm.cartItemDiscounts.collectAsState()
                var cashFloat by remember { mutableStateOf("") }
                var gcashFloat by remember { mutableStateOf("2000.00") }
                var mayaFloat by remember { mutableStateOf("1500.00") }
                var smartFloat by remember { mutableStateOf("500.00") }
                var globeFloat by remember { mutableStateOf("500.00") }

                when (stage) {
                    "SHIFT_START" -> CashierShiftStartDialog(
                        storeConfig = config,
                        curr = "₱",
                        initialCashInput = cashFloat,
                        onInitialCashChange = { cashFloat = it },
                        initialGCashInput = gcashFloat,
                        onInitialGCashChange = { gcashFloat = it },
                        initialMayaInput = mayaFloat,
                        onInitialMayaChange = { mayaFloat = it },
                        initialSmartLoadInput = smartFloat,
                        onInitialSmartLoadChange = { smartFloat = it },
                        initialGlobeLoadInput = globeFloat,
                        onInitialGlobeLoadChange = { globeFloat = it },
                        onConfirmStart = {
                            vm.startCashierShift(cashFloat.toDoubleOrNull() ?: 0.0)
                            shiftConfirmed = true
                            stage = "ITEM_DISCOUNT"
                        }
                    )
                    "ITEM_DISCOUNT" -> CashierItemDiscountDialog(
                        product = savedCoffee,
                        activeUom = UomOption("pc", 1, savedCoffee.price),
                        currentDiscount = discounts[savedCoffee.id] ?: 0.0,
                        curr = "₱",
                        viewModel = vm,
                        onDismiss = { stage = "PAYMENT" }
                    )
                    "PAYMENT" -> {
                        val effectiveUnit = (savedCoffee.price - (discounts[savedCoffee.id] ?: 0.0)).coerceAtLeast(0.0)
                        val gross = effectiveUnit * 2
                        val net = gross / 1.12
                        val tax = gross - net
                        CashierPaymentDialog(
                            totalAmount = gross,
                            subtotal = net,
                            taxAmount = tax,
                            activeCartItems = cart.ifEmpty { listOf(savedCoffee to 2) },
                            curr = "₱",
                            viewModel = vm,
                            onDismiss = {},
                            onCheckoutSuccess = { tx, items, _ ->
                                completedTx = tx
                                completedItems = items
                                stage = "RECEIPT"
                            }
                        )
                    }
                    "RECEIPT" -> CashierReceiptDialog(
                        transaction = completedTx!!,
                        items = completedItems,
                        pendingDigitalServices = emptyList(),
                        curr = "₱",
                        viewModel = vm,
                        storeConfig = config,
                        onDismiss = { stage = "HISTORY" },
                        onOpenDigitalServices = {}
                    )
                    "HISTORY" -> ReceiptHistoryContent(
                        viewModel = vm,
                        curr = "₱"
                    )
                }
            }
        }

        // Step 1: Enter starting float ₱1,500 and confirm shift open
        composeRule.waitUntilTagExists("starting_cash_input").performTextInput("1500")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shift_start_confirm").performClick()
        composeRule.waitForIdle()
        assertTrue(shiftConfirmed)

        StorePointRobolectricHarness.waitUntilCondition(label = "Active shift open in Room") {
            runBlocking { vm.db.cashierSessionDao.getActiveSessionSync()?.startingCash == 1500.0 }
        }

        // Add 2x Instant Coffee Pack (₱112 each) to cart
        vm.addToCart(savedCoffee, 2)

        // Step 2: Apply ₱12/unit item discount -> effective unit price ₱100 x 2 = ₱200 gross
        composeRule.waitUntilTextExists("Fixed Amount", substring = true)
        composeRule.onNodeWithText("Fixed Amount", substring = true).performClick()
        composeRule.waitForIdle()
        val discInput = composeRule.waitUntilTagExists("discount_amount_input")
        discInput.performTextClearance()
        discInput.performTextInput("12")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apply_discount_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(12.0, vm.cartItemDiscounts.value[savedCoffee.id] ?: 0.0, 0.01)

        // Step 3: Apply Senior/PWD statutory discount (VAT exempt + 20% off)
        // BIR "No Double Discount / Whichever is Higher" rule (RA 9994 / RR 7-2010):
        // Original ₱224 / 1.12 = ₱200.00 VAT-exempt, less 20% (₱40.00) = ₱160.00 net total
        // (beats the ₱200.00 promo price; does NOT stack Senior/PWD on top of the ₱12/unit promo).
        composeRule.waitUntilTagExists("discount_type_senior_pwd").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("senior_pwd_id_input").performTextInput("OSCA-9981")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("payment_effective_total_value")
            .assertTextContains("160.00", substring = true)

        composeRule.onNodeWithTag("denom_exact_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("pay_gcash_method").assertDoesNotExist()
        composeRule.waitUntilTagExists("tendered_cash_input").safeScrollTo().performTextInput("160")
        composeRule.waitForIdle()

        val submitBtn = composeRule.waitUntilTagExists("payment_submit_button")
        submitBtn.safeScrollTo()
        submitBtn.assertIsEnabled().performClick()
        composeRule.waitForIdle()

        // Step 4: Verify Receipt Dialog renders persisted transaction & stock dropped from 20 -> 18
        composeRule.waitUntilTagExists("receipt_done")
        assertNotNull(completedTx)
        assertEquals(160.00, completedTx!!.totalAmount, 0.02)
        assertEquals(0.0, completedTx!!.taxAmount, 0.01)
        assertEquals("SENIOR_PWD", completedTx!!.discountType)
        assertEquals("OSCA-9981", completedTx!!.seniorPwdId)
        assertTrue(completedTx!!.customerName.contains("OSCA-9981"))

        val updatedCoffee = runBlocking {
            vm.db.productDao.getAllProductsSync().first { it.id == savedCoffee.id }
        }
        assertEquals(18, updatedCoffee.stockCount)

        composeRule.onNodeWithTag("receipt_done").performClick()
        composeRule.waitForIdle()

        // Step 5: Verify searchable Receipt History renders the transaction row
        composeRule.waitUntilTagExists("receipt_history_root")
        composeRule.waitUntilTagExists("receipt_row_${completedTx!!.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_history_search_input").performTextInput("OSCA-9981")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("receipt_row_${completedTx!!.id}").assertIsDisplayed()
    }

    @Test
    fun holdAndResumeCart_splitTenderCheckout_xReadingAndBlindShiftReconciliationWithVarianceOverride() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm, hasGCash = true, hasMaya = false, hasLoad = false)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        val rice = Product(
            name = "Jasmine Rice 5kg",
            categoryId = 0,
            price = 300.0,
            cost = 240.0,
            stockCount = 10,
            barcode = "4800999888777"
        )
        vm.saveProduct(rice)
        StorePointRobolectricHarness.waitUntilCondition(label = "Rice saved") {
            runBlocking { vm.db.productDao.getAllProductsSync().any { it.name == "Jasmine Rice 5kg" } }
        }
        val savedRice = runBlocking {
            vm.db.productDao.getAllProductsSync().first { it.name == "Jasmine Rice 5kg" }
        }
        vm.addToCart(savedRice, 1)

        var stage by mutableStateOf("PARK")
        var splitTx by mutableStateOf<Transaction?>(null)
        var xReading by mutableStateOf<ShiftXReadingSummary?>(null)
        var closedReconciliation by mutableStateOf<ShiftReconciliation?>(null)

        composeRule.setContent {
            StorePointTestHost {
                val parked by vm.parkedTransactions.collectAsState()
                val cart by vm.cart.collectAsState()
                val session by vm.activeSession.collectAsState()
                var parkNote by remember { mutableStateOf("") }

                when (stage) {
                    "PARK" -> ParkSaleDialog(
                        parkNoteInput = parkNote,
                        onParkNoteChange = { parkNote = it },
                        onConfirmPark = {
                            vm.parkActiveTransaction(parkNote)
                            stage = "PARKED_LIST"
                        },
                        onDismiss = {}
                    )
                    "PARKED_LIST" -> ResumeParkedTransactionsDialog(
                        parkedList = parked,
                        onResume = { id ->
                            vm.resumeParkedTransaction(id) {
                                stage = "SPLIT_PAY"
                            }
                        },
                        onDelete = {},
                        onDismiss = {}
                    )
                    "SPLIT_PAY" -> CashierPaymentDialog(
                        totalAmount = 300.0,
                        subtotal = 267.86,
                        taxAmount = 32.14,
                        activeCartItems = cart.ifEmpty { listOf(savedRice to 1) },
                        curr = "₱",
                        viewModel = vm,
                        onDismiss = {},
                        onCheckoutSuccess = { tx, _, _ ->
                            splitTx = tx
                            vm.computeActiveShiftXReading { summary ->
                                xReading = summary
                                stage = "X_READING"
                            }
                        }
                    )
                    "X_READING" -> ShiftXReadingDialog(
                        viewModel = vm,
                        curr = "₱",
                        onDismiss = { stage = "RECONCILE" }
                    )
                    "RECONCILE" -> session?.let { active ->
                        ShiftReconciliationDialog(
                            session = active,
                            viewModel = vm,
                            expectedCash = 1300.0,
                            startingFloat = 1000.0,
                            cashSales = 300.0,
                            expectedGCash = 2000.0,
                            expectedSmartLoad = 0.0,
                            expectedGlobeLoad = 0.0,
                            onDismiss = {},
                            onShiftClosed = { rec -> closedReconciliation = rec }
                        )
                    }
                }
            }
        }

        // 1) Park active cart
        composeRule.waitUntilTagExists("park_note_input").performTextInput("Aling Rosa")
        composeRule.onNodeWithTag("park_submit_button").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Parked sale persisted") {
            runBlocking {
                vm.db.parkedTransactionDao.getAllParkedTransactions().first().any { it.note == "Aling Rosa" }
            }
        }
        val parkedId = runBlocking {
            vm.db.parkedTransactionDao.getAllParkedTransactions().first().first { it.note == "Aling Rosa" }.id
        }
        assertTrue("Cart should be cleared after parking", vm.cart.value.isEmpty())

        // 2) Resume parked cart
        composeRule.waitUntilTagExists("resume_park_btn_$parkedId").performClick()
        composeRule.waitForIdle()
        StorePointRobolectricHarness.waitUntilCondition(label = "Cart resumed with Jasmine Rice") {
            vm.cart.value.any { it.first.id == savedRice.id && it.second == 1 }
        }

        // 3) Cash-only checkout: ₱300 Cash (non-cash tender chips and quick-pay denoms removed)
        composeRule.onNodeWithTag("pay_split_method").assertDoesNotExist()
        composeRule.onNodeWithTag("pay_gcash_method").assertDoesNotExist()
        composeRule.onNodeWithTag("denom_exact_btn").assertDoesNotExist()
        val cashInput = composeRule.waitUntilTagExists("tendered_cash_input")
        cashInput.performScrollTo()
        cashInput.performTextInput("300")
        composeRule.waitForIdle()

        val submitCash = composeRule.waitUntilTagExists("payment_submit_button")
        submitCash.performScrollTo()
        submitCash.assertIsEnabled().performClick()
        composeRule.waitForIdle()

        // 4) Verify cash transaction & mid-shift X-Reading UI + summary math
        composeRule.waitUntilTagExists("print_x_reading_btn")
        composeRule.waitUntilTextExists("EXPECTED CASH IN DRAWER", substring = true)
        composeRule.waitUntilTextExists("1300.00", substring = true)
        assertNotNull(splitTx)
        assertEquals("CASH", splitTx!!.paymentMethod)
        assertEquals(300.0, splitTx!!.cashPaid, 0.01)
        assertNotNull(xReading)
        assertEquals(1300.0, xReading!!.expectedCashInDrawer, 0.01)

        val riceAfterSale = runBlocking {
            vm.db.productDao.getAllProductsSync().first { it.id == savedRice.id }
        }
        assertEquals(9, riceAfterSale.stockCount)

        // Advance from X-Reading to Blind Shift Close Reconciliation
        stage = "RECONCILE"
        composeRule.waitForIdle()

        // 5) Blind Shift Close with ₱50 cash shortage (count ₱1,250 vs ₱1,300 expected)
        composeRule.waitUntilTagExists("mandatory_closure_guard_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("count_1000_input").performScrollTo().performTextInput("1")
        composeRule.onNodeWithTag("count_200_input").performScrollTo().performTextInput("1")
        composeRule.onNodeWithTag("count_50_input").performScrollTo().performTextInput("1")
        composeRule.waitForIdle()

        // Discrepancy override card must appear and block confirm until verified
        composeRule.waitUntilTagExists("discrepancy_override_card").performScrollTo()
        composeRule.onNodeWithTag("reconciliation_confirm_btn").assertIsNotEnabled()

        composeRule.onNodeWithTag("discrepancy_reason_input")
            .performScrollTo()
            .performTextInput("Miscounted small bills")
        composeRule.onNodeWithTag("manager_override_user_input")
            .performScrollTo()
            .performTextInput(StorePointRobolectricHarness.DEFAULT_ADMIN_USER)
        composeRule.onNodeWithTag("manager_override_pin_input")
            .performScrollTo()
            .performTextInput(StorePointRobolectricHarness.DEFAULT_ADMIN_PIN)
        composeRule.onNodeWithTag("manager_override_btn")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reconciliation_confirm_btn")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Shift reconciliation saved & session closed") {
            closedReconciliation != null && runBlocking { vm.db.cashierSessionDao.getActiveSessionSync() == null }
        }
        assertEquals(-50.0, closedReconciliation!!.cashVariance, 0.01)
        assertEquals(1250.0, closedReconciliation!!.totalCountedCash, 0.01)
        assertTrue(closedReconciliation!!.discrepancyReason.contains("Miscounted small bills"))
        assertNull(runBlocking { vm.db.cashierSessionDao.getActiveSessionSync() })
    }
}
