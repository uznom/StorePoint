package com.munzo.storepoint

import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.util.DailyDashboardMetricsCalculator
import com.munzo.storepoint.util.StockAlertSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DailyDashboardMetricsTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcTimestamp(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun compute_aggregatesOnlyTodaysActiveSalesAndDeltaVsYesterday() {
        val now = utcTimestamp(2026, Calendar.NOVEMBER, 29, 15, 30)
        val todayMorning = utcTimestamp(2026, Calendar.NOVEMBER, 29, 9, 15)
        val todayNoon = utcTimestamp(2026, Calendar.NOVEMBER, 29, 12, 45)
        val yesterdayAfternoon = utcTimestamp(2026, Calendar.NOVEMBER, 28, 14, 0)

        val transactions = listOf(
            Transaction(
                id = 1,
                timestamp = todayMorning,
                cashierUsername = "admin",
                subtotal = 150.0,
                taxAmount = 0.0,
                totalAmount = 150.0,
                paymentMethod = "CASH",
                cashPaid = 200.0,
                changeAmount = 50.0,
                status = "COMPLETED"
            ),
            Transaction(
                id = 2,
                timestamp = todayNoon,
                cashierUsername = "admin",
                subtotal = 100.0,
                taxAmount = 0.0,
                totalAmount = 100.0,
                paymentMethod = "GCash",
                cashPaid = 100.0,
                changeAmount = 0.0,
                status = "COMPLETED"
            ),
            Transaction(
                id = 3,
                timestamp = todayNoon,
                cashierUsername = "admin",
                subtotal = 999.0,
                taxAmount = 0.0,
                totalAmount = 999.0,
                paymentMethod = "CASH",
                cashPaid = 999.0,
                changeAmount = 0.0,
                status = "VOIDED"
            ),
            Transaction(
                id = 4,
                timestamp = yesterdayAfternoon,
                cashierUsername = "admin",
                subtotal = 200.0,
                taxAmount = 0.0,
                totalAmount = 200.0,
                paymentMethod = "CASH",
                cashPaid = 200.0,
                changeAmount = 0.0,
                status = "COMPLETED"
            )
        )

        val items = listOf(
            TransactionItem(id = 1, transactionId = 1, productId = 10, productName = "Coffee", price = 50.0, quantity = 3, cost = 35.0),
            TransactionItem(id = 2, transactionId = 2, productId = 11, productName = "Sugar", price = 100.0, quantity = 1, cost = 80.0),
            TransactionItem(id = 3, transactionId = 3, productId = 10, productName = "Voided", price = 999.0, quantity = 1, cost = 500.0)
        )

        val snapshot = DailyDashboardMetricsCalculator.compute(
            transactions = transactions,
            transactionItems = items,
            products = emptyList(),
            categories = emptyList(),
            nowMs = now,
            timeZone = utc
        )

        assertEquals(250.0, snapshot.sales.todayGrossSales, 0.001)
        assertEquals(200.0, snapshot.sales.yesterdayGrossSales, 0.001)
        assertEquals(25.0, snapshot.sales.salesDeltaPercent ?: 0.0, 0.001)
        assertEquals(2, snapshot.sales.todayTransactionCount)
        assertEquals(4, snapshot.sales.todayUnitsSold)
        assertEquals(125.0, snapshot.sales.todayAverageTicket, 0.001)
        assertEquals(65.0, snapshot.sales.todayNetProfit, 0.001)
        assertEquals(2, snapshot.sales.paymentBreakdown.size)
        assertEquals("Cash", snapshot.sales.paymentBreakdown[0].channel)
        assertEquals(150.0, snapshot.sales.hourlySales[9].totalSales, 0.001)
        assertEquals(100.0, snapshot.sales.hourlySales[12].totalSales, 0.001)
    }

    @Test
    fun compute_classifiesAndSortsLowStockAlertsIgnoringArchivedAndUntracked() {
        val categories = listOf(
            Category(id = 1, name = "Beverages"),
            Category(id = 2, name = "Snacks")
        )
        val products = listOf(
            Product(id = 1, name = "Soda Can", categoryId = 1, price = 35.0, stockCount = 4, barcode = "111"),
            Product(id = 2, name = "Instant Noodles", categoryId = 2, price = 18.0, stockCount = 0, barcode = "222"),
            Product(id = 3, name = "Bottled Water", categoryId = 1, price = 20.0, stockCount = 2, barcode = "333"),
            Product(id = 4, name = "Rice Sack", categoryId = 2, price = 1200.0, stockCount = 15, barcode = "444"),
            Product(id = 5, name = "Archived Zero", categoryId = 2, price = 10.0, stockCount = 0, barcode = "555", isArchived = true),
            Product(id = 6, name = "Digital Load", categoryId = 1, price = 50.0, stockCount = 0, barcode = "666", trackInventory = false)
        )

        val snapshot = DailyDashboardMetricsCalculator.compute(
            transactions = emptyList(),
            transactionItems = emptyList(),
            products = products,
            categories = categories,
            lowStockThreshold = 5
        )

        assertNull(snapshot.sales.salesDeltaPercent)
        assertEquals(4, snapshot.totalTrackedProducts)
        assertEquals(1, snapshot.healthyStockCount)
        assertEquals(1, snapshot.outOfStockCount)
        assertEquals(2, snapshot.lowStockCount)
        assertEquals(3, snapshot.lowStockAlerts.size)

        // Severity order: OUT_OF_STOCK -> CRITICAL -> LOW
        assertEquals("Instant Noodles", snapshot.lowStockAlerts[0].product.name)
        assertEquals(StockAlertSeverity.OUT_OF_STOCK, snapshot.lowStockAlerts[0].severity)
        assertEquals("Snacks", snapshot.lowStockAlerts[0].categoryName)

        assertEquals("Bottled Water", snapshot.lowStockAlerts[1].product.name)
        assertEquals(StockAlertSeverity.CRITICAL, snapshot.lowStockAlerts[1].severity)
        assertEquals("Beverages", snapshot.lowStockAlerts[1].categoryName)

        assertEquals("Soda Can", snapshot.lowStockAlerts[2].product.name)
        assertEquals(StockAlertSeverity.LOW, snapshot.lowStockAlerts[2].severity)
    }
}
