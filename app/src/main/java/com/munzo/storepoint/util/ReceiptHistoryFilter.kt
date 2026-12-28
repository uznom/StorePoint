package com.munzo.storepoint.util

import com.munzo.storepoint.data.Transaction
import java.util.Calendar
import java.util.TimeZone

enum class ReceiptDateRange(val label: String) {
    TODAY("Today"),
    LAST_7_DAYS("7 Days"),
    LAST_30_DAYS("30 Days"),
    ALL("All Time")
}

enum class ReceiptStatusFilter(val label: String) {
    ALL("All"),
    COMPLETED("Completed"),
    REFUNDED("Refunded"),
    VOIDED("Voided")
}

/**
 * Pure-Kotlin searchable receipt history filter engine for both Cashier and Admin views.
 */
object ReceiptHistoryFilter {

    fun filter(
        transactions: List<Transaction>,
        query: String,
        dateRange: ReceiptDateRange,
        statusFilter: ReceiptStatusFilter,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<Transaction> {
        val minTimestamp = resolveMinTimestamp(dateRange, nowMs, timeZone)
        val trimmedQuery = query.trim().lowercase()
        val numericIdQuery = trimmedQuery.removePrefix("#").removePrefix("tx-").removePrefix("tx")

        return transactions
            .asSequence()
            .filter { tx -> minTimestamp == null || tx.timestamp >= minTimestamp }
            .filter { tx -> matchesStatus(tx.status, statusFilter) }
            .filter { tx ->
                if (trimmedQuery.isEmpty()) {
                    true
                } else {
                    tx.id.toString() == numericIdQuery ||
                        "tx-${tx.id}".contains(trimmedQuery) ||
                        "#${tx.id}".contains(trimmedQuery) ||
                        tx.customerName.lowercase().contains(trimmedQuery) ||
                        tx.cashierUsername.lowercase().contains(trimmedQuery) ||
                        tx.paymentMethod.lowercase().contains(trimmedQuery) ||
                        tx.seniorPwdName.lowercase().contains(trimmedQuery) ||
                        tx.seniorPwdId.lowercase().contains(trimmedQuery) ||
                        tx.discountType.lowercase().contains(trimmedQuery)
                }
            }
            .sortedByDescending { it.timestamp }
            .toList()
    }

    private fun resolveMinTimestamp(
        dateRange: ReceiptDateRange,
        nowMs: Long,
        timeZone: TimeZone
    ): Long? {
        if (dateRange == ReceiptDateRange.ALL) return null
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (dateRange) {
            ReceiptDateRange.TODAY -> Unit
            ReceiptDateRange.LAST_7_DAYS -> cal.add(Calendar.DAY_OF_YEAR, -6)
            ReceiptDateRange.LAST_30_DAYS -> cal.add(Calendar.DAY_OF_YEAR, -29)
            ReceiptDateRange.ALL -> return null
        }
        return cal.timeInMillis
    }

    private fun matchesStatus(status: String, filter: ReceiptStatusFilter): Boolean {
        val norm = status.trim().uppercase()
        return when (filter) {
            ReceiptStatusFilter.ALL -> true
            ReceiptStatusFilter.COMPLETED -> norm == "COMPLETED" || norm.isEmpty()
            ReceiptStatusFilter.REFUNDED -> norm == "REFUNDED" || norm == "PARTIALLY_REFUNDED"
            ReceiptStatusFilter.VOIDED -> norm == "VOIDED" || norm == "CANCELLED"
        }
    }
}
