package com.munzo.storepoint

import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.InventoryMovementEntity
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.domain.PosCheckoutCoordinator
import com.munzo.storepoint.ui.screens.OrderDiscountDraft
import com.munzo.storepoint.ui.screens.OrderDiscountEvaluator
import com.munzo.storepoint.ui.screens.StockMovementAuditFilter
import com.munzo.storepoint.ui.screens.StockMovementFilter
import com.munzo.storepoint.ui.theme.AppThemeMode
import com.munzo.storepoint.ui.theme.StoreAlertPreferences
import com.munzo.storepoint.util.DailyDashboardMetricsCalculator
import com.munzo.storepoint.util.ExpiryAlertSeverity
import com.munzo.storepoint.util.ReceiptDateRange
import com.munzo.storepoint.util.ReceiptHistoryFilter
import com.munzo.storepoint.util.ReceiptStatusFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FeatureCompletionFlowTest {

    // --- Pillar 1: Order-Level & Senior Citizen / PWD VAT-Exempt Discounts ---

    @Test
    fun seniorPwdDiscountRemoves12PercentVatAndApplies20PercentDiscount() {
        val draft = OrderDiscountDraft(
            type = PosCheckoutCoordinator.DiscountType.SENIOR_PWD,
            beneficiaryId = "OSCA-12345"
        )
        val eval = OrderDiscountEvaluator.evaluate(
            grossCartTotal = 112.0,
            draft = draft,
            vatRate = 12.0,
            currencySymbol = "₱"
        )

        // 112 inclusive -> 100 VAT-exempt base -> 20% discount = 20 -> net VAT-exempt total = 80, VAT = 0
        assertEquals(0.0, eval.totals.vatAmount, 0.01)
        assertEquals(80.0, eval.totals.vatExemptSales, 0.01)
        assertEquals(20.0, eval.totals.discountAmount, 0.01)
        assertEquals(80.0, eval.totals.netTotal, 0.01)
        assertEquals(80.0, eval.effectiveSubtotalForTransaction, 0.01)
        assertTrue(eval.receiptAnnotation.contains("SC/PWD 20% VAT-Exempt"))
        assertTrue(eval.receiptAnnotation.contains("OSCA-12345"))
    }

    @Test
    fun percentageAndFixedOrderDiscountsComputeExpectedNetTotals() {
        val pctEval = OrderDiscountEvaluator.evaluate(
            grossCartTotal = 200.0,
            draft = OrderDiscountDraft(
                type = PosCheckoutCoordinator.DiscountType.PERCENTAGE,
                rawValueInput = "10"
            ),
            vatRate = 12.0,
            currencySymbol = "₱"
        )
        assertEquals(20.0, pctEval.totals.discountAmount, 0.01)
        assertEquals(180.0, pctEval.totals.netTotal, 0.01)
        assertTrue(pctEval.receiptAnnotation.contains("10.0%"))

        val fixedEval = OrderDiscountEvaluator.evaluate(
            grossCartTotal = 150.0,
            draft = OrderDiscountDraft(
                type = PosCheckoutCoordinator.DiscountType.FIXED,
                rawValueInput = "25.50"
            ),
            vatRate = 12.0,
            currencySymbol = "₱"
        )
        assertEquals(25.50, fixedEval.totals.discountAmount, 0.01)
        assertEquals(124.50, fixedEval.totals.netTotal, 0.01)
        assertTrue(fixedEval.receiptAnnotation.contains("25.50"))
    }

    @Test
    fun noDiscountKeepsOriginalInclusiveTotalsAndBlankAnnotation() {
        val eval = OrderDiscountEvaluator.evaluate(
            grossCartTotal = 112.0,
            draft = OrderDiscountDraft(type = PosCheckoutCoordinator.DiscountType.NONE),
            vatRate = 12.0,
            currencySymbol = "₱"
        )
        assertEquals(112.0, eval.totals.netTotal, 0.01)
        assertEquals(12.0, eval.totals.vatAmount, 0.01)
        assertEquals(0.0, eval.totals.discountAmount, 0.01)
        assertEquals("", eval.receiptAnnotation)
    }

    // --- Pillar 2: Searchable Receipt History Filter ---

    @Test
    fun receiptHistoryFilterMatchesQueryDateRangeAndStatus() {
        val tz = TimeZone.getTimeZone("UTC")
        val nowCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 29, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = nowCal.timeInMillis
        val twoDaysAgoMs = nowMs - 2L * 86_400_000L
        val fortyDaysAgoMs = nowMs - 40L * 86_400_000L

        val txToday = Transaction(
            id = 101,
            timestamp = nowMs - 3_600_000L,
            subtotal = 100.0,
            taxAmount = 12.0,
            totalAmount = 112.0,
            cashPaid = 112.0,
            changeAmount = 0.0,
            paymentMethod = "GCASH",
            cashierUsername = "maria",
            customerName = "Juan Dela Cruz",
            status = "COMPLETED"
        )
        val txRefunded = Transaction(
            id = 102,
            timestamp = twoDaysAgoMs,
            subtotal = 50.0,
            taxAmount = 6.0,
            totalAmount = 56.0,
            cashPaid = 100.0,
            changeAmount = 44.0,
            paymentMethod = "CASH",
            cashierUsername = "pedro",
            customerName = "Walk-in",
            status = "REFUNDED"
        )
        val txOld = Transaction(
            id = 103,
            timestamp = fortyDaysAgoMs,
            subtotal = 200.0,
            taxAmount = 24.0,
            totalAmount = 224.0,
            cashPaid = 224.0,
            changeAmount = 0.0,
            paymentMethod = "MAYA",
            cashierUsername = "admin",
            customerName = "Ana Reyes",
            status = "COMPLETED"
        )
        val all = listOf(txToday, txRefunded, txOld)

        val todayOnly = ReceiptHistoryFilter.filter(
            transactions = all,
            query = "",
            dateRange = ReceiptDateRange.TODAY,
            statusFilter = ReceiptStatusFilter.ALL,
            nowMs = nowMs,
            timeZone = tz
        )
        assertEquals(listOf(101), todayOnly.map { it.id })

        val refundedIn7Days = ReceiptHistoryFilter.filter(
            transactions = all,
            query = "#tx-102",
            dateRange = ReceiptDateRange.LAST_7_DAYS,
            statusFilter = ReceiptStatusFilter.REFUNDED,
            nowMs = nowMs,
            timeZone = tz
        )
        assertEquals(listOf(102), refundedIn7Days.map { it.id })

        val byCustomerAll = ReceiptHistoryFilter.filter(
            transactions = all,
            query = "Ana Reyes",
            dateRange = ReceiptDateRange.ALL,
            statusFilter = ReceiptStatusFilter.COMPLETED,
            nowMs = nowMs,
            timeZone = tz
        )
        assertEquals(listOf(103), byCustomerAll.map { it.id })
    }

    // --- Pillar 3: Expiry Alerts & Stock Movement Audit Log ---

    @Test
    fun dashboardMetricsBucketsExpiredUrgentAndSoonPerishables() {
        val tz = TimeZone.getTimeZone("UTC")
        val nowCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 29, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = nowCal.timeInMillis

        val categories = listOf(Category(id = 1, name = "Dairy"))
        val products = listOf(
            Product(id = 1, name = "Expired Milk", categoryId = 1, price = 85.0, stockCount = 4, barcode = "1", expirationDate = "2026-11-25"),
            Product(id = 2, name = "Urgent Yogurt", categoryId = 1, price = 45.0, stockCount = 12, barcode = "2", expirationDate = "2026-12-03"),
            Product(id = 3, name = "Soon Cheese", categoryId = 1, price = 120.0, stockCount = 10, barcode = "3", expirationDate = "2026-12-20"),
            Product(id = 4, name = "Far Out Butter", categoryId = 1, price = 95.0, stockCount = 10, barcode = "4", expirationDate = "2027-06-01"),
            Product(id = 5, name = "Invalid Date Soap", categoryId = 1, price = 30.0, stockCount = 10, barcode = "5", expirationDate = "not-a-date"),
            Product(id = 6, name = "Archived Milk", categoryId = 1, price = 50.0, stockCount = 10, barcode = "6", expirationDate = "2026-11-01", isArchived = true)
        )

        val snapshot = DailyDashboardMetricsCalculator.compute(
            transactions = emptyList(),
            transactionItems = emptyList(),
            products = products,
            categories = categories,
            lowStockThreshold = 5,
            expiryWarningDays = 30,
            nowMs = nowMs,
            timeZone = tz
        )

        assertEquals(1, snapshot.expiredProductCount)
        assertEquals(2, snapshot.expiringSoonCount)
        assertEquals(listOf(1, 2, 3), snapshot.expiryAlerts.map { it.product.id })
        assertEquals(ExpiryAlertSeverity.EXPIRED, snapshot.expiryAlerts[0].severity)
        assertEquals(ExpiryAlertSeverity.URGENT_7D, snapshot.expiryAlerts[1].severity)
        assertEquals(ExpiryAlertSeverity.SOON, snapshot.expiryAlerts[2].severity)
    }

    @Test
    fun stockMovementAuditFilterFiltersByTypeAndQuery() {
        val m1 = InventoryMovementEntity(
            id = 1,
            productId = 10,
            productName = "Coke 1.5L",
            movementType = "SALE",
            quantityDelta = -2.0,
            stockBefore = 20,
            stockAfter = 18,
            actorUsername = "maria",
            notes = "TX-55",
            timestamp = 1000L
        )
        val m2 = InventoryMovementEntity(
            id = 2,
            productId = 10,
            productName = "Coke 1.5L",
            movementType = "RESTOCK_RECEIVE",
            quantityDelta = 24.0,
            stockBefore = 18,
            stockAfter = 42,
            actorUsername = "admin",
            notes = "Supplier delivery",
            timestamp = 2000L
        )
        val m3 = InventoryMovementEntity(
            id = 3,
            productId = 12,
            productName = "Marlboro Stick",
            movementType = "REPACK_BOM",
            quantityDelta = 20.0,
            stockBefore = 5,
            stockAfter = 25,
            actorUsername = "admin",
            notes = "Opened 1 pack",
            timestamp = 3000L
        )

        val all = listOf(m1, m2, m3)
        assertEquals(listOf(2), StockMovementAuditFilter.filter(all, "", StockMovementFilter.RESTOCK).map { it.id })
        assertEquals(listOf(3), StockMovementAuditFilter.filter(all, "pack", StockMovementFilter.REPACK).map { it.id })
        assertEquals(listOf(1), StockMovementAuditFilter.filter(all, "maria", StockMovementFilter.ALL).map { it.id })
    }

    // --- Pillar 4: Theme Mode & Alert Threshold Preferences ---

    @Test
    fun themeModeAndAlertThresholdPreferencesClampAndFallbackSafely() {
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromPreference("DARK"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromPreference("light"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromPreference(null))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromPreference("UNKNOWN"))

        assertEquals(StoreAlertPreferences.MIN_LOW_STOCK_THRESHOLD, StoreAlertPreferences.clampLowStockThreshold(0))
        assertEquals(StoreAlertPreferences.MAX_LOW_STOCK_THRESHOLD, StoreAlertPreferences.clampLowStockThreshold(500))
        assertEquals(12, StoreAlertPreferences.clampLowStockThreshold(12))

        assertEquals(StoreAlertPreferences.MIN_EXPIRY_WARNING_DAYS, StoreAlertPreferences.clampExpiryWarningDays(-5))
        assertEquals(StoreAlertPreferences.MAX_EXPIRY_WARNING_DAYS, StoreAlertPreferences.clampExpiryWarningDays(999))
        assertEquals(45, StoreAlertPreferences.clampExpiryWarningDays(45))
    }
}
