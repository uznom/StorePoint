package com.munzo.storepoint.util

import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import java.util.Calendar
import java.util.TimeZone

enum class StockAlertSeverity {
    OUT_OF_STOCK,
    CRITICAL,
    LOW
}

enum class ExpiryAlertSeverity {
    EXPIRED,
    URGENT_7D,
    SOON
}

data class PaymentChannelTotal(
    val channel: String,
    val amount: Double,
    val transactionCount: Int,
    val shareFraction: Float
)

data class HourlySalesBucket(
    val hourOfDay: Int,
    val totalSales: Double,
    val orderCount: Int
)

data class DailySalesSummary(
    val todayGrossSales: Double,
    val todayNetProfit: Double,
    val todayTransactionCount: Int,
    val todayUnitsSold: Int,
    val todayAverageTicket: Double,
    val yesterdayGrossSales: Double,
    val salesDeltaPercent: Double?,
    val paymentBreakdown: List<PaymentChannelTotal>,
    val hourlySales: List<HourlySalesBucket>
)

data class LowStockAlertItem(
    val product: Product,
    val categoryName: String,
    val severity: StockAlertSeverity,
    val fillRatio: Float
)

data class ExpiryAlertItem(
    val product: Product,
    val categoryName: String,
    val expirationDate: String,
    val daysUntilExpiry: Int,
    val severity: ExpiryAlertSeverity
)

data class DailyDashboardSnapshot(
    val sales: DailySalesSummary,
    val lowStockAlerts: List<LowStockAlertItem>,
    val outOfStockCount: Int,
    val lowStockCount: Int,
    val totalTrackedProducts: Int,
    val healthyStockCount: Int,
    val expiryAlerts: List<ExpiryAlertItem> = emptyList(),
    val expiredProductCount: Int = 0,
    val expiringSoonCount: Int = 0
)

/**
 * Deterministic calculator for the Main Dashboard's daily sales totals, low-stock alerts,
 * and proactive product expiration alerts.
 * Pure Kotlin (no Android framework dependencies) so it can be unit-tested directly on the JVM.
 */
object DailyDashboardMetricsCalculator {

    const val DEFAULT_LOW_STOCK_THRESHOLD = 5
    const val CRITICAL_STOCK_THRESHOLD = 2
    const val DEFAULT_EXPIRY_WARNING_DAYS = 30
    const val URGENT_EXPIRY_DAYS = 7
    private const val MILLIS_PER_DAY = 86_400_000L

    private val EXCLUDED_STATUSES = setOf("VOIDED", "CANCELLED", "REFUNDED")
    private val ISO_DATE_REGEX = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")
    private val SLASH_DATE_REGEX = Regex("""^(\d{1,2})/(\d{1,2})/(\d{4})$""")

    fun compute(
        transactions: List<Transaction>,
        transactionItems: List<TransactionItem>,
        products: List<Product>,
        categories: List<Category>,
        lowStockThreshold: Int = DEFAULT_LOW_STOCK_THRESHOLD,
        expiryWarningDays: Int = DEFAULT_EXPIRY_WARNING_DAYS,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        returns: List<ReturnTransaction> = emptyList()
    ): DailyDashboardSnapshot {
        val threshold = lowStockThreshold.coerceAtLeast(1)
        val expiryWindow = expiryWarningDays.coerceAtLeast(1)

        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStartMs = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrowStartMs = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -2)
        val yesterdayStartMs = cal.timeInMillis

        val activeSales = transactions.filter { tx ->
            tx.status.uppercase() !in EXCLUDED_STATUSES
        }

        val todaySales = activeSales.filter { it.timestamp in todayStartMs until tomorrowStartMs }
        val yesterdaySales = activeSales.filter { it.timestamp in yesterdayStartMs until todayStartMs }

        val todaySaleIds = todaySales.mapTo(HashSet()) { it.id }
        val yesterdaySaleIds = yesterdaySales.mapTo(HashSet()) { it.id }

