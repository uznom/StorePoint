package com.munzo.storepoint.domain

import com.munzo.storepoint.data.CashierSession
import com.munzo.storepoint.data.StoreConfig
import com.munzo.storepoint.data.StorePointRepository

/**
 * Session-scoped reconciliation summary computed directly from targeted SQLite queries
 * (`timestamp >= session.startTime` and `sessionId = session.id`) without loading full
 * lifetime transaction or wallet tables into UI memory.
 */
data class ShiftCloseSummary(
    val startingFloat: Double,
    val cashSales: Double,
    val cashIn: Double,
    val cashOut: Double,
    val cashRefunds: Double,
    val expectedCash: Double,
    val expectedGCash: Double,
    val gcashStartingBalance: Double,
    val gcashInflow: Double,
    val gcashDisbursed: Double,
    val expectedMaya: Double,
    val mayaStartingBalance: Double,
    val mayaInflow: Double,
    val mayaDisbursed: Double,
    val expectedSmartLoad: Double,
    val smartStartingBalance: Double,
    val smartReloadSales: Double,
    val expectedGlobeLoad: Double,
    val globeStartingBalance: Double,
    val globeReloadSales: Double
)

/**
 * Cohesive domain coordinator for cashier shift open/close orchestration across all
 * four digital wallets (GCash, Maya, Smart Load, Globe Load) plus physical cash drawer.
 */
