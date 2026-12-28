package com.munzo.storepoint

import com.munzo.storepoint.data.CartItemDetails
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ReturnItem
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.domain.PosCheckoutCoordinator
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.util.CatalogCsvCodec
import com.munzo.storepoint.util.EscPosXReadingFormatter
import com.munzo.storepoint.util.ReceiptDateRange
import com.munzo.storepoint.util.ReceiptHistoryFilter
import com.munzo.storepoint.util.ReceiptStatusFilter
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Regression test suite covering P1 & P2 operational, statutory, and workflow enhancements:
 * - X-Reading statutory order discounts, VAT-exempt sales, and net sales after refunds (+ ESC/POS format)
 * - Discounted/SC-PWD return refund cap preventing over-refunding beyond actual paid total
 * - CSV export/import round-trip for bnpc_eligible & vat_exempt flags + legacy CSV preservation
 * - ReceiptHistoryFilter search by Senior/PWD beneficiary name, OSCA/PWD ID, and discount type
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class P1P2OperationalAndPolishTest {

    @Before
    fun setUp() {
        StorePointRobolectricHarness.resetAppState(StorePointRobolectricHarness.app())
    }

    @After
    fun tearDown() {
        StorePointRobolectricHarness.resetAppState(StorePointRobolectricHarness.app())
    }

    @Test
    fun xReading_includesOrderDiscountsVatExemptSalesAndShiftRefundsAndFormatsEscPosTicket() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        vm.db.categoryDao.insertCategory(Category(name = "Groceries"))
        val catId = vm.db.categoryDao.getAllCategoriesSync().first { it.name == "Groceries" }.id
        vm.db.productDao.insertProduct(
            Product(name = "Coffee Pack", categoryId = catId, price = 112.0, cost = 70.0, stockCount = 20, barcode = "CP1")
        )
        vm.db.productDao.insertProduct(
            Product(name = "Biscuit Box", categoryId = catId, price = 100.0, cost = 60.0, stockCount = 20, barcode = "BB1")
        )
        val coffee = vm.db.productDao.getAllProductsSync().first { it.name == "Coffee Pack" }
        val biscuit = vm.db.productDao.getAllProductsSync().first { it.name == "Biscuit Box" }

        // Sale 1: Senior/PWD 20% + VAT exempt on 2x ₱112 = ₱224 gross -> ₱160.00 net, ₱40.00 discount, ₱160.00 VAT-exempt
        val scCart = listOf(CartItemDetails(coffee, 2, "pc", 1, 112.0))
        val scTotals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = scCart,
            type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD,
            vatRate = 12.0
        )
        vm.repository.checkout(
            cashierUsername = "admin",
            cartItems = scCart,
            paymentMethod = "CASH",
            cashPaid = 200.0,
            subtotal = scTotals.subtotal,
            taxAmount = scTotals.vatAmount,
            totalAmount = scTotals.netTotal,
            discountType = "SENIOR_PWD",
            discountAmount = scTotals.discountAmount,
            vatExemptSales = scTotals.vatExemptSales,
            seniorPwdName = "Lola Basyang",
            seniorPwdId = "OSCA-777"
        )

        // Sale 2: Regular cash sale of 2x ₱100 biscuits = ₱200.00, then refund 1x ₱100 in CASH
        val regTx = vm.repository.checkout(
            cashierUsername = "admin",
            cartItems = listOf(CartItemDetails(biscuit, 2, "pc", 1, 100.0)),
            paymentMethod = "CASH",
            cashPaid = 200.0,
            subtotal = 200.0,
            taxAmount = 21.43,
            totalAmount = 200.0
        )
        val session = vm.db.cashierSessionDao.getActiveSessionSync()!!
        vm.repository.processReturnAtomic(
            returnTx = ReturnTransaction(
                originalTransactionId = regTx.id,
                timestamp = System.currentTimeMillis(),
                cashierUsername = "admin",
                totalRefundAmount = 100.0,
                refundMethod = "CASH",
                returnReason = "Damaged pack"
            ),
            items = listOf(
                ReturnItem(
                    returnTransactionId = 0,
                    productId = biscuit.id,
                    productName = biscuit.name,
                    quantity = 1,
                    unitPrice = 100.0,
                    refundAmount = 100.0,
                    uomName = "pc",
                    restockToInventory = true
                )
            ),
            cashRefund = true,
            sessionId = session.id,
            newOriginalStatus = "PARTIALLY_REFUNDED"
        )

        val xReading = vm.repository.computeActiveShiftXReading()
        assertNotNull(xReading)
        assertEquals(360.0, xReading!!.grossSales, 0.01)
        assertEquals(40.0, xReading.orderDiscounts, 0.01)
        assertEquals(40.0, xReading.totalDiscounts, 0.01)
        assertEquals(160.0, xReading.vatExemptSales, 0.01)
        assertEquals(100.0, xReading.totalRefunds, 0.01)
        assertEquals(260.0, xReading.netSales, 0.01)
        assertEquals(100.0, xReading.cashRefunds, 0.01)
        // Starting 1000 + Cash Sales 360 - Cash Refund 100 = 1260
        assertEquals(1260.0, xReading.expectedCashInDrawer, 0.01)

        val ticketBytes = EscPosXReadingFormatter.buildMidShiftXReadingTicket(
            storeConfig = StoreConfig(storeName = "StorePoint Mart", currencySymbol = "₱", taxPercentage = 12.0),
            summary = xReading,
            is80mm = false
        )
        val ticketText = String(ticketBytes, Charsets.US_ASCII)
        assertTrue(ticketText.contains("Total Discounts:"))
        assertTrue(ticketText.contains("Returns/Refunds:"))
        assertTrue(ticketText.contains("Net Sales:"))
        assertTrue(ticketText.contains("VAT-Exempt Sales:"))
    }

    @Test
    fun discountedSaleReturn_capsRefundAtActualPaidAmountAndNeverOverRefunds() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        vm.db.categoryDao.insertCategory(Category(name = "Groceries"))
        val catId = vm.db.categoryDao.getAllCategoriesSync().first { it.name == "Groceries" }.id
        vm.db.productDao.insertProduct(
            Product(name = "Premium Coffee", categoryId = catId, price = 112.0, cost = 70.0, stockCount = 10, barcode = "PC1")
        )
        val prod = vm.db.productDao.getAllProductsSync().first { it.name == "Premium Coffee" }

        // Customer paid ₱160.00 (Senior/PWD 20% + VAT exempt) for 2x ₱112 (₱224 gross)
        val tx = vm.repository.checkout(
            cashierUsername = "admin",
            cartItems = listOf(CartItemDetails(prod, 2, "pc", 1, 112.0)),
            paymentMethod = "CASH",
            cashPaid = 160.0,
            subtotal = 224.0,
            taxAmount = 0.0,
            totalAmount = 160.0,
            discountType = "SENIOR_PWD",
            discountAmount = 40.0,
            vatExemptSales = 160.0
        )
        val origItem = vm.repository.getTransactionItemsSync(tx.id).first()

        // Even if caller passes raw undiscounted price ₱112 x 2 = ₱224, ViewModel caps refund to ₱160.00 paid!
        var done = false
        var processedReturn: ReturnTransaction? = null
        var errorMsg: String? = null
        vm.processReturn(
            originalTransactionId = tx.id,
            returnedItems = listOf(
                StorePointViewModel.ReturnItemDraft(
                    originalItem = origItem,
                    returnQuantity = 2,
                    unitRefundPrice = 112.0,
                    restockToInventory = true
                )
            ),
            refundMethod = "CASH",
            returnReason = "Customer Changed Mind",
            customerName = "Lola Basyang",
            notes = "Full return of SC/PWD order",
            onSuccess = {
                processedReturn = it
                done = true
            },
            onFailure = {
                errorMsg = it
                done = true
            }
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "processReturn completed") { done }
        assertNotNull("Expected return to succeed (err=$errorMsg)", processedReturn)
        assertEquals(160.0, processedReturn!!.totalRefundAmount, 0.01)
    }

    @Test
    fun catalogCsvCodec_roundTripsBnpcAndVatExemptFlagsAndPreservesLegacyImportFlags() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        val groceries = Category(id = 1, name = "Groceries")
        val rice = Product(
            id = 1,
            name = "Sinandomeng Rice 1kg",
            categoryId = 1,
            price = 55.0,
            cost = 46.0,
            stockCount = 50,
            barcode = "4801234567890",
            isBnpcEligible = true,
            isVatExempt = true
        )

        // 1. Export includes bnpc_eligible and vat_exempt columns
        val csv = CatalogCsvCodec.exportProductsToCsv(listOf(rice), listOf(groceries))
        assertTrue(csv.lines().first().contains("bnpc_eligible"))
        assertTrue(csv.lines().first().contains("vat_exempt"))

        // 2. Import into fresh DB restores both flags
        val preview = CatalogCsvCodec.parseAndPreview(csv, emptyList())
        assertEquals(1, preview.rowsToInsert.size)
        assertEquals(true, preview.rowsToInsert.first().isBnpcEligible)
        assertEquals(true, preview.rowsToInsert.first().isVatExempt)
        vm.repository.applyCatalogCsvImport(preview.validRows)

        val imported = vm.db.productDao.getAllProductsSync().first { it.barcode == "4801234567890" }
        assertTrue(imported.isBnpcEligible)
        assertTrue(imported.isVatExempt)

        // 3. Re-import a legacy 9-column CSV (no bnpc_eligible / vat_exempt columns) updating only price -> must preserve flags!
        val legacyCsv = """
            name,barcode,category,price,cost,stock,base_uom,expiration_date,quick_sell_pinned
            Sinandomeng Rice 1kg,4801234567890,Groceries,58.00,46.00,60,kg,,false
        """.trimIndent()
        val legacyPreview = CatalogCsvCodec.parseAndPreview(legacyCsv, listOf(imported))
        assertEquals(1, legacyPreview.rowsToUpdate.size)
        vm.repository.applyCatalogCsvImport(legacyPreview.validRows)

        val updated = vm.db.productDao.getAllProductsSync().first { it.barcode == "4801234567890" }
        assertEquals(58.0, updated.price, 0.01)
        assertTrue("Legacy CSV re-import must preserve isBnpcEligible", updated.isBnpcEligible)
        assertTrue("Legacy CSV re-import must preserve isVatExempt", updated.isVatExempt)
    }

    @Test
    fun receiptHistoryFilter_matchesSeniorPwdNameOscaIdAndDiscountType() {
        val nowMs = 1_735_020_000_000L
        val tz = TimeZone.getTimeZone("Asia/Manila")
        val scTx = Transaction(
            id = 10,
            timestamp = nowMs,
            subtotal = 200.0,
            taxAmount = 0.0,
            totalAmount = 142.86,
            paymentMethod = "CASH",
            cashPaid = 150.0,
            changeAmount = 7.14,
            cashierUsername = "cashier1",
            discountType = "SENIOR_PWD",
            discountAmount = 35.71,
            vatExemptSales = 142.86,
            seniorPwdName = "Maria Clara Santos",
            seniorPwdId = "OSCA-2026-0412"
        )
        val bnpcTx = Transaction(
            id = 11,
            timestamp = nowMs + 1000,
            subtotal = 500.0,
            taxAmount = 50.89,
            totalAmount = 475.0,
            paymentMethod = "GCASH",
            cashPaid = 0.0,
            changeAmount = 0.0,
            cashierUsername = "cashier1",
            discountType = "SENIOR_PWD_BNPC_5",
            discountAmount = 25.0,
            seniorPwdName = "Jose Rizal",
            seniorPwdId = "PWD-8891"
        )
        val regTx = Transaction(
            id = 12,
            timestamp = nowMs + 2000,
            subtotal = 100.0,
            taxAmount = 10.71,
            totalAmount = 100.0,
            paymentMethod = "CASH",
            cashPaid = 100.0,
            changeAmount = 0.0,
            cashierUsername = "cashier1"
        )
        val all = listOf(scTx, bnpcTx, regTx)

        val byName = ReceiptHistoryFilter.filter(all, "Maria Clara", ReceiptDateRange.ALL, ReceiptStatusFilter.ALL, nowMs, tz)
        assertEquals(listOf(10), byName.map { it.id })

        val byOsca = ReceiptHistoryFilter.filter(all, "OSCA-2026-0412", ReceiptDateRange.ALL, ReceiptStatusFilter.ALL, nowMs, tz)
        assertEquals(listOf(10), byOsca.map { it.id })

        val byBnpc = ReceiptHistoryFilter.filter(all, "bnpc", ReceiptDateRange.ALL, ReceiptStatusFilter.ALL, nowMs, tz)
        assertEquals(listOf(11), byBnpc.map { it.id })

        val byPwdId = ReceiptHistoryFilter.filter(all, "PWD-8891", ReceiptDateRange.ALL, ReceiptStatusFilter.ALL, nowMs, tz)
        assertEquals(listOf(11), byPwdId.map { it.id })
    }
}
