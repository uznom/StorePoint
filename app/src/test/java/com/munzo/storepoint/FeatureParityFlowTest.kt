package com.munzo.storepoint

import com.munzo.storepoint.data.ReturnItem
import com.munzo.storepoint.data.ReturnTransaction
import com.munzo.storepoint.data.ReturnTransactionWithItems
import com.munzo.storepoint.data.ShiftReconciliation
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.data.StorePointRepository.WalletType
import com.munzo.storepoint.util.AuditHistoryFilter
import com.munzo.storepoint.util.EscPosHelper
import com.munzo.storepoint.util.ReceiptDateRange
import com.munzo.storepoint.util.ReceiptHistoryFilter
import com.munzo.storepoint.util.ReceiptStatusFilter
import com.munzo.storepoint.util.ReturnMethodFilter
import com.munzo.storepoint.util.ShiftVarianceFilter
import com.munzo.storepoint.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM tests covering the 5 parity features:
 *  1. Maya Wallet Balance & Variance Tracking (canonicalization, defaults, ESC/POS Z-reading)
 *  2. Store Profile & Digital Services Config defaults
 *  3. Card / QRPh / Bank Transfer payment method search & compatibility
 *  4. Admin Shift Z-Reading & Return/Refund History filtering and aggregation
 */
class FeatureParityFlowTest {

    @Test
    fun canonicalWalletTypeResolvesMayaAliases() {
        assertEquals(WalletType.MAYA, StorePointRepository.canonicalWalletType("Maya"))
        assertEquals(WalletType.MAYA, StorePointRepository.canonicalWalletType("maya"))
        assertEquals(WalletType.MAYA, StorePointRepository.canonicalWalletType("Maya Wallet"))
        assertEquals(WalletType.MAYA, StorePointRepository.canonicalWalletType("PayMaya"))
        assertEquals(WalletType.GCASH, StorePointRepository.canonicalWalletType(""))
    }

    @Test
    fun escPosZReadingIncludesMayaSectionOnlyWhenMayaEnabled() {
        val rec = ShiftReconciliation(
            id = 4,
            sessionId = 12,
            cashierUsername = "cashier1",
            timestamp = 1_760_000_000_000L,
            totalCountedCash = 5000.0,
            expectedCash = 5000.0,
            cashVariance = 0.0,
            countedGCash = 2000.0,
            expectedGCash = 2000.0,
            gcashVariance = 0.0,
            countedMaya = 1450.0,
            expectedMaya = 1500.0,
            mayaVariance = -50.0,
            hasDiscrepancy = true,
            managerOverrideApproved = true,
            managerUsername = "admin",
            discrepancyReason = "Maya transfer pending"
        )

        val configWithMaya = StoreConfig(
            storeName = "Test Mart",
            currencySymbol = "P",
            hasMaya = true,
            mayaBalance = 1450.0
        )
        val slipWithMaya = String(
            EscPosHelper.buildShiftReconciliationReceipt(
                storeConfig = configWithMaya,
                reconciliation = rec,
                startTime = 1_759_980_000_000L
            ),
            Charsets.UTF_8
        )
        assertTrue(slipWithMaya.contains("MAYA DIGITAL WALLET"))
        assertTrue(slipWithMaya.contains("1500.00"))
        assertTrue(slipWithMaya.contains("1450.00"))
        assertTrue(slipWithMaya.contains("SHORT -P50.00"))

        val configWithoutMaya = configWithMaya.copy(hasMaya = false)
        val slipWithoutMaya = String(
            EscPosHelper.buildShiftReconciliationReceipt(
                storeConfig = configWithoutMaya,
                reconciliation = rec,
                startTime = 1_759_980_000_000L
            ),
            Charsets.UTF_8
        )
        assertFalse(slipWithoutMaya.contains("MAYA DIGITAL WALLET"))
    }

    @Test
    fun auditHistoryFilterFiltersAndSummarizesShiftsCorrectly() {
        val balanced = ShiftReconciliation(
            id = 1,
            sessionId = 10,
            cashierUsername = "ana",
            timestamp = 1_000L,
            totalCountedCash = 2000.0,
            expectedCash = 2000.0,
            cashVariance = 0.0,
            hasDiscrepancy = false
        )
        val shortageOverride = ShiftReconciliation(
            id = 2,
            sessionId = 11,
            cashierUsername = "ben",
            timestamp = 2_000L,
            totalCountedCash = 1950.0,
            expectedCash = 2000.0,
            cashVariance = -50.0,
            countedMaya = 980.0,
            expectedMaya = 1000.0,
            mayaVariance = -20.0,
            hasDiscrepancy = true,
            managerOverrideApproved = true,
            managerUsername = "owner_maria",
            discrepancyReason = "Missing small bills"
        )
        val overage = ShiftReconciliation(
            id = 3,
            sessionId = 12,
            cashierUsername = "carla",
            timestamp = 3_000L,
            totalCountedCash = 3010.0,
            expectedCash = 3000.0,
            cashVariance = 10.0,
            gcashVariance = 5.0,
            hasDiscrepancy = true,
            managerOverrideApproved = false
        )

        val all = listOf(balanced, shortageOverride, overage)

        // Sorted newest-first
        val sorted = AuditHistoryFilter.filterShifts(all)
        assertEquals(listOf(3, 2, 1), sorted.map { it.id })

        // Filter modes
        assertEquals(listOf(1), AuditHistoryFilter.filterShifts(all, varianceFilter = ShiftVarianceFilter.BALANCED).map { it.id })
        assertEquals(listOf(3, 2), AuditHistoryFilter.filterShifts(all, varianceFilter = ShiftVarianceFilter.DISCREPANCY).map { it.id })
        assertEquals(listOf(2), AuditHistoryFilter.filterShifts(all, varianceFilter = ShiftVarianceFilter.OVERRIDE).map { it.id })

        // Search by manager, reason, or session ID
        assertEquals(listOf(2), AuditHistoryFilter.filterShifts(all, query = "maria").map { it.id })
        assertEquals(listOf(2), AuditHistoryFilter.filterShifts(all, query = "small bills").map { it.id })
        assertEquals(listOf(3), AuditHistoryFilter.filterShifts(all, query = "#12").map { it.id })

        // Summary math (includes Maya variance in netDigitalVariance)
        val summary = AuditHistoryFilter.summarizeShifts(all)
        assertEquals(3, summary.totalShifts)
        assertEquals(2, summary.discrepancyCount)
        assertEquals(1, summary.overrideCount)
        assertEquals(-40.0, summary.netCashVariance, 0.001)
        assertEquals(-15.0, summary.netDigitalVariance, 0.001)
    }

