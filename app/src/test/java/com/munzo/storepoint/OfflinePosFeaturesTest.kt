package com.munzo.storepoint

import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.data.CustomerCreditEntry
import com.munzo.storepoint.data.ParkedTransactionItem
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ShiftXReadingSummary
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.util.CatalogCsvCodec
import com.munzo.storepoint.util.EscPosXReadingFormatter
import com.munzo.storepoint.util.HidBarcodeScannerBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflinePosFeaturesTest {

    @Test
    fun hidBarcodeBuffer_acceptsRapidHardwareBurst() {
        val buffer = HidBarcodeScannerBuffer()
        val code = "4800016644801"
        var ts = 1_000L
        for (ch in code) {
            buffer.onPrintableChar(ch, ts)
            ts += 12L
        }
        val scanned = buffer.onTerminator(ts + 10L)
        assertEquals(code, scanned)
        assertEquals(0, buffer.pendingLength)
    }

    @Test
    fun hidBarcodeBuffer_rejectsSlowHumanTyping() {
        val buffer = HidBarcodeScannerBuffer()
        var ts = 5_000L
        for (ch in "4800016644801") {
            buffer.onPrintableChar(ch, ts)
            ts += 150L
        }
        val result = buffer.onTerminator(ts + 120L)
        assertNull("Slow human typing must not trigger barcode scan", result)
    }

    @Test
    fun hidBarcodeBuffer_discardsStalePrefixAndCapturesFollowingFastBurst() {
        val buffer = HidBarcodeScannerBuffer()
        // Slow keystrokes followed by rapid hardware burst
        buffer.onPrintableChar('a', 1_000L)
        buffer.onPrintableChar('b', 1_250L)

        var ts = 2_000L
        for (ch in "SKU-9988") {
            buffer.onPrintableChar(ch, ts)
            ts += 8L
        }
        assertEquals("SKU-9988", buffer.onTerminator(ts + 5L))
    }

    @Test
    fun hidBarcodeBuffer_rejectsShortNoiseAndBoundsLength() {
        val buffer = HidBarcodeScannerBuffer(minBarcodeLength = 4, maxBarcodeLength = 10)
        buffer.onPrintableChar('1', 100L)
        buffer.onPrintableChar('2', 110L)
        buffer.onPrintableChar('3', 120L)
        assertNull(buffer.onTerminator(130L))

        var ts = 500L
        for (i in 0 until 20) {
            buffer.onPrintableChar(('0'.code + (i % 10)).toChar(), ts)
            ts += 5L
        }
        val capped = buffer.onTerminator(ts + 5L)
        assertNotNull(capped)
        assertEquals(10, capped!!.length)
    }

    @Test
    fun catalogCsvCodec_roundTripsQuotedFieldsAndQuickSellFlag() {
        val categories = listOf(
            Category(id = 1, name = "Beverages, Cold"),
            Category(id = 2, name = "Snacks")
        )
        val products = listOf(
            Product(
                id = 10,
                name = "Coke \"Zero\" 1.5L, Cold",
                barcode = "4801981110110",
                categoryId = 1,
                price = 75.50,
                cost = 62.00,
                stockCount = 24,
                baseUom = "bottle",
                expirationDate = "2027-06-30",
                isQuickSellPinned = true
            ),
            Product(
                id = 11,
                name = "SkyFlakes Pack",
                barcode = "4800092110528",
                categoryId = 2,
                price = 68.00,
                cost = 55.00,
                stockCount = 15,
                baseUom = "pack",
                isQuickSellPinned = false
            )
        )

        val csv = CatalogCsvCodec.exportProductsToCsv(products, categories)
        // Parse against empty catalog -> both should be inserts
        val preview = CatalogCsvCodec.parseAndPreview("\uFEFF$csv", emptyList())
        assertEquals(2, preview.rowsToInsert.size)
        assertEquals(0, preview.rowsToUpdate.size)
        assertEquals(0, preview.skippedRows.size)

        val first = preview.rowsToInsert[0]
        assertEquals("Coke \"Zero\" 1.5L, Cold", first.name)
        assertEquals("Beverages, Cold", first.categoryName)
        assertEquals(75.50, first.price, 0.001)
        assertEquals(62.00, first.cost, 0.001)
        assertEquals(24, first.stockCount)
        assertEquals("bottle", first.baseUom)
        assertEquals("2027-06-30", first.expirationDate)
        assertTrue(first.isQuickSellPinned)
    }

    @Test
    fun catalogCsvCodec_classifiesInsertsUpdatesAndInvalidRows() {
        val existing = listOf(
            Product(id = 1, name = "Lucky Me Pancit Canton", barcode = "4807770270017", categoryId = 1, price = 15.0, stockCount = 20)
        )
        val csv = """
            product_name,sku,department,selling_price,unit_cost,qty,uom,expiry,pinned
            Lucky Me Pancit Canton,4807770270017,Noodles,16.50,12.00,50,pack,,yes
            Bear Brand 33g,4800361339100,Dairy,14.00,11.25,30,sachet,2027-01-01,1
            ,99999,Invalid,10.00,5.00,5,pc,,false
            Bad Price Item,88888,Misc,-5.00,2.00,5,pc,,false
            Bad Stock Item,77777,Misc,10.00,2.00,-3,pc,,false
        """.trimIndent()

        val preview = CatalogCsvCodec.parseAndPreview(csv, existing)
        assertEquals(1, preview.rowsToUpdate.size)
        assertEquals(1, preview.rowsToInsert.size)
        assertEquals(3, preview.skippedRows.size)
        assertEquals("Lucky Me Pancit Canton", preview.rowsToUpdate.first().name)
        assertEquals(16.50, preview.rowsToUpdate.first().price, 0.001)
        assertTrue(preview.rowsToUpdate.first().isQuickSellPinned)
        assertEquals("Bear Brand 33g", preview.rowsToInsert.first().name)
        assertTrue(preview.rowsToInsert.first().isQuickSellPinned)
    }

    @Test
    fun catalogCsvCodec_supportsSizeColumnAndBlankPlaceholderPrices() {
        val csv = """
            Name,Size,Price
            RAM Green Peas,,
            Super Q,1Kl,
            Super Q,.5kl,
            Star Margarine,Sweet Blend 100g,38.25
            Star Margarine,Classic 100g,36.25
            SPAM 340g,Original,
            Bad Row,100g,not_a_price
        """.trimIndent()

        val preview = CatalogCsvCodec.parseAndPreview(csv, emptyList())
        assertEquals(6, preview.rowsToInsert.size)
        assertEquals(0, preview.rowsToUpdate.size)
        assertEquals(4, preview.blankPriceCount)
        assertEquals(1, preview.skippedRows.size)

        val names = preview.rowsToInsert.map { it.name }
        assertEquals(
            listOf(
                "RAM Green Peas",
                "Super Q - 1Kl",
                "Super Q - .5kl",
                "Star Margarine - Sweet Blend 100g",
                "Star Margarine - Classic 100g",
                "SPAM 340g - Original"
            ),
            names
        )
        assertEquals(0.0, preview.rowsToInsert[0].price, 0.001)
        assertFalse(preview.rowsToInsert[0].hasExplicitPrice)
        assertEquals(38.25, preview.rowsToInsert[3].price, 0.001)
        assertTrue(preview.rowsToInsert[3].hasExplicitPrice)
    }

    @Test
    fun catalogCsvCodec_parsesPhilippineWholesaleDistributorCsvSheet() {
        val assetFile = java.io.File("src/main/assets/store_inventory_wholesale_philippines.csv")
            .takeIf { it.exists() }
            ?: java.io.File("app/src/main/assets/store_inventory_wholesale_philippines.csv")
        assertTrue("Bundled PH wholesale CSV asset must exist", assetFile.exists())
        val csv = assetFile.readText(Charsets.UTF_8)

        val preview = CatalogCsvCodec.parseAndPreview(csv, emptyList())
        assertEquals(0, preview.skippedRows.size)
        assertEquals(829, preview.validRows.size)
        assertEquals(0, preview.blankPriceCount)

        val first = preview.validRows.first()
        assertEquals("Marlboro Crafted Red - 20s pack", first.name)
        assertEquals("Cigarettes & Lighters", first.categoryName)
        assertEquals(145.00, first.cost, 0.001)
        assertEquals(145.00, first.price, 0.001)
        assertEquals(10, first.stockCount)
        assertEquals("Pack", first.baseUom)

        val last = preview.validRows.last()
        assertEquals("Palm Oil Container - 17kg container", last.name)
        assertEquals("Rice, Sugar & Cooking Essentials", last.categoryName)
        assertEquals(1500.00, last.cost, 0.001)
        assertEquals(3, last.stockCount)
        assertEquals("Container", last.baseUom)
    }

    @Test
    fun barcodeConflictHelper_detectsBaseAndUomDuplicatesAndExcludesSelf() {
        val products = listOf(
            Product(
                id = 1,
                name = "Lucky Me Pancit Canton",
                barcode = "4807770270017",
                categoryId = 1,
                price = 16.0,
                stockCount = 20,
                hasCustomUom = true,
                customUomName = "Box of 12",
                customUomMultiplier = 12,
                customUomPrice = 185.0,
                barcodeCustomUom = "4807770270099"
            ),
            Product(
                id = 2,
                name = "Star Margarine 100g",
                barcode = "",
                categoryId = 1,
                price = 38.25,
                stockCount = 10
            )
        )

        // Base barcode collision on another product
        val baseConflict = com.munzo.storepoint.util.BarcodeConflictHelper.findConflict(
            candidateBarcode = "4807770270017",
            products = products,
            excludingProductId = 2
        )
        assertNotNull(baseConflict)
        assertEquals("Lucky Me Pancit Canton", baseConflict!!.conflictingProduct.name)
        assertEquals("Base Barcode", baseConflict.matchedFieldLabel)

        // Multi-UOM barcode collision on another product
        val uomConflict = com.munzo.storepoint.util.BarcodeConflictHelper.findConflict(
            candidateBarcode = "4807770270099",
            products = products,
            excludingProductId = 2
        )
        assertNotNull(uomConflict)
        assertEquals("Lucky Me Pancit Canton", uomConflict!!.conflictingProduct.name)
        assertEquals("Box of 12 Barcode", uomConflict.matchedFieldLabel)

        // Editing the owner itself should not trigger a conflict
        val selfCheck = com.munzo.storepoint.util.BarcodeConflictHelper.findConflict(
            candidateBarcode = "4807770270017",
            products = products,
            excludingProductId = 1
        )
        assertNull(selfCheck)

        // Unique barcode should have no conflict
        val uniqueCheck = com.munzo.storepoint.util.BarcodeConflictHelper.findConflict(
            candidateBarcode = "4809998887771",
            products = products,
            excludingProductId = 2
        )
        assertNull(uniqueCheck)
    }

    @Test
    fun escPosXReadingAndSukiSlip_formatSanitizedThermalOutput() {
        val config = StoreConfig(
            id = 1,
            storeName = "Aling Nena Sari-Sari",
            currencySymbol = "₱",
            taxPercentage = 12.0
        )
        val summary = ShiftXReadingSummary(
            sessionId = 42,
            cashierUsername = "maria",
            shiftStartTime = 1_700_000_000_000L,
            generatedAt = 1_700_003_600_000L,
            startingCash = 500.0,
            transactionCount = 12,
            grossSales = 2450.0,
            totalDiscounts = 35.0,
            totalTax = 262.50,
            cashSales = 1500.0,
            gcashSales = 450.0,
            mayaSales = 200.0,
            cardSales = 0.0,
            sukiCreditSales = 300.0,
            otherDigitalSales = 0.0,
            drawerCashIn = 250.0,
            drawerPayouts = 100.0,
            cashRefunds = 50.0,
            expectedCashInDrawer = 2100.0
        )

        val xBytes58 = EscPosXReadingFormatter.buildMidShiftXReadingTicket(config, summary, is80mm = false)
        val xText = String(xBytes58, Charsets.US_ASCII)
        assertTrue(xText.contains("MID-SHIFT X-READING"))
        assertTrue(xText.contains("#SES-42"))
        assertTrue(xText.contains("P2100.00"))
        assertTrue(xText.contains("P300.00"))
        assertTrue(xText.contains("Shift remains ACTIVE."))

        val customer = CustomerAccount(id = 7, name = "Mang Jose", creditLimit = 2000.0, currentBalance = 200.0)
        val paymentEntry = CustomerCreditEntry(
            id = 99,
            customerId = 7,
            timestamp = 1_700_004_000_000L,
            actorUsername = "maria",
            type = "PAYMENT",
            amount = 300.0,
            balanceAfter = 200.0,
            paymentMethod = "CASH"
        )
        val slipBytes80 = EscPosXReadingFormatter.buildSukiPaymentSlipTicket(config, customer, paymentEntry, is80mm = true)
        val slipText = String(slipBytes80, Charsets.US_ASCII)
        assertTrue(slipText.contains("SUKI TAB PAYMENT RECEIPT"))
        assertTrue(slipText.contains("Mang Jose"))
        assertTrue(slipText.contains("P500.00"))
        assertTrue(slipText.contains("P300.00"))
        assertTrue(slipText.contains("P200.00"))
    }

    @Test
    fun parkedAndTransactionItems_preserveUomAndDiscountFields() {
        val parked = ParkedTransactionItem(
            parkedTransactionId = 1,
            productId = 5,
            productName = "Marlboro",
            price = 90.0,
            quantity = 3,
            uomName = "Pack (10s)",
            uomMultiplier = 10,
            discountAmount = 4.50
        )
        assertEquals("Pack (10s)", parked.uomName)
        assertEquals(10, parked.uomMultiplier)
        assertEquals(4.50, parked.discountAmount, 0.001)

        val txItem = TransactionItem(
            transactionId = 2,
            productId = 5,
            productName = "Marlboro (Pack (10s))",
            price = 85.50,
            quantity = 2,
            cost = 70.0,
            uomName = "Pack (10s)",
            discountAmount = 9.00
        )
        assertEquals(85.50, txItem.price, 0.001)
        assertEquals(9.00, txItem.discountAmount, 0.001)
    }

    @Test
    fun lazyPaginationEngine_slicesWindowsAndExpandsCorrectly() {
        val allItems = (1..125).toList()
        val firstWindow = com.munzo.storepoint.ui.components.LazyPaginationEngine.sliceWindow(allItems, currentLimit = 40)
        assertEquals(40, firstWindow.size)
        assertEquals(1, firstWindow.first())
        assertEquals(40, firstWindow.last())

        // Near bottom of first 40-item window triggers load more
        assertTrue(
            com.munzo.storepoint.ui.components.LazyPaginationEngine.shouldLoadMore(
                lastVisibleIndex = 32,
                currentWindowSize = 40,
                totalItemCount = 125,
                prefetchThreshold = 10
            )
        )
        // Far from bottom does not trigger load more
        org.junit.Assert.assertFalse(
            com.munzo.storepoint.ui.components.LazyPaginationEngine.shouldLoadMore(
                lastVisibleIndex = 12,
                currentWindowSize = 40,
                totalItemCount = 125,
                prefetchThreshold = 10
            )
        )

        val secondLimit = com.munzo.storepoint.ui.components.LazyPaginationEngine.nextWindowLimit(
            currentLimit = 40,
            totalItemCount = 125,
            pageSize = 40
        )
        assertEquals(80, secondLimit)

        val finalLimit = com.munzo.storepoint.ui.components.LazyPaginationEngine.nextWindowLimit(
            currentLimit = 120,
            totalItemCount = 125,
            pageSize = 40
        )
        assertEquals(125, finalLimit)
    }

    @Test
    fun barcodeConflictHelper_o1MultiIndexFindsBaseAndUomBarcodes() {
        val products = listOf(
            Product(
                id = 10,
                name = "555 Sardines Hot & Spicy",
                categoryId = 1,
                price = 25.0,
                stockCount = 48,
                barcode = "4800555001",
                hasCustomUom = true,
                customUomName = "Case (48s)",
                customUomMultiplier = 48,
                customUomPrice = 1150.0,
                barcodeCustomUom = "4800555999"
            ),
            Product(
                id = 11,
                name = "Alpine Evaporada 360ml",
                categoryId = 1,
                price = 45.0,
                stockCount = 20,
                barcode = "4800111222"
            )
        )

        val map = com.munzo.storepoint.util.BarcodeConflictHelper.buildProductBarcodeMap(products)
        assertEquals(10, map["4800555001"]?.id)
        assertEquals(10, map["4800555999"]?.id)
        assertEquals(11, map["4800111222"]?.id)

        val uomEntry = com.munzo.storepoint.util.BarcodeConflictHelper.findEntryByAnyBarcode("4800555999", products)
        org.junit.Assert.assertNotNull(uomEntry)
        assertEquals(10, uomEntry?.product?.id)
        assertEquals("Case (48s)", uomEntry?.matchedUom?.name)
        assertEquals(48, uomEntry?.matchedUom?.multiplier)
    }
}
