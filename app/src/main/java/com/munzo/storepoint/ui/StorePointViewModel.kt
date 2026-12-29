package com.munzo.storepoint.ui

import android.app.Application
import android.content.Context
import android.media.ToneGenerator
import android.util.Log
import androidx.annotation.Keep
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.munzo.storepoint.data.*
import com.munzo.storepoint.domain.CartDraftCoordinator
import com.munzo.storepoint.domain.CatalogIndexSnapshot
import com.munzo.storepoint.domain.ShiftCloseSummary
import com.munzo.storepoint.domain.ShiftWalletCoordinator
import com.munzo.storepoint.ui.theme.AppThemeMode
import com.munzo.storepoint.ui.theme.MotionIntensity
import com.munzo.storepoint.util.APP_VERSION
import com.munzo.storepoint.util.AppUpdateInfo
import com.munzo.storepoint.util.BarcodeScanCooldownGuard
import com.munzo.storepoint.util.CrashDiagnosticsManager
import com.munzo.storepoint.util.DatabaseBackupManager
import com.munzo.storepoint.util.KioskLockout
import com.munzo.storepoint.util.SecurityHelper
import com.munzo.storepoint.util.SessionStateCache
import com.munzo.storepoint.util.UpdateDownloadState
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Primary POS ViewModel coordinating reactive Room feeds, terminal preferences,
 * domain coordinators, and modular feature extension files (`StorePointViewModel*.kt`).
 */
