package com.munzo.storepoint

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.munzo.storepoint.data.CartItemDetails
import com.munzo.storepoint.data.CustomerAccount
import com.munzo.storepoint.data.CustomerCreditEntry
import com.munzo.storepoint.data.DatabaseMigrationsV26
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.RegionCatalog
import com.munzo.storepoint.data.ShiftXReadingSummary
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.domain.PosCheckoutCoordinator
import com.munzo.storepoint.util.EscPosHelper
import com.munzo.storepoint.util.EscPosXReadingFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiCountryTaxAndRegionTest {

    private fun sampleItem(price: Double, qty: Int = 1, isVatExempt: Boolean = false): CartItemDetails {
        val product = Product(
            id = 1,
            name = "Coffee Beans",
            categoryId = 1,
            price = price,
            stockCount = 50,
            barcode = "1234567890",
            isVatExempt = isVatExempt
        )
        return CartItemDetails(
            product = product,
            quantity = qty,
            uomName = "Pack",
            multiplier = 1,
            selectedPrice = price
        )
    }

    @Test
    fun exclusiveTaxAddsTaxOnTopOfSubtotalAndRespectsDiscount() {
        val totals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = listOf(sampleItem(100.0, qty = 2)),
            type = PosCheckoutCoordinator.DiscountType.PERCENTAGE,
            discountValue = 10.0,
            isVatInclusive = false,
            vatRate = 8.0
        )
        assertEquals(200.0, totals.subtotal, 0.001)
        assertEquals(20.0, totals.discountAmount, 0.001)
        assertEquals(180.0, totals.vatableSales, 0.001)
        assertEquals(14.40, totals.vatAmount, 0.001)
        assertEquals(194.40, totals.netTotal, 0.001)
    }

    @Test
    fun taxLabelNoneForcesZeroEffectiveRateAndZeroTax() {
        assertEquals(0.0, RegionCatalog.effectiveTaxRate(12.0, RegionCatalog.TAX_LABEL_NONE), 0.0)
        assertEquals(8.25, RegionCatalog.effectiveTaxRate(8.25, RegionCatalog.TAX_LABEL_SALES_TAX), 0.001)
        assertEquals(0.0, StorePointRepository.calculateExclusiveTax(100.0, 0.0), 0.0)

        val totals = PosCheckoutCoordinator.computeCheckoutTotals(
            items = listOf(sampleItem(150.0)),
            type = PosCheckoutCoordinator.DiscountType.NONE,
            isVatInclusive = false,
            vatRate = RegionCatalog.effectiveTaxRate(15.0, RegionCatalog.TAX_LABEL_NONE)
        )
        assertEquals(150.0, totals.netTotal, 0.001)
        assertEquals(0.0, totals.vatAmount, 0.001)
    }

    @Test
    fun regionCatalogFormatsAsciiCurrenciesAndTaxIdHeaders() {
        assertEquals("P", EscPosHelper.safeCurrencySymbol("₱"))
        assertEquals("$", EscPosHelper.safeCurrencySymbol("$"))
        assertEquals("EUR ", EscPosHelper.safeCurrencySymbol("€"))
        assertEquals("GBP ", EscPosHelper.safeCurrencySymbol("£"))
        assertEquals("JPY ", EscPosHelper.safeCurrencySymbol("¥"))
        assertEquals("INR ", EscPosHelper.safeCurrencySymbol("₹"))

        val phVat = StoreConfig(storeName = "PH Store", currencySymbol = "₱", taxPercentage = 12.0, countryCode = "PH", taxLabel = "VAT")
        assertTrue(RegionCatalog.formatTaxIdHeader("000-111-222-000", phVat).startsWith("VAT Reg. TIN:"))

        val usTax = StoreConfig(storeName = "US Store", currencySymbol = "$", taxPercentage = 8.0, countryCode = "US", taxLabel = "Sales Tax", isTaxInclusive = false)
        assertEquals("Tax ID / EIN: 12-3456789", RegionCatalog.formatTaxIdHeader("12-3456789", usTax))

        val exempt = StoreConfig(storeName = "Exempt", currencySymbol = "$", taxPercentage = 0.0, countryCode = "GLOBAL", taxLabel = "None")
        assertEquals("Tax ID: 99999", RegionCatalog.formatTaxIdHeader("99999", exempt))
    }

    @Test
    fun escPosReceiptAndZReadingRespectGlobalTaxLabelsAndTaxExemptMode() {
        val usCfg = StoreConfig(
            storeName = "Downtown Goods",
            currencySymbol = "$",
            taxPercentage = 8.0,
            countryCode = "US",
            taxLabel = "Sales Tax",
            isTaxInclusive = false
        )
        val usTx = Transaction(
            id = 42,
            timestamp = 1_700_000_000_000L,
            cashierUsername = "alex",
            subtotal = 100.0,
            taxAmount = 8.0,
            totalAmount = 108.0,
            paymentMethod = "CARD",
            cashPaid = 108.0,
            changeAmount = 0.0
        )
        val items = listOf(TransactionItem(id = 1, transactionId = 42, productId = 1, productName = "Coffee", price = 100.0, quantity = 1))
        val usReceipt = String(
            EscPosHelper.buildReceiptEscPos(usCfg, usTx, items, storeTin = "12-3456789"),
            Charsets.US_ASCII
        )
        assertTrue(usReceipt.contains("Tax ID / EIN: 12-3456789"))
        assertTrue(usReceipt.contains("Taxable Sales: $100.00"))
        assertTrue(usReceipt.contains("8% Sales Tax (Add.): $8.00"))
        assertFalse(usReceipt.contains("12% VAT"))

        val exemptCfg = StoreConfig(
            storeName = "Campus Co-op",
            currencySymbol = "€",
            taxPercentage = 0.0,
            countryCode = "GLOBAL",
            taxLabel = "None",
            isTaxInclusive = true
        )
        val exemptTx = usTx.copy(taxAmount = 0.0, totalAmount = 100.0, cashPaid = 100.0)
        val exemptReceipt = String(
            EscPosHelper.buildReceiptEscPos(exemptCfg, exemptTx, items, storeTin = "EX-100"),
            Charsets.US_ASCII
        )
        assertTrue(exemptReceipt.contains("Tax ID: EX-100"))
        assertTrue(exemptReceipt.contains("Non-Taxable Sales: EUR 100.00"))
        assertFalse(exemptReceipt.contains("VATable Sales"))
        assertFalse(exemptReceipt.contains("VAT (Inc.)"))

        val exemptZ = String(
            EscPosHelper.buildShiftZReadingTicket(
                storeConfig = exemptCfg,
                cashierUsername = "alex",
                startTime = 1_700_000_000_000L,
                endTime = 1_700_003_600_000L,
                startingCash = 100.0,
                endingCash = 200.0,
                expectedCash = 200.0,
                totalSales = 100.0,
                cashSales = 100.0,
                nonCashSales = 0.0,
                vatableSales = 100.0,
                vatAmount = 0.0,
                payouts = 0.0,
                transactionCount = 1
            ),
            Charsets.US_ASCII
        )
        assertTrue(exemptZ.contains("Non-Taxable Sales:"))
        assertFalse(exemptZ.contains("12% VAT Collected"))
    }

    @Test
    fun migration25To26AddsMultiCountryColumnsWithBackwardCompatibleDefaults() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "test_mig_25_26_${System.nanoTime()}.db"
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(25) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `store_config` (
                            `id` INTEGER NOT NULL,
                            `storeName` TEXT NOT NULL,
                            `currencySymbol` TEXT NOT NULL,
                            `taxPercentage` REAL NOT NULL,
                            `setupCompleted` INTEGER NOT NULL,
                            `gcashBalance` REAL NOT NULL,
                            `mayaBalance` REAL NOT NULL,
                            `hasGCash` INTEGER NOT NULL,
                            `hasMaya` INTEGER NOT NULL,
                            `hasLoad` INTEGER NOT NULL,
                            `smartLoadBalance` REAL NOT NULL,
                            `globeLoadBalance` REAL NOT NULL,
                            `loadServiceFee` REAL NOT NULL,
                            `gcashServiceFee` REAL NOT NULL,
                            `mayaServiceFee` REAL NOT NULL,
                            `mayaBankFee` REAL NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "INSERT INTO `store_config` VALUES (1, 'Legacy PH Mart', '₱', 12.0, 1, 0, 0, 1, 1, 1, 0, 0, 2, 10, 10, 15)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase
        try {
            DatabaseMigrationsV26.MIGRATION_25_26.migrate(db)
            db.query("SELECT storeName, currencySymbol, countryCode, taxLabel, isTaxInclusive FROM store_config WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Legacy PH Mart", c.getString(0))
                assertEquals("₱", c.getString(1))
                assertEquals("PH", c.getString(2))
                assertEquals("VAT", c.getString(3))
                assertEquals(1, c.getInt(4))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun paymentMethodsAndSubtypesFilterAndNormalizeByRegion() {
        assertEquals(
            listOf("CASH", "GCASH", "MAYA", "CARD", "SPLIT", "SUKI_CREDIT"),
            RegionCatalog.availablePaymentMethods(isPhilippines = true)
        )
        assertEquals(
            listOf("CASH", "CARD", "SPLIT", "SUKI_CREDIT"),
            RegionCatalog.availablePaymentMethods(isPhilippines = false)
        )
        assertEquals("CASH", RegionCatalog.normalizePaymentMethodForRegion("GCASH", isPhilippines = false))
        assertEquals("CASH", RegionCatalog.normalizePaymentMethodForRegion("MAYA", isPhilippines = false))
        assertEquals("CARD", RegionCatalog.normalizePaymentMethodForRegion("CARD", isPhilippines = false))
        assertEquals("SUKI_CREDIT", RegionCatalog.normalizePaymentMethodForRegion("SUKI_CREDIT", isPhilippines = false))

        assertTrue(RegionCatalog.availableCardSubtypes(isPhilippines = true).any { it.first == "QRPH" })
        assertFalse(RegionCatalog.availableCardSubtypes(isPhilippines = false).any { it.first == "QRPH" })
        assertEquals("CARD", RegionCatalog.normalizeCardSubtypeForRegion("QRPH", isPhilippines = false))
        assertEquals("BANK_TRANSFER", RegionCatalog.normalizeCardSubtypeForRegion("BANK_TRANSFER", isPhilippines = false))

        assertEquals(listOf("GCash", "Maya", "Card"), RegionCatalog.availableSplitWallets(isPhilippines = true))
        assertEquals(listOf("Card"), RegionCatalog.availableSplitWallets(isPhilippines = false))
        assertEquals("Card", RegionCatalog.normalizeSplitWalletForRegion("GCash", isPhilippines = false))
        assertEquals("Card", RegionCatalog.normalizeSplitWalletForRegion("Maya", isPhilippines = false))

        assertEquals(listOf("CASH", "GCASH", "MAYA"), RegionCatalog.repaymentMethods(isPhilippines = true))
        assertEquals(listOf("CASH", "CARD", "BANK_TRANSFER"), RegionCatalog.repaymentMethods(isPhilippines = false))
    }

    @Test
    fun creditCardAndTaxCopyLocalizeForPhilippinesAndNonPhilippines() {
        assertEquals("Suki Tab", RegionCatalog.creditTabLabel(isPhilippines = true))
        assertEquals("Store Credit", RegionCatalog.creditTabLabel(isPhilippines = false))
        assertEquals("Suki Credit", RegionCatalog.creditAdminLabel(isPhilippines = true))
        assertEquals("Store Credit", RegionCatalog.creditAdminLabel(isPhilippines = false))
        assertEquals("Suki Tab (Utang)", RegionCatalog.creditDrawerLabel(isPhilippines = true))
        assertEquals("Store Credit", RegionCatalog.creditDrawerLabel(isPhilippines = false))
        assertEquals("Suki Tab Reversal", RegionCatalog.creditReversalLabel(isPhilippines = true))
        assertEquals("Store Credit Reversal", RegionCatalog.creditReversalLabel(isPhilippines = false))
        assertEquals("Card / QRPh", RegionCatalog.cardTenderLabel(isPhilippines = true))
        assertEquals("Card / Transfer", RegionCatalog.cardTenderLabel(isPhilippines = false))

        val phConfig = StoreConfig(storeName = "PH Shop", currencySymbol = "₱", countryCode = "PH", taxLabel = "VAT")
        val usConfig = StoreConfig(storeName = "US Shop", currencySymbol = "$", countryCode = "US", taxLabel = "Sales Tax")
        assertTrue(RegionCatalog.taxIdSettingsHint(phConfig).contains("BIR"))
        assertTrue(RegionCatalog.taxIdSettingsHint(usConfig).contains("Tax ID / EIN"))
        assertFalse(RegionCatalog.taxIdSettingsHint(usConfig).contains("BIR"))
        assertTrue(RegionCatalog.taxIdFieldLabel(usConfig).contains("Tax ID / EIN"))
        assertFalse(RegionCatalog.taxIdFieldPlaceholder(usConfig).contains("VAT Reg. TIN"))
    }

    @Test
    fun xReadingAndCreditSlipLocalizeLabelsOutsidePhilippines() {
        val usCfg = StoreConfig(
            storeName = "Oak Street Market",
            currencySymbol = "$",
            taxPercentage = 8.0,
            countryCode = "US",
            taxLabel = "Sales Tax",
            isTaxInclusive = false
        )
        val summary = ShiftXReadingSummary(
            sessionId = 7,
            cashierUsername = "alex",
            shiftStartTime = 1_700_000_000_000L,
            generatedAt = 1_700_003_600_000L,
            startingCash = 100.0,
            cashSales = 50.0,
            gcashSales = 0.0,
            mayaSales = 0.0,
            cardSales = 40.0,
            sukiCreditSales = 25.0,
            otherDigitalSales = 0.0,
            grossSales = 115.0,
            totalDiscounts = 0.0,
            totalTax = 8.0,
            vatExemptSales = 0.0,
            totalRefunds = 0.0,
            cashRefunds = 0.0,
            drawerCashIn = 0.0,
            drawerPayouts = 0.0,
            expectedCashInDrawer = 150.0,
            transactionCount = 3
        )
        val xReading = String(EscPosXReadingFormatter.buildMidShiftXReadingTicket(usCfg, summary), Charsets.US_ASCII)
        assertFalse(xReading.contains("GCash Sales"))
        assertFalse(xReading.contains("Maya Sales"))
        assertFalse(xReading.contains("Suki Tab"))
        assertTrue(xReading.contains("Store Credit:"))
        assertTrue(xReading.contains("Sales Tax Collected:"))

        val customer = CustomerAccount(id = 3, name = "Jordan Lee", creditLimit = 200.0, currentBalance = 20.0)
        val entry = CustomerCreditEntry(
            id = 19,
            customerId = 3,
            type = "PAYMENT",
            amount = 30.0,
            balanceAfter = 20.0,
            paymentMethod = "CARD",
            actorUsername = "alex",
            timestamp = 1_700_003_600_000L
        )
        val slip = String(EscPosXReadingFormatter.buildSukiPaymentSlipTicket(usCfg, customer, entry), Charsets.US_ASCII)
        assertTrue(slip.contains("STORE CREDIT PAYMENT RECEIPT"))
        assertTrue(slip.contains("Ref #:    CRDT-19"))
        assertTrue(slip.contains("Thank you!"))
        assertFalse(slip.contains("SUKI"))
        assertFalse(slip.contains("Salamat"))
    }
}
