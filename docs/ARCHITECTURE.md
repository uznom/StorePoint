# StorePoint Architecture Documentation

## Overview

StorePoint (`v1.0.2.6`, `minSdk 24`, `targetSdk 36`, `compileSdk 36.1`) is an offline-first Point of Sale (POS) and inventory management application built for Android devices using **Kotlin 2.2.10**, **Jetpack Compose (BOM 2026.06.01, Material 3 `1.5.0-alpha17`)**, and **Room SQLite 2.8.5 (Schema v25)**. The system is designed for high reliability, fast checkout speeds up to 10,000+ SKUs, zero-network dependency, and resilience against sudden power loss or process termination.

---

## Architectural Principles

1. **Offline-First / Local Master**: The local SQLite database (Room `v25`, WAL journal mode) is the authoritative source of truth. No cloud sync is required for operation.
2. **Unidirectional Data Flow (UDF)**: Screens observe lifecycle-aware `StateFlow` streams emitted by `StorePointViewModel` (`collectAsStateWithLifecycle`) and trigger mutations delegated through focused domain coordinators and repositories.
3. **Declarative Adaptive UI**: 100% Jetpack Compose with Material 3 Expressive (`Hero*` component library) and `WindowLayout` adaptive sizing (`Compact`, `Medium`, `Expanded`).
4. **Fail-Safe Multi-Stage Boot**: `MainActivity` evaluates `StartupBootGuard` and runs `DatabaseRecoveryManager.verifyOrRecoverDatabase` off the main thread before creating `StorePointViewModel`, routing fatal errors or crash loops to `StartupSafeModeScreen` and delaying healthy-boot marking until initial frames render.
5. **Zero-Data-Loss Migrations**: Incremental schema migrations (`MIGRATION_1_2` through `MIGRATION_24_25`) safeguard historical retail data with no silent destructive forward upgrade fallback.

---

## High-Level Component Diagram

```text
+--------------------------------------------------------------------------+
|                           Jetpack Compose UI                             |
|  CashierPOSScreen      AdminDashboardScreen       InventoryPortalScreen  |
|  LoginScreen           OnboardingScreen           SetupScreen            |
|  StartupSafeModeScreen DatabaseRecoveryPrompt     AboutScreen            |
+--------------------------------------------------------------------------+
                                    |
                          StateFlow / UiEvents
                                    v
+--------------------------------------------------------------------------+
|                  StorePointViewModel + Domain Extensions                 |
|  Auth | Cart | Inventory | OfflineExt | Production | Purchases | Shift   |
|  Reconciliation | Returns | Schedules | Setup | Hardware | Backup        |
+--------------------------------------------------------------------------+
                                    |
                          Domain Coordinators
                                    v
+--------------------------------------------------------------------------+
|  CatalogIndexingEngine | CartDraftCoordinator | PosCheckoutCoordinator   |
|  ShiftWalletCoordinator | CashDrawerCoordinator | ProductionBomCoord.    |
|  HardwarePrinterCoordinator                                              |
+--------------------------------------------------------------------------+
                                    |
                         Coroutines / Transactions
                                    v
+--------------------------------------------------------------------------+
|                            Repository Layer                              |
|  StorePointRepository (facade)                                           |
|  • SalesCheckoutRepository        • CatalogInventoryRepository           |
|  • PurchasingProductionRepository • ShiftUserConfigRepository            |
|  • OfflineExtensionRepository                                            |
+--------------------------------------------------------------------------+
                                    |
                             Room SQLite (WAL)
                                    v
+--------------------------------------------------------------------------+
|                 AppDatabase (Version 25 — 26 Entities, 19 DAOs)          |
|  • store_config                  • user_accounts                         |
|  • categories                    • products & products_fts (FTS4)        |
|  • product_variants              • cashier_sessions                      |
|  • transactions                  • transaction_items                     |
|  • parked_transactions           • parked_transaction_items              |
|  • drawer_transactions           • payment_schedules                     |
|  • return_transactions           • return_items                          |
|  • suppliers                     • purchase_orders                       |
|  • purchase_order_items          • wallet_ledger_entries                 |
|  • shift_reconciliations         • bill_of_materials                     |
|  • production_logs               • inventory_movements                   |
|  • customer_accounts             • customer_credit_entries               |
|  • pending_print_jobs                                                    |
+--------------------------------------------------------------------------+
```

