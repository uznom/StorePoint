package com.munzo.storepoint

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.munzo.storepoint.data.AppDatabase
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.data.CustomerCreditEntry
import com.munzo.storepoint.data.DatabaseMigrationsV22
import com.munzo.storepoint.data.ParkedTransaction
import com.munzo.storepoint.data.ParkedTransactionItem
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ProductVariant
import com.munzo.storepoint.data.ReturnItem
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.data.UomOption
import com.munzo.storepoint.ui.StorePointUiEvent
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.UiMessageSeverity
import com.munzo.storepoint.util.ActionTapGuard
import com.munzo.storepoint.util.BackupJsonExporter
import com.munzo.storepoint.util.BackupJsonImporter
import com.munzo.storepoint.util.BarcodeScanCooldownGuard
import com.munzo.storepoint.util.EscPosHelper
import com.munzo.storepoint.util.SessionStateCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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

/**
 * End-to-end local JVM Robolectric verification suite covering StorePoint's deep architectural
 * optimizations and completed features:
 *  - Room v21 -> v22 non-destructive schema migration & 8 composite/lookup SQLite indexes
 *  - FK-safe parent @Upsert integrity (Product -> ProductVariant, CustomerAccount -> CreditLedger)
 *  - Backup JSON variantId round-trip parity
 *  - Non-wiping cart draft recovery on cold launch (variants + discounts + reactive flow)
 *  - Product variant O(1) barcode checkout, variant stock deduction, COGS, and return restocking
 *  - Maya & GCash shift open/close wallet reconciliation and digital return refund tenders
 *  - Cold-start unified receipt reprint (`SYSTEM_SPOOLER` fallback event) & WAL checkpoint
 *  - Barcode scan cooldown guard, action tap guard, and reactive ViewModel UI events
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeepOptimizationAndFeatureCompletionTest {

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

    @Test
    fun roomMigration21To22PreservesRowsAddsVariantIdAndAllEightIndexes() {
        val migrationDbName = "test_v21_to_v22_migration.db"
        context.deleteDatabase(migrationDbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(21) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE `cashier_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `cashierUsername` TEXT NOT NULL, `startTime` INTEGER NOT NULL, `endTime` INTEGER, `startingCash` REAL NOT NULL, `endingCash` REAL, `status` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `wallet_ledger` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `walletType` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `actorUsername` TEXT NOT NULL, `type` TEXT NOT NULL, `delta` REAL NOT NULL, `balanceAfter` REAL NOT NULL, `reference` TEXT NOT NULL, `notes` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `drawer_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sessionId` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, `cashierUsername` TEXT NOT NULL, `amount` REAL NOT NULL, `type` TEXT NOT NULL, `reason` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `inventory_movements` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `movementType` TEXT NOT NULL, `quantityDelta` REAL NOT NULL, `previousStock` REAL NOT NULL, `newStock` REAL NOT NULL, `reference` TEXT NOT NULL, `notes` TEXT NOT NULL, `actorUsername` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `return_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `originalTransactionId` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, `cashierUsername` TEXT NOT NULL, `totalRefundAmount` REAL NOT NULL, `refundMethod` TEXT NOT NULL, `returnReason` TEXT NOT NULL, `customerName` TEXT NOT NULL, `notes` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE `customer_credit_ledger` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `customerId` INTEGER NOT NULL, `transactionId` INTEGER, `type` TEXT NOT NULL, `amount` REAL NOT NULL, `balanceAfter` REAL NOT NULL, `paymentMethod` TEXT NOT NULL, `notes` TEXT NOT NULL, `actorUsername` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `product_variants` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `productId` INTEGER NOT NULL, `variantName` TEXT NOT NULL, `uomName` TEXT NOT NULL, `multiplier` INTEGER NOT NULL, `price` REAL NOT NULL, `cost` REAL NOT NULL, `barcode` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `stockCount` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE `transaction_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `transactionId` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `price` REAL NOT NULL, `quantity` INTEGER NOT NULL, `cost` REAL NOT NULL, `uomName` TEXT NOT NULL, `discountAmount` REAL NOT NULL)")
                db.execSQL("CREATE TABLE `parked_transaction_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `parkedTransactionId` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `price` REAL NOT NULL, `quantity` INTEGER NOT NULL, `uomName` TEXT NOT NULL, `uomMultiplier` INTEGER NOT NULL, `discountAmount` REAL NOT NULL)")
                db.execSQL("CREATE TABLE `return_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `returnTransactionId` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `quantity` INTEGER NOT NULL, `unitPrice` REAL NOT NULL, `refundAmount` REAL NOT NULL, `uomName` TEXT NOT NULL, `restockToInventory` INTEGER NOT NULL)")

                // Seed pre-existing rows that must survive v21 -> v22 migration intact
                db.execSQL("INSERT INTO `transaction_items` (`transactionId`, `productId`, `productName`, `price`, `quantity`, `cost`, `uomName`, `discountAmount`) VALUES (1, 10, 'Legacy Coffee', 25.0, 2, 15.0, 'pc', 0.0)")
                db.execSQL("INSERT INTO `parked_transaction_items` (`parkedTransactionId`, `productId`, `productName`, `price`, `quantity`, `uomName`, `uomMultiplier`, `discountAmount`) VALUES (1, 10, 'Legacy Coffee', 25.0, 1, 'pc', 1, 0.0)")
                db.execSQL("INSERT INTO `return_items` (`returnTransactionId`, `productId`, `productName`, `quantity`, `unitPrice`, `refundAmount`, `uomName`, `restockToInventory`) VALUES (1, 10, 'Legacy Coffee', 1, 25.0, 25.0, 'pc', 1)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(migrationDbName)
                .callback(callback)
                .build()
        )
        try {
            val sdb = helper.writableDatabase
            DatabaseMigrationsV22.MIGRATION_21_22.migrate(sdb)

            // Verify existing rows survived intact with NULL variantId
            sdb.query("SELECT productName, variantId FROM transaction_items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Legacy Coffee", c.getString(0))
                assertTrue(c.isNull(1))
            }
            sdb.query("SELECT productName, variantId FROM parked_transaction_items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Legacy Coffee", c.getString(0))
                assertTrue(c.isNull(1))
            }
            sdb.query("SELECT productName, variantId FROM return_items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Legacy Coffee", c.getString(0))
                assertTrue(c.isNull(1))
            }

            // Verify all 8 composite/lookup indexes exist in sqlite_master
            val existingIndexes = mutableSetOf<String>()
            sdb.query("SELECT name FROM sqlite_master WHERE type = 'index'").use { c ->
                while (c.moveToNext()) {
                    existingIndexes.add(c.getString(0))
                }
            }
            val expectedIndexes = listOf(
                "index_cashier_sessions_status_startTime",
                "index_wallet_ledger_walletType_timestamp",
                "index_drawer_transactions_sessionId_timestamp",
                "index_inventory_movements_productId_timestamp",
                "index_return_transactions_originalTransactionId_timestamp",
                "index_customer_credit_ledger_transactionId_type",
                "index_product_variants_productId_barcode",
                "index_transaction_items_variantId"
            )
            expectedIndexes.forEach { idx ->
                assertTrue("Expected index $idx to exist after MIGRATION_21_22", existingIndexes.contains(idx))
            }
        } finally {
            helper.close()
            context.deleteDatabase(migrationDbName)
        }
    }

    @Test
    fun fkSafeParentUpsertPreservesProductVariantsAndCustomerCreditLedger() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        vm.db.categoryDao.insertCategory(Category(name = "Drinks"))
        val catId = vm.db.categoryDao.getAllCategoriesSync().first { it.name == "Drinks" }.id
        val productId = vm.db.productDao.insertProductReturningId(
            Product(
                name = "Iced Tea",
                categoryId = catId,
                price = 25.0,
                cost = 15.0,
                stockCount = 20,
                barcode = "TEA-BASE"
            )
        ).toInt()
        val variantId = vm.db.productVariantDao.insertVariant(
            ProductVariant(
                productId = productId,
                variantName = "Large 1L",
                uomName = "Bottle",
                multiplier = 1,
                price = 55.0,
                cost = 35.0,
                barcode = "TEA-1L",
                stockCount = 8
            )
        ).toInt()

        // Update parent product via repository @Upsert path (previously REPLACE would cascade-delete child variants)
        val existingProduct = vm.db.productDao.getProductById(productId).first()!!
        vm.repository.saveProduct(existingProduct.copy(price = 28.0, name = "Iced Tea Updated"))

        val survivingVariants = vm.db.productVariantDao.getVariantsForProductSync(productId)
        assertEquals(1, survivingVariants.size)
        assertEquals(variantId, survivingVariants.first().id)
        assertEquals("Large 1L", survivingVariants.first().variantName)

        // Verify CustomerAccount @Upsert preserves child CustomerCreditEntry rows
        val customerId = vm.db.customerCreditDao.insertCustomer(
            CustomerAccount(name = "Aling Nena", phone = "09170001111", creditLimit = 1000.0)
        ).toInt()
        vm.db.customerCreditDao.insertCreditEntry(
            CustomerCreditEntry(
                customerId = customerId,
                type = "CHARGE",
                amount = 150.0,
                balanceAfter = 150.0,
                paymentMethod = "SUKI_CREDIT",
                notes = "Initial utang",
                actorUsername = "owner",
                timestamp = System.currentTimeMillis()
            )
        )
        val savedCustomer = vm.db.customerCreditDao.getCustomerByIdSync(customerId)!!
        vm.db.customerCreditDao.insertCustomer(savedCustomer.copy(creditLimit = 2500.0, notes = "VIP Suki"))

        val survivingLedger = vm.db.customerCreditDao.getLedgerForCustomerSync(customerId)
        assertEquals(1, survivingLedger.size)
        assertEquals(150.0, survivingLedger.first().amount, 0.001)
    }

    @Test
    fun backupJsonRoundTripPreservesVariantIdsAcrossTransactionsReturnsAndParkedItems() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        vm.db.categoryDao.insertCategory(Category(name = "Snacks"))
        val catId = vm.db.categoryDao.getAllCategoriesSync().first { it.name == "Snacks" }.id
        val prodId = vm.db.productDao.insertProductReturningId(
            Product(name = "Chips", categoryId = catId, price = 20.0, cost = 12.0, stockCount = 15, barcode = "CHIP-01")
        ).toInt()
        val variantId = vm.db.productVariantDao.insertVariant(
            ProductVariant(
                productId = prodId,
                variantName = "Spicy Jumbo",
                uomName = "Pack",
                multiplier = 1,
                price = 45.0,
                cost = 30.0,
                barcode = "CHIP-JUMBO",
                stockCount = 10
            )
        ).toInt()

        val txId = vm.db.transactionDao.insertTransaction(
            Transaction(
                timestamp = System.currentTimeMillis(),
                cashierUsername = "owner",
                subtotal = 45.0,
                taxAmount = 4.82,
                totalAmount = 45.0,
                paymentMethod = "CASH",
                cashPaid = 50.0,
                changeAmount = 5.0
            )
        ).toInt()
        vm.db.transactionDao.insertTransactionItem(
            TransactionItem(
                transactionId = txId,
                productId = prodId,
                productName = "Chips (Spicy Jumbo)",
                price = 45.0,
                quantity = 1,
                cost = 30.0,
                uomName = "Pack",
                variantId = variantId
            )
        )

        val retId = vm.db.returnDao.insertReturnTransaction(
            ReturnTransaction(
                originalTransactionId = txId,
                timestamp = System.currentTimeMillis(),
                cashierUsername = "owner",
                totalRefundAmount = 45.0,
                refundMethod = "CASH",
                returnReason = "Damaged"
            )
        ).toInt()
        vm.db.returnDao.insertReturnItem(
            ReturnItem(
                returnTransactionId = retId,
                productId = prodId,
                productName = "Chips (Spicy Jumbo)",
                quantity = 1,
                unitPrice = 45.0,
                refundAmount = 45.0,
                uomName = "Pack",
                restockToInventory = true,
                variantId = variantId
            )
        )

        val parkedId = vm.db.parkedTransactionDao.insertParkedTransaction(
            ParkedTransaction(
                timestamp = System.currentTimeMillis(),
                note = "Hold #1"
            )
        ).toInt()
        vm.db.parkedTransactionDao.insertParkedItem(
            ParkedTransactionItem(
                parkedTransactionId = parkedId,
                productId = prodId,
                productName = "Chips",
                price = 45.0,
                quantity = 1,
                uomName = "Pack",
                uomMultiplier = 1,
                discountAmount = 0.0,
                variantId = variantId
            )
        )

        val exportedJson = BackupJsonExporter.export(vm.db, "2026-12-05 10:00:00")

        // Wipe and restore via BackupJsonImporter
        val summary = BackupJsonImporter.importAndRestore(vm.db, exportedJson)
        assertTrue("Expected restore success: ${summary.message}", summary.success)

        val restoredTxItems = vm.db.transactionDao.getTransactionItemsSync(txId)
        assertEquals(1, restoredTxItems.size)
        assertEquals(variantId, restoredTxItems.first().variantId)

        val restoredReturnItems = vm.db.returnDao.getReturnItemsSync(retId)
        assertEquals(1, restoredReturnItems.size)
        assertEquals(variantId, restoredReturnItems.first().variantId)

        val restoredParkedItems = vm.db.parkedTransactionDao.getParkedItems(parkedId)
        assertEquals(1, restoredParkedItems.size)
        assertEquals(variantId, restoredParkedItems.first().variantId)
    }

    @Test
    fun cartDraftRecoveryIsNotWipedOnInitAndRestoresVariantsAndDiscounts() {
        val vm1 = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm1)

        val (product, variant) = runBlocking {
            vm1.db.categoryDao.insertCategory(Category(name = "Beverages"))
            val catId = vm1.db.categoryDao.getAllCategoriesSync().first { it.name == "Beverages" }.id
            val prodId = vm1.db.productDao.insertProductReturningId(
                Product(name = "Soda", categoryId = catId, price = 20.0, cost = 12.0, stockCount = 25, barcode = "SODA-1")
            ).toInt()
            val vId = vm1.db.productVariantDao.insertVariant(
                ProductVariant(
                    productId = prodId,
                    variantName = "1.5L Family",
                    uomName = "Bottle",
                    multiplier = 1,
                    price = 65.0,
                    cost = 48.0,
                    barcode = "SODA-15L",
                    stockCount = 6
                )
            ).toInt()
            vm1.db.productDao.getProductById(prodId).first()!! to vm1.db.productVariantDao.getVariantByIdSync(vId)!!
        }

        // Persist a draft directly in SessionStateCache before creating a fresh ViewModel (simulates cold relaunch)
        val cache = SessionStateCache(context)
        cache.saveCartDraft(
            lines = mapOf(product.id to Pair(product, 2)),
            uoms = mapOf(
                product.id to UomOption(
                    name = "${variant.variantName} (${variant.uomName})",
                    multiplier = variant.multiplier,
                    price = variant.price,
                    variantId = variant.id,
                    variantCost = variant.cost,
                    variantStock = variant.stockCount
                )
            ),
            discounts = mapOf(product.id to 5.0)
        )

        // Instantiate fresh ViewModel — cart autosave must NOT wipe the persisted draft before restoreCartDraft()
        val vm2 = StorePointRobolectricHarness.createFreshViewModel()
        Thread.sleep(150L)
        assertTrue(
            "Persisted cart draft should NOT be wiped during ViewModel initialization",
            !cache.loadCartDraft().isNullOrEmpty()
        )

        // Now restore the draft against the live Room catalog
        vm2.restoreCartDraft()
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "cart draft restored") {
            vm2.restoredCartLineCountFlow.value == 1 && vm2._cartMap.value.containsKey(product.id)
        }

        val restoredLine = vm2._cartMap.value[product.id]!!
        assertEquals(2, restoredLine.second)
        val restoredUom = vm2.selectedCartUoms.value[product.id]
        assertNotNull(restoredUom)
        assertEquals(variant.id, restoredUom!!.variantId)
        assertEquals(65.0, restoredUom.price, 0.001)
        assertEquals(5.0, vm2.cartItemDiscounts.value[product.id] ?: 0.0, 0.001)
    }

    @Test
    fun variantBarcodeCheckoutDeductsVariantStockAndReturnRestocksVariantStock() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1000.0)

        val (product, variant) = runBlocking {
            vm.db.categoryDao.insertCategory(Category(name = "Noodles"))
            val catId = vm.db.categoryDao.getAllCategoriesSync().first { it.name == "Noodles" }.id
            val prodId = vm.db.productDao.insertProductReturningId(
                Product(name = "Instant Noodles", categoryId = catId, price = 15.0, cost = 10.0, stockCount = 50, barcode = "NOOD-BASE")
            ).toInt()
            val vId = vm.db.productVariantDao.insertVariant(
                ProductVariant(
                    productId = prodId,
                    variantName = "Cup Spicy",
                    uomName = "Cup",
                    multiplier = 1,
                    price = 32.0,
                    cost = 21.0,
                    barcode = "VAR-001",
                    stockCount = 2
                )
            ).toInt()
            vm.db.productDao.getProductById(prodId).first()!! to vm.db.productVariantDao.getVariantByIdSync(vId)!!
        }

        // Scan variant barcode twice (manual/direct path without cooldown) -> 2 units in cart
        vm.handleBarcodeScan("VAR-001", quantity = 1, applyCooldown = false)
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "first variant scan in cart") {
            vm._cartMap.value[product.id]?.second == 1
        }
        vm.handleBarcodeScan("VAR-001", quantity = 1, applyCooldown = false)
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "second variant scan in cart") {
            vm._cartMap.value[product.id]?.second == 2
        }
        assertEquals(variant.id, vm.selectedCartUoms.value[product.id]?.variantId)

        // Checkout the 2 variant units via executeCheckout
        var completedTx: Transaction? = null
        vm.executeCheckout(
            paymentMethod = "CASH",
            cashPaid = 100.0,
            subtotal = 57.14,
            taxAmount = 6.86,
            totalAmount = 64.0,
            onError = { err -> throw AssertionError("Checkout failed unexpectedly: $err") },
            onSuccess = { tx -> completedTx = tx }
        )

        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "variant checkout completed") {
            completedTx != null
        }

        // Variant stock must drop 2 -> 0 while base product stock remains 50
        val savedItems = runBlocking {
            val updatedVariant = vm.db.productVariantDao.getVariantByIdSync(variant.id)!!
            val updatedProduct = vm.db.productDao.getProductById(product.id).first()!!
            val txItems = vm.db.transactionDao.getTransactionItemsSync(completedTx!!.id)
            assertEquals(0, updatedVariant.stockCount)
            assertEquals(50, updatedProduct.stockCount)
            assertEquals(1, txItems.size)
            assertEquals(variant.id, txItems.first().variantId)
            assertEquals(21.0, txItems.first().cost, 0.001)
            txItems
        }

        // Now return 1 unit with restockToInventory = true and verify variant stock goes 0 -> 1
        var returnDone = false
        vm.processReturn(
            originalTransactionId = completedTx!!.id,
            returnedItems = listOf(
                StorePointViewModel.ReturnItemDraft(
                    originalItem = savedItems.first(),
                    returnQuantity = 1,
                    unitRefundPrice = 32.0,
                    restockToInventory = true
                )
            ),
            refundMethod = "CASH",
            returnReason = "Customer changed mind",
            customerName = "Walk-in",
            notes = "Restock variant test",
            onSuccess = { returnDone = true },
            onFailure = { msg -> throw AssertionError("Return failed unexpectedly: $msg") }
        )

        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "variant return completed") {
            returnDone
        }

        runBlocking {
            val restockedVariant = vm.db.productVariantDao.getVariantByIdSync(variant.id)!!
            val baseProduct = vm.db.productDao.getProductById(product.id).first()!!
            assertEquals(1, restockedVariant.stockCount)
            assertEquals(50, baseProduct.stockCount)
        }
    }

    @Test
    fun mayaAndGCashShiftCloseAndDigitalRefundsEnforceWalletIntegrity() = runBlocking {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(
            vm,
            gcashInitialBalance = 1000.0,
            mayaInitialBalance = 500.0
        )

        // Start shift with explicit Maya & GCash float reconciliation
        vm.startCashierShift(
            startingCash = 1200.0,
            startingSmartLoad = 500.0,
            startingGlobeLoad = 500.0,
            startingGCash = 1000.0,
            startingMaya = 500.0
        )
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "shift opened") {
            runBlocking { vm.db.cashierSessionDao.getActiveSessionSync() != null }
        }

        val activeSession = vm.db.cashierSessionDao.getActiveSessionSync()!!
        val summaryBefore = vm.computeShiftCloseSummary(activeSession)
        assertEquals(1000.0, summaryBefore.expectedGCash, 0.01)
        assertEquals(500.0, summaryBefore.expectedMaya, 0.01)

        // Create a Maya sale so we can test a MAYA refund + overdraft guard
        vm.db.categoryDao.insertCategory(Category(name = "General"))
        val catId = vm.db.categoryDao.getAllCategoriesSync().first { it.name == "General" }.id
        val prodId = vm.db.productDao.insertProductReturningId(
            Product(name = "Rice 5kg", categoryId = catId, price = 300.0, cost = 250.0, stockCount = 10, barcode = "RICE-5KG")
        ).toInt()
        val txId = vm.db.transactionDao.insertTransaction(
            Transaction(
                timestamp = System.currentTimeMillis(),
                cashierUsername = "owner",
                subtotal = 600.0,
                taxAmount = 0.0,
                totalAmount = 600.0,
                paymentMethod = "MAYA",
                cashPaid = 600.0,
                changeAmount = 0.0
            )
        ).toInt()
        val txItem = TransactionItem(
            transactionId = txId,
            productId = prodId,
            productName = "Rice 5kg",
            price = 300.0,
            quantity = 2,
            cost = 250.0,
            uomName = "Sack"
        )
        vm.db.transactionDao.insertTransactionItem(txItem)

        // Process a valid ₱300 MAYA refund -> Maya wallet drops 500 -> 200
        var mayaRefundOk = false
        vm.processReturn(
            originalTransactionId = txId,
            returnedItems = listOf(
                StorePointViewModel.ReturnItemDraft(
                    originalItem = txItem,
                    returnQuantity = 1,
                    unitRefundPrice = 300.0,
                    restockToInventory = true
                )
            ),
            refundMethod = "MAYA",
            returnReason = "Wrong pack",
            customerName = "Walk-in",
            notes = "",
            onSuccess = { mayaRefundOk = true },
            onFailure = { msg -> throw AssertionError("Maya refund failed: $msg") }
        )
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "Maya refund succeeded") {
            mayaRefundOk
        }
        assertEquals(200.0, vm.getSystemDerivedWalletBalance("Maya"), 0.01)

        // Attempt a second ₱300 MAYA refund when only ₱200 remains -> must fail atomically (overdraft guard)
        var overdraftError: String? = null
        vm.processReturn(
            originalTransactionId = txId,
            returnedItems = listOf(
                StorePointViewModel.ReturnItemDraft(
                    originalItem = txItem,
                    returnQuantity = 1,
                    unitRefundPrice = 300.0,
                    restockToInventory = false
                )
            ),
            refundMethod = "MAYA",
            returnReason = "Overdraft check",
            customerName = "Walk-in",
            notes = "",
            onSuccess = { throw AssertionError("Expected Maya refund overdraft to be rejected") },
            onFailure = { overdraftError = it }
        )
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "Maya overdraft rejected") {
            overdraftError != null
        }
        assertTrue(overdraftError!!.contains("Insufficient Maya", ignoreCase = true))
        assertEquals(200.0, vm.getSystemDerivedWalletBalance("Maya"), 0.01)

        // Close shift with endingMaya = 250.0 -> Maya balance reconciles to 250.0
        vm.closeCashierShift(
            endingCash = 1200.0,
            endingGCash = 1000.0,
            endingSmartLoad = 500.0,
            endingGlobeLoad = 500.0,
            endingMaya = 250.0
        )
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "shift closed with Maya reconciliation") {
            runBlocking {
                vm.db.cashierSessionDao.getActiveSessionSync() == null &&
                    vm.getSystemDerivedWalletBalance("Maya") == 250.0
            }
        }
    }

    @Test
    fun coldStartSystemSpoolerReprintEmitsFallbackEventAndWalCheckpointSucceeds() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        // Insert a transaction directly into Room (simulating cold start with empty in-memory lastPrintedReceipt)
        val txId = runBlocking {
            val id = vm.db.transactionDao.insertTransaction(
                Transaction(
                    timestamp = System.currentTimeMillis(),
                    cashierUsername = "owner",
                    subtotal = 100.0,
                    taxAmount = 10.71,
                    totalAmount = 100.0,
                    paymentMethod = "CASH",
                    cashPaid = 100.0,
                    changeAmount = 0.0
                )
            ).toInt()
            vm.db.transactionDao.insertTransactionItem(
                TransactionItem(
                    transactionId = id,
                    productId = 1,
                    productName = "Mineral Water",
                    price = 25.0,
                    quantity = 4,
                    cost = 15.0,
                    uomName = "Bottle"
                )
            )
            id
        }

        // Ensure printer mode is SYSTEM_SPOOLER
        vm.updatePrinterSettings(
            type = EscPosHelper.PrinterType.SYSTEM_SPOOLER.name,
            ip = "",
            port = 9100,
            btMac = "",
            autoKick = false,
            is80mm = false
        )

        val collectScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val capturedEvents = mutableListOf<StorePointUiEvent>()
        collectScope.launch(start = CoroutineStart.UNDISPATCHED) {
            vm.uiEvents.collect { capturedEvents.add(it) }
        }

        try {
            var completedOk = false
            vm.reprintLastReceipt { ok, _ ->
                completedOk = ok
            }

            StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 5_000L, label = "system spooler fallback event + callback") {
                completedOk && capturedEvents.any { it is StorePointUiEvent.OpenSystemPrintFallback }
            }

            val fallbackEvent = capturedEvents.filterIsInstance<StorePointUiEvent.OpenSystemPrintFallback>().first()
            assertEquals(txId, fallbackEvent.transaction.id)
            assertEquals(1, fallbackEvent.items.size)
        } finally {
            collectScope.cancel()
        }

        // Verify manual WAL checkpoint runs cleanly
        assertTrue(AppDatabase.runWalCheckpoint(context))
    }

    @Test
    fun barcodeCooldownGuardActionTapGuardAndReactiveUiEventsWorkCorrectly() {
        var fakeNow = 10_000L
        val scanGuard = BarcodeScanCooldownGuard(cooldownMs = 1_200L, clock = { fakeNow })

        // First scan accepted
        assertTrue(scanGuard.shouldProcess("4800016644801"))
        // Duplicate within 1200ms rejected (even with whitespace/case difference)
        fakeNow += 500L
        assertFalse(scanGuard.shouldProcess(" 4800016644801 "))
        // Distinct barcode accepted immediately with zero latency
        assertTrue(scanGuard.shouldProcess("4800016644999"))
        // Original barcode now accepted again since it is distinct from last accepted
        fakeNow += 100L
        assertTrue(scanGuard.shouldProcess("4800016644801"))
        // Same barcode after full 1200ms cooldown accepted
        fakeNow += 1_200L
        assertTrue(scanGuard.shouldProcess("4800016644801"))

        val tapGuard = ActionTapGuard(cooldownMs = 600L, clock = { fakeNow })
        assertTrue(tapGuard.tryAcquire())
        fakeNow += 250L
        assertFalse(tapGuard.tryAcquire())
        fakeNow += 350L
        assertTrue(tapGuard.tryAcquire())

        // Verify reactive UI event emission from StorePointViewModel
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        val collectScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val capturedMessages = mutableListOf<StorePointUiEvent.ShowMessage>()
        collectScope.launch(start = CoroutineStart.UNDISPATCHED) {
            vm.uiEvents.collect { evt ->
                if (evt is StorePointUiEvent.ShowMessage) capturedMessages.add(evt)
            }
        }
        try {
            vm.emitUiMessage("Reactive toast replacement works", UiMessageSeverity.SUCCESS)
            StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 3_000L, label = "ShowMessage event received") {
                capturedMessages.any { it.message == "Reactive toast replacement works" }
            }
            val emitted = capturedMessages.first { it.message == "Reactive toast replacement works" }
            assertEquals(UiMessageSeverity.SUCCESS, emitted.severity)
        } finally {
            collectScope.cancel()
        }
    }
}