@Keep
open class StorePointViewModel @Keep constructor(
    application: Application
) : AndroidViewModel(application) {

    @Keep
    constructor(
        application: Application,
        @Suppress("UNUSED_PARAMETER") savedStateHandle: SavedStateHandle
    ) : this(application)

    internal val context: Context = application.applicationContext ?: application
    internal val db = AppDatabase.getDatabase(context)
    val repository = StorePointRepository(db)

    // --- System & SharedPreferences Preferences (delegated to TerminalPreferencesState) ---
    internal val prefs = context.getSharedPreferences("storepoint_sys_prefs", Context.MODE_PRIVATE)
    private val terminalPrefs = TerminalPreferencesState(context, prefs)

    val isAlwaysOnEnabled: MutableStateFlow<Boolean> = terminalPrefs.isAlwaysOnEnabled
    val kioskPin: MutableStateFlow<String?> = terminalPrefs.kioskPin
    val isOnboardingCompleted: MutableStateFlow<Boolean> = terminalPrefs.isOnboardingCompleted

    val printerType: MutableStateFlow<String> = terminalPrefs.printerType
    val printerIpAddress: MutableStateFlow<String> = terminalPrefs.printerIpAddress
    val printerPort: MutableStateFlow<Int> = terminalPrefs.printerPort
    val printerBtMac: MutableStateFlow<String> = terminalPrefs.printerBtMac
    val printerDeviceName: MutableStateFlow<String> = terminalPrefs.printerDeviceName
    val printerUsbIdentifier: MutableStateFlow<String> = terminalPrefs.printerUsbIdentifier
    val isAutoKickDrawerEnabled: MutableStateFlow<Boolean> = terminalPrefs.isAutoKickDrawerEnabled
    val is80mmThermal: MutableStateFlow<Boolean> = terminalPrefs.is80mmThermal
    val printerHasAutoCutter: MutableStateFlow<Boolean> = terminalPrefs.printerHasAutoCutter
    val storeTin: MutableStateFlow<String> = terminalPrefs.storeTin
    val storeAddress: MutableStateFlow<String> = terminalPrefs.storeAddress
    val receiptHeader: MutableStateFlow<String> = terminalPrefs.receiptHeader
    val receiptFooter: MutableStateFlow<String> = terminalPrefs.receiptFooter
    val printReceiptBarcode: MutableStateFlow<Boolean> = terminalPrefs.printReceiptBarcode

    val appThemeMode: MutableStateFlow<AppThemeMode> = terminalPrefs.appThemeMode
    val motionIntensity: MutableStateFlow<MotionIntensity> = terminalPrefs.motionIntensity
    val hapticsEnabled: MutableStateFlow<Boolean> = terminalPrefs.hapticsEnabled
    val lowStockThreshold: MutableStateFlow<Int> = terminalPrefs.lowStockThreshold
    val expiryWarningDays: MutableStateFlow<Int> = terminalPrefs.expiryWarningDays

    val isKioskModeActive: MutableStateFlow<Boolean> = terminalPrefs.isKioskModeActive
    val isBiometricEnabled: MutableStateFlow<Boolean> = terminalPrefs.isBiometricEnabled
    val lastLoggedInUser: MutableStateFlow<String?> = terminalPrefs.lastLoggedInUser
    val allowedTerminalApps: MutableStateFlow<Set<String>> = terminalPrefs.allowedTerminalApps

    // --- In-App Updates State ---
    val updateCheckInProgress = MutableStateFlow(false)
    val updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateErrorMessage = MutableStateFlow<String?>(null)
    val updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)

    private fun <T> Flow<T>.safeState(started: SharingStarted, initialValue: T): StateFlow<T> =
        safeRoomStateIn(viewModelScope, started, initialValue)

    // --- Core POS Configurations & Catalog Flows ---
    val storeConfig: StateFlow<StoreConfig?> = repository.storeConfig
        .safeState(SharingStarted.WhileSubscribed(5000), null)

    val allCategories: StateFlow<List<Category>> = repository.allCategories
        .safeState(SharingStarted.WhileSubscribed(5000), emptyList())

    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .safeState(SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<CashierSession?> = repository.activeSession
        .safeState(SharingStarted.WhileSubscribed(5000), null)

    private val catalogState = CatalogReactiveState(repository, lowStockThreshold, viewModelScope)

    val productBarcodeIndex: StateFlow<Map<String, Product>> get() = catalogState.productBarcodeIndex
    val variantBarcodeIndex: StateFlow<Map<String, ProductVariant>> get() = catalogState.variantBarcodeIndex
    val catalogIndexSnapshot: StateFlow<CatalogIndexSnapshot> get() = catalogState.catalogIndexSnapshot
    val productById: StateFlow<Map<Int, Product>> get() = catalogState.productById
    val variantsByProductId: StateFlow<Map<Int, List<ProductVariant>>> get() = catalogState.variantsByProductId
    val catalogStockSummary: StateFlow<CatalogStockSummary> get() = catalogState.catalogStockSummary
    val latestTransaction: StateFlow<Transaction?> get() = catalogState.latestTransaction

    // --- One-Shot Reactive UI Event Stream ---
    private val _uiEvents = MutableSharedFlow<StorePointUiEvent>(extraBufferCapacity = 32)
    val uiEvents: SharedFlow<StorePointUiEvent> = _uiEvents.asSharedFlow()

    fun emitUiEvent(event: StorePointUiEvent) {
        _uiEvents.tryEmit(event)
    }

    fun emitUiMessage(
        message: String,
        severity: UiMessageSeverity = UiMessageSeverity.INFO,
        longDuration: Boolean = false
    ) {
        if (message.isNotBlank()) {
            _uiEvents.tryEmit(StorePointUiEvent.ShowMessage(message, severity, longDuration))
        }
    }

    // --- Cohesive Domain Coordinators ---
    val sessionCache = SessionStateCache(context)
    internal val cartDraftCoordinator by lazy { CartDraftCoordinator(repository, sessionCache) }
    internal val shiftWalletCoordinator by lazy { ShiftWalletCoordinator(repository) }

    // --- Lazy-Initialized Tab & Feature StateFlows ---
    val allUsers: StateFlow<List<User>> by lazy { repository.allUsers.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allTransactions: StateFlow<List<Transaction>> by lazy { repository.allTransactions.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allTransactionItems: StateFlow<List<TransactionItem>> by lazy { repository.allTransactionItems.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val parkedTransactions: StateFlow<List<ParkedTransaction>> by lazy { repository.allParkedTransactions.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allCashierSessions: StateFlow<List<CashierSession>> by lazy { repository.allCashierSessions.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allDrawerTransactions: StateFlow<List<DrawerTransaction>> by lazy { repository.allDrawerTransactions.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allPaymentSchedules: StateFlow<List<PaymentSchedule>> by lazy { repository.allPaymentSchedules.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allReturns: StateFlow<List<ReturnTransaction>> by lazy { repository.allReturns.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allProductVariants: StateFlow<List<ProductVariant>> by lazy { repository.allProductVariants.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allSuppliers: StateFlow<List<Supplier>> by lazy { repository.allSuppliers.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allPurchaseOrders: StateFlow<List<PurchaseOrder>> by lazy { repository.allPurchaseOrders.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allShiftReconciliations: StateFlow<List<ShiftReconciliation>> by lazy { repository.allShiftReconciliations.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allWalletLedger: StateFlow<List<WalletLedgerEntry>> by lazy { repository.allWalletLedger.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allProductionRuns: StateFlow<List<ProductionLogEntity>> by lazy { repository.allProductionRuns.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allBOMs: StateFlow<List<BillOfMaterials>> by lazy { repository.allBOMs.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allInventoryMovements: StateFlow<List<InventoryMovementEntity>> by lazy { repository.allInventoryMovements.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allActiveCustomers: StateFlow<List<CustomerAccount>> by lazy { repository.allActiveCustomers.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allCustomers: StateFlow<List<CustomerAccount>> by lazy { repository.allCustomers.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val pendingPrintJobs: StateFlow<List<PendingPrintJob>> by lazy { repository.allPendingPrintJobs.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }

    // --- Lazy Relational StateFlows (@Relation) ---
    val allCategoriesWithProducts: StateFlow<List<CategoryWithProducts>> by lazy { repository.allCategoriesWithProducts.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allProductsWithVariants: StateFlow<List<ProductWithVariants>> by lazy { repository.allProductsWithVariants.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allTransactionsWithItems: StateFlow<List<TransactionWithItems>> by lazy { repository.allTransactionsWithItems.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allParkedWithItems: StateFlow<List<ParkedTransactionWithItems>> by lazy { repository.allParkedWithItems.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allReturnsWithItems: StateFlow<List<ReturnTransactionWithItems>> by lazy { repository.allReturnsWithItems.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allSuppliersWithOrders: StateFlow<List<SupplierWithPurchaseOrders>> by lazy { repository.allSuppliersWithOrders.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }
    val allPurchaseOrdersWithItems: StateFlow<List<PurchaseOrderWithItems>> by lazy { repository.allPurchaseOrdersWithItems.safeState(SharingStarted.WhileSubscribed(5000), emptyList()) }

    // --- UI/UX Interactive & Terminal State ---
    val isDatabaseReady = MutableStateFlow(false)
    val databaseHealth = MutableStateFlow<DatabaseHealthReport?>(null)
    val activeUser = MutableStateFlow<User?>(null)
    val isKioskLockdownDegraded = MutableStateFlow(false)
    val lastPrintedReceipt = MutableStateFlow<LastPrintedReceiptPayload?>(null)
    val hidScannerSuppressed = MutableStateFlow(false)

    val searchBarcodeQuery = MutableStateFlow("")
    val searchProductQuery = MutableStateFlow("")
    val selectedCategoryFilter = MutableStateFlow<Category?>(null)
    var isScannerOpen = MutableStateFlow(false)
    val crashLogs = MutableStateFlow<List<CrashDiagnosticsManager.CrashRecord>>(emptyList())
    val backupSnapshots = MutableStateFlow<List<File>>(emptyList())

    internal val hidScanCooldownGuard = BarcodeScanCooldownGuard()
    internal val posScanCooldownGuard = BarcodeScanCooldownGuard()
    private val _hidBarcodeScans = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val hidBarcodeScans: SharedFlow<String> = _hidBarcodeScans.asSharedFlow()

    val usersPendingPinReset: StateFlow<List<User>> = repository.usersPendingPinReset
        .safeState(SharingStarted.WhileSubscribed(5000), emptyList())
    val biometricEnrolledUsers: StateFlow<List<User>> = repository.biometricEnrolledUsers
        .safeState(SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Kiosk PIN Lockout Policy ---
    companion object {
        const val KIOSK_PIN_LOCKOUT_KEY = "kiosk_pin"
        const val KIOSK_PIN_FAIL_COUNT = "kiosk_pin_fail_count"
        const val KIOSK_PIN_LOCKED_UNTIL = "kiosk_pin_locked_until"
        const val KIOSK_UNLOCK_LOCKOUT_KEY = "admin_kiosk_unlock"
        const val RADIO_TOGGLE_LOCKOUT_KEY = "admin_radio_toggle"
    }

    val RADIO_TOGGLE_BUDGET: String = RADIO_TOGGLE_LOCKOUT_KEY

    internal val kioskPinLockout = KioskLockout(
        readFailCount = { runCatching { prefs.getInt(KIOSK_PIN_FAIL_COUNT, 0) }.getOrDefault(0) },
        readLockedUntil = { runCatching { prefs.getLong(KIOSK_PIN_LOCKED_UNTIL, 0L) }.getOrDefault(0L) },
        writeState = { _, fails, lockedUntil ->
            prefs.edit().putInt(KIOSK_PIN_FAIL_COUNT, fails)
                .putLong(KIOSK_PIN_LOCKED_UNTIL, lockedUntil).apply()
        }
    )

    internal val adminUnlockLockout = KioskLockout(
        readFailCount = { key -> runCatching { prefs.getInt("${key}_fail_count", 0) }.getOrDefault(0) },
        readLockedUntil = { key -> runCatching { prefs.getLong("${key}_locked_until", 0L) }.getOrDefault(0L) },
        writeState = { key, fails, lockedUntil ->
            prefs.edit()
                .putInt("${key}_fail_count", fails)
                .putLong("${key}_locked_until", lockedUntil)
                .apply()
        }
    )

    internal val lockoutScheduleMs = longArrayOf(30_000L, 60_000L, 120_000L, 300_000L)
    internal fun lockoutWindowFor(failCount: Int): Long =
        lockoutScheduleMs[failCount.coerceAtMost(lockoutScheduleMs.lastIndex)]

    internal var toneGenerator: ToneGenerator? = null

    // --- Active Cart State ---
    internal val _cartMap = MutableStateFlow<Map<Int, Pair<Product, Int>>>(emptyMap())
    val cart: StateFlow<List<Pair<Product, Int>>> = _cartMap.map { it.values.toList() }
        .safeState(SharingStarted.WhileSubscribed(5000), emptyList())
    internal val _selectedCartUoms = MutableStateFlow<Map<Int, UomOption>>(emptyMap())
    val selectedCartUoms: StateFlow<Map<Int, UomOption>> = _selectedCartUoms.asStateFlow()
    internal val _cartItemDiscounts = MutableStateFlow<Map<Int, Double>>(emptyMap())
    val cartItemDiscounts: StateFlow<Map<Int, Double>> = _cartItemDiscounts.asStateFlow()

    private val _restoredCartLineCount = MutableStateFlow(0)
    val restoredCartLineCountFlow: StateFlow<Int> = _restoredCartLineCount.asStateFlow()
    var restoredCartLineCount: Int
        get() = _restoredCartLineCount.value
        internal set(value) { _restoredCartLineCount.value = value }

    /** Gates cart autosave until initial draft restore completes so cold launch never wipes saved drafts. */
    internal val isCartRestoreReady = MutableStateFlow(false)

    // --- Safe Coroutine Launcher ---
    internal val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        Log.e("StorePointViewModel", "Unhandled coroutine exception intercepted", throwable)
        runCatching { CrashDiagnosticsManager.logException(context, throwable) }
        emitUiMessage(
            "An unexpected error occurred: ${throwable.localizedMessage ?: throwable.javaClass.simpleName}",
            UiMessageSeverity.ERROR,
            longDuration = true
        )
    }

    internal fun launchSafe(
        coroutineContext: CoroutineContext = EmptyCoroutineContext,
        block: suspend CoroutineScope.() -> Unit
    ) = viewModelScope.launch(coroutineExceptionHandler + coroutineContext, block = block)

    init {
        coreObserveCartDraftAutosaveImpl()
        coreInitializeStoreOnStartupImpl()
    }

    // --- Terminal Preference Setters ---
    fun setOnboardingCompleted(completed: Boolean) = terminalPrefs.setOnboardingCompleted(completed)
    fun setAlwaysOnEnabled(enabled: Boolean) = terminalPrefs.setAlwaysOnEnabled(enabled)
    fun setBiometricEnabled(enabled: Boolean) = terminalPrefs.setBiometricEnabled(enabled)
    fun setAppThemeMode(mode: AppThemeMode) = terminalPrefs.setAppThemeMode(mode)
    fun setMotionIntensity(intensity: MotionIntensity) = terminalPrefs.setMotionIntensity(intensity)
    fun setHapticsEnabled(enabled: Boolean) = terminalPrefs.setHapticsEnabled(enabled)
    fun setLowStockThreshold(threshold: Int) = terminalPrefs.setLowStockThreshold(threshold)
    fun setExpiryWarningDays(days: Int) = terminalPrefs.setExpiryWarningDays(days)
    fun updateReceiptBranding(tin: String, address: String, header: String, footer: String, printBarcode: Boolean = true) =
        terminalPrefs.updateReceiptBranding(tin, address, header, footer, printBarcode)

    // --- Core Ops Forwarders ---
    fun emitHidBarcodeScan(barcode: String) {
        val trimmed = barcode.trim()
        if (trimmed.isEmpty() || !hidScanCooldownGuard.shouldProcess(trimmed)) return
        _hidBarcodeScans.tryEmit(trimmed)
    }
    fun playBeep() = corePlayBeepImpl()
    fun hashPassword(password: String): String = SecurityHelper.hashPassword(password)
    fun hashPin(pin: String): String = SecurityHelper.hashPin(pin)
    fun setItemDiscount(productId: Int, discountAmount: Double) = coreSetItemDiscountImpl(productId, discountAmount)
    fun clearItemDiscounts() { _cartItemDiscounts.value = emptyMap() }
    fun acknowledgeCartRestore() {
        restoredCartLineCount = 0
        sessionCache.didRestoreCart = false
    }
    fun restoreCartDraft() = coreRestoreCartDraftImpl()
    fun checkDatabaseHealth() = setupCheckDatabaseHealthImpl()
    fun runWalCheckpoint(onResult: (Boolean, String) -> Unit = { _, _ -> }) = coreRunWalCheckpointImpl(onResult)

    fun completeInitialSetup(
        storeName: String,
        currency: String,
        taxPercent: Double,
        adminUser: String,
        adminPass: String,
        adminName: String = "",
        adminPhone: String = "",
        hasGCash: Boolean,
        hasMaya: Boolean,
        hasLoad: Boolean,
        smartLoadBalance: Double = 0.0,
        globeLoadBalance: Double = 0.0,
        loadServiceFee: Double = 2.0,
        gcashServiceFee: Double = 10.0,
        mayaServiceFee: Double = 10.0,
        mayaBankFee: Double = 15.0,
        countryCode: String = RegionCatalog.COUNTRY_PH,
        taxLabel: String = RegionCatalog.TAX_LABEL_VAT,
        isTaxInclusive: Boolean = true
    ) = setupCompleteInitialSetupImpl(
        storeName, currency, taxPercent, adminUser, adminPass, adminName, adminPhone,
        hasGCash, hasMaya, hasLoad, smartLoadBalance, globeLoadBalance,
        loadServiceFee, gcashServiceFee, mayaServiceFee, mayaBankFee,
        countryCode, taxLabel, isTaxInclusive
    )

    // --- Authentication & Kiosk Forwarders ---
    fun setKioskPin(newPin: String, onResult: ((String?) -> Unit)? = null): String? = authSetKioskPinImpl(newPin, onResult)
    fun verifyKioskPinUnlock(pin: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) = authVerifyKioskPinUnlockImpl(pin, onSuccess, onFailure)
    fun isKioskPinValid(candidate: String): Boolean = authIsKioskPinValidImpl(candidate)
    fun hasKioskPin(): Boolean = !kioskPin.value.isNullOrEmpty()
    suspend fun verifyAdminPin(candidatePin: String): Boolean = authVerifyAdminPinImpl(candidatePin)
    fun toggleKioskMode(active: Boolean) = authToggleKioskModeImpl(active)
    fun loginWithBarcode(barcodeId: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) = authLoginWithBarcodeImpl(barcodeId, onSuccess, onFailure)
    fun addAllowedTerminalApp(pkg: String) = authAddAllowedTerminalAppImpl(pkg)
    fun removeAllowedTerminalApp(pkg: String) = authRemoveAllowedTerminalAppImpl(pkg)
    fun switchCashierWithPin(pin: String, onResult: (Boolean, String, User?) -> Unit) = authSwitchCashierWithPinImpl(pin, onResult)
    fun switchCashierWithUser(user: User) = authSwitchCashierWithUserImpl(user)
    fun resetAdminPin(adminUsername: String, currentPinOrRecoveryKey: String, newPin: String, onResult: (Boolean, String) -> Unit) = authResetAdminPinImpl(adminUsername, currentPinOrRecoveryKey, newPin, onResult)
    fun resetPin(username: String, newPin: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) = authResetPinImpl(username, newPin, onSuccess, onFailure)
    fun verifyPinResetAuthorization(username: String, currentPin: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) = authVerifyPinResetAuthorizationImpl(username, currentPin, onSuccess, onFailure)
    fun lookupLoginAccount(username: String, onResult: (com.munzo.storepoint.ui.screens.LoginAccountLookupResult) -> Unit) = authLookupLoginAccountImpl(username, onResult)
    fun login(username: String, pass: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) = authLoginImpl(username, pass, onSuccess, onFailure)
    fun setBiometricEnrolledForUser(username: String, enrolled: Boolean) = authSetBiometricEnrolledForUserImpl(username, enrolled)
    fun verifyKioskUnlock(pin: String, onSuccess: () -> Unit, onFailure: (String) -> Unit, lockoutKey: String = KIOSK_UNLOCK_LOCKOUT_KEY) = authVerifyKioskUnlockImpl(pin, onSuccess, onFailure, lockoutKey)
    fun loginWithBiometric(targetUsername: String?, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) = authLoginWithBiometricImpl(targetUsername, onSuccess, onFailure)
    fun logout() = authLogoutImpl()
    fun saveUser(user: User) = authSaveUserImpl(user)
    fun resetUserPin(username: String, newPin: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) = authResetUserPinImpl(username, newPin, onResult)
    fun deleteUser(username: String) = authDeleteUserImpl(username)

    // --- Shift Session & Wallet Forwarders ---
    fun getDrawerPayoutsInActiveSession(): Double = shiftGetDrawerPayoutsInActiveSessionImpl()
    fun getCurrentDrawerCash(): Double = shiftGetCurrentDrawerCashImpl()
    fun startCashierShift(startingCash: Double, startingSmartLoad: Double? = null, startingGlobeLoad: Double? = null, startingGCash: Double? = null, startingMaya: Double? = null) =
        shiftStartCashierShiftImpl(startingCash, startingSmartLoad, startingGlobeLoad, startingGCash, startingMaya)
    fun closeCashierShift(endingCash: Double, endingGCash: Double? = null, endingSmartLoad: Double? = null, endingGlobeLoad: Double? = null, endingMaya: Double? = null) =
        shiftCloseCashierShiftImpl(endingCash, endingGCash, endingSmartLoad, endingGlobeLoad, endingMaya)
    suspend fun computeShiftCloseSummary(session: CashierSession): ShiftCloseSummary = shiftWalletCoordinator.computeShiftCloseSummary(session, storeConfig.value)
    fun reloadWallet(walletLabel: String, amount: Double, reference: String = "", notes: String = "", onSuccess: (Double) -> Unit = {}, onFailure: (String) -> Unit = {}) =
        shiftReloadWalletImpl(walletLabel, amount, reference, notes, onSuccess, onFailure)
    fun reconcileWalletBalance(walletLabel: String, countedBalance: Double, notes: String = "", onSuccess: (Double) -> Unit = {}, onFailure: (String) -> Unit = {}) =
        shiftReconcileWalletBalanceImpl(walletLabel, countedBalance, notes, onSuccess, onFailure)
    suspend fun getSystemDerivedWalletBalance(walletLabel: String): Double = shiftGetSystemDerivedWalletBalanceImpl(walletLabel)
    suspend fun getRecentWalletHistory(walletLabel: String, limit: Int = 50): List<WalletLedgerEntry> = shiftGetRecentWalletHistoryImpl(walletLabel, limit)
    suspend fun recordWalletConsumption(walletLabel: String, amount: Double, reference: String = "") = shiftRecordWalletConsumptionImpl(walletLabel, amount, reference)
    @Deprecated("Use reloadWallet() to add funds, or reconcileWalletBalance() to correct.")
    fun updateGCashBalance(newBalance: Double) { reconcileWalletBalance("GCash", newBalance, notes = "Set via legacy balance editor") }
    @Deprecated("Use reloadWallet() to add funds, or reconcileWalletBalance() to correct.")
    fun updateMayaBalance(newBalance: Double) { reconcileWalletBalance("Maya", newBalance, notes = "Set via legacy balance editor") }
    @Deprecated("Use reloadWallet() to add funds, or reconcileWalletBalance() to correct.")
    fun updateSmartLoadBalance(newBalance: Double) { reconcileWalletBalance("Smart", newBalance, notes = "Set via legacy balance editor") }
    @Deprecated("Use reloadWallet() to add funds, or reconcileWalletBalance() to correct.")
    fun updateGlobeLoadBalance(newBalance: Double) { reconcileWalletBalance("Globe", newBalance, notes = "Set via legacy balance editor") }
    fun updateDigitalServiceFees(loadFee: Double, gcashFee: Double, mayaFee: Double, mayaBankFee: Double) = shiftUpdateDigitalServiceFeesImpl(loadFee, gcashFee, mayaFee, mayaBankFee)
    fun updateStoreProfileAndModules(
        storeName: String,
        currencySymbol: String,
        taxPercentage: Double,
        hasGCash: Boolean,
        hasMaya: Boolean,
        hasLoad: Boolean,
        countryCode: String? = null,
        taxLabel: String? = null,
        isTaxInclusive: Boolean? = null,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) = shiftUpdateStoreProfileAndModulesImpl(
        storeName, currencySymbol, taxPercentage, hasGCash, hasMaya, hasLoad,
        countryCode, taxLabel, isTaxInclusive, onResult
    )

    // --- Cart & POS Operations Forwarders ---
    fun selectCartUom(productId: Int, uom: UomOption) = cartSelectUomImpl(productId, uom)
    fun addToCart(product: Product, quantity: Int = 1) = cartAddToCartImpl(product, quantity)
    fun updateCartQuantity(product: Product, quantity: Int) = cartUpdateQuantityImpl(product, quantity)
    fun removeFromCart(product: Product) = cartRemoveFromCartImpl(product)
    fun clearCart() = cartClearCartImpl()
    fun handleBarcodeScan(barcode: String, quantity: Int = 1, applyCooldown: Boolean = false) = cartHandleBarcodeScanImpl(barcode, quantity, applyCooldown)
    fun parkActiveTransaction(note: String) = cartParkActiveTransactionImpl(note)
    fun resumeParkedTransaction(parkedId: Int, onComplete: () -> Unit = {}) = cartResumeParkedTransactionImpl(parkedId, onComplete)
    fun deleteParkedTransaction(parkedId: Int) = cartDeleteParkedTransactionImpl(parkedId)
    fun executeCheckout(
        paymentMethod: String,
        cashPaid: Double,
        subtotal: Double,
        taxAmount: Double,
        totalAmount: Double,
        checkoutItems: List<Pair<Product, Int>>? = null,
        customerName: String = "",
        customerId: Int? = null,
        nonCashPaid: Double = 0.0,
        discountType: String = "NONE",
        discountAmount: Double = 0.0,
        vatExemptSales: Double = 0.0,
        seniorPwdName: String = "",
        seniorPwdId: String = "",
        onError: (String) -> Unit = {},
        onSuccess: (Transaction) -> Unit
    ) = cartExecuteCheckoutImpl(
        paymentMethod, cashPaid, subtotal, taxAmount, totalAmount,
        checkoutItems, customerName, customerId, nonCashPaid, discountType,
        discountAmount, vatExemptSales, seniorPwdName, seniorPwdId, onError, onSuccess
    )

    // --- Inventory & Products Forwarders ---
    fun exportInventoryJson(): String = inventoryExportJsonImpl()
    fun exportInventoryPackage(): String = inventoryExportPackageImpl()
    fun importInventoryJson(jsonStr: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) = inventoryImportJsonImpl(jsonStr, onSuccess, onFailure)
    fun importInventoryPackageDetailed(rawContent: String, onSuccess: (Int, Int) -> Unit, onFailure: (String) -> Unit) = inventoryImportPackageDetailedImpl(rawContent, onSuccess, onFailure)
    fun shareInventoryViaQuickShare(context: Context) = inventoryShareViaQuickShareImpl(context)
    fun shareStockSheetCsv(context: Context) = inventoryShareStockSheetCsvImpl(context)
    fun saveCategory(category: Category) = inventorySaveCategoryImpl(category)
    fun deleteCategory(id: Int) = inventoryDeleteCategoryImpl(id)
    fun saveProduct(product: Product) = inventorySaveProductImpl(product)
    fun deleteProduct(id: Int) = inventoryDeleteProductImpl(id)
    fun restockProductWithUom(product: Product, quantity: Int, multiplier: Int, totalCost: Double?, payFromDrawer: Boolean = false, onPayoutError: (String) -> Unit = {}) =
        inventoryRestockProductWithUomImpl(product, quantity, multiplier, totalCost, payFromDrawer, onPayoutError)
    fun getActiveUomsForProduct(product: Product): List<UomOption> = inventoryGetActiveUomsForProductImpl(product)
    fun batchSyncStockAudit(adjustments: Map<Int, Int>, onComplete: (Int) -> Unit = {}) = inventoryBatchSyncStockAuditImpl(adjustments, onComplete)
    fun getVariantsForProduct(productId: Int): Flow<List<ProductVariant>> = inventoryGetVariantsForProductImpl(productId)
    fun saveProductVariant(variant: ProductVariant, onSuccess: () -> Unit = {}) = inventorySaveProductVariantImpl(variant, onSuccess)
    fun updateVariantStock(id: Int, newStock: Int, onSuccess: () -> Unit = {}) = inventoryUpdateVariantStockImpl(id, newStock, onSuccess)
    fun deleteProductVariant(id: Int, onSuccess: () -> Unit = {}) = inventoryDeleteProductVariantImpl(id, onSuccess)

    // --- Hardware & Thermal Printing Forwarders ---
    fun updatePrinterSettings(type: String, ip: String, port: Int, btMac: String, autoKick: Boolean, is80mm: Boolean) = hardwareUpdatePrinterSettingsImpl(type, ip, port, btMac, autoKick, is80mm)
    fun setPrinterType(type: String) = hardwareSetPrinterTypeImpl(type)
    fun setPrinterNetworkConfig(ip: String, port: Int) = hardwareSetPrinterNetworkConfigImpl(ip, port)
    fun setPrinterBluetoothMac(mac: String) = hardwareSetPrinterBluetoothMacImpl(mac)
    fun setPrinterBluetoothConfig(mac: String, name: String) = hardwareSetPrinterBluetoothConfigImpl(mac, name)
    fun setPrinterUsbConfig(identifier: String, name: String) = hardwareSetPrinterUsbConfigImpl(identifier, name)
    fun setPrinterHasAutoCutter(hasCutter: Boolean) = hardwareSetPrinterAutoCutterImpl(hasCutter)
    fun setPaperWidth80mm(is80: Boolean) = hardwareSetPaperWidth80mmImpl(is80)
    fun setAutoKickDrawerEnabled(enabled: Boolean) = hardwareSetAutoKickDrawerEnabledImpl(enabled)
    fun testHardwarePrinter(onResult: (Boolean, String) -> Unit) = hardwareTestPrinterImpl(onResult)
    fun kickCashDrawer(onResult: (Boolean, String) -> Unit) = hardwareKickCashDrawerImpl(onResult)
    fun printReceiptHardware(transaction: Transaction, items: List<TransactionItem>, onCompleted: (Boolean, String) -> Unit) = hardwarePrintReceiptImpl(transaction, items, onCompleted)
    fun printRefundReceiptHardware(returnTransaction: ReturnTransaction, items: List<ReturnItem>, onCompleted: (Boolean, String) -> Unit) = hardwarePrintRefundReceiptImpl(returnTransaction, items, onCompleted)
    fun printShiftZReading(zTicketBytes: ByteArray, onCompleted: (Boolean, String) -> Unit) = hardwarePrintZReadingImpl(zTicketBytes, onCompleted)
    fun printDrawerSlipHardware(drawerTransaction: DrawerTransaction, balanceBefore: Double? = null, balanceAfter: Double? = null, onCompleted: (Boolean, String) -> Unit = { _, _ -> }) =
        hardwarePrintDrawerSlipImpl(drawerTransaction, balanceBefore, balanceAfter, onCompleted)
    fun logCashInOutDrawerTransaction(type: String, amount: Double, reason: String, kickDrawer: Boolean = true, printSlip: Boolean = true, onResult: (Boolean, String) -> Unit = { _, _ -> }) =
        hardwareLogCashInOutDrawerTransactionImpl(type, amount, reason, kickDrawer, printSlip, onResult)

    // --- Backup & Disaster Recovery Forwarders ---
    fun refreshCrashLogs() = backupRefreshCrashLogsImpl()
    fun clearCrashLogs() = backupClearCrashLogsImpl()
    fun getDiagnosticReport(): String = backupGetDiagnosticReportImpl()
    fun refreshBackupSnapshots() = backupRefreshBackupSnapshotsImpl()
    internal fun checkAndPerformDailyAutoBackup() = backupCheckAndPerformDailyAutoBackupImpl()
    fun exportDatabaseBackup(onCompleted: (File?) -> Unit) = backupExportDatabaseBackupImpl(onCompleted)
    fun exportDatabaseBackup(passphrase: String, onCompleted: (File?) -> Unit) = backupExportDatabaseBackupImpl(passphrase, onCompleted)
    fun exportDatabaseBackup(onSuccess: (File) -> Unit, onFailure: (String) -> Unit) = backupExportDatabaseBackupImpl(onSuccess, onFailure)
    fun exportDatabaseBackup(passphrase: String, onSuccess: (File) -> Unit, onFailure: (String) -> Unit) = backupExportDatabaseBackupImpl(passphrase, onSuccess, onFailure)
    fun restoreDatabaseBackup(jsonContent: String, passphrase: String = "", onResult: (DatabaseBackupManager.RestoreSummary) -> Unit) = backupRestoreDatabaseBackupImpl(jsonContent, passphrase, onResult)
    fun restoreFromPersistentBackup(file: File, onResult: (DatabaseBackupManager.RestoreSummary) -> Unit) = backupRestoreFromPersistentBackupImpl(file, onResult)
    fun getLatestPersistentBackup(): File? = DatabaseBackupManager.getLatestPersistentBackup(context)
    fun peekBackupMetadata(file: File): DatabaseBackupManager.BackupMetadata? = DatabaseBackupManager.peekBackupMetadata(file)
    fun clearAllDatabaseData(adminPass: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) = backupClearAllDatabaseDataImpl(adminPass, onSuccess, onFailure)

    // --- Suppliers, Updates, Returns, Schedules & Offline Extensions ---
    fun saveSupplier(supplier: Supplier, onSuccess: () -> Unit = {}) = purchasesSaveSupplierImpl(supplier, onSuccess)
    fun deleteSupplier(supplierId: Int, onSuccess: () -> Unit = {}) = purchasesDeleteSupplierImpl(supplierId, onSuccess)
    fun createPurchaseOrder(supplier: Supplier, expectedDeliveryDate: Long?, items: List<Pair<Product, Pair<Int, Double>>>, notes: String, onSuccess: (PurchaseOrder) -> Unit) =
        purchasesCreatePurchaseOrderImpl(supplier, expectedDeliveryDate, items, notes, onSuccess)
    fun receivePurchaseOrder(poId: Int, receivedItems: List<Pair<Int, Int>>, paymentStatus: String, onSuccess: () -> Unit) = purchasesReceivePurchaseOrderImpl(poId, receivedItems, paymentStatus, onSuccess)
    fun cancelPurchaseOrder(poId: Int, onSuccess: () -> Unit = {}) = purchasesCancelPurchaseOrderImpl(poId, onSuccess)
    fun deletePurchaseOrder(poId: Int, onSuccess: () -> Unit = {}) = purchasesDeletePurchaseOrderImpl(poId, onSuccess)

    fun checkForAppUpdates(currentVersion: String = APP_VERSION, onComplete: (AppUpdateInfo?) -> Unit = {}) = updatesCheckForAppUpdatesImpl(currentVersion, onComplete)
    fun startUpdateDownload(context: Context, downloadUrl: String, fileName: String = "StorePoint-update.apk") = updatesStartUpdateDownloadImpl(context, downloadUrl, fileName)
    fun installDownloadedApk(context: Context, apkFile: File) = updatesInstallDownloadedApkImpl(context, apkFile)
    fun clearUpdateState() = updatesClearUpdateStateImpl()

    fun getTransactionWithItems(txId: Int, onResult: (Transaction?, List<TransactionItem>) -> Unit) = returnsGetTransactionWithItemsImpl(txId, onResult)
    fun getReturnItemsForReturnTx(returnTxId: Int, onResult: (List<ReturnItem>) -> Unit) = returnsGetReturnItemsForReturnTxImpl(returnTxId, onResult)
    fun processReturn(
        originalTransactionId: Int,
        returnedItems: List<ReturnItemDraft>,
        refundMethod: String,
        returnReason: String,
        customerName: String,
        notes: String,
        onSuccess: (ReturnTransaction) -> Unit,
        onFailure: (String) -> Unit
    ) = returnsProcessReturnImpl(originalTransactionId, returnedItems, refundMethod, returnReason, customerName, notes, onSuccess, onFailure)

    fun addPaymentSchedule(title: String, amount: Double, dueDate: String, category: String, priority: String, paymentMethod: String = "CASH") = schedulesAddPaymentScheduleImpl(title, amount, dueDate, category, priority, paymentMethod)
    fun togglePaymentScheduleStatus(schedule: PaymentSchedule) = schedulesTogglePaymentScheduleStatusImpl(schedule)
    fun deletePaymentSchedule(schedule: PaymentSchedule) = schedulesDeletePaymentScheduleImpl(schedule)

    fun saveCustomerAccount(account: CustomerAccount, onResult: (Boolean, String, Long?) -> Unit = { _, _, _ -> }) = offlineSaveCustomerAccountImpl(account, onResult)
    fun deleteCustomerAccount(customerId: Int, onResult: (Boolean, String) -> Unit = { _, _ -> }) = offlineDeleteCustomerAccountImpl(customerId, onResult)
    fun recordCustomerPayment(customerId: Int, amount: Double, paymentMethod: String, notes: String = "", printSlip: Boolean = false, onResult: (Boolean, String, CustomerCreditEntry?) -> Unit = { _, _, _ -> }) =
        offlineRecordCustomerPaymentImpl(customerId, amount, paymentMethod, notes, printSlip, onResult)
    fun getCustomerCreditLedger(customerId: Int): Flow<List<CustomerCreditEntry>> = offlineGetCustomerCreditLedgerImpl(customerId)
    fun retryPrintJob(job: PendingPrintJob, onCompleted: (Boolean, String) -> Unit = { _, _ -> }) = offlineRetryPrintJobImpl(job, onCompleted)
    fun retryAllPendingPrintJobs(onCompleted: (Int, Int) -> Unit = { _, _ -> }) = offlineRetryAllPendingPrintJobsImpl(onCompleted)
    fun deletePrintJob(jobId: Int) = offlineDeletePrintJobImpl(jobId)
    fun clearPrintQueue() = offlineClearPrintQueueImpl()
    fun reprintLastReceipt(onCompleted: (Boolean, String) -> Unit) = offlineReprintLastReceiptImpl(onCompleted)
    fun computeActiveShiftXReading(onResult: (ShiftXReadingSummary?) -> Unit) = offlineComputeActiveShiftXReadingImpl(onResult)
    fun printXReadingHardware(summary: ShiftXReadingSummary, onCompleted: (Boolean, String) -> Unit) = offlinePrintXReadingHardwareImpl(summary, onCompleted)
    fun setProductQuickSellPinned(productId: Int, pinned: Boolean) = offlineSetProductQuickSellPinnedImpl(productId, pinned)
    fun buildCatalogCsvString(): String = offlineBuildCatalogCsvStringImpl()
    fun previewCatalogCsv(csvContent: String, onResult: (com.munzo.storepoint.util.CatalogCsvImportPreview) -> Unit) = offlinePreviewCatalogCsvImpl(csvContent, onResult)
    fun commitCatalogCsvImport(rows: List<com.munzo.storepoint.util.CatalogCsvRow>, onResult: (Boolean, String, CsvCatalogImportResult?) -> Unit) = offlineCommitCatalogCsvImportImpl(rows, onResult)

    data class ReturnItemDraft(
        val originalItem: TransactionItem,
        val returnQuantity: Int,
        val unitRefundPrice: Double,
        val restockToInventory: Boolean
    )

    override fun onCleared() {
        super.onCleared()
        coreReleaseToneGeneratorImpl()
    }
}
