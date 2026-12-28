package com.munzo.storepoint.ui

import android.app.Application
import android.content.Context
import androidx.annotation.Keep
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.munzo.storepoint.data.*
import com.munzo.storepoint.domain.CartDraftCoordinator
import com.munzo.storepoint.domain.CatalogIndexSnapshot
import com.munzo.storepoint.domain.CatalogIndexingEngine
import com.munzo.storepoint.domain.CatalogProductUiModel
import com.munzo.storepoint.domain.ShiftCloseSummary
import com.munzo.storepoint.domain.ShiftWalletCoordinator
import com.munzo.storepoint.ui.theme.AppThemeMode
import com.munzo.storepoint.ui.theme.StoreAlertPreferences
import com.munzo.storepoint.util.APP_VERSION
import com.munzo.storepoint.util.AppUpdateInfo
import com.munzo.storepoint.util.BarcodeConflictHelper
import com.munzo.storepoint.util.BarcodeScanCooldownGuard
import com.munzo.storepoint.util.BiometricAuthHelper
import com.munzo.storepoint.util.CrashDiagnosticsManager
import com.munzo.storepoint.util.DatabaseBackupManager
import com.munzo.storepoint.util.DigitalServicesHelper
import com.munzo.storepoint.util.EscPosHelper
import com.munzo.storepoint.util.KioskLockout
import com.munzo.storepoint.util.SecurityHelper
import com.munzo.storepoint.util.SessionStateCache
import com.munzo.storepoint.util.UpdateDownloadState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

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

    // --- In-App Updates State ---
    val updateCheckInProgress = MutableStateFlow(false)
    val updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateErrorMessage = MutableStateFlow<String?>(null)
    val updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)

    private fun <T> Flow<T>.safeRoomStateIn(
        started: SharingStarted,
        initialValue: T
    ): StateFlow<T> = this
        .catch { e ->
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
        .stateIn(viewModelScope, started, initialValue)

    // --- Core POS Configurations & Catalog Flows ---
    val storeConfig: StateFlow<StoreConfig?> = repository.storeConfig
        .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), null)

    val allCategories: StateFlow<List<Category>> = repository.allCategories
        .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())

    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<CashierSession?> = repository.activeSession
        .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), null)

    /**
     * Reactive O(1) normalized barcode lookup map across base and multi-UOM barcodes,
     * computed off the main thread whenever the product catalog changes.
     */
    val productBarcodeIndex: StateFlow<Map<String, Product>> by lazy {
        repository.allProducts
            .map { products -> BarcodeConflictHelper.buildProductBarcodeMap(products) }
            .flowOn(Dispatchers.Default)
            .safeRoomStateIn(SharingStarted.Eagerly, emptyMap())
    }

    /**
     * Reactive O(1) normalized barcode lookup map across dynamic [ProductVariant] barcodes,
     * computed off the main thread whenever product variants change.
     */
    val variantBarcodeIndex: StateFlow<Map<String, ProductVariant>> by lazy {
        repository.allProductVariants
            .map { variants ->
                buildMap(variants.size) {
                    for (variant in variants) {
                        val norm = variant.barcode.trim().lowercase()
                        if (norm.isNotEmpty() && !containsKey(norm)) {
                            put(norm, variant)
                        }
                    }
                }
            }
            .flowOn(Dispatchers.Default)
            .safeRoomStateIn(SharingStarted.Eagerly, emptyMap())
    }

    /**
     * Shared off-thread [CatalogIndexSnapshot] pre-computing formatted price/cost strings,
     * active UOM options, normalized search tokens, `productById`, and `variantsByProductId`
     * on [Dispatchers.Default] so 10,000-SKU scrolling performs zero per-frame allocations.
     */
    val catalogIndexSnapshot: StateFlow<CatalogIndexSnapshot> by lazy {
        combine(
            repository.allProducts,
            repository.allCategories,
            repository.allProductVariants
        ) { products, categories, variants ->
            CatalogIndexingEngine.buildSnapshot(products, categories, variants)
        }
            .flowOn(Dispatchers.Default)
            .safeRoomStateIn(SharingStarted.Eagerly, CatalogIndexSnapshot())
    }

    val productById: StateFlow<Map<Int, Product>> by lazy {
        catalogIndexSnapshot
            .map { it.productById }
            .safeRoomStateIn(SharingStarted.Eagerly, emptyMap())
    }

    val variantsByProductId: StateFlow<Map<Int, List<ProductVariant>>> by lazy {
        catalogIndexSnapshot
            .map { it.variantsByProductId }
            .safeRoomStateIn(SharingStarted.Eagerly, emptyMap())
    }

    /**
     * Off-thread SQLite aggregate stock summary (Total, In Stock, Low Stock, Out of Stock)
     * reactive to [lowStockThreshold] changes without scanning 10,000 rows on the UI thread.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val catalogStockSummary: StateFlow<CatalogStockSummary> by lazy {
        lowStockThreshold
            .flatMapLatest { threshold ->
                repository.getCatalogStockSummaryFlow(threshold)
            }
            .flowOn(Dispatchers.IO)
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), CatalogStockSummary())
    }

    /**
     * Lightweight single-row StateFlow for the latest transaction so Print Queue & Reprint
     * surfaces never need to subscribe to the unbounded [allTransactions] history table.
     */
    val latestTransaction: StateFlow<Transaction?> by lazy {
        repository.latestTransaction
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), null)
    }

    // --- One-Shot Reactive UI Event Stream (replaces imperative ViewModel Toast calls) ---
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
    internal val cartDraftCoordinator by lazy { CartDraftCoordinator(repository, sessionCache) }
    internal val shiftWalletCoordinator by lazy { ShiftWalletCoordinator(repository) }

    // --- Lazy-Initialized Tab & Feature StateFlows (subscribed only when first accessed) ---
    val allUsers: StateFlow<List<User>> by lazy {
        repository.allUsers
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allTransactions: StateFlow<List<Transaction>> by lazy {
        repository.allTransactions
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allTransactionItems: StateFlow<List<TransactionItem>> by lazy {
        repository.allTransactionItems
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val parkedTransactions: StateFlow<List<ParkedTransaction>> by lazy {
        repository.allParkedTransactions
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allCashierSessions: StateFlow<List<CashierSession>> by lazy {
        repository.allCashierSessions
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allDrawerTransactions: StateFlow<List<DrawerTransaction>> by lazy {
        repository.allDrawerTransactions
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allPaymentSchedules: StateFlow<List<PaymentSchedule>> by lazy {
        repository.allPaymentSchedules
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allReturns: StateFlow<List<ReturnTransaction>> by lazy {
        repository.allReturns
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allProductVariants: StateFlow<List<ProductVariant>> by lazy {
        repository.allProductVariants
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allSuppliers: StateFlow<List<Supplier>> by lazy {
        repository.allSuppliers
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allPurchaseOrders: StateFlow<List<PurchaseOrder>> by lazy {
        repository.allPurchaseOrders
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allShiftReconciliations: StateFlow<List<ShiftReconciliation>> by lazy {
        repository.allShiftReconciliations
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allWalletLedger: StateFlow<List<WalletLedgerEntry>> by lazy {
        repository.allWalletLedger
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allProductionRuns: StateFlow<List<ProductionLogEntity>> by lazy {
        repository.allProductionRuns
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allBOMs: StateFlow<List<BillOfMaterials>> by lazy {
        repository.allBOMs
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allInventoryMovements: StateFlow<List<InventoryMovementEntity>> by lazy {
        repository.allInventoryMovements
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allActiveCustomers: StateFlow<List<CustomerAccount>> by lazy {
        repository.allActiveCustomers
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allCustomers: StateFlow<List<CustomerAccount>> by lazy {
        repository.allCustomers
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val pendingPrintJobs: StateFlow<List<PendingPrintJob>> by lazy {
        repository.allPendingPrintJobs
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    // --- Lazy Relational StateFlows (@Relation) ---
    val allCategoriesWithProducts: StateFlow<List<CategoryWithProducts>> by lazy {
        repository.allCategoriesWithProducts
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allProductsWithVariants: StateFlow<List<ProductWithVariants>> by lazy {
        repository.allProductsWithVariants
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allTransactionsWithItems: StateFlow<List<TransactionWithItems>> by lazy {
        repository.allTransactionsWithItems
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allParkedWithItems: StateFlow<List<ParkedTransactionWithItems>> by lazy {
        repository.allParkedWithItems
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allReturnsWithItems: StateFlow<List<ReturnTransactionWithItems>> by lazy {
        repository.allReturnsWithItems
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allSuppliersWithOrders: StateFlow<List<SupplierWithPurchaseOrders>> by lazy {
        repository.allSuppliersWithOrders
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allPurchaseOrdersWithItems: StateFlow<List<PurchaseOrderWithItems>> by lazy {
        repository.allPurchaseOrdersWithItems
            .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    }

    // --- UI/UX Interactive state ---
    val isDatabaseReady = MutableStateFlow(false)
    val databaseHealth = MutableStateFlow<DatabaseHealthReport?>(null)
    val activeUser = MutableStateFlow<User?>(null)
    
    // --- System & SharedPreferences preferences ---
    internal val prefs = context.getSharedPreferences("storepoint_sys_prefs", Context.MODE_PRIVATE)
    val isAlwaysOnEnabled = MutableStateFlow(runCatching { prefs.getBoolean("always_on_screen", false) }.getOrDefault(false))
    val kioskPin = MutableStateFlow(runCatching { prefs.getString("system_kiosk_pin", "") }.getOrDefault(""))
    val isOnboardingCompleted = MutableStateFlow(runCatching { prefs.getBoolean("onboarding_completed", false) }.getOrDefault(false))

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("onboarding_completed", completed).apply()
        isOnboardingCompleted.value = completed
    }

    fun setAlwaysOnEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("always_on_screen", enabled).apply()
        isAlwaysOnEnabled.value = enabled
    }

    /**
     * Sets the kiosk PIN.
     *
     * SECURITY (issue #9): this previously accepted 4-8 digits with no policy at all,
     * so `0000`, `1234` and `1111` were valid kiosk PINs - while every *user* PIN in
     * the app is required to pass [SecurityHelper.isValidPin] and [SecurityHelper.isWeakPin].
     * The kiosk PIN is the highest-value credential on the terminal (it is the only
     * thing standing between an attacker and full kiosk release), so it must not be
     * the weakest one.
     *
     * Enforced here rather than in the dialog so it cannot be bypassed by a future
     * caller, and so the same policy holds for every write path.
     *
     * @return null on success, or a user-facing reason the PIN was rejected.
     */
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

    fun setKioskPin(newPin: String, onResult: ((String?) -> Unit)? = null): String? =
        authSetKioskPinImpl(newPin, onResult)

    fun verifyKioskPinUnlock(pin: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) =
        authVerifyKioskPinUnlockImpl(pin, onSuccess, onFailure)

    fun isKioskPinValid(candidate: String): Boolean =
        authIsKioskPinValidImpl(candidate)

    fun hasKioskPin(): Boolean = !kioskPin.value.isNullOrEmpty()

    internal var toneGenerator: android.media.ToneGenerator? = null

    fun playBeep() {
        try {
            if (toneGenerator == null) {
                toneGenerator = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 100)
            }
            toneGenerator?.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 120)
        } catch (e: Exception) {
            android.util.Log.e("StorePointViewModel", "Error playing beep tone", e)
            try {
                toneGenerator?.release()
            } catch (releaseErr: Exception) {
                android.util.Log.w("StorePointViewModel", "ToneGenerator release failed: ${releaseErr.message}")
            }
            toneGenerator = null
        }
    }

    // --- Secure administrative data clearing & Salted PIN Hashing ---
    fun hashPassword(password: String): String {
        return SecurityHelper.hashPassword(password)
    }

    fun hashPin(pin: String): String {
        return SecurityHelper.hashPin(pin)
    }

    /**
     * Verifies a candidate admin PIN for privileged operations (inventory import certification).
     *
     * SECURITY (audit H1): fail-closed — a blank candidate never authenticates, a database with
     * no admin accounts never auto-authorizes, and candidates are only checked through
     * [SecurityHelper.verifyPin] (constant-time; legacy plaintext/SHA-256 hashes are still
     * accepted there until they are upgraded on next login). The previous implementation's
     * `pinHash == candidatePin` plaintext shortcut and blank/no-admin `return true` paths are
     * removed. Repeated failures trigger a 60-second lockout to slow brute-force of the
     * PIN space.
     */
    suspend fun verifyAdminPin(candidatePin: String): Boolean =
        authVerifyAdminPinImpl(candidatePin)

    // Active cart items (Product to count)
    internal val _cartMap = MutableStateFlow<Map<Int, Pair<Product, Int>>>(emptyMap())
    val cart: StateFlow<List<Pair<Product, Int>>> = _cartMap.map { it.values.toList() }
        .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected UOM per product inside the cart
    internal val _selectedCartUoms = MutableStateFlow<Map<Int, UomOption>>(emptyMap())
    val selectedCartUoms: StateFlow<Map<Int, UomOption>> = _selectedCartUoms.asStateFlow()

    // Custom line-item discounts per product in the cart (fixed discount per unit in currency)
    internal val _cartItemDiscounts = MutableStateFlow<Map<Int, Double>>(emptyMap())
    val cartItemDiscounts: StateFlow<Map<Int, Double>> = _cartItemDiscounts.asStateFlow()

    fun setItemDiscount(productId: Int, discountAmount: Double) {
        val current = _cartItemDiscounts.value.toMutableMap()
        if (discountAmount <= 0.0) {
            current.remove(productId)
        } else {
            current[productId] = StorePointRepository.roundMoney(discountAmount)
        }
        _cartItemDiscounts.value = current
    }

    fun clearItemDiscounts() {
        _cartItemDiscounts.value = emptyMap()
    }

    /**
     * Session/UI state cache (cart draft, last payment method, last tabs).
     *
     * The cart draft is mirrored to disk on every mutation so an interrupted sale
     * survives a crash or a kiosk reboot. Restoration re-resolves product ids against
     * the live catalogue so stale prices and stock levels are never resurrected.
     */
    val sessionCache = SessionStateCache(context)

    /**
     * Reactive count of lines recovered by the most recent [restoreCartDraft] call.
     *
     * Exposed as both [restoredCartLineCountFlow] (for reactive Compose collection) and
     * [restoredCartLineCount] (for backward-compatible synchronous access).
     */
    private val _restoredCartLineCount = MutableStateFlow(0)
    val restoredCartLineCountFlow: StateFlow<Int> = _restoredCartLineCount.asStateFlow()

    var restoredCartLineCount: Int
        get() = _restoredCartLineCount.value
        internal set(value) {
            _restoredCartLineCount.value = value
        }

    /** Gates cart autosave until initial draft restore completes so cold launch never wipes saved drafts. */
    internal val isCartRestoreReady = MutableStateFlow(false)

    /** Clears the "basket restored" acknowledgement once the POS screen has shown it. */
    fun acknowledgeCartRestore() {
        restoredCartLineCount = 0
        sessionCache.didRestoreCart = false
    }

    /**
     * Re-populates the cart from the persisted draft against live Room products and variants.
     *
     * Called after authentication. Lines whose product no longer exists, or whose
     * quantity now exceeds available stock, are dropped rather than restored at an
     * invalid value — while preserving selected variants and per-unit discounts.
     */
    fun restoreCartDraft() {
        launchSafe {
            try {
                val restored = cartDraftCoordinator.restoreAgainstLiveCatalog()
                if (restored != null) {
                    if (restored.cartMap.isNotEmpty()) {
                        _cartMap.value = restored.cartMap
                        _selectedCartUoms.value = restored.selectedUoms
                        _cartItemDiscounts.value = restored.itemDiscounts
                    }
                    if (restored.droppedLineCount > 0) {
                        android.util.Log.i(
                            "StorePointViewModel",
                            "Cart restore dropped ${restored.droppedLineCount} unavailable line(s)"
                        )
                    }
                    restoredCartLineCount = restored.cartMap.size
                }
            } catch (e: Exception) {
                android.util.Log.w("StorePointViewModel", "Cart draft restore failed: ${e.message}")
            } finally {
                isCartRestoreReady.value = true
            }
        }
    }


    fun getDrawerPayoutsInActiveSession(): Double = shiftGetDrawerPayoutsInActiveSessionImpl()
    fun getCurrentDrawerCash(): Double = shiftGetCurrentDrawerCashImpl()

    // Filters and query state
    val searchBarcodeQuery = MutableStateFlow("")
    val searchProductQuery = MutableStateFlow("")
    val selectedCategoryFilter = MutableStateFlow<Category?>(null)

    // Scanner dialog flag
    var isScannerOpen = MutableStateFlow(false)

    // --- System Observability & Crash Diagnostics ---
    val crashLogs = MutableStateFlow<List<CrashDiagnosticsManager.CrashRecord>>(emptyList())

    // --- Disaster Recovery & Database Backup ---
    val backupSnapshots = MutableStateFlow<List<File>>(emptyList())

    val printerType = MutableStateFlow(runCatching { prefs.getString("printer_type", EscPosHelper.PrinterType.SYSTEM_SPOOLER.name) }.getOrNull() ?: EscPosHelper.PrinterType.SYSTEM_SPOOLER.name)
    val printerIpAddress = MutableStateFlow(runCatching { prefs.getString("printer_ip", "192.168.1.100") }.getOrNull() ?: "192.168.1.100")
    val printerPort = MutableStateFlow(runCatching { prefs.getInt("printer_port", 9100) }.getOrDefault(9100))
    val printerBtMac = MutableStateFlow(runCatching { prefs.getString("printer_bt_mac", "") }.getOrNull() ?: "")
    val printerDeviceName = MutableStateFlow(runCatching { prefs.getString("printer_device_name", "") }.getOrNull() ?: "")
    val printerUsbIdentifier = MutableStateFlow(runCatching { prefs.getString("printer_usb_id", "") }.getOrNull() ?: "")
    val isAutoKickDrawerEnabled = MutableStateFlow(runCatching { prefs.getBoolean("auto_kick_drawer", true) }.getOrDefault(true))
    val is80mmThermal = MutableStateFlow(runCatching { prefs.getBoolean("is_80mm_thermal", false) }.getOrDefault(false))
    val printerHasAutoCutter = MutableStateFlow(runCatching { prefs.getBoolean("printer_has_cutter", false) }.getOrDefault(false))
    val storeTin = MutableStateFlow(runCatching { prefs.getString("store_tin", "VAT Reg. TIN: 000-123-456-000") }.getOrNull() ?: "VAT Reg. TIN: 000-123-456-000")
    val storeAddress = MutableStateFlow(runCatching { prefs.getString("store_address", "") }.getOrNull() ?: "")
    val receiptHeader = MutableStateFlow(runCatching { prefs.getString("receipt_header", "") }.getOrNull() ?: "")
    val receiptFooter = MutableStateFlow(runCatching { prefs.getString("receipt_footer", "Thank you for your business! Please come again.") }.getOrNull() ?: "Thank you for your business! Please come again.")
    val printReceiptBarcode = MutableStateFlow(runCatching { prefs.getBoolean("print_receipt_barcode", true) }.getOrDefault(true))

    // --- Appearance & Alert Threshold Preferences (SharedPreferences-backed; zero DB migration) ---
    val appThemeMode = MutableStateFlow(
        AppThemeMode.fromPreference(runCatching { prefs.getString("app_theme_mode", AppThemeMode.SYSTEM.name) }.getOrNull())
    )
    val lowStockThreshold = MutableStateFlow(
        StoreAlertPreferences.clampLowStockThreshold(
            runCatching { prefs.getInt("low_stock_threshold", StoreAlertPreferences.DEFAULT_LOW_STOCK_THRESHOLD) }
                .getOrDefault(StoreAlertPreferences.DEFAULT_LOW_STOCK_THRESHOLD)
        )
    )
    val expiryWarningDays = MutableStateFlow(
        StoreAlertPreferences.clampExpiryWarningDays(
            runCatching { prefs.getInt("expiry_warning_days", StoreAlertPreferences.DEFAULT_EXPIRY_WARNING_DAYS) }
                .getOrDefault(StoreAlertPreferences.DEFAULT_EXPIRY_WARNING_DAYS)
        )
    )

    // --- Authentication & Terminal State (declared BEFORE init blocks to avoid Main.immediate races) ---
    val isKioskModeActive = MutableStateFlow(runCatching { prefs.getBoolean("is_kiosk_mode_active", false) }.getOrDefault(false))
    val isKioskLockdownDegraded = MutableStateFlow(false)
    val isBiometricEnabled = MutableStateFlow(runCatching { prefs.getBoolean("is_biometric_enabled", true) }.getOrDefault(true))
    val lastPrintedReceipt = MutableStateFlow<LastPrintedReceiptPayload?>(null)
    val hidScannerSuppressed = MutableStateFlow(false)
    internal val hidScanCooldownGuard = BarcodeScanCooldownGuard()
    internal val posScanCooldownGuard = BarcodeScanCooldownGuard()
    private val _hidBarcodeScans = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val hidBarcodeScans: SharedFlow<String> = _hidBarcodeScans.asSharedFlow()
    fun emitHidBarcodeScan(barcode: String) {
        val trimmed = barcode.trim()
        if (trimmed.isEmpty()) return
        if (!hidScanCooldownGuard.shouldProcess(trimmed)) return
        _hidBarcodeScans.tryEmit(trimmed)
    }
    val lastLoggedInUser = MutableStateFlow(runCatching { prefs.getString("last_logged_in_user", null) }.getOrNull())
    val allowedTerminalApps = MutableStateFlow<Set<String>>(
        runCatching {
            DigitalServicesHelper.getAllowedApps(
                context.getSharedPreferences(DigitalServicesHelper.PREFS_NAME, Context.MODE_PRIVATE)
            )
        }.getOrDefault(DigitalServicesHelper.DEFAULT_ALLOWED_APPS)
    )
    val usersPendingPinReset: StateFlow<List<User>> = repository.usersPendingPinReset
        .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())
    val biometricEnrolledUsers: StateFlow<List<User>> = repository.biometricEnrolledUsers
        .safeRoomStateIn(SharingStarted.WhileSubscribed(5000), emptyList())

    internal val coroutineExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        if (throwable is kotlinx.coroutines.CancellationException) return@CoroutineExceptionHandler
        android.util.Log.e("StorePointViewModel", "Unhandled coroutine exception intercepted", throwable)
        runCatching { CrashDiagnosticsManager.logException(context, throwable) }
        emitUiMessage(
            "An unexpected error occurred: ${throwable.localizedMessage ?: throwable.javaClass.simpleName}",
            UiMessageSeverity.ERROR,
            longDuration = true
        )
    }

    internal fun launchSafe(
        coroutineContext: kotlin.coroutines.CoroutineContext = kotlin.coroutines.EmptyCoroutineContext,
        block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit
    ) = viewModelScope.launch(coroutineExceptionHandler + coroutineContext, block = block)

    init {
        // Mirror cart, UOM, and line-discount changes to the draft without wiping pre-existing
        // drafts during cold launch before restoreCartDraft() has run.
        launchSafe {
            combine(_cartMap, _selectedCartUoms, _cartItemDiscounts) { cart, uoms, discounts ->
                Triple(cart, uoms, discounts)
            }
                .drop(1)
                .collect { (cart, uoms, discounts) ->
                    if (!isCartRestoreReady.value && cart.isEmpty()) return@collect
                    runCatching { cartDraftCoordinator.persistDraft(cart, uoms, discounts) }
                }
        }
        // Pre-populate core default accounts and product folders asynchronously.
        launchSafe {
            try {
                repository.prePopulateData()
                val config = withTimeoutOrNull(3000L) {
                    repository.storeConfig.filterNotNull().first()
                }
                if (config?.setupCompleted == true) {
                    checkAndPerformDailyAutoBackup()
                }
            } catch (e: Throwable) {
                android.util.Log.e("StorePointViewModel", "Error initializing store configuration / database", e)
            } finally {
                isDatabaseReady.value = true
                checkDatabaseHealth()
            }
        }
        runCatching { refreshCrashLogs() }
        runCatching { refreshBackupSnapshots() }
    }

    fun checkDatabaseHealth() = setupCheckDatabaseHealthImpl()

    fun runWalCheckpoint(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        launchSafe {
            val ok = withContext(Dispatchers.IO) { AppDatabase.runWalCheckpoint(context) }
            val report = withContext(Dispatchers.IO) { AppDatabase.checkConnectionHealth(context) }
            databaseHealth.value = report
            val msg = if (ok) {
                "SQLite WAL compacted (${report.walSizeKb} KB remaining)."
            } else {
                "WAL checkpoint could not run right now."
            }
            emitUiMessage(msg, if (ok) UiMessageSeverity.SUCCESS else UiMessageSeverity.WARNING)
            onResult(ok, msg)
        }
    }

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
        countryCode: String = com.munzo.storepoint.data.RegionCatalog.COUNTRY_PH,
        taxLabel: String = com.munzo.storepoint.data.RegionCatalog.TAX_LABEL_VAT,
        isTaxInclusive: Boolean = true
    ) = setupCompleteInitialSetupImpl(
        storeName, currency, taxPercent, adminUser, adminPass, adminName, adminPhone,
        hasGCash, hasMaya, hasLoad, smartLoadBalance, globeLoadBalance,
        loadServiceFee, gcashServiceFee, mayaServiceFee, mayaBankFee,
        countryCode, taxLabel, isTaxInclusive
    )

    // --- Authentication & User Forwarders ---
    fun toggleKioskMode(active: Boolean) = authToggleKioskModeImpl(active)
    fun loginWithBarcode(barcodeId: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) =
        authLoginWithBarcodeImpl(barcodeId, onSuccess, onFailure)
    fun addAllowedTerminalApp(pkg: String) = authAddAllowedTerminalAppImpl(pkg)
    fun removeAllowedTerminalApp(pkg: String) = authRemoveAllowedTerminalAppImpl(pkg)
    fun switchCashierWithPin(pin: String, onResult: (Boolean, String, User?) -> Unit) =
        authSwitchCashierWithPinImpl(pin, onResult)
    fun switchCashierWithUser(user: User) = authSwitchCashierWithUserImpl(user)
    fun resetAdminPin(adminUsername: String, currentPinOrRecoveryKey: String, newPin: String, onResult: (Boolean, String) -> Unit) =
        authResetAdminPinImpl(adminUsername, currentPinOrRecoveryKey, newPin, onResult)
    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("is_biometric_enabled", enabled).apply()
        isBiometricEnabled.value = enabled
    }
    fun setAppThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("app_theme_mode", mode.name).apply()
        appThemeMode.value = mode
    }
    fun setLowStockThreshold(threshold: Int) {
        val clamped = StoreAlertPreferences.clampLowStockThreshold(threshold)
        prefs.edit().putInt("low_stock_threshold", clamped).apply()
        lowStockThreshold.value = clamped
    }
    fun setExpiryWarningDays(days: Int) {
        val clamped = StoreAlertPreferences.clampExpiryWarningDays(days)
        prefs.edit().putInt("expiry_warning_days", clamped).apply()
        expiryWarningDays.value = clamped
    }
    fun resetPin(username: String, newPin: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) =
        authResetPinImpl(username, newPin, onSuccess, onFailure)
    fun verifyPinResetAuthorization(username: String, currentPin: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) =
        authVerifyPinResetAuthorizationImpl(username, currentPin, onSuccess, onFailure)
    fun lookupLoginAccount(
        username: String,
        onResult: (com.munzo.storepoint.ui.screens.LoginAccountLookupResult) -> Unit
    ) = authLookupLoginAccountImpl(username, onResult)
    fun login(username: String, pass: String, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) =
        authLoginImpl(username, pass, onSuccess, onFailure)
    fun setBiometricEnrolledForUser(username: String, enrolled: Boolean) =
        authSetBiometricEnrolledForUserImpl(username, enrolled)
    fun verifyKioskUnlock(
        pin: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
        lockoutKey: String = KIOSK_UNLOCK_LOCKOUT_KEY
    ) = authVerifyKioskUnlockImpl(pin, onSuccess, onFailure, lockoutKey)
    fun loginWithBiometric(targetUsername: String?, onSuccess: (User) -> Unit, onFailure: (String) -> Unit) =
        authLoginWithBiometricImpl(targetUsername, onSuccess, onFailure)
    fun logout() = authLogoutImpl()
    fun saveUser(user: User) = authSaveUserImpl(user)
    fun resetUserPin(username: String, newPin: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) =
        authResetUserPinImpl(username, newPin, onResult)
    fun deleteUser(username: String) = authDeleteUserImpl(username)

    // --- Shift Session & Wallet Forwarders ---
    fun startCashierShift(
        startingCash: Double,
        startingSmartLoad: Double? = null,
        startingGlobeLoad: Double? = null,
        startingGCash: Double? = null,
        startingMaya: Double? = null
    ) = shiftStartCashierShiftImpl(
        startingCash = startingCash,
        startingSmartLoad = startingSmartLoad,
        startingGlobeLoad = startingGlobeLoad,
        startingGCash = startingGCash,
        startingMaya = startingMaya
    )

    fun closeCashierShift(
        endingCash: Double,
        endingGCash: Double? = null,
        endingSmartLoad: Double? = null,
        endingGlobeLoad: Double? = null,
        endingMaya: Double? = null
    ) = shiftCloseCashierShiftImpl(
        endingCash = endingCash,
        endingGCash = endingGCash,
        endingSmartLoad = endingSmartLoad,
        endingGlobeLoad = endingGlobeLoad,
        endingMaya = endingMaya
    )

    suspend fun computeShiftCloseSummary(session: CashierSession): ShiftCloseSummary =
        shiftWalletCoordinator.computeShiftCloseSummary(session, storeConfig.value)

    fun reloadWallet(
        walletLabel: String,
        amount: Double,
        reference: String = "",
        notes: String = "",
        onSuccess: (Double) -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) = shiftReloadWalletImpl(walletLabel, amount, reference, notes, onSuccess, onFailure)

    fun reconcileWalletBalance(
        walletLabel: String,
        countedBalance: Double,
        notes: String = "",
        onSuccess: (Double) -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) = shiftReconcileWalletBalanceImpl(walletLabel, countedBalance, notes, onSuccess, onFailure)

    suspend fun getSystemDerivedWalletBalance(walletLabel: String): Double =
        shiftGetSystemDerivedWalletBalanceImpl(walletLabel)

    suspend fun getRecentWalletHistory(walletLabel: String, limit: Int = 50): List<WalletLedgerEntry> =
        shiftGetRecentWalletHistoryImpl(walletLabel, limit)

    suspend fun recordWalletConsumption(walletLabel: String, amount: Double, reference: String = "") =
        shiftRecordWalletConsumptionImpl(walletLabel, amount, reference)

    @Deprecated("Use reloadWallet() to add funds, or reconcileWalletBalance() to correct.")
    fun updateGCashBalance(newBalance: Double) {
        reconcileWalletBalance("GCash", newBalance, notes = "Set via legacy balance editor")
    }

    @Deprecated("Use reloadWallet() to add funds, or reconcileWalletBalance() to correct.")
    fun updateMayaBalance(newBalance: Double) {
        reconcileWalletBalance("Maya", newBalance, notes = "Set via legacy balance editor")
    }

    @Deprecated("Use reloadWallet() to add funds, or reconcileWalletBalance() to correct.")
    fun updateSmartLoadBalance(newBalance: Double) {
        reconcileWalletBalance("Smart", newBalance, notes = "Set via legacy balance editor")
    }

    @Deprecated("Use reloadWallet() to add funds, or reconcileWalletBalance() to correct.")
    fun updateGlobeLoadBalance(newBalance: Double) {
        reconcileWalletBalance("Globe", newBalance, notes = "Set via legacy balance editor")
    }

    fun updateDigitalServiceFees(
        loadFee: Double,
        gcashFee: Double,
        mayaFee: Double,
        mayaBankFee: Double
    ) = shiftUpdateDigitalServiceFeesImpl(loadFee, gcashFee, mayaFee, mayaBankFee)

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
        storeName = storeName,
        currencySymbol = currencySymbol,
        taxPercentage = taxPercentage,
        hasGCash = hasGCash,
        hasMaya = hasMaya,
        hasLoad = hasLoad,
        countryCode = countryCode,
        taxLabel = taxLabel,
        isTaxInclusive = isTaxInclusive,
        onResult = onResult
    )

    // --- Cart & POS Operations Forwarders ---
    fun selectCartUom(productId: Int, uom: UomOption) = cartSelectUomImpl(productId, uom)
    fun addToCart(product: Product, quantity: Int = 1) = cartAddToCartImpl(product, quantity)
    fun updateCartQuantity(product: Product, quantity: Int) = cartUpdateQuantityImpl(product, quantity)
    fun removeFromCart(product: Product) = cartRemoveFromCartImpl(product)
    fun clearCart() = cartClearCartImpl()
    fun handleBarcodeScan(barcode: String, quantity: Int = 1, applyCooldown: Boolean = false) =
        cartHandleBarcodeScanImpl(barcode, quantity, applyCooldown)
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
        paymentMethod = paymentMethod,
        cashPaid = cashPaid,
        subtotal = subtotal,
        taxAmount = taxAmount,
        totalAmount = totalAmount,
        checkoutItems = checkoutItems,
        customerName = customerName,
        customerId = customerId,
        nonCashPaid = nonCashPaid,
        discountType = discountType,
        discountAmount = discountAmount,
        vatExemptSales = vatExemptSales,
        seniorPwdName = seniorPwdName,
        seniorPwdId = seniorPwdId,
        onError = onError,
        onSuccess = onSuccess
    )

    // --- Inventory & Products Forwarders ---
    fun exportInventoryJson(): String = inventoryExportJsonImpl()
    fun exportInventoryPackage(): String = inventoryExportPackageImpl()
    fun importInventoryJson(jsonStr: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) = inventoryImportJsonImpl(jsonStr, onSuccess, onFailure)
    fun importInventoryPackageDetailed(rawContent: String, onSuccess: (Int, Int) -> Unit, onFailure: (String) -> Unit) =
        inventoryImportPackageDetailedImpl(rawContent, onSuccess, onFailure)
    fun shareInventoryViaQuickShare(context: Context) = inventoryShareViaQuickShareImpl(context)
    fun shareStockSheetCsv(context: Context) = inventoryShareStockSheetCsvImpl(context)
    fun saveCategory(category: Category) = inventorySaveCategoryImpl(category)
    fun deleteCategory(id: Int) = inventoryDeleteCategoryImpl(id)
    fun saveProduct(product: Product) = inventorySaveProductImpl(product)
    fun deleteProduct(id: Int) = inventoryDeleteProductImpl(id)
    fun restockProductWithUom(
        product: Product,
        quantity: Int,
        multiplier: Int,
        totalCost: Double?,
        payFromDrawer: Boolean = false,
        onPayoutError: (String) -> Unit = {}
    ) = inventoryRestockProductWithUomImpl(product, quantity, multiplier, totalCost, payFromDrawer, onPayoutError)
    fun getActiveUomsForProduct(product: Product): List<UomOption> = inventoryGetActiveUomsForProductImpl(product)
    fun batchSyncStockAudit(adjustments: Map<Int, Int>, onComplete: (Int) -> Unit = {}) =
        inventoryBatchSyncStockAuditImpl(adjustments, onComplete)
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
    fun printDrawerSlipHardware(
        drawerTransaction: DrawerTransaction,
        balanceBefore: Double? = null,
        balanceAfter: Double? = null,
        onCompleted: (Boolean, String) -> Unit = { _, _ -> }
    ) = hardwarePrintDrawerSlipImpl(drawerTransaction, balanceBefore, balanceAfter, onCompleted)
    fun updateReceiptBranding(tin: String, address: String, header: String, footer: String, printBarcode: Boolean = true) {
        prefs.edit()
            .putString("store_tin", tin)
            .putString("store_address", address)
            .putString("receipt_header", header)
            .putString("receipt_footer", footer)
            .putBoolean("print_receipt_barcode", printBarcode)
            .apply()
        storeTin.value = tin
        storeAddress.value = address
        receiptHeader.value = header
        receiptFooter.value = footer
        printReceiptBarcode.value = printBarcode
    }
    fun logCashInOutDrawerTransaction(
        type: String,
        amount: Double,
        reason: String,
        kickDrawer: Boolean = true,
        printSlip: Boolean = true,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) = hardwareLogCashInOutDrawerTransactionImpl(type, amount, reason, kickDrawer, printSlip, onResult)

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

    // --- Suppliers & Purchase Orders Forwarders ---
    fun saveSupplier(supplier: Supplier, onSuccess: () -> Unit = {}) = purchasesSaveSupplierImpl(supplier, onSuccess)
    fun deleteSupplier(supplierId: Int, onSuccess: () -> Unit = {}) = purchasesDeleteSupplierImpl(supplierId, onSuccess)
    fun createPurchaseOrder(
        supplier: Supplier,
        expectedDeliveryDate: Long?,
        items: List<Pair<Product, Pair<Int, Double>>>,
        notes: String,
        onSuccess: (PurchaseOrder) -> Unit
    ) = purchasesCreatePurchaseOrderImpl(supplier, expectedDeliveryDate, items, notes, onSuccess)
    fun receivePurchaseOrder(
        poId: Int,
        receivedItems: List<Pair<Int, Int>>,
        paymentStatus: String,
        onSuccess: () -> Unit
    ) = purchasesReceivePurchaseOrderImpl(poId, receivedItems, paymentStatus, onSuccess)
    fun cancelPurchaseOrder(poId: Int, onSuccess: () -> Unit = {}) = purchasesCancelPurchaseOrderImpl(poId, onSuccess)
    fun deletePurchaseOrder(poId: Int, onSuccess: () -> Unit = {}) = purchasesDeletePurchaseOrderImpl(poId, onSuccess)

    // --- In-App Updates Forwarders ---
    fun checkForAppUpdates(currentVersion: String = APP_VERSION, onComplete: (AppUpdateInfo?) -> Unit = {}) = updatesCheckForAppUpdatesImpl(currentVersion, onComplete)
    fun startUpdateDownload(context: Context, downloadUrl: String, fileName: String = "StorePoint-update.apk") = updatesStartUpdateDownloadImpl(context, downloadUrl, fileName)
    fun installDownloadedApk(context: Context, apkFile: File) = updatesInstallDownloadedApkImpl(context, apkFile)
    fun clearUpdateState() = updatesClearUpdateStateImpl()

    // --- Returns & Refunds Forwarders ---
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

    // --- Payment Schedules Forwarders ---
    fun addPaymentSchedule(title: String, amount: Double, dueDate: String, category: String, priority: String, paymentMethod: String = "CASH") = schedulesAddPaymentScheduleImpl(title, amount, dueDate, category, priority, paymentMethod)
    fun togglePaymentScheduleStatus(schedule: PaymentSchedule) = schedulesTogglePaymentScheduleStatusImpl(schedule)
    fun deletePaymentSchedule(schedule: PaymentSchedule) = schedulesDeletePaymentScheduleImpl(schedule)

    // --- Offline Extensions (Suki Tab, Print Queue, X-Reading, Quick-Sell, CSV) ---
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

    // --- Returns, Refunds & Item Exchanges ---
    data class ReturnItemDraft(
        val originalItem: TransactionItem,
        val returnQuantity: Int,
        val unitRefundPrice: Double,
        val restockToInventory: Boolean
    )

    override fun onCleared() {
        super.onCleared()
        try {
            toneGenerator?.release()
        } catch (e: Exception) {
            android.util.Log.e("StorePointViewModel", "Error releasing ToneGenerator", e)
        } finally {
            toneGenerator = null
        }
    }
}
