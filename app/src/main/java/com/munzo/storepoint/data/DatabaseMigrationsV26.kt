package com.munzo.storepoint.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Forward non-destructive schema migration 25 -> 26 adding multi-country region,
 * tax label, and inclusive/exclusive tax mode columns to `store_config`.
 *
 * Existing rows default to Philippines (`PH`), `VAT`, and inclusive mode (`1`)
 * so upgraded stores preserve their exact prior tax math and statutory UI.
 */
object DatabaseMigrationsV26 {

    private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            if (nameIdx == -1) return false
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIdx).equals(column, ignoreCase = true)) {
                    return true
                }
            }
        }
        return false
    }

    val MIGRATION_25_26 = object : Migration(25, 26) {
        override fun migrate(db: SupportSQLiteDatabase) {
            if (!hasColumn(db, "store_config", "countryCode")) {
                db.execSQL("ALTER TABLE `store_config` ADD COLUMN `countryCode` TEXT NOT NULL DEFAULT 'PH'")
            }
            if (!hasColumn(db, "store_config", "taxLabel")) {
                db.execSQL("ALTER TABLE `store_config` ADD COLUMN `taxLabel` TEXT NOT NULL DEFAULT 'VAT'")
            }
            if (!hasColumn(db, "store_config", "isTaxInclusive")) {
                db.execSQL("ALTER TABLE `store_config` ADD COLUMN `isTaxInclusive` INTEGER NOT NULL DEFAULT 1")
            }
        }
    }
}
