package com.munzo.storepoint

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.munzo.storepoint.data.CartItemDetails
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.data.DatabaseMigrationsV24
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.domain.PosCheckoutCoordinator
import com.munzo.storepoint.domain.ShiftWalletCoordinator
import com.munzo.storepoint.util.BackupJsonExporter
import com.munzo.storepoint.util.BackupJsonImporter
import com.munzo.storepoint.util.DailyDashboardMetricsCalculator
import com.munzo.storepoint.util.EscPosHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

/**
 * Comprehensive P0 financial, accounting, and Philippine statutory compliance regression suite:
 * 1. Room v23 -> v24 migration + Backup JSON round-trip for BNPC/VAT/SC-PWD columns
 * 2. Split-tender change calculation & shift close / X-Reading cash reconciliation
 * 3. GCash & Maya Suki Tab repayment wallet crediting + immutable wallet_ledger entries
 * 4. DailyDashboardMetrics profit accuracy (order discounts, partial refunds, split payment mix)
 * 5. PH DTI-DA-DOE JAO 24-02 (5% BNPC cap + per-SKU eligibility), RA 9994 (20% + VAT-exempt),
 *    BIR no-double-discount anti-stacking, and ESC/POS receipt formatting
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class P0FinancialComplianceTest {

    @Before
    fun setUp() {
        StorePointRobolectricHarness.resetAppState(StorePointRobolectricHarness.app())
    }

    @After
    fun tearDown() {
        StorePointRobolectricHarness.resetAppState(StorePointRobolectricHarness.app())
    }

    @Test
    fun roomMigrationV23ToV24_preservesExistingRowsAndPopulatesStatutoryDefaults() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration_v23_to_v24_test_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(23) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `products` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `price` REAL NOT NULL,
                        `stockCount` INTEGER NOT NULL,
                        `barcode` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `subtotal` REAL NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `taxAmount` REAL NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `cashPaid` REAL NOT NULL,
                        `changeAmount` REAL NOT NULL,
                        `cashierUsername` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO `products` (`name`, `categoryId`, `price`, `stockCount`, `barcode`) " +
                        "VALUES ('NFA Rice 1kg', 1, 52.0, 40, '4800001112223')"
                )
                db.execSQL(
                    "INSERT INTO `transactions` (`timestamp`, `subtotal`, `totalAmount`, `taxAmount`, `paymentMethod`, `cashPaid`, `changeAmount`, `cashierUsername`) " +
                        "VALUES (1735000000000, 104.0, 104.0, 11.14, 'CASH', 200.0, 96.0, 'cashier1')"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        try {
            val sdb = helper.writableDatabase
            DatabaseMigrationsV24.MIGRATION_23_24.migrate(sdb)

            sdb.query("SELECT name, price, isBnpcEligible, isVatExempt FROM products").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("NFA Rice 1kg", c.getString(0))
                assertEquals(52.0, c.getDouble(1), 0.001)
                assertEquals(0, c.getInt(2))
                assertEquals(0, c.getInt(3))
            }

            sdb.query(
                "SELECT totalAmount, discountType, discountAmount, vatExemptSales, seniorPwdName, seniorPwdId FROM transactions"
            ).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(104.0, c.getDouble(0), 0.001)
                assertEquals("NONE", c.getString(1))
                assertEquals(0.0, c.getDouble(2), 0.001)
                assertEquals(0.0, c.getDouble(3), 0.001)
                assertEquals("", c.getString(4))
                assertEquals("", c.getString(5))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun backupExportAndRestore_roundTripsV24ProductAndStatutoryTransactionFields() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        vm.db.categoryDao.insertCategory(Category(name = "Groceries"))
        val catId = vm.db.categoryDao.getAllCategoriesSync().first { it.name == "Groceries" }.id
        vm.db.productDao.insertProduct(
            Product(
                name = "Sardines 155g",
                categoryId = catId,
                price = 28.0,
                cost = 22.0,
                stockCount = 20,
                barcode = "4801112223334",
                isBnpcEligible = true,
                isVatExempt = true
            )
        )
        val savedProd = vm.db.productDao.getAllProductsSync().first { it.name == "Sardines 155g" }

        val cart = listOf(
            CartItemDetails(
                product = savedProd,
                quantity = 2,
                uomName = "pc",
                multiplier = 1,
                selectedPrice = 28.0
            )
        )
        val totals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = cart,
            type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD,
            vatRate = 12.0
        )
        val originalTx = vm.repository.checkout(
            cashierUsername = "admin",
            cartItems = cart,
            paymentMethod = "CASH",
            cashPaid = 100.0,
            subtotal = totals.subtotal,
            taxAmount = totals.vatAmount,
            totalAmount = totals.netTotal,
            discountType = "SENIOR_PWD",
            discountAmount = totals.discountAmount,
            vatExemptSales = totals.vatExemptSales,
            seniorPwdName = "Maria Clara",
            seniorPwdId = "OSCA-2026-0412"
        )

        val json = BackupJsonExporter.export(vm.db, "2026-12-24 10:00:00")
        vm.db.productDao.deleteProduct(savedProd.id)
        val restoreResult = BackupJsonImporter.importAndRestore(vm.db, json)
        assertTrue("Restore failed: ${restoreResult.message}", restoreResult.success)

        val restoredProd = vm.db.productDao.getAllProductsSync().firstOrNull { it.id == savedProd.id }
        assertNotNull(restoredProd)
        assertTrue(restoredProd!!.isBnpcEligible)
        assertTrue(restoredProd.isVatExempt)

        val restoredTx = vm.repository.getTransactionById(originalTx.id)
        assertNotNull(restoredTx)
        assertEquals("SENIOR_PWD", restoredTx!!.discountType)
        assertEquals(totals.discountAmount, restoredTx.discountAmount, 0.01)
        assertEquals(totals.vatExemptSales, restoredTx.vatExemptSales, 0.01)
        assertEquals("Maria Clara", restoredTx.seniorPwdName)
        assertEquals("OSCA-2026-0412", restoredTx.seniorPwdId)
    }

    @Test
    fun splitTenderCheckout_computesChangeAccuratelyAndReconcilesShiftAndXReading() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        vm.db.categoryDao.insertCategory(Category(name = "Beverages"))
        val catId = vm.db.categoryDao.getAllCategoriesSync().first { it.name == "Beverages" }.id
        vm.db.productDao.insertProduct(
            Product(
                name = "Milk Tea Pitcher",
                categoryId = catId,
                price = 185.0,
                cost = 100.0,
                stockCount = 10,
                barcode = "4809998887776"
            )
        )
        val prod = vm.db.productDao.getAllProductsSync().first { it.name == "Milk Tea Pitcher" }

        // Customer pays ₱100 GCash + ₱100 Cash for a ₱185 order -> ₱15 change must be given back in cash!
        val tx = vm.repository.checkout(
            cashierUsername = "admin",
            cartItems = listOf(
                CartItemDetails(
                    product = prod,
                    quantity = 1,
                    uomName = "pc",
                    multiplier = 1,
                    selectedPrice = 185.0
                )
            ),
            paymentMethod = "SPLIT (GCash)",
            cashPaid = 100.0,
            subtotal = 185.0,
            taxAmount = 19.82,
            totalAmount = 185.0,
            nonCashPaid = 100.0
        )
        assertEquals(185.0, tx.totalAmount, 0.01)
        assertEquals(100.0, tx.cashPaid, 0.01)
        assertEquals(15.0, tx.changeAmount, 0.01)

        // Shift close summary must count NET cash retained (100 - 15 = 85), NOT gross 100
        val session = vm.db.cashierSessionDao.getActiveSessionSync()!!
        val cfg = vm.db.storeConfigDao.getStoreConfigSync()
        val shiftSummary = ShiftWalletCoordinator(vm.repository).computeShiftCloseSummary(session, cfg)
        assertEquals(85.0, shiftSummary.cashSales, 0.01)
        assertEquals(1085.0, shiftSummary.expectedCash, 0.01)

        // Mid-shift live X-Reading must also record cashSales=85 and gcashSales=100
        val xReading = vm.repository.computeActiveShiftXReading()
        assertNotNull(xReading)
        assertEquals(85.0, xReading!!.cashSales, 0.01)
        assertEquals(100.0, xReading.gcashSales, 0.01)
        assertEquals(185.0, xReading.grossSales, 0.01)
    }

    @Test
    fun sukiTabDigitalRepayment_creditsGCashAndMayaBalancesAndWritesWalletLedger() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        val baseCfg = vm.db.storeConfigDao.getStoreConfigSync()!!
        vm.repository.saveStoreConfig(
            baseCfg.copy(gcashBalance = 1000.0, mayaBalance = 500.0, hasGCash = true, hasMaya = true)
        )
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        val customerId = vm.repository.saveCustomerAccount(
            CustomerAccount(
                name = "Mang Kanor",
                phone = "09171234567",
                creditLimit = 2000.0,
                currentBalance = 400.0,
                notes = "Regular suki"
            )
        ).toInt()

        val gcashEntry = vm.repository.recordCustomerPayment(
            customerId = customerId,
            amount = 250.0,
            paymentMethod = "GCASH",
            actorUsername = "admin",
            notes = "GCash transfer #101"
        )
        val mayaEntry = vm.repository.recordCustomerPayment(
            customerId = customerId,
            amount = 150.0,
            paymentMethod = "MAYA",
            actorUsername = "admin",
            notes = "Maya QR #202"
        )

        // Customer tab should be fully settled
        val updatedCustomer = vm.repository.getCustomerByIdSync(customerId)!!
        assertEquals(0.0, updatedCustomer.currentBalance, 0.01)

        // StoreConfig wallet balances must reflect +250 GCash and +150 Maya
        val updatedCfg = vm.db.storeConfigDao.getStoreConfigSync()!!
        assertEquals(1250.0, updatedCfg.gcashBalance, 0.01)
        assertEquals(650.0, updatedCfg.mayaBalance, 0.01)

        // Wallet ledger must contain immutable INFLOW rows for both repayments
        val session = vm.db.cashierSessionDao.getActiveSessionSync()!!
        val entries = vm.repository.getWalletEntriesSinceSync(session.startTime)
        val gcashLedger = entries.firstOrNull {
            it.walletType == StorePointRepository.WalletType.GCASH && it.reference == "SUKI-PAY-${gcashEntry.id}"
        }
        val mayaLedger = entries.firstOrNull {
            it.walletType == StorePointRepository.WalletType.MAYA && it.reference == "SUKI-PAY-${mayaEntry.id}"
        }
        assertNotNull("Expected GCash Suki repayment ledger entry", gcashLedger)
        assertNotNull("Expected Maya Suki repayment ledger entry", mayaLedger)
        assertEquals(StorePointRepository.WalletEntryType.INFLOW, gcashLedger!!.type)
        assertEquals(250.0, gcashLedger.delta, 0.01)
        assertEquals(1250.0, gcashLedger.balanceAfter, 0.01)
        assertEquals(150.0, mayaLedger!!.delta, 0.01)
        assertEquals(650.0, mayaLedger.balanceAfter, 0.01)

        val summary = ShiftWalletCoordinator(vm.repository).computeShiftCloseSummary(session, updatedCfg)
        assertEquals(250.0, summary.gcashInflow, 0.01)
        assertEquals(150.0, summary.mayaInflow, 0.01)
    }

    @Test
    fun dailyDashboardMetrics_deductsPartialRefundsOrderDiscountsAndSplitsPaymentMix() {
        val tz = TimeZone.getTimeZone("Asia/Manila")
        val nowMs = 1_735_020_000_000L
        val cat = Category(id = 1, name = "General")
        val prodA = Product(id = 10, name = "Meal Box", categoryId = 1, price = 200.0, cost = 100.0, stockCount = 20, barcode = "A")
        val prodB = Product(id = 11, name = "Coffee Pack", categoryId = 1, price = 100.0, cost = 60.0, stockCount = 20, barcode = "B")
        val prodC = Product(id = 12, name = "Juice", categoryId = 1, price = 185.0, cost = 100.0, stockCount = 20, barcode = "C")

        // Tx 1: Senior/PWD 20% + VAT exempt on ₱200 meal -> totalAmount = 142.86, cost = 100 -> profit = 42.86
        val tx1 = Transaction(
            id = 1,
            timestamp = nowMs,
            subtotal = 200.0,
            totalAmount = 142.86,
            taxAmount = 0.0,
            paymentMethod = "CASH",
            cashPaid = 150.0,
            changeAmount = 7.14,
            cashierUsername = "admin",
            status = "COMPLETED",
            discountType = "SENIOR_PWD",
            discountAmount = 35.71,
            vatExemptSales = 142.86
        )
        // Tx 2: ₱300 sale (3x Coffee Pack, cost = 180) with ₱100 partial refund -> net sales = 200, retained ratio = 2/3 -> net profit = 200 - 120 = 80
        val tx2 = Transaction(
            id = 2,
            timestamp = nowMs,
            subtotal = 300.0,
            totalAmount = 300.0,
            taxAmount = 32.14,
            paymentMethod = "MAYA",
            cashPaid = 0.0,
            changeAmount = 0.0,
            cashierUsername = "admin",
            status = "PARTIALLY_REFUNDED"
        )
        // Tx 3: Fully REFUNDED ₱150 sale -> excluded from sales & profit, return record must NOT double-subtract
        val tx3 = Transaction(
            id = 3,
            timestamp = nowMs,
            subtotal = 150.0,
            totalAmount = 150.0,
            taxAmount = 16.07,
            paymentMethod = "CASH",
            cashPaid = 150.0,
            changeAmount = 0.0,
            cashierUsername = "admin",
            status = "REFUNDED"
        )
        // Tx 4: ₱185 SPLIT (GCash) paid ₱100 GCash + ₱100 Cash (₱15 change -> ₱85 Cash + ₱100 GCash), cost = 100 -> profit = 85
        val tx4 = Transaction(
            id = 4,
            timestamp = nowMs,
            subtotal = 185.0,
            totalAmount = 185.0,
            taxAmount = 19.82,
            paymentMethod = "SPLIT (GCash)",
            cashPaid = 100.0,
            changeAmount = 15.0,
            cashierUsername = "admin",
            status = "COMPLETED"
        )

        val items = listOf(
            TransactionItem(id = 1, transactionId = 1, productId = 10, productName = "Meal Box", quantity = 1, price = 200.0, cost = 100.0),
            TransactionItem(id = 2, transactionId = 2, productId = 11, productName = "Coffee Pack", quantity = 3, price = 100.0, cost = 60.0),
            TransactionItem(id = 3, transactionId = 3, productId = 11, productName = "Coffee Pack", quantity = 1, price = 150.0, cost = 90.0),
            TransactionItem(id = 4, transactionId = 4, productId = 12, productName = "Juice", quantity = 1, price = 185.0, cost = 100.0)
        )
        val returns = listOf(
            ReturnTransaction(id = 1, originalTransactionId = 2, timestamp = nowMs + 1000, totalRefundAmount = 100.0, refundMethod = "MAYA", returnReason = "1 pack damaged", cashierUsername = "admin"),
            ReturnTransaction(id = 2, originalTransactionId = 3, timestamp = nowMs + 2000, totalRefundAmount = 150.0, refundMethod = "CASH", returnReason = "Full refund", cashierUsername = "admin")
        )

        val snapshot = DailyDashboardMetricsCalculator.compute(
            transactions = listOf(tx1, tx2, tx3, tx4),
            transactionItems = items,
            products = listOf(prodA, prodB, prodC),
            categories = listOf(cat),
            nowMs = nowMs,
            timeZone = tz,
            returns = returns
        )

        // Expected today net sales: 142.86 + (300 - 100) + 185 = 527.86
        assertEquals(527.86, snapshot.sales.todayGrossSales, 0.01)
        // Expected today net profit: 42.86 + 80.0 + 85.0 = 207.86
        assertEquals(207.86, snapshot.sales.todayNetProfit, 0.02)

        // Payment mix must split Tx 4 into Cash (85) and GCash (100), and deduct partial refund from Maya (200)
        val byChannel = snapshot.sales.paymentBreakdown.associateBy { it.channel }
        assertEquals(227.86, byChannel["Cash"]!!.amount, 0.01)
        assertEquals(200.0, byChannel["Maya"]!!.amount, 0.01)
        assertEquals(100.0, byChannel["GCash"]!!.amount, 0.01)
        assertFalse("Split tender should not appear as unsplit 'Split' bucket", byChannel.containsKey("Split"))
    }

    @Test
    fun phSeniorPwdCompliance_bnpc5PercentCapAntiStackingAndEscPosReceiptFormatting() {
        val bnpcRice = Product(
            id = 1, name = "Well-Milled Rice", categoryId = 1, price = 100.0, cost = 85.0,
            stockCount = 50, barcode = "R1", isBnpcEligible = true, isVatExempt = false
        )
        val nonBnpcChips = Product(
            id = 2, name = "Imported Chips", categoryId = 1, price = 100.0, cost = 70.0,
            stockCount = 50, barcode = "C1", isBnpcEligible = false, isVatExempt = false
        )

        // 1. Per-SKU BNPC eligibility: only ₱100 rice gets 5% off (₱5.00); chips stay full price; 12% VAT stays active
        val mixedTotals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = listOf(
                CartItemDetails(bnpcRice, 1, "pc", 1, 100.0),
                CartItemDetails(nonBnpcChips, 1, "pc", 1, 100.0)
            ),
            type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5,
            vatRate = 12.0
        )
        assertEquals(100.0, mixedTotals.bnpcEligibleSubtotal, 0.01)
        assertEquals(5.0, mixedTotals.discountAmount, 0.01)
        assertEquals(195.0, mixedTotals.netTotal, 0.01)
        assertTrue("5% BNPC remains VAT-inclusive", mixedTotals.vatAmount > 0.0)
        assertFalse(mixedTotals.bnpcCapApplied)

        // 2. DTI-DA-DOE JAO 24-02 weekly cap: ₱3,000 eligible BNPC purchase caps discount at ₱125.00
        val cappedTotals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = listOf(
                CartItemDetails(bnpcRice, 30, "pc", 1, 100.0)
            ),
            type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5,
            vatRate = 12.0
        )
        assertTrue(cappedTotals.bnpcCapApplied)
        assertEquals(125.0, cappedTotals.discountAmount, 0.01)
        assertEquals(2875.0, cappedTotals.netTotal, 0.01)

        // 3. BIR anti-stacking ("whichever is higher"): 30% line promo (₱70 net) beats 20% + VAT-exempt SC/PWD (₱71.43 net)
        val promoWinsTotals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = listOf(
                CartItemDetails(nonBnpcChips, 1, "pc", 1, 100.0, discountPerUnit = 30.0)
            ),
            type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD,
            vatRate = 12.0
        )
        assertTrue(promoWinsTotals.promoAntiStackingApplied)
        assertEquals(70.0, promoWinsTotals.netTotal, 0.01)
        assertEquals(0.0, promoWinsTotals.discountAmount, 0.01)

        // 4. BIR anti-stacking: 5% BNPC (₱95 net) beats 3% line promo (₱97 net) on ORIGINAL price (not stacked!)
        val bnpcWinsTotals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = listOf(
                CartItemDetails(bnpcRice, 1, "pc", 1, 100.0, discountPerUnit = 3.0)
            ),
            type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD_BNPC_5,
            vatRate = 12.0
        )
        assertTrue(bnpcWinsTotals.promoAntiStackingApplied)
        assertEquals(95.0, bnpcWinsTotals.netTotal, 0.01)
        assertEquals(5.0, bnpcWinsTotals.discountAmount, 0.01)

        // 5. ESC/POS thermal receipt prints SC/PWD Name, OSCA/PWD ID, VAT-Exempt Sales, Discount, and Signature line
        val receiptBytes = EscPosHelper.buildReceiptEscPos(
            storeConfig = StoreConfig(storeName = "StorePoint Mart", currencySymbol = "₱", taxPercentage = 12.0),
            transaction = Transaction(
                id = 88,
                timestamp = 1_735_020_000_000L,
                subtotal = 100.0,
                totalAmount = 71.43,
                taxAmount = 0.0,
                paymentMethod = "CASH",
                cashPaid = 100.0,
                changeAmount = 28.57,
                cashierUsername = "cashier1",
                discountType = "SENIOR_PWD",
                discountAmount = 17.86,
                vatExemptSales = 71.43,
                seniorPwdName = "Juan Dela Cruz",
                seniorPwdId = "OSCA-12345"
            ),
            items = listOf(
                TransactionItem(id = 1, transactionId = 88, productId = 1, productName = "Meal", quantity = 1, price = 100.0)
            ),
            is80mm = false
        )
        val receiptText = String(receiptBytes, Charsets.US_ASCII)
        assertTrue(receiptText.contains("SC/PWD Name: Juan Dela Cruz"))
        assertTrue(receiptText.contains("OSCA/PWD ID: OSCA-12345"))
        assertTrue(receiptText.contains("VAT-Exempt Sales:"))
        assertTrue(receiptText.contains("Less SC/PWD 20%:"))
        assertTrue(receiptText.contains("SC/PWD Signature:"))
    }
}