class ShiftWalletCoordinator(
    private val repository: StorePointRepository
) {
    suspend fun computeShiftCloseSummary(
        session: CashierSession,
        storeConfig: StoreConfig?
    ): ShiftCloseSummary {
        val cfg = storeConfig ?: repository.getStoreConfigSync()
        val sessionTransactions = repository.getTransactionsSinceSync(session.startTime)
            .filter { !it.status.equals("VOIDED", ignoreCase = true) && !it.status.equals("CANCELLED", ignoreCase = true) }
        val sessionDrawerTx = repository.getDrawerTransactionsBySessionSync(session.id)
        val sessionWalletEntries = repository.getWalletEntriesSinceSync(session.startTime)

        val startingFloat = StorePointRepository.roundMoney(session.startingCash)
        val cashSales = StorePointRepository.roundMoney(
            sessionTransactions.sumOf {
                when {
                    it.paymentMethod.equals("CASH", ignoreCase = true) -> it.totalAmount
                    it.paymentMethod.startsWith("SPLIT", ignoreCase = true) ->
                        StorePointRepository.roundMoney((it.cashPaid - it.changeAmount).coerceIn(0.0, it.totalAmount))
                    else -> 0.0
                }
            }
        )
        val cashIn = StorePointRepository.roundMoney(
            sessionDrawerTx.filter { it.amount > 0.0 }.sumOf { it.amount }
        )
        val cashOut = StorePointRepository.roundMoney(
            sessionDrawerTx.filter {
                it.amount < 0.0 && !it.reason.startsWith("Refund", ignoreCase = true) && !it.type.equals("REFUND", ignoreCase = true)
            }.sumOf { -it.amount }
        )
        val cashRefunds = StorePointRepository.roundMoney(
            sessionDrawerTx.filter {
                it.amount < 0.0 && (it.reason.startsWith("Refund", ignoreCase = true) || it.type.equals("REFUND", ignoreCase = true))
            }.sumOf { -it.amount }
        )
        val expectedCash = StorePointRepository.roundMoney(
            startingFloat + cashSales + cashIn - cashOut - cashRefunds
        )

        val gcashEntries = sessionWalletEntries.filter { it.walletType == StorePointRepository.WalletType.GCASH }
        val gcashInflow = StorePointRepository.roundMoney(gcashEntries.filter { it.delta > 0.0 }.sumOf { it.delta })
        val gcashDisbursed = StorePointRepository.roundMoney(gcashEntries.filter { it.delta < 0.0 }.sumOf { -it.delta })
        val expectedGCash = StorePointRepository.roundMoney(cfg?.gcashBalance ?: 0.0)
        val gcashStartingBalance = StorePointRepository.roundMoney(expectedGCash - gcashInflow + gcashDisbursed)

        val mayaEntries = sessionWalletEntries.filter { it.walletType == StorePointRepository.WalletType.MAYA }
        val mayaInflow = StorePointRepository.roundMoney(mayaEntries.filter { it.delta > 0.0 }.sumOf { it.delta })
        val mayaDisbursed = StorePointRepository.roundMoney(mayaEntries.filter { it.delta < 0.0 }.sumOf { -it.delta })
        val expectedMaya = StorePointRepository.roundMoney(cfg?.mayaBalance ?: 0.0)
        val mayaStartingBalance = StorePointRepository.roundMoney(expectedMaya - mayaInflow + mayaDisbursed)

        val smartEntries = sessionWalletEntries.filter { it.walletType == StorePointRepository.WalletType.SMART }
        val smartInflow = StorePointRepository.roundMoney(smartEntries.filter { it.delta > 0.0 }.sumOf { it.delta })
        val smartReloadSales = StorePointRepository.roundMoney(smartEntries.filter { it.delta < 0.0 }.sumOf { -it.delta })
        val expectedSmartLoad = StorePointRepository.roundMoney(cfg?.smartLoadBalance ?: 0.0)
        val smartStartingBalance = StorePointRepository.roundMoney(expectedSmartLoad - smartInflow + smartReloadSales)

        val globeEntries = sessionWalletEntries.filter { it.walletType == StorePointRepository.WalletType.GLOBE }
        val globeInflow = StorePointRepository.roundMoney(globeEntries.filter { it.delta > 0.0 }.sumOf { it.delta })
        val globeReloadSales = StorePointRepository.roundMoney(globeEntries.filter { it.delta < 0.0 }.sumOf { -it.delta })
        val expectedGlobeLoad = StorePointRepository.roundMoney(cfg?.globeLoadBalance ?: 0.0)
        val globeStartingBalance = StorePointRepository.roundMoney(expectedGlobeLoad - globeInflow + globeReloadSales)

        return ShiftCloseSummary(
            startingFloat = startingFloat,
            cashSales = cashSales,
            cashIn = cashIn,
            cashOut = cashOut,
            cashRefunds = cashRefunds,
            expectedCash = expectedCash,
            expectedGCash = expectedGCash,
            gcashStartingBalance = gcashStartingBalance,
            gcashInflow = gcashInflow,
            gcashDisbursed = gcashDisbursed,
            expectedMaya = expectedMaya,
            mayaStartingBalance = mayaStartingBalance,
            mayaInflow = mayaInflow,
            mayaDisbursed = mayaDisbursed,
            expectedSmartLoad = expectedSmartLoad,
            smartStartingBalance = smartStartingBalance,
            smartReloadSales = smartReloadSales,
            expectedGlobeLoad = expectedGlobeLoad,
            globeStartingBalance = globeStartingBalance,
            globeReloadSales = globeReloadSales
        )
    }

    suspend fun startShiftWithWallets(
        username: String,
        startingCash: Double,
        startingGCash: Double? = null,
        startingMaya: Double? = null,
        startingSmartLoad: Double? = null,
        startingGlobeLoad: Double? = null
    ): Boolean {
        val normCash = StorePointRepository.roundMoney(startingCash)
        val started = repository.startSession(username, normCash)
        if (!started) return false

        reconcileIfValid(StorePointRepository.WalletType.GCASH, startingGCash, username, "Shift start float verification")
        reconcileIfValid(StorePointRepository.WalletType.MAYA, startingMaya, username, "Shift start float verification")
        reconcileIfValid(StorePointRepository.WalletType.SMART, startingSmartLoad, username, "Shift start float verification")
        reconcileIfValid(StorePointRepository.WalletType.GLOBE, startingGlobeLoad, username, "Shift start float verification")
        return true
    }

    suspend fun closeShiftWithWallets(
        actorUsername: String,
        endingCash: Double,
        endingGCash: Double? = null,
        endingMaya: Double? = null,
        endingSmartLoad: Double? = null,
        endingGlobeLoad: Double? = null
    ) {
        val normEndingCash = StorePointRepository.roundMoney(endingCash)
        repository.endActiveSession(normEndingCash)
        reconcileIfValid(StorePointRepository.WalletType.GCASH, endingGCash, actorUsername, "Shift close reconciliation")
        reconcileIfValid(StorePointRepository.WalletType.MAYA, endingMaya, actorUsername, "Shift close reconciliation")
        reconcileIfValid(StorePointRepository.WalletType.SMART, endingSmartLoad, actorUsername, "Shift close reconciliation")
        reconcileIfValid(StorePointRepository.WalletType.GLOBE, endingGlobeLoad, actorUsername, "Shift close reconciliation")
    }

    private suspend fun reconcileIfValid(
        walletType: String,
        balance: Double?,
        actor: String,
        notes: String
    ) {
        if (balance != null && balance.isFinite() && balance >= 0.0) {
            repository.reconcileWallet(
                walletType = walletType,
                countedBalance = StorePointRepository.roundMoney(balance),
                actorUsername = actor,
                notes = notes
            )
        }
    }
}
