# StorePoint User Guide & Cashier Manual

A practical guide for store owners, managers, and cashiers using **StorePoint** (`v1.0.2.6`), an offline-first Point of Sale and Inventory Management terminal.

---

## Table of Contents
1. [Onboarding & Initial Setup Wizard](#1-onboarding--initial-setup-wizard)
2. [Signing In & Fast Cashier Switch](#2-signing-in--fast-cashier-switch)
3. [Cashier POS Operations](#3-cashier-pos-operations)
4. [Inventory & Stocktake Audit Portal](#4-inventory--stocktake-audit-portal)
5. [E-Wallet, Telco Load & Suki Credit Ledgers](#5-e-wallet-telco-load--suki-credit-ledgers)
6. [Admin Dashboard & Catalog Management](#6-admin-dashboard--catalog-management)
7. [Hardware Configuration](#7-hardware-configuration)
8. [Backups, Recovery & Safe Mode](#8-backups-recovery--safe-mode)

---

## 1. Onboarding & Initial Setup Wizard

On first launch, swipe through the introduction slides, scroll to the bottom of **Terms & Conditions**, accept the agreement, and complete the 5-stage **Setup Wizard**:
1. **Store Identity**: Enter your business name shown on receipts and reports.
2. **Currency & Tax**: Select your operating currency (defaults to `₱` PHP) and inclusive VAT rate (e.g., `12%`).
3. **Digital Services**: Enable GCash, Maya, or Prepaid Load modules and tune default service fees.
4. **Admin Account**: Create the master administrator profile, username, and 4-digit security PIN.
5. **Terminal Security & Launch**: Optionally activate Device Administrator kiosk protection and review your configuration.

---

## 2. Signing In & Fast Cashier Switch

- **2-Stage Staff Sign In**: Enter your assigned username, then authenticate with your **PIN**, **staff QR/barcode ID badge**, or enrolled **fingerprint** (when available).
- **Fast Cashier Switch**: From the POS navigation drawer, tap **Switch Staff / Cashier** to hand off the register cleanly to an incoming staff member.

---

## 3. Cashier POS Operations

### Starting a Shift
After signing in, enter your **Opening Cash Float** (and active digital wallet starting balances if enabled) and confirm to open the register.

### Adding Products & Multi-UOM (*Tingi*) Variants
- On compact phones, switch between **Cart**, **Catalog**, and **Digital** tabs; on tablets, catalog and checkout appear side by side.
- Tap any product card, search by name/token (powered by SQLite FTS4), launch the **Camera Barcode Scanner**, or scan with a USB/Bluetooth HID scanner gun.
- Items with multiple packaging formats (*piece/tingi*, *pack*, *ream*, *case*) open a variant picker that applies the right price, barcode, and base-unit stock multiplier.

### Discounts & Statutory Exemptions
- **Item Discounts**: Apply per-line percentage or fixed-amount discounts directly in the cart.
- **Order Discounts**: In the payment dialog, apply promo discounts, **Senior Citizen / PWD (20% + VAT Exempt)**, or **5% BNPC** grocery discounts with beneficiary name/OSCA/PWD ID recording and BIR anti-stacking rules.

### Parking, Checkout & Receipts
- Tap **Park** to hold an active order with a note and resume it later from the top bar.
- Tap **Charge [F9]** to settle via **Cash**, **GCash**, **Maya**, **Card / QRPh**, **Split Tender**, or **Suki Tab (*Utang*)**.
- Complete checkout to view/print the receipt or search past transactions in **Receipt History & Reprint**.

### Returns, Bulk Repackaging (BOM) & Closing Shift
- Use **Returns & Refunds** from the top bar or drawer to process itemized refunds with restock vs. shrinkage control.
- Use **Bulk Repackaging (BOM)** to convert wholesale bulk stock into retail units automatically.
- Use **Mid-Shift X-Reading** to preview expected drawer totals, and **End of Day Close Shift** to perform blind reconciliation and generate a **Z-Reading**.

---

## 4. Inventory & Stocktake Audit Portal

Staff can access the dedicated **Inventory Portal** for:
- **Price Check**: Instant barcode/name lookup for selling prices and variant pricing.
- **Stocktake Audit**: Enter physical counts, review variance deltas, and commit audited stock adjustments.
- **Barcode Audit**: Spot missing or colliding barcodes and assign barcodes on the spot.
- **Quick Share**: Share formatted stock sheets via the Android Share Sheet.

---

## 5. E-Wallet, Telco Load & Suki Credit Ledgers

- **GCash / Maya / E-Load**: Track Cash-In, Cash-Out, and Load wallet transactions with automated service fees and running balance ledgers.
- **Suki Tab (*Utang*)**: Manage customer credit profiles, credit limits, charge histories, and partial or full repayments.

---

## 6. Admin Dashboard & Catalog Management

Authorized admins can open **Admin Dashboard** from the top bar or drawer to monitor today's sales, hourly pulse, payment mix, low-stock and expiry alerts, stock movement audit logs, shift Z-readings, returns history, products/categories/variants, suppliers & purchase orders, staff PINs, and printer/theme/alert settings.

---

## 7. Hardware Configuration

- **Thermal Printers**: Pair a 58mm or 80mm Bluetooth printer in Android Settings (or attach a supported USB printer), select it in **Admin Dashboard → Settings**, and test print. Failed jobs wait in the **Thermal Print Queue** for retry.
- **Barcode Scanners**: Grant camera permission for camera scanning, or connect a USB/Bluetooth HID scanner gun natively.

---

## 8. Backups, Recovery & Safe Mode

- **Encrypted Backups**: Export and restore JSON snapshots from **Admin Dashboard → Settings → Database Backup & Restore** (protected with AES-GCM encryption and HMAC-SHA256 integrity checks).
- **Automatic Database Recovery**: If SQLite corruption is detected on launch, StorePoint quarantines the damaged files inside internal storage and offers a guided restore prompt.
- **Startup Safe Mode**: If consecutive startup failures occur, StorePoint launches a minimal recovery console where you can inspect/copy crash logs, retry launch, or reset/restore the database.