        // Deduct partial refunds only for active (non-excluded) transactions so fully REFUNDED
        // orders (already excluded via EXCLUDED_STATUSES) are never double-subtracted.
        val todayPartialRefundsByTx = mutableMapOf<Int, Double>()
        val yesterdayPartialRefundsByTx = mutableMapOf<Int, Double>()
        for (ret in returns) {
            val refundAmt = ret.totalRefundAmount.coerceAtLeast(0.0)
            if (refundAmt <= 0.0) continue
            if (ret.originalTransactionId in todaySaleIds) {
                todayPartialRefundsByTx[ret.originalTransactionId] = StorePointRepository.roundMoney(
                    (todayPartialRefundsByTx[ret.originalTransactionId] ?: 0.0) + refundAmt
                )
            } else if (ret.originalTransactionId in yesterdaySaleIds) {
                yesterdayPartialRefundsByTx[ret.originalTransactionId] = StorePointRepository.roundMoney(
                    (yesterdayPartialRefundsByTx[ret.originalTransactionId] ?: 0.0) + refundAmt
                )
            }
        }

        val todayGross = StorePointRepository.roundMoney(
            todaySales.sumOf { tx ->
                (tx.totalAmount - (todayPartialRefundsByTx[tx.id] ?: 0.0)).coerceAtLeast(0.0)
            }
        )
        val yesterdayGross = StorePointRepository.roundMoney(
            yesterdaySales.sumOf { tx ->
                (tx.totalAmount - (yesterdayPartialRefundsByTx[tx.id] ?: 0.0)).coerceAtLeast(0.0)
            }
        )
        val todayOrderCount = todaySales.size
        val avgTicket = if (todayOrderCount > 0) {
            StorePointRepository.roundMoney(todayGross / todayOrderCount)
        } else {
            0.0
        }

        val todayItems = transactionItems.filter { it.transactionId in todaySaleIds }
        val todayItemsByTx = todayItems.groupBy { it.transactionId }
        val todayUnits = todayItems.sumOf { it.quantity.coerceAtLeast(0) }
        val todayProfit = StorePointRepository.roundMoney(
            todaySales.sumOf { tx ->
                val txItems = todayItemsByTx[tx.id].orEmpty()
                if (txItems.isEmpty()) {
                    0.0
                } else {
                    val lineRevenue = StorePointRepository.roundMoney(txItems.sumOf { it.price * it.quantity })
                    val lineCost = StorePointRepository.roundMoney(txItems.sumOf { it.cost * it.quantity })
                    val orderLevelReduction = (lineRevenue - tx.totalAmount).coerceAtLeast(0.0)
                    val preRefundProfit = (lineRevenue - lineCost) - orderLevelReduction
                    val partialRefund = (todayPartialRefundsByTx[tx.id] ?: 0.0).coerceIn(0.0, tx.totalAmount.coerceAtLeast(0.0))
                    val netTxProfit = if (partialRefund > 0.0 && tx.totalAmount > 0.0) {
                        val retainedRatio = ((tx.totalAmount - partialRefund) / tx.totalAmount).coerceIn(0.0, 1.0)
                        preRefundProfit * retainedRatio
                    } else {
                        preRefundProfit
                    }
                    netTxProfit
                }
            }
        )

        val salesDeltaPercent = if (yesterdayGross > 0.0) {
            StorePointRepository.roundMoney(((todayGross - yesterdayGross) / yesterdayGross) * 100.0)
        } else {
            null
        }

