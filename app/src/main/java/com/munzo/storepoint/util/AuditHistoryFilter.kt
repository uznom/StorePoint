package com.munzo.storepoint.util

import com.munzo.storepoint.data.ReturnTransactionWithItems
import com.munzo.storepoint.data.ShiftReconciliation
import com.munzo.storepoint.data.StorePointRepository

enum class ShiftVarianceFilter(val label: String) {
    ALL("All Shifts"),
    DISCREPANCY("With Variance"),
    BALANCED("Balanced"),
    OVERRIDE("Manager Override")
}

enum class ReturnMethodFilter(val label: String) {
    ALL("All"),
    CASH("Cash"),
    STORE_CREDIT("Store Credit"),
    EXCHANGE("Exchange")
}

data class ShiftAuditSummary(
    val totalShifts: Int,
    val discrepancyCount: Int,
    val overrideCount: Int,
    val netCashVariance: Double,
    val netDigitalVariance: Double
)

data class ReturnAuditSummary(
    val totalReturns: Int,
    val totalRefunded: Double,
    val restockedUnits: Int,
    val damagedUnits: Int
)

/**
 * Pure filtering and aggregation helpers for Admin Shift Z-Reading & Return/Refund history views.
 */
object AuditHistoryFilter {

    fun filterShifts(
        reconciliations: List<ShiftReconciliation>,
        query: String = "",
        varianceFilter: ShiftVarianceFilter = ShiftVarianceFilter.ALL
    ): List<ShiftReconciliation> {
        val q = query.trim().lowercase()
        return reconciliations
            .asSequence()
            .filter { rec ->
                when (varianceFilter) {
                    ShiftVarianceFilter.ALL -> true
                    ShiftVarianceFilter.DISCREPANCY -> rec.hasDiscrepancy
                    ShiftVarianceFilter.BALANCED -> !rec.hasDiscrepancy
                    ShiftVarianceFilter.OVERRIDE -> rec.managerOverrideApproved
                }
            }
            .filter { rec ->
                if (q.isEmpty()) true
                else {
                    rec.cashierUsername.lowercase().contains(q) ||
                        rec.managerUsername.lowercase().contains(q) ||
                        rec.discrepancyReason.lowercase().contains(q) ||
                        "shift #${rec.sessionId}".contains(q) ||
                        "#${rec.sessionId}".contains(q) ||
                        rec.sessionId.toString().contains(q)
                }
            }
            .sortedByDescending { it.timestamp }
            .toList()
    }

    fun summarizeShifts(reconciliations: List<ShiftReconciliation>): ShiftAuditSummary {
        var discrepancies = 0
        var overrides = 0
        var cashVar = 0.0
        var digitalVar = 0.0
        for (rec in reconciliations) {
            if (rec.hasDiscrepancy) discrepancies++
            if (rec.managerOverrideApproved) overrides++
            cashVar += rec.cashVariance
            digitalVar += rec.gcashVariance + rec.mayaVariance + rec.smartLoadVariance + rec.globeLoadVariance
        }
        return ShiftAuditSummary(
            totalShifts = reconciliations.size,
            discrepancyCount = discrepancies,
            overrideCount = overrides,
            netCashVariance = StorePointRepository.roundMoney(cashVar),
            netDigitalVariance = StorePointRepository.roundMoney(digitalVar)
        )
    }

    fun filterReturns(
        returns: List<ReturnTransactionWithItems>,
        query: String = "",
        methodFilter: ReturnMethodFilter = ReturnMethodFilter.ALL
    ): List<ReturnTransactionWithItems> {
        val q = query.trim().lowercase()
        return returns
            .asSequence()
            .filter { entry ->
                val method = entry.returnTransaction.refundMethod.uppercase()
                when (methodFilter) {
                    ReturnMethodFilter.ALL -> true
                    ReturnMethodFilter.CASH -> method == "CASH"
                    ReturnMethodFilter.STORE_CREDIT -> method == "STORE_CREDIT"
                    ReturnMethodFilter.EXCHANGE -> method == "EXCHANGE"
                }
            }
            .filter { entry ->
                if (q.isEmpty()) true
                else {
                    val ret = entry.returnTransaction
                    "#ret-${ret.id}".contains(q) ||
                        "#tx-${ret.originalTransactionId}".contains(q) ||
                        ret.originalTransactionId.toString().contains(q) ||
                        ret.cashierUsername.lowercase().contains(q) ||
                        ret.customerName.lowercase().contains(q) ||
                        ret.returnReason.lowercase().contains(q) ||
                        ret.notes.lowercase().contains(q) ||
                        ret.refundMethod.lowercase().contains(q) ||
                        entry.items.any { it.productName.lowercase().contains(q) }
                }
            }
            .sortedByDescending { it.returnTransaction.timestamp }
            .toList()
    }

    fun summarizeReturns(returns: List<ReturnTransactionWithItems>): ReturnAuditSummary {
        var totalRefunded = 0.0
        var restocked = 0
        var damaged = 0
        for (entry in returns) {
            totalRefunded += entry.returnTransaction.totalRefundAmount
            for (item in entry.items) {
                if (item.restockToInventory) {
                    restocked += item.quantity
                } else {
                    damaged += item.quantity
                }
            }
        }
        return ReturnAuditSummary(
            totalReturns = returns.size,
            totalRefunded = StorePointRepository.roundMoney(totalRefunded),
            restockedUnits = restocked,
            damagedUnits = damaged
        )
    }
}
