package com.munzo.storepoint

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.CsvCatalogImportResult
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.ui.screens.AdminStockAuditPane
import com.munzo.storepoint.ui.screens.BulkProductionDialog
import com.munzo.storepoint.ui.screens.InventoryMovementAuditTab
import com.munzo.storepoint.ui.screens.ProductCrudDialog
import com.munzo.storepoint.ui.screens.ProductVariantsDialog
import com.munzo.storepoint.ui.screens.ReceiveInventoryDialog
import com.munzo.storepoint.util.CatalogCsvImportPreview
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
 * - Category & Product CRUD via ProductCrudDialog
 * - Multi-UOM Restock + Cash Drawer Payout via ReceiveInventoryDialog
 * - Product Variant creation & stock adjustments via ProductVariantsDialog
 * - BOM Recipe & Atomic Bulk Repackaging Production Run via BulkProductionDialog + Movement Audit Tab
 * - CSV dry-run preview, atomic commit import, export round-trip, and Stock Check audit sync
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InventoryVariantsBomCsvUiTest {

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
    fun productCrud_multiUomRestockWithDrawerPayout_andVariantManagementFlow() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 2000.0)

        vm.saveCategory(Category(name = "Snacks"))
        StorePointRobolectricHarness.waitUntilCondition(label = "Snacks category saved") {
            runBlocking { vm.db.categoryDao.getAllCategoriesSync().any { it.name == "Snacks" } }
        }
        val categories = runBlocking { vm.db.categoryDao.getAllCategoriesSync() }

        var stage by mutableStateOf("CRUD")
        var createdProduct by mutableStateOf<Product?>(null)

        composeRule.setContent {
            StorePointTestHost {
                // Keep activeSession StateFlow subscribed so restockProductWithUom sees the active shift
                val activeSession by vm.activeSession.collectAsState()
                val currentSession = activeSession
                when (stage) {
                    "CRUD" -> ProductCrudDialog(
                        editingProduct = null,
                        categories = categories,
                        onDismiss = {},
                        onSubmit = { name, catId, price, stock, barcode, exp, h10, p10, h20, p20, hReam, pReam, hMaster, pMaster, hCustom, cName, cMult, cPrice, b10, b20, bReam, bMaster, bCustom, cost, baseUom, trackInv, isBnpc, isVatExempt ->
                            vm.saveProduct(
                                Product(
                                    name = name,
                                    categoryId = catId,
                                    price = price,
                                    cost = cost,
                                    stockCount = stock,
                                    barcode = barcode,
                                    expirationDate = exp,
                                    hasStick10s = h10,
                                    priceStick10s = p10,
                                    hasStick20s = h20,
                                    priceStick20s = p20,
                                    hasReam = hReam,
                                    priceReam = pReam,
                                    hasMasterCase = hMaster,
                                    priceMasterCase = pMaster,
                                    hasCustomUom = hCustom,
                                    customUomName = cName,
                                    customUomMultiplier = cMult,
                                    customUomPrice = cPrice,
                                    barcode10s = b10,
                                    barcode20s = b20,
                                    barcodeReam = bReam,
                                    barcodeMasterCase = bMaster,
                                    barcodeCustomUom = bCustom,
                                    baseUom = baseUom,
                                    trackInventory = trackInv,
                                    isBnpcEligible = isBnpc,
                                    isVatExempt = isVatExempt
                                )
                            )
                        }
                    )
                    "RESTOCK" -> createdProduct?.let { prod ->
                        ReceiveInventoryDialog(
                            product = prod,
                            currencySymbol = "₱",
                            drawerCash = 2000.0,
                            onDismiss = {},
                            onConfirm = { qty, mult, cost, payDrawer ->
                                vm.restockProductWithUom(
                                    product = prod,
                                    quantity = qty,
                                    multiplier = mult,
                                    totalCost = cost,
                                    payFromDrawer = payDrawer
                                )
                                stage = "VARIANTS"
                            }
                        )
                    }
                    "VARIANTS" -> createdProduct?.let { prod ->
                        ProductVariantsDialog(
                            product = prod,
                            viewModel = vm,
                            onDismiss = {}
                        )
                    }
                }
            }
        }

        // 1) Create Product via ProductCrudDialog
        composeRule.waitUntilTagExists("add_pname_input").performTextInput("Salty Chips")
        composeRule.onNodeWithTag("add_pprice_input").performScrollTo().performTextInput("35")
        composeRule.onNodeWithTag("add_pcost_input").performScrollTo().performTextInput("24")
        composeRule.onNodeWithTag("add_pstock_input").performScrollTo().performTextInput("10")
        composeRule.onNodeWithTag("add_pbarcode_input").performScrollTo().performTextInput("480111222333")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("product_submit_button").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Salty Chips saved in Room") {
            runBlocking { vm.db.productDao.getAllProductsSync().any { it.name == "Salty Chips" } }
        }
        val persistedChips = runBlocking {
            vm.db.productDao.getAllProductsSync().first { it.name == "Salty Chips" }
        }
        assertEquals(35.0, persistedChips.price, 0.01)
        assertEquals(10, persistedChips.stockCount)
        createdProduct = persistedChips
        stage = "RESTOCK"
        composeRule.waitForIdle()

        // 2) Multi-UOM Restock (2x Dozen/12-Pack = +24 base units) paid ₱500 from Cash Drawer
        composeRule.waitUntilTagExists("restock_uom_dropdown_trigger").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("restock_uom_item_12").performClick()
        composeRule.waitForIdle()

        val qtyField = composeRule.waitUntilTagExists("restock_qty_input")
        qtyField.performScrollTo()
        qtyField.performTextClearance()
        qtyField.performTextInput("2")

        val costField = composeRule.onNodeWithTag("restock_cost_input")
        costField.performScrollTo()
        costField.performTextInput("500")

        composeRule.onNodeWithTag("pay_from_drawer_checkbox").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("restock_dialog_confirm_btn").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Restock + drawer payout persisted") {
            runBlocking {
                val p = vm.db.productDao.getAllProductsSync().first { it.id == persistedChips.id }
                val drawerTxs = vm.db.drawerTransactionDao.getAllDrawerTransactions().first()
                p.stockCount == 34 && drawerTxs.any { it.type == "PAYOUT" && it.amount == -500.0 }
            }
        }
        val restockedChips = runBlocking {
            vm.db.productDao.getAllProductsSync().first { it.id == persistedChips.id }
        }
        assertEquals(34, restockedChips.stockCount)

        // 3) Add Product Variant & increment variant stock in ProductVariantsDialog
        composeRule.waitUntilTagExists("add_variant_btn").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("variant_name_input").performTextInput("Party Size 200g")
        composeRule.onNodeWithTag("variant_stock_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("variant_stock_input").performTextInput("5")
        composeRule.onNodeWithTag("variant_price_input").performScrollTo().performTextInput("65")
        composeRule.onNodeWithTag("variant_cost_input").performScrollTo().performTextInput("45")
        composeRule.onNodeWithTag("variant_barcode_input").performScrollTo().performTextInput("480111222999")
        composeRule.onNodeWithTag("save_variant_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Variant persisted in Room") {
            runBlocking {
                vm.db.productVariantDao.getAllVariantsSync().any { it.variantName == "Party Size 200g" }
            }
        }
        val savedVariant = runBlocking {
            vm.db.productVariantDao.getAllVariantsSync().first { it.variantName == "Party Size 200g" }
        }
        assertEquals(5, savedVariant.stockCount)

        composeRule.waitUntilTagExists("variant_stock_inc_${savedVariant.id}").performClick()
        composeRule.waitForIdle()
        StorePointRobolectricHarness.waitUntilCondition(label = "Variant stock incremented to 6") {
            runBlocking {
                vm.db.productVariantDao.getAllVariantsSync().first { it.id == savedVariant.id }.stockCount == 6
            }
        }
    }

    @Test
    fun bomRepackagingProductionRun_updatesBulkAndRetailAtomically_andShowsInMovementAudit() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        vm.saveProduct(
            Product(
                name = "50kg Rice Sack",
                categoryId = 0,
                price = 2800.0,
                cost = 2500.0,
                stockCount = 5,
                barcode = "480999000111",
                baseUom = "sack"
            )
        )
        vm.saveProduct(
            Product(
                name = "Rice 1kg Bag",
                categoryId = 0,
                price = 62.0,
                cost = 50.0,
                stockCount = 0,
                barcode = "480999000222",
                baseUom = "bag"
            )
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Bulk & retail products persisted") {
            runBlocking {
                val all = vm.db.productDao.getAllProductsSync()
                all.any { it.name == "50kg Rice Sack" } && all.any { it.name == "Rice 1kg Bag" }
            }
        }
        val rawRice = runBlocking { vm.db.productDao.getAllProductsSync().first { it.name == "50kg Rice Sack" } }
        val retailRice = runBlocking { vm.db.productDao.getAllProductsSync().first { it.name == "Rice 1kg Bag" } }

        var stage by mutableStateOf("BOM")
        composeRule.setContent {
            StorePointTestHost {
                when (stage) {
                    "BOM" -> BulkProductionDialog(
                        viewModel = vm,
                        onDismiss = {},
                        preselectedRawProduct = rawRice
                    )
                    "AUDIT" -> InventoryMovementAuditTab(viewModel = vm)
                }
            }
        }
        composeRule.waitForIdle()

        // Wait for allProducts StateFlow to hydrate inside dialog, then pick target retail product
        composeRule.waitUntilTagExists("bom_target_product_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTextExists("Rice 1kg Bag", substring = true)
        composeRule.onNodeWithText("Rice 1kg Bag", substring = true).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("packaging_spec_input").performScrollTo().performTextInput("1kg Bag")
        val rawUsage = composeRule.onNodeWithTag("raw_usage_input")
        rawUsage.performScrollTo()
        rawUsage.performTextClearance()
        rawUsage.performTextInput("1")

        val yieldField = composeRule.onNodeWithTag("target_yield_input")
        yieldField.performScrollTo()
        yieldField.performTextClearance()
        yieldField.performTextInput("50")

        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("derived_economics_card").performScrollTo()
        composeRule.onNodeWithTag("execute_production_btn")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        // Verify atomic stock conversion, BOM recipe, production run, and inventory movement trail
        StorePointRobolectricHarness.waitUntilCondition(label = "BOM production run committed") {
            runBlocking {
                val updatedRaw = vm.db.productDao.getAllProductsSync().first { it.id == rawRice.id }
                val updatedRetail = vm.db.productDao.getAllProductsSync().first { it.id == retailRice.id }
                updatedRaw.stockCount == 4 && updatedRetail.stockCount == 50
            }
        }
        val boms = runBlocking { vm.db.productionDao.getAllBOMsSync() }
        val runs = runBlocking { vm.db.productionDao.getAllProductionRunsSync() }
        val movements = runBlocking { vm.db.inventoryMovementDao.getAllMovements().first() }
        assertTrue("Expected BOM recipe saved", boms.isNotEmpty())
        assertTrue("Expected production run logged", runs.isNotEmpty())
        assertTrue("Expected movement entries for repackaging", movements.size >= 2)

        // Verify InventoryMovementAuditTab renders and filters repackaging entries
        stage = "AUDIT"
        composeRule.waitForIdle()
        composeRule.waitUntilTagExists("stock_movement_audit_root").assertIsDisplayed()
        composeRule.onNodeWithTag("stock_audit_filter_repack").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilTextExists("Rice 1kg Bag", substring = true)
    }

    @Test
    fun csvPreviewAndCommitImport_andStockCheckAuditReconciliationFlow() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        vm.saveProduct(
            Product(
                name = "Soy Sauce 385ml",
                categoryId = 0,
                price = 28.0,
                cost = 21.0,
                stockCount = 15,
                barcode = "480555666777"
            )
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Soy Sauce saved") {
            runBlocking { vm.db.productDao.getAllProductsSync().any { it.barcode == "480555666777" } }
        }

        // 1) CSV Preview (1 update + 1 new insert + 1 malformed row skipped) & Atomic Commit
        val csvPayload = """
            name,category,barcode,price,cost,stock,base_uom
            Soy Sauce 385ml,Condiments,480555666777,30.00,22.00,25,bottle
            Vinegar 385ml,Condiments,480555666888,24.00,18.00,12,bottle
            ,BrokenCat,000,-5,0,0,pc
        """.trimIndent()

        var previewResult: CatalogCsvImportPreview? = null
        vm.previewCatalogCsv(csvPayload) { previewResult = it }
        StorePointRobolectricHarness.waitUntilCondition(label = "CSV preview parsed") {
            previewResult != null
        }
        assertEquals(2, previewResult!!.validRows.size)
        assertTrue("Expected malformed row error captured", previewResult!!.skippedRows.isNotEmpty())

        var importOutcome: CsvCatalogImportResult? = null
        vm.commitCatalogCsvImport(previewResult!!.validRows) { ok, _, res ->
            if (ok) importOutcome = res
        }
        StorePointRobolectricHarness.waitUntilCondition(label = "CSV commit finished") {
            importOutcome != null
        }
        assertEquals(1, importOutcome!!.insertedCount)
        assertEquals(1, importOutcome!!.updatedCount)

        val productsAfterCsv = runBlocking { vm.db.productDao.getAllProductsSync() }
        val updatedSoy = productsAfterCsv.first { it.barcode == "480555666777" }
        val insertedVinegar = productsAfterCsv.firstOrNull { it.barcode == "480555666888" }
        assertNotNull(insertedVinegar)
        assertEquals(30.0, updatedSoy.price, 0.01)
        assertEquals(25, updatedSoy.stockCount)
        assertEquals(12, insertedVinegar!!.stockCount)

        // 2) Stock Check Audit Pane syncs physical count variance to Room & CSV export reflects live catalog
        composeRule.setContent {
            StorePointTestHost {
                val liveProducts by vm.allProducts.collectAsState()
                val liveCategories by vm.allCategories.collectAsState()
                val audited = remember { mutableStateMapOf(insertedVinegar.id to 9) }
                // Reference liveCategories so StateFlow stays subscribed for buildCatalogCsvString()
                if (liveCategories.size >= 0) {
                    AdminStockAuditPane(
                        products = liveProducts,
                        auditedItems = audited,
                        viewModel = vm
                    )
                }
            }
        }
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "allProducts StateFlow hydrated for CSV export") {
            vm.allProducts.value.any { it.barcode == "480555666888" }
        }
        val exportedCsv = vm.buildCatalogCsvString()
        assertTrue(exportedCsv.contains("Soy Sauce 385ml"))
        assertTrue(exportedCsv.contains("Vinegar 385ml"))

        composeRule.waitUntilTagExists("correct_stock_btn_${insertedVinegar.id}")
            .safeScrollTo()
            .performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Audited stock reconciled to 9") {
            runBlocking {
                vm.db.productDao.getAllProductsSync().first { it.id == insertedVinegar.id }.stockCount == 9
            }
        }
    }

    @Test
    fun auditModeScanToEdit_searchAssignBarcode_duplicateConflictAndUnrecognizedAttachFlow() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(vm)

        // Seed 1 barcoded item and 1 unbarcoded item (e.g. from CSV import)
        vm.saveProduct(
            Product(
                name = "Alaska Evaporada 360ml",
                categoryId = 0,
                price = 35.25,
                cost = 29.0,
                stockCount = 18,
                barcode = "4800011122233"
            )
        )
        vm.saveProduct(
            Product(
                name = "RAM Green Peas",
                categoryId = 0,
                price = 0.0,
                cost = 0.0,
                stockCount = 10,
                barcode = ""
            )
        )
        StorePointRobolectricHarness.waitUntilCondition(label = "Audit test products seeded") {
            runBlocking {
                val all = vm.db.productDao.getAllProductsSync()
                all.any { it.name == "Alaska Evaporada 360ml" } && all.any { it.name == "RAM Green Peas" }
            }
        }

        val auditedMap = mutableStateMapOf<Int, Int>()
        composeRule.setContent {
            StorePointTestHost {
                val liveProducts by vm.allProducts.collectAsState()
                val liveCategories by vm.allCategories.collectAsState()
                AdminStockAuditPane(
                    products = liveProducts,
                    auditedItems = auditedMap,
                    viewModel = vm,
                    categories = liveCategories
                )
            }
        }
        composeRule.waitForIdle()
        StorePointRobolectricHarness.waitUntilCondition(label = "liveProducts hydrated") {
            vm.allProducts.value.any { it.name == "Alaska Evaporada 360ml" }
        }

        // 1) Switch to Scan & Edit Mode and scan Alaska's barcode -> opens Edit sheet WITHOUT incrementing physical audit count
        composeRule.waitUntilTagExists("audit_mode_scan_edit_chip").performClick()
        composeRule.waitForIdle()

        vm.emitHidBarcodeScan("4800011122233")
        composeRule.waitForIdle()

        // Edit sheet should open for Alaska Evaporada 360ml and physical audit map must stay empty
        composeRule.waitUntilTagExists("add_pname_input")
        assertTrue("Expected Scan-to-Edit not to increment physical audit count", auditedMap.isEmpty())

        // Update Alaska's price to 36.50 and save
        composeRule.onNodeWithTag("add_pprice_input").performTextReplacement("36.50")
        composeRule.onNodeWithTag("product_submit_button").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "Alaska price updated via Scan-to-Edit") {
            runBlocking {
                vm.db.productDao.getAllProductsSync().first { it.name == "Alaska Evaporada 360ml" }.price == 36.50
            }
        }

        // 2) Search for unbarcoded "RAM Green Peas" and open its Edit Details from search suggestions
        val ramProduct = runBlocking { vm.db.productDao.getAllProductsSync().first { it.name == "RAM Green Peas" } }
        composeRule.onNodeWithTag("audit_barcode_field").performTextInput("RAM Green")
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("audit_search_edit_item_btn_${ramProduct.id}").performClick()
        composeRule.waitForIdle()

        // 3) Enter duplicate barcode "4800011122233" (already owned by Alaska) -> Duplicate conflict banner appears & Save is blocked
        composeRule.waitUntilTagExists("add_pbarcode_input").performTextReplacement("4800011122233")
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("duplicate_barcode_conflict_card")
        composeRule.waitUntilTextExists("Alaska Evaporada 360ml", substring = true)

        // Click "View / Edit 'Alaska Evaporada 360ml'" to jump to the conflicting product, then close
        composeRule.waitUntilTagExists("edit_conflicting_product_btn").safeScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // 4) Scan an unrecognized barcode "4809990001112" -> Unrecognized Barcode Sheet offers to attach to searched item
        vm.emitHidBarcodeScan("4809990001112")
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("audit_unrecognized_barcode_sheet")
        composeRule.onNodeWithTag("unrecognized_attach_search_input").performTextInput("RAM Green")
        composeRule.waitForIdle()

        composeRule.waitUntilTagExists("unrecognized_attach_item_${ramProduct.id}").performClick()
        composeRule.waitForIdle()

        // Attaching saves the barcode and opens the Edit sheet so we can also set RAM Green Peas' price
        composeRule.waitUntilTagExists("add_pprice_input").performTextReplacement("25.00")
        composeRule.onNodeWithTag("product_submit_button").performClick()
        composeRule.waitForIdle()

        StorePointRobolectricHarness.waitUntilCondition(label = "RAM Green Peas barcode and price saved") {
            runBlocking {
                val updatedRam = vm.db.productDao.getAllProductsSync().first { it.id == ramProduct.id }
                updatedRam.barcode == "4809990001112" && updatedRam.price == 25.0
            }
        }
    }
}
