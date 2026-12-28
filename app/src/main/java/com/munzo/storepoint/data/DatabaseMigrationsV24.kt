package com.munzo.storepoint.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Forward non-destructive schema migration 23 -> 24 adding Philippine BIR/DTI statutory
 * discount & VAT-exemption audit fields to `transactions` and per-SKU BNPC / VAT-exempt
 * flags to `products`.
 */
object DatabaseMigrationsV24 {

    val MIGRATION_23_24 = object : Migration(23, 24) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `products` ADD COLUMN `isBnpcEligible` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `products` ADD COLUMN `isVatExempt` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `discountType` TEXT NOT NULL DEFAULT 'NONE'")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `discountAmount` REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `vatExemptSales` REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `seniorPwdName` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `seniorPwdId` TEXT NOT NULL DEFAULT ''")
        }
    }
}
