package com.munzo.storepoint.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Forward non-destructive schema migration 20 -> 21 introducing:
 *  - Maya wallet float balance (`store_config.mayaBalance`)
 *  - Maya digital wallet shift reconciliation columns (`shift_reconciliations.countedMaya`,
 *    `expectedMaya`, `mayaVariance`)
 */
object DatabaseMigrationsV21 {

    private fun SupportSQLiteDatabase.columnExists(table: String, column: String): Boolean {
        query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == column) return true
            }
        }
        return false
    }

    val MIGRATION_20_21 = object : Migration(20, 21) {
        override fun migrate(db: SupportSQLiteDatabase) {
            if (!db.columnExists("store_config", "mayaBalance")) {
                db.execSQL("ALTER TABLE `store_config` ADD COLUMN `mayaBalance` REAL NOT NULL DEFAULT 0.0")
            }
            if (!db.columnExists("shift_reconciliations", "countedMaya")) {
                db.execSQL("ALTER TABLE `shift_reconciliations` ADD COLUMN `countedMaya` REAL NOT NULL DEFAULT 0.0")
            }
            if (!db.columnExists("shift_reconciliations", "expectedMaya")) {
                db.execSQL("ALTER TABLE `shift_reconciliations` ADD COLUMN `expectedMaya` REAL NOT NULL DEFAULT 0.0")
            }
            if (!db.columnExists("shift_reconciliations", "mayaVariance")) {
                db.execSQL("ALTER TABLE `shift_reconciliations` ADD COLUMN `mayaVariance` REAL NOT NULL DEFAULT 0.0")
            }
        }
    }
}
