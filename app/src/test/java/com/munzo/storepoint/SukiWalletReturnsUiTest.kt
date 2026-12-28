package com.munzo.storepoint

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.ui.screens.CashierPaymentDialog
import com.munzo.storepoint.ui.screens.CashierSukiTabDialog
import com.munzo.storepoint.ui.screens.DigitalServicesForm
import com.munzo.storepoint.ui.screens.ReturnRefundDialog
import com.munzo.storepoint.ui.screens.WalletReloadCard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
 * - Suki customer credit enrollment, credit-limit enforcement, Suki checkout, and Cash repayment ledger
 * - GCash / Maya / Prepaid Load digital services + Admin Wallet Float Reload & ledger balance
 * - Customer returns with inventory restock & refund slip confirmation
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class SukiWalletReturnsUiTest {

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
    fun sukiEnrollment_creditLimitEnforcement_creditCheckout_andCashRepaymentFlow() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        vm.saveProduct(
            Product(
                name = "Cooking Oil 1L",
                categoryId = 0,
                price = 200.0,
                cost = 155.0,
                stockCount = 10,
                barcode = "480777111222"
            )
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Cooking Oil saved") {
            runBlocking { vm.db.productDao.getAllProductsSync().any { it.name == "Cooking Oil 1L" } }
        }
        val oil = runBlocking { vm.db.productDao.getAllProductsSync().first { it.name == "Cooking Oil 1L" } }

        var stage by mutableStateOf("SUKI_ENROLL")
        var creditTx by mutableStateOf<Transaction?>(null)

        composeRule.setContent {
            StorePointTestHost {
                when (stage) {
                    "SUKI_ENROLL", "SUKI_REPAY" -> CashierSukiTabDialog(
                        viewModel = vm,
                        curr = "₱",
                        onDismiss = {}
                    )
                    "PAY_OVER_LIMIT" -> CashierPaymentDialog(
                        totalAmount = 400.0,
                        subtotal = 357.14,
                        taxAmount = 42.86,
                        activeCartItems = listOf(oil to 2),
                        curr = "₱",
                        viewModel = vm,
                        onDismiss = {},
                        onCheckoutSuccess = { tx, _, _ -> creditTx = tx }
                    )
                    "PAY_WITHIN_LIMIT" -> CashierPaymentDialog(
                        totalAmount = 200.0,
                        subtotal = 178.57,
                        taxAmount = 21.43,
                        activeCartItems = listOf(oil to 1),
                        curr = "₱",
                        viewModel = vm,
                        onDismiss = {},
                        onCheckoutSuccess = { tx, _, _ ->
                            creditTx = tx
                            stage = "SUKI_REPAY"
                        }
                    )
                }
            }
        }

        // 1) Enroll Suki customer "Mang Tomas" with ₱300 credit limit
        composeRule.waitUntilTagExists("suki_dialog_add_btn").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("suki_form_name_input").performTextInput("Mang Tomas")
        val limitField = composeRule.onNodeWithTag("suki_form_limit_input")
        limitField.performTextClearance()
        limitField.performTextInput("300")
        composeRule.onNodeWithTag("suki_form_save_btn").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Mang Tomas persisted") {
            runBlocking { vm.db.customerCreditDao.getAllCustomersSync().any { it.name == "Mang Tomas" } }
        }
        val tomas = runBlocking {
            vm.db.customerCreditDao.getAllCustomersSync().first { it.name == "Mang Tomas" }
        }
        assertEquals(300.0, tomas.creditLimit, 0.01)

        // 2) Attempt ₱400 Suki credit checkout -> exceeds ₱300 limit -> submit must stay disabled
        stage = "PAY_OVER_LIMIT"
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("pay_suki_credit_method").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("suki_customer_option_${tomas.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTextExists("Exceeds credit limit", substring = true)
        composeRule.onNodeWithTag("payment_submit_button").performScrollTo().assertIsNotEnabled()

        // 3) Charge ₱200 Suki credit checkout -> within ₱300 limit -> succeeds
        stage = "PAY_WITHIN_LIMIT"
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("pay_suki_credit_method").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("suki_customer_option_${tomas.id}").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("payment_submit_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Suki credit sale & balance persisted") {
            creditTx != null && runBlocking {
                val acct = vm.db.customerCreditDao.getAllCustomersSync().first { it.id == tomas.id }
                acct.currentBalance == 200.0
            }
        }
        assertEquals("SUKI_CREDIT", creditTx!!.paymentMethod)
        val oilAfterSale = runBlocking { vm.db.productDao.getAllProductsSync().first { it.id == oil.id } }
        assertEquals(9, oilAfterSale.stockCount)

        // 4) Record ₱80 partial Cash repayment via CashierSukiTabDialog -> balance 120.0 + Drawer Cash-In logged
        composeRule.waitUntilTagExists("suki_repay_btn_${tomas.id}").performClick()
        composeRule.waitForIdle()
        val repayAmount = composeRule.waitUntilTagExists("suki_repay_amount_input")
        repayAmount.performTextClearance()
        repayAmount.performTextInput("80")
        composeRule.onNodeWithTag("suki_repay_submit_btn").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Suki partial payment reconciled") {
            runBlocking {
                val acct = vm.db.customerCreditDao.getAllCustomersSync().first { it.id == tomas.id }
                val drawerTxs = vm.db.drawerTransactionDao.getAllDrawerTransactions().first()
                acct.currentBalance == 120.0 && drawerTxs.any { it.type == "CASH_IN" && it.amount == 80.0 }
            }
        }
        val ledger = runBlocking { vm.getCustomerCreditLedger(tomas.id).first() }
        assertTrue("Ledger should contain CHARGE entry", ledger.any { it.type == "CHARGE" })
        assertTrue("Ledger should contain PAYMENT entry", ledger.any { it.type == "PAYMENT" })
    }

    @Test
    fun digitalServicesSale_andAdminWalletReloadLedgerFlow() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(
            vm,
            smartLoadBalance = 500.0,
            gcashInitialBalance = 2000.0
        )
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        var addedDigitalProduct by mutableStateOf<Product?>(null)
        var stage by mutableStateOf("DIGITAL_FORM")

        composeRule.setContent {
            StorePointTestHost {
                when (stage) {
                    "DIGITAL_FORM" -> DigitalServicesForm(
                        curr = "₱",
                        initialService = "GCash",
                        onAddProductToCart = { prod ->
                            addedDigitalProduct = prod
                            vm.addToCart(prod, 1)
                        },
                        initialGCashBalance = 2000.0,
                        mayaBalance = 1500.0,
                        smartLoadBalance = 500.0,
                        globeLoadBalance = 500.0
                    )
                    "WALLET_RELOAD" -> WalletReloadCard(
                        viewModel = vm,
                        isAdmin = true,
                        curr = "₱"
                    )
                }
            }
        }

        // 1) Add ₱500 GCash Cash-In digital service to cart via DigitalServicesForm
        composeRule.waitUntilTagExists("digital_amount_input").performScrollTo().performTextInput("500")
        composeRule.onNodeWithTag("digital_mobile_input").performScrollTo().performTextInput("09171234567")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_digital_to_cart_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNotNull("Expected digital service product added to cart", addedDigitalProduct)
        assertTrue(addedDigitalProduct!!.name.contains("GCash", ignoreCase = true))
        assertTrue(addedDigitalProduct!!.price > 500.0) // includes store service fee

        // Complete checkout for the digital service item
        var digitalTxDone = false
        vm.executeCheckout(
            paymentMethod = "CASH",
            cashPaid = addedDigitalProduct!!.price,
            subtotal = addedDigitalProduct!!.price,
            taxAmount = 0.0,
            totalAmount = addedDigitalProduct!!.price,
            checkoutItems = listOf(addedDigitalProduct!! to 1),
            onSuccess = { digitalTxDone = true }
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Digital service checkout completed") {
            digitalTxDone
        }

        // 2) Admin reloads Smart/TNT wallet float by ₱1,500 via WalletReloadCard UI
        stage = "WALLET_RELOAD"
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("wallet_reload_open_btn").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("wallet_reload_amount_input").performTextInput("1500")
        composeRule.onNodeWithTag("wallet_reload_ref_input").performTextInput("SMART-REF-88")
        composeRule.onNodeWithTag("wallet_reload_confirm_btn").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Smart wallet reload persisted") {
            runBlocking {
                val ledgerNet = vm.getSystemDerivedWalletBalance("Smart")
                val cfg = vm.db.storeConfigDao.getStoreConfigSync()
                ledgerNet == 1500.0 && cfg != null && cfg.smartLoadBalance == 2000.0
            }
        }
        val history = runBlocking { vm.getRecentWalletHistory("Smart", 10) }
        assertTrue(history.any { it.reference == "SMART-REF-88" && it.delta == 1500.0 })
    }

    @Test
    fun customerReturnWithInventoryRestock_andRefundReceiptFlow() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        vm.saveProduct(
            Product(
                name = "Canned Sardines",
                categoryId = 0,
                price = 30.0,
                cost = 22.0,
                stockCount = 12,
                barcode = "480888111333"
            )
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Sardines saved") {
            runBlocking { vm.db.productDao.getAllProductsSync().any { it.name == "Canned Sardines" } }
        }
        val sardines = runBlocking {
            vm.db.productDao.getAllProductsSync().first { it.name == "Canned Sardines" }
        }

        // Sell 3 cans (₱90 total) -> stock drops 12 -> 9
        var originalTx: Transaction? = null
        vm.executeCheckout(
            paymentMethod = "CASH",
            cashPaid = 100.0,
            subtotal = 80.36,
            taxAmount = 9.64,
            totalAmount = 90.0,
            checkoutItems = listOf(sardines to 3),
            customerName = "Walk-in",
            onSuccess = { originalTx = it }
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Original sale persisted & stock deducted") {
            originalTx != null && runBlocking {
                vm.db.productDao.getAllProductsSync().first { it.id == sardines.id }.stockCount == 9
            }
        }
        val txItems = runBlocking {
            vm.db.transactionDao.getTransactionItemsSync(originalTx!!.id)
        }
        assertEquals(1, txItems.size)
        val soldItemId = txItems[0].id

        // Open ReturnRefundDialog, select transaction, check item, and submit return with restock
        var dialogClosed = false
        composeRule.setContent {
            StorePointTestHost {
                ReturnRefundDialog(
                    viewModel = vm,
                    onDismiss = { dialogClosed = true }
                )
            }
        }

        composeRule.waitUntilTagExists("tx_card_${originalTx!!.id}").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("return_check_$soldItemId").performClick()
        composeRule.waitForIdle()
        // Checkbox selects qty 1 by default; tap Increase twice to return all 3 cans (₱90.00)
        composeRule.onNodeWithContentDescription("Increase").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Increase").performClick()
        composeRule.waitForIdle()

        val submitReturn = composeRule.waitUntilTagExists("process_return_submit_btn")
        submitReturn.safeScrollTo()
        submitReturn.assertIsEnabled().performClick()
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("return_done_button")
        composeRule.onNodeWithText("Return Processed Successfully").assertIsDisplayed()

        // Verify Room persisted ReturnTransaction and restocked 3 cans back to 12
        StorePointRobolectricHarness.waitUntilCondition(label = "Return saved & inventory restocked") {
            runBlocking {
                val returns = vm.db.returnDao.getAllReturnsSync()
                val prod = vm.db.productDao.getAllProductsSync().first { it.id == sardines.id }
                returns.any { it.originalTransactionId == originalTx!!.id } && prod.stockCount == 12
            }
        }
        val savedReturn = runBlocking {
            vm.db.returnDao.getAllReturnsSync().first { it.originalTransactionId == originalTx!!.id }
        }
        assertEquals(90.0, savedReturn.totalRefundAmount, 0.01)

        composeRule.onNodeWithTag("return_done_button").performClick()
        composeRule.waitForIdle()
        assertTrue(dialogClosed)
    }
}