        val channelAmounts = mutableMapOf<String, Double>()
        val channelCounts = mutableMapOf<String, Int>()
        for (tx in todaySales) {
            val partialRefund = (todayPartialRefundsByTx[tx.id] ?: 0.0).coerceIn(0.0, tx.totalAmount.coerceAtLeast(0.0))
            val netTxAmount = StorePointRepository.roundMoney((tx.totalAmount - partialRefund).coerceAtLeast(0.0))
            val normalizedMethod = tx.paymentMethod.trim().uppercase()
            if (normalizedMethod.startsWith("SPLIT")) {
                val rawCash = StorePointRepository.roundMoney((tx.cashPaid - tx.changeAmount).coerceIn(0.0, tx.totalAmount))
                val rawSecondary = StorePointRepository.roundMoney((tx.totalAmount - rawCash).coerceAtLeast(0.0))
                val retainedRatio = if (tx.totalAmount > 0.0) netTxAmount / tx.totalAmount else 0.0
                val netCash = StorePointRepository.roundMoney(rawCash * retainedRatio)
                val netSecondary = StorePointRepository.roundMoney(rawSecondary * retainedRatio)
                if (netCash > 0.0) {
                    channelAmounts["Cash"] = StorePointRepository.roundMoney((channelAmounts["Cash"] ?: 0.0) + netCash)
                    channelCounts["Cash"] = (channelCounts["Cash"] ?: 0) + 1
                }
                if (netSecondary > 0.0) {
                    val secondaryChannel = normalizePaymentChannel(tx.paymentMethod)
                    channelAmounts[secondaryChannel] = StorePointRepository.roundMoney(
                        (channelAmounts[secondaryChannel] ?: 0.0) + netSecondary
                    )
                    channelCounts[secondaryChannel] = (channelCounts[secondaryChannel] ?: 0) + 1
                }
            } else {
                val channel = normalizePaymentChannel(tx.paymentMethod)
                channelAmounts[channel] = StorePointRepository.roundMoney((channelAmounts[channel] ?: 0.0) + netTxAmount)
                channelCounts[channel] = (channelCounts[channel] ?: 0) + 1
            }
        }
        val channelTotals = channelAmounts.entries
            .map { (channel, sum) ->
                val share = if (todayGross > 0.0) (sum / todayGross).toFloat().coerceIn(0f, 1f) else 0f
                PaymentChannelTotal(
                    channel = channel,
                    amount = sum,
                    transactionCount = channelCounts[channel] ?: 0,
                    shareFraction = share
                )
            }
            .sortedByDescending { it.amount }

        val hourlyTotals = DoubleArray(24)
        val hourlyCounts = IntArray(24)
        val hourCal = Calendar.getInstance(timeZone)
        todaySales.forEach { tx ->
            val partialRefund = (todayPartialRefundsByTx[tx.id] ?: 0.0).coerceIn(0.0, tx.totalAmount.coerceAtLeast(0.0))
            val netTxAmount = StorePointRepository.roundMoney((tx.totalAmount - partialRefund).coerceAtLeast(0.0))
            hourCal.timeInMillis = tx.timestamp
            val hour = hourCal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            hourlyTotals[hour] = StorePointRepository.roundMoney(hourlyTotals[hour] + netTxAmount)
            hourlyCounts[hour] += 1
        }
        val hourlyBuckets = (0 until 24).map { hour ->
            HourlySalesBucket(
                hourOfDay = hour,
                totalSales = hourlyTotals[hour],
                orderCount = hourlyCounts[hour]
            )
        }

        val categoryNameById = categories.associate { it.id to it.name }
        val activeProducts = products.filter { !it.isArchived }
        val trackedProducts = activeProducts.filter { it.trackInventory }
        val alerts = trackedProducts
            .filter { it.stockCount <= threshold }
            .map { product ->
                val severity = when {
                    product.stockCount <= 0 -> StockAlertSeverity.OUT_OF_STOCK
                    product.stockCount <= CRITICAL_STOCK_THRESHOLD -> StockAlertSeverity.CRITICAL
                    else -> StockAlertSeverity.LOW
                }
                val ratio = (product.stockCount.coerceAtLeast(0).toFloat() / threshold.toFloat())
                    .coerceIn(0f, 1f)
                LowStockAlertItem(
                    product = product,
                    categoryName = categoryNameById[product.categoryId] ?: "Uncategorized",
                    severity = severity,
                    fillRatio = ratio
                )
            }
            .sortedWith(
                compareBy<LowStockAlertItem>(
                    { it.severity.ordinal },
                    { it.product.stockCount },
                    { it.product.name.lowercase() }
                )
            )

        val outOfStockCount = alerts.count { it.severity == StockAlertSeverity.OUT_OF_STOCK }
        val lowStockCount = alerts.size - outOfStockCount
        val healthyCount = (trackedProducts.size - alerts.size).coerceAtLeast(0)