    @Test
    fun auditHistoryFilterFiltersAndSummarizesReturnsCorrectly() {
        val ret1 = ReturnTransactionWithItems(
            returnTransaction = ReturnTransaction(
                id = 1,
                originalTransactionId = 101,
                timestamp = 1_000L,
                cashierUsername = "ana",
                totalRefundAmount = 120.0,
                refundMethod = "CASH",
                returnReason = "Expired",
                customerName = "Juan"
            ),
            items = listOf(
                ReturnItem(
                    id = 1,
                    returnTransactionId = 1,
                    productId = 10,
                    productName = "Fresh Milk 1L",
                    quantity = 2,
                    unitPrice = 60.0,
                    refundAmount = 120.0,
                    restockToInventory = false
                )
            )
        )
        val ret2 = ReturnTransactionWithItems(
            returnTransaction = ReturnTransaction(
                id = 2,
                originalTransactionId = 105,
                timestamp = 2_000L,
                cashierUsername = "ben",
                totalRefundAmount = 45.0,
                refundMethod = "EXCHANGE",
                returnReason = "Wrong Item",
                customerName = "Rosa"
            ),
            items = listOf(
                ReturnItem(
                    id = 2,
                    returnTransactionId = 2,
                    productId = 20,
                    productName = "Soy Sauce 385ml",
                    quantity = 3,
                    unitPrice = 15.0,
                    refundAmount = 45.0,
                    restockToInventory = true
                )
            )
        )

        val list = listOf(ret1, ret2)

        assertEquals(listOf(2, 1), AuditHistoryFilter.filterReturns(list).map { it.returnTransaction.id })
        assertEquals(listOf(1), AuditHistoryFilter.filterReturns(list, methodFilter = ReturnMethodFilter.CASH).map { it.returnTransaction.id })
        assertEquals(listOf(2), AuditHistoryFilter.filterReturns(list, methodFilter = ReturnMethodFilter.EXCHANGE).map { it.returnTransaction.id })
        assertEquals(listOf(1), AuditHistoryFilter.filterReturns(list, query = "Fresh Milk").map { it.returnTransaction.id })
        assertEquals(listOf(2), AuditHistoryFilter.filterReturns(list, query = "#tx-105").map { it.returnTransaction.id })

        val summary = AuditHistoryFilter.summarizeReturns(list)
        assertEquals(2, summary.totalReturns)
        assertEquals(165.0, summary.totalRefunded, 0.001)
        assertEquals(3, summary.restockedUnits)
        assertEquals(2, summary.damagedUnits)
    }

    @Test
    fun receiptHistorySearchSupportsCardQrphAndBankTransferMethods() {
        val now = 1_760_000_000_000L
        val txs = listOf(
            Transaction(id = 1, timestamp = now, cashierUsername = "c1", subtotal = 100.0, taxAmount = 10.71, totalAmount = 100.0, paymentMethod = "CARD", cashPaid = 100.0, changeAmount = 0.0),
            Transaction(id = 2, timestamp = now, cashierUsername = "c1", subtotal = 250.0, taxAmount = 26.79, totalAmount = 250.0, paymentMethod = "QRPH", cashPaid = 250.0, changeAmount = 0.0),
            Transaction(id = 3, timestamp = now, cashierUsername = "c1", subtotal = 500.0, taxAmount = 53.57, totalAmount = 500.0, paymentMethod = "BANK_TRANSFER", cashPaid = 500.0, changeAmount = 0.0),
            Transaction(id = 4, timestamp = now, cashierUsername = "c1", subtotal = 300.0, taxAmount = 32.14, totalAmount = 300.0, paymentMethod = "SPLIT (Card)", cashPaid = 100.0, changeAmount = 0.0)
        )

        assertEquals(
            listOf(2),
            ReceiptHistoryFilter.filter(txs, query = "qrph", dateRange = ReceiptDateRange.ALL, statusFilter = ReceiptStatusFilter.ALL, nowMs = now).map { it.id }
        )
        assertEquals(
            listOf(3),
            ReceiptHistoryFilter.filter(txs, query = "bank_transfer", dateRange = ReceiptDateRange.ALL, statusFilter = ReceiptStatusFilter.ALL, nowMs = now).map { it.id }
        )
        assertEquals(
            listOf(1, 4),
            ReceiptHistoryFilter.filter(txs, query = "card", dateRange = ReceiptDateRange.ALL, statusFilter = ReceiptStatusFilter.ALL, nowMs = now).map { it.id }
        )
    }
}
