<div align="center">
  <img src="app/src/main/res/drawable/img_storepoint_logo.png" width="136" height="136" alt="StorePoint App Icon" />

  # StorePoint
  ### Offline-First POS & Inventory Management Terminal

  **Made by [uznom](https://github.com/uznom)** • [**⭐ Star this project on GitHub**](https://github.com/uznom/StorePoint)

  [![Made by uznom](https://img.shields.io/badge/Made%20by-uznom-0035EA.svg?logo=github&logoColor=white)](https://github.com/uznom)
  [![GitHub Stars](https://img.shields.io/github/stars/uznom/StorePoint?style=social)](https://github.com/uznom/StorePoint)
  [![Kotlin](https://img.shields.io/badge/Kotlin-2.3.10-7F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)
  [![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4.svg?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
  [![Room](https://img.shields.io/badge/Room%20SQLite-v23%20Indexed-3DDC84.svg?logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
  [![MinSdk](https://img.shields.io/badge/MinSdk-26%20(Android%208.0)-FF6F00.svg)](https://developer.android.com/about/versions/oreo)
  [![TargetSdk](https://img.shields.io/badge/TargetSdk-36%20(Android%2016)-00897B.svg)](https://developer.android.com/about)
  [![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
</div>

---

**StorePoint** is a production-grade, 100% offline-first Point of Sale (POS) and inventory management Android application engineered for micro-retailers, neighborhood groceries, and Philippine *sari-sari* stores. Built by **[uznom](https://github.com/uznom)** with **Kotlin**, **Jetpack Compose (Material 3 Expressive)**, and **Room SQLite (Schema v23)**, StorePoint delivers zero-lag performance up to **10,000+ SKUs** with zero internet dependency, zero subscription fees, and complete on-device data ownership.

> 💡 **Enjoying StorePoint?** Please consider giving the repository a **[⭐ Star on GitHub](https://github.com/uznom/StorePoint)** and following **[@uznom](https://github.com/uznom)** to support ongoing open-source development!

---

## Screenshots

### Tablet Terminal Layouts (Adaptive Expanded Mode)

| Cashier POS Register | Admin Center & Live Analytics |
| :---: | :---: |
| <img src="docs/screenshots/cashier_pos_tablet.png" alt="StorePoint Cashier POS Tablet" width="100%" /> | <img src="docs/screenshots/admin_dashboard_tablet.png" alt="StorePoint Admin Dashboard Tablet" width="100%" /> |
| *Split-pane product catalog, Quick Sell bar, barcode scan input, and live checkout register (₱ PHP)* | *Today's sales total, hourly pulse, payment mix, low-stock restock alerts, and expiry tracking* |

### Phone Layouts (Adaptive Compact Mode)

| Mobile Checkout Register | Inventory & Audit Console | 2-Stage Staff Sign-In |
| :---: | :---: | :---: |
| <img src="docs/screenshots/cashier_pos_mobile.png" alt="StorePoint Mobile Checkout Register" width="260" /> | <img src="docs/screenshots/inventory_portal.png" alt="StorePoint Inventory and Audit Console" width="260" /> | <img src="docs/screenshots/login_screen.png" alt="StorePoint Staff Sign-In Screen" width="260" /> |
| *Compact Cart / Catalog / Digital tabs with steppers, Park, and Charge CTA* | *Price Check, Stocktake Audit, and Quick Share catalog tools* | *2-step username + PIN terminal access with lockout protection* |

---

## Key Capabilities

### 🛒 High-Speed Cashier POS & 10,000-SKU Zero-Lag Engine
- **Pre-Computed Catalog Indexing (`CatalogIndexingEngine`)**: O(1) barcode hash lookups (`productBarcodeIndex`, `variantBarcodeIndex`), pre-normalized search tokens, category buckets, and paginated Compose grids keep scrolling, searching, and barcode checkout under a few milliseconds even with 10,000+ SKUs.
- **Camera & Hardware Barcode Scanning**: Integrated CameraX + Google ML Kit scanner with rapid scan-gun cooldown guards and hardware USB/Bluetooth HID barcode scanner support.
- **Multi-UOM & *"Tingi"* Packaging Variants**: Native support for single pieces (*tingi*), 3-packs, 6-packs, dozen cases, and master cartons with automatic base-unit stock multiplier deduction and variant-specific barcodes.
- **Resilient Cart Draft Recovery (`CartDraftCoordinator`)**: Active carts and parked/held customer orders persist automatically to Room so mid-transaction progress survives app restarts or power interruptions.
- **Discounts, Tax & Statutory Exemptions**: Custom percentage or peso discounts, configurable tax rates, and statutory Senior Citizen / PWD VAT exemption tracking with ID logging.
- **Multi-Tender & Split Checkout**: Cash, GCash, Maya, Store Credit (*Utang* / Suki Ledger), and multi-method split payments with digital reference tracking.

### 📱 Digital Wallets, E-Load & Shift Reconciliation
- **GCash, Maya & Telco E-Load Ledger (`ShiftWalletCoordinator`)**: Track Cash-In, Cash-Out, and E-Load transactions with automated service fee computation and explicit fee collection mode (*Cash in Drawer* vs. *Deducted from Wallet*).
- **X-Read & Z-Read Shift Reports**: Opening cash float, Paid-In / Paid-Out drawer adjustments, and end-of-shift reconciliation comparing expected vs. counted cash, GCash, and Maya balances.

### 📦 Dedicated Inventory & Stocktake Audit Portal
- **Price Check & Instant Lookup**: Dedicated full-screen portal for fast barcode/name price checks, shelf location inspection, and variant pricing review.
- **Batch Stocktake Audit & Physical Count**: Scan or search products, input counted quantities, inspect real-time variance deltas, and commit atomic stock adjustments with audit trails.
- **Barcode Audit & Conflict Resolution**: Filter items missing barcodes, detect duplicate product/variant barcode collisions, and attach unrecognized scanned barcodes on the spot.
- **Bulk-to-Retail Repackaging (BOM)**: Convert bulk raw stock (e.g., 50 kg sacks) into retail units with automatic weighted-average cost recalculation.
- **Quick Share Catalog Export**: Export formatted price lists or low-stock replenishment sheets directly via Android Share Sheet or clipboard.

### 🤝 Suki Credit Ledger (*Utang* / Accounts Receivable)
- **Customer Profiles & Credit Limits**: Track customer balances, enforce maximum credit thresholds, and view itemized charge and payment histories.
- **Partial & Full Settlements**: Record debt repayments in Cash, GCash, or Maya and generate thermal payment receipts.

### 🔁 Returns, Refunds & Item Exchanges
- **Receipt Lookup & Itemized Returns**: Search past transactions by ID, customer, or date; return individual line items with quantity validation and reason codes (*Defective / Spoiled*, *Wrong Item*, *Customer Return*).
- **Restock vs. Shrinkage Control**: Automatically return salable items to active inventory (respecting variant UOM multipliers) or log damaged goods as shrinkage.

### 🚚 Suppliers, Purchase Orders & Restock Calendar
- **Vendor Directory & Purchase Orders**: Create purchase orders with expected delivery dates, receive partial or full shipments, and automatically update stock counts and landed unit costs.
- **Restock & Expiry Calendar**: Visual calendar tracking scheduled supplier deliveries, PO due dates, and upcoming product expirations.

### 🖨️ ESC/POS Thermal Printing & Offline Print Queue
- **58mm & 80mm Bluetooth Printers**: Native ESC/POS thermal formatting for sales receipts, shift Z-Reads, and Suki ledger statements.
- **Persistent Print Queue Spooler**: Failed or offline print jobs are queued automatically for one-tap retry when the printer reconnects.

### 🔒 Kiosk Lockdown, PIN Security & Encrypted Backups
- **Role-Based Access Control**: PBKDF2-Salted PIN authentication separating Admin Dashboards from Cashier POS terminals, with emergency offline recovery code support.
- **Dedicated Kiosk Mode & Startup Safe Mode**: Optional screen pinning / lock-task mode and automatic crash-loop safe mode diagnostics.
- **Encrypted & Signed Backups**: Export and restore full JSON snapshots protected by AES-GCM encryption and HMAC-SHA256 integrity signatures.

---

## Architecture & Tech Stack

StorePoint uses a modular **MVVM + Domain Coordinator + Repository** architecture backed by **Room SQLite (v23)**:

```
┌──────────────────────────────────────────────────────────────────────────┐
│                 Jetpack Compose UI (Material 3 Expressive)               │
│   CashierPOSScreen │ AdminDashboardScreen │ InventoryPortalScreen │ ...  │
└────────────────────────────────────▲─────────────────────────────────────┘
                                     │ Lifecycle-Aware StateFlow & UiEvents
┌────────────────────────────────────┴─────────────────────────────────────┐
│                     ViewModel & Domain Coordinators                      │
│              StorePointViewModel (Core + Domain Extensions)              │
│   CatalogIndexingEngine │ CartDraftCoordinator │ ShiftWalletCoordinator  │
└────────────────────────────────────▲─────────────────────────────────────┘
                                     │ Coroutines & Atomic Transactions
┌────────────────────────────────────┴─────────────────────────────────────┐
│                            Repository Layer                              │
│   StorePointRepository │ SalesCheckoutRepository │ InventoryOpsRepo      │
└────────────────────────────────────▲─────────────────────────────────────┘
                                     │ Room DAOs & Composite Indexes
┌────────────────────────────────────┴─────────────────────────────────────┐
│                      Room SQLite Database (Schema v23)                   │
│  Products │ Variants │ Transactions │ Shifts │ Suki │ POs │ Audit Logs   │
└──────────────────────────────────────────────────────────────────────────┘
```

| Layer | Technologies |
| :--- | :--- |
| **Language & Runtime** | Kotlin 2.3.10, Coroutines & `StateFlow`, Java 17 bytecode target |
| **UI & Design System** | Jetpack Compose, Material 3 Expressive (`Hero*` component system), Adaptive Window Size Classes (`Compact`, `Medium`, `Expanded`) |
| **Local Persistence** | Android Jetpack Room 2.7.0 (KSP), Schema **v23** with non-destructive migrations (`MIGRATION_1_2` .. `MIGRATION_22_23`) & composite B-tree indexes |
| **Camera & Scanning** | CameraX + Google ML Kit Barcode Scanning + Hardware HID key-event capture |
| **Hardware Printing** | Android Bluetooth Classic SPP (`EscPosHelper` 58mm/80mm formatter & print queue spooler) |
| **Testing** | JUnit 4, Robolectric JVM UI tests, 10,000-SKU performance benchmark suite, Roborazzi visual tests |

---

## Project Structure

```text
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/munzo/storepoint/
│   │   │   │   ├── MainActivity.kt                  # Navigation host, kiosk mode, startup safe mode
│   │   │   │   ├── StorePointApplication.kt         # App initialization & crash diagnostics hook
│   │   │   │   ├── StorePointDeviceAdminReceiver.kt # Optional device admin receiver for kiosk lock
│   │   │   │   ├── data/
│   │   │   │   │   ├── AppDatabase.kt               # Room Database v23 + DatabaseMigrationsV22/V23
│   │   │   │   │   ├── Entities.kt                  # Room entities & composite @Index definitions
│   │   │   │   │   ├── Daos.kt                      # Reactive Flow & suspend DAOs
│   │   │   │   │   ├── Repository.kt                # StorePointRepository facade
│   │   │   │   │   ├── SalesCheckoutRepository.kt   # Atomic checkout, returns, and shift persistence
│   │   │   │   │   └── InventoryOperationsRepository.kt # Stock adjustments, BOM, and PO receiving
│   │   │   │   ├── domain/
│   │   │   │   │   ├── CatalogIndexingEngine.kt     # 10,000-SKU off-thread indexing & fast search
│   │   │   │   │   ├── CartDraftCoordinator.kt      # Debounced cart draft persistence & recovery
│   │   │   │   │   └── ShiftWalletCoordinator.kt    # Cash, GCash, Maya & E-Load reconciliation math
│   │   │   │   ├── ui/
│   │   │   │   │   ├── StorePointViewModel.kt       # Core state holder + modular domain extensions
│   │   │   │   │   ├── components/                  # Material 3 Expressive Hero UI & pagination
│   │   │   │   │   ├── theme/                       # Color schemes, typography, shapes, tactile haptics
│   │   │   │   │   └── screens/                     # Cashier POS, Admin Dashboard tabs, Inventory Portal
│   │   │   │   └── util/
│   │   │   │       ├── EscPosHelper.kt              # 58mm/80mm ESC/POS thermal receipt formatter
│   │   │   │       ├── DatabaseBackupManager.kt     # AES-GCM encrypted & HMAC-signed JSON backup
│   │   │   │       ├── PinSecurityUtil.kt           # PBKDF2 PIN hashing & constant-time verification
│   │   │   │       └── CrashDiagnosticsManager.kt   # Local crash telemetry & safe-mode recovery
│   │   │   └── res/                                 # Adaptive icons, custom fonts, drawables, strings
│   │   └── test/java/com/munzo/storepoint/          # Unit, Robolectric UI, & 10k-SKU benchmark tests
│   └── build.gradle.kts
├── docs/
│   ├── ARCHITECTURE.md                              # Deep dive into data flow & Room schema
│   └── USER_GUIDE.md                                # Cashier & store owner manual
└── README.md
```

---

## Getting Started

### Prerequisites
- **Android Studio** Ladybug (2024.2+) or newer
- **JDK 17** or **JDK 21**
- **Android Device or Emulator** running Android 8.0 (API 26) or higher

### Build & Run Commands

```bash
# Clone the repository
git clone https://github.com/uznom/StorePoint.git
cd StorePoint

# Assemble Debug APK
gradle :app:assembleDebug

# Run all Unit, Robolectric UI, and 10,000-SKU Performance Benchmark tests
gradle :app:testDebugUnitTest

# Run specific benchmark or end-to-end UI walkthrough suites
gradle :app:testDebugUnitTest --tests "com.munzo.storepoint.TenThousandSkuPerformanceBenchmarkTest"
gradle :app:testDebugUnitTest --tests "com.munzo.storepoint.EndToEndUiNavigationWalkthroughTest"

# Regenerate README screenshots locally (no emulator required)
CAPTURE_STOREPOINT_SCREENSHOTS=true ./gradlew :app:testDebugUnitTest --tests "com.munzo.storepoint.ReadmeScreenshotCaptureTest"
```

---

## Database & Zero-Data-Loss Migrations

- **Room Schema Version**: **`23`**
- **Non-Destructive Incremental Migrations**: Full migration chain (`MIGRATION_1_2` through `MIGRATION_22_23`) preserves existing catalogs, historical transactions, customer *Utang* balances, and audit logs across upgrades.
- **Composite B-Tree Indexes (v22–v23)**: Indexed lookup paths on `products(name)`, `products(categoryId, name)`, `products(stockCount, lowStockThreshold)`, `products(isFavorite, itemsSold)`, `products(barcode)`, and `product_variants(barcode)` ensure instant queries at 10,000+ SKUs.
- **Portable Backups**: Export or restore full database snapshots from **Admin Dashboard → Security & System → Database Backup & Restore**.

---

## Documentation

- [Architecture & Technical Design](docs/ARCHITECTURE.md)
- [User Guide & Cashier Manual](docs/USER_GUIDE.md)

---

## Author & Community Support

- **Created & Maintained by**: **[uznom](https://github.com/uznom)** (`@uznom`)
- **GitHub Profile**: [https://github.com/uznom](https://github.com/uznom)
- **Project Repository**: [https://github.com/uznom/StorePoint](https://github.com/uznom/StorePoint)

### ⭐ Star the Project on GitHub
If **StorePoint** helps your store or inspires your Android Jetpack Compose projects, please **[⭐ Star the repository on GitHub](https://github.com/uznom/StorePoint)** — it helps others discover the project and motivates new releases!

---

## License

```text
Copyright 2026 uznom (https://github.com/uznom) & StorePoint Contributors

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```