        // Proactive expiration alerts (perishable items within warning window or already expired)
        val expiryAlerts = activeProducts
            .mapNotNull { product ->
                val rawDate = product.expirationDate?.trim().orEmpty()
                if (rawDate.isEmpty()) return@mapNotNull null
                val expiryStartMs = parseExpirationDateStartMs(rawDate, timeZone) ?: return@mapNotNull null
                val daysUntil = ((expiryStartMs - todayStartMs) / MILLIS_PER_DAY).toInt()
                if (daysUntil > expiryWindow) return@mapNotNull null
                val severity = when {
                    daysUntil < 0 -> ExpiryAlertSeverity.EXPIRED
                    daysUntil <= URGENT_EXPIRY_DAYS -> ExpiryAlertSeverity.URGENT_7D
                    else -> ExpiryAlertSeverity.SOON
                }
                ExpiryAlertItem(
                    product = product,
                    categoryName = categoryNameById[product.categoryId] ?: "Uncategorized",
                    expirationDate = rawDate,
                    daysUntilExpiry = daysUntil,
                    severity = severity
                )
            }
            .sortedWith(
                compareBy<ExpiryAlertItem>(
                    { it.daysUntilExpiry },
                    { it.product.name.lowercase() }
                )
            )

        val expiredCount = expiryAlerts.count { it.severity == ExpiryAlertSeverity.EXPIRED }
        val expiringSoonCount = expiryAlerts.size - expiredCount

        return DailyDashboardSnapshot(
            sales = DailySalesSummary(
                todayGrossSales = todayGross,
                todayNetProfit = todayProfit,
                todayTransactionCount = todayOrderCount,
                todayUnitsSold = todayUnits,
                todayAverageTicket = avgTicket,
                yesterdayGrossSales = yesterdayGross,
                salesDeltaPercent = salesDeltaPercent,
                paymentBreakdown = channelTotals,
                hourlySales = hourlyBuckets
            ),
            lowStockAlerts = alerts,
            outOfStockCount = outOfStockCount,
            lowStockCount = lowStockCount,
            totalTrackedProducts = trackedProducts.size,
            healthyStockCount = healthyCount,
            expiryAlerts = expiryAlerts,
            expiredProductCount = expiredCount,
            expiringSoonCount = expiringSoonCount
        )
    }

    /**
     * Parses YYYY-MM-DD or MM/DD/YYYY product expiration dates into midnight local epoch millis.
     */
    fun parseExpirationDateStartMs(rawDate: String, timeZone: TimeZone = TimeZone.getDefault()): Long? {
        val trimmed = rawDate.trim()
        val isoMatch = ISO_DATE_REGEX.matchEntire(trimmed)
        val slashMatch = if (isoMatch == null) SLASH_DATE_REGEX.matchEntire(trimmed) else null
        val (year, month, day) = when {
            isoMatch != null -> {
                val m = isoMatch.groupValues
                Triple(m[1].toInt(), m[2].toInt(), m[3].toInt())
            }
            slashMatch != null -> {
                val m = slashMatch.groupValues
                Triple(m[3].toInt(), m[1].toInt(), m[2].toInt())
            }
            else -> return null
        }
        if (month !in 1..12 || day !in 1..31 || year !in 2000..2100) return null
        return Calendar.getInstance(timeZone).apply {
            isLenient = false
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            try {
                timeInMillis
            } catch (_: IllegalArgumentException) {
                return null
            }
        }.timeInMillis
    }

    private fun normalizePaymentChannel(raw: String): String {
        val normalized = raw.trim().uppercase()
        return when {
            normalized.contains("GCASH") -> "GCash"
            normalized.contains("MAYA") -> "Maya"
            normalized.contains("CARD") -> "Card"
            normalized.contains("CREDIT") || normalized.contains("SUKI") || normalized.contains("UTANG") -> "Suki Credit"
            normalized.isBlank() || normalized == "CASH" -> "Cash"
            else -> raw.trim().replaceFirstChar { it.uppercase() }
        }
    }
}
