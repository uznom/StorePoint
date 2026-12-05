package com.munzo.storepoint.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Forward non-destructive schema migration 21 -> 22 introducing:
 *  - Nullable `variantId` columns on `transaction_items`, `parked_transaction_items`, and
 *    `return_items` for end-to-end variant stock deduction, park/resume, and return restocking.
 *  - Composite SQLite performance indexes across sessions, wallets, drawer transactions,
 *    inventory movements, returns, Suki credit ledger, product variants, and transaction items.
 */
object DatabaseMigrationsV22 {

    private fun SupportSQLiteDatabase.columnExists(table: String, column: String): Boolean {
        query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == column) return true
            }
        }
        return false
    }

    val MIGRATION_21_22 = object : Migration(21, 22) {
        override fun migrate(db: SupportSQLiteDatabase) {
            if (!db.columnExists("transaction_items", "variantId")) {
                db.execSQL("ALTER TABLE `transaction_items` ADD COLUMN `variantId` INTEGER DEFAULT NULL")
            }
            if (!db.columnExists("parked_transaction_items", "variantId")) {
                db.execSQL("ALTER TABLE `parked_transaction_items` ADD COLUMN `variantId` INTEGER DEFAULT NULL")
            }
            if (!db.columnExists("return_items", "variantId")) {
                db.execSQL("ALTER TABLE `return_items` ADD COLUMN `variantId` INTEGER DEFAULT NULL")
            }

            // Composite & lookup indexes matching Room @Entity definitions
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_cashier_sessions_status_startTime` ON `cashier_sessions` (`status`, `startTime`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_wallet_ledger_walletType_timestamp` ON `wallet_ledger` (`walletType`, `timestamp`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_drawer_transactions_sessionId_timestamp` ON `drawer_transactions` (`sessionId`, `timestamp`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_inventory_movements_productId_timestamp` ON `inventory_movements` (`productId`, `timestamp`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_return_transactions_originalTransactionId_timestamp` ON `return_transactions` (`originalTransactionId`, `timestamp`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_customer_credit_ledger_transactionId_type` ON `customer_credit_ledger` (`transactionId`, `type`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_product_variants_productId_barcode` ON `product_variants` (`productId`, `barcode`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_items_variantId` ON `transaction_items` (`variantId`)")
        }
    }
}