---

## Database Schema & Indexing Highlights (v25)

- **Catalog, Variants & FTS4**: `Product` (including BNPC 5% eligibility and VAT-exempt flags), `ProductVariant`, `Category`, and `ProductFts` (`@Fts4` virtual table synced for instant 10,000+ SKU prefix search).
- **POS Transactions & Cart Drafts**: `Transaction` (including statutory discount metadata: `discountType`, `discountAmount`, `vatExemptSales`, `seniorPwdName`, `seniorPwdId`), `TransactionItem`, `ParkedTransaction`, and `ParkedTransactionItem`.
- **Shifts, Wallets & Audit Ledgers**: `CashierSession`, `DrawerTransaction`, `WalletLedgerEntry`, `ShiftReconciliation`, and `InventoryMovementEntity`.
- **Suki Credit (*Utang*)**: `CustomerAccount` and `CustomerCreditEntry`.
- **Returns, Procurement & Production**: `ReturnTransaction`, `ReturnItem`, `Supplier`, `PurchaseOrder`, `PurchaseOrderItem`, `PaymentSchedule`, `BillOfMaterials`, `ProductionLogEntity`, and `PendingPrintJob`.
- **Composite B-Tree Indexes (v22–v23)**: Covering indexes on `products(name)`, `products(categoryId, name)`, `products(stockCount, lowStockThreshold)`, `products(isFavorite, itemsSold)`, `products(barcode)`, and `product_variants(barcode)`.
- **PRAGMA Tuning**: `foreign_keys = ON` (enabled post-migration in `onOpen`), `cache_size` right-sized (`8MB` 64-bit / `4MB` 32-bit), `temp_store = MEMORY`, `synchronous = NORMAL`, `busy_timeout = 5000`, and `wal_autocheckpoint = 1000`.

---

## Navigation & Backstack Safety

`MainActivity` uses **Navigation Compose 2.9.8** with guarded single-top transitions:
- `login` → `cashier_pos` / `inventory_portal` uses a guarded `navigateFromLogin(role)` verifying the current destination is still `"login"` with `launchSingleTop = true` so concurrent auth state updates never push duplicate POS destinations or stacked Shift Start dialogs.
- `admin_dashboard` → `cashier_pos` pops back to existing `"cashier_pos"` before falling back to navigation.
- Root notification banners (`StorePointUiEventHost`) dock at `TopCenter` below the status bar so bottom checkout and dialog CTAs are never obstructed.

---

## Hardware Integrations

1. **Camera Barcode Scanning (`CameraPreviewView.kt`)**: **CameraX 1.7.0** + **ML Kit Barcode Scanning 17.3.0** with cooldown debouncing and continuous-scan support.
2. **USB/Bluetooth HID Scanners (`HidBarcodeScannerBuffer.kt`)**: Captures rapid hardware key-event streams cleanly outside text fields.
3. **ESC/POS Thermal Printing (`EscPosHelper.kt`, `UsbPrinterHelper.kt`)**: Supports 58mm (32 cols) and 80mm (48 cols) Bluetooth SPP and USB printers with persistent `PendingPrintJob` spooling.

---

## Backup, Security & Recovery

- **Encrypted Backups (`DatabaseBackupManager.kt`, `BackupIntegrityCodec.kt`, `StreamingCanonicalJsonWriter.kt`, `StreamingBackupMetadataPeeker.kt`)**: Streaming JSON export/import with AES-GCM encryption and HMAC-SHA256 integrity signatures.
- **PIN Security (`SecurityHelper.kt`, `BiometricAuthHelper.kt`)**: PBKDF2-salted PIN hashing, constant-time verification, lockout protection, and AndroidX Biometric `1.4.0`.
- **Crash-Loop Guard & Recovery (`StartupBootGuard.kt`, `DatabaseRecoveryManager.kt`, `CrashDiagnosticsManager.kt`)**: Detects repeated unfinished/crashing launches, quarantines corrupt SQLite files (`-wal`/`-shm`/`-journal`) into `db_quarantine/`, and presents `StartupSafeModeScreen` or `DatabaseRecoveryPromptScreen` with stock Material 3 components.
