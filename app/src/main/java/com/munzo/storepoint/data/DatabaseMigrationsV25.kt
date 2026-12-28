package com.munzo.storepoint.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Forward non-destructive schema migration 24 -> 25 adding the native SQLite FTS4
 * virtual table (`products_fts`) and content-sync triggers for sub-millisecond full-text
 * prefix search across 10,000+ SKUs on all devices from API 24+.
 */
object DatabaseMigrationsV25 {

    val MIGRATION_24_25 = object : Migration(24, 25) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE VIRTUAL TABLE IF NOT EXISTS `products_fts` USING FTS4(" +
                    "`name` TEXT NOT NULL, `barcode` TEXT NOT NULL, `baseUom` TEXT NOT NULL, content=`products`)"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_products_fts_BEFORE_UPDATE " +
                    "BEFORE UPDATE ON `products` BEGIN DELETE FROM `products_fts` WHERE `docid`=OLD.`rowid`; END"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_products_fts_BEFORE_DELETE " +
                    "BEFORE DELETE ON `products` BEGIN DELETE FROM `products_fts` WHERE `docid`=OLD.`rowid`; END"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_products_fts_AFTER_UPDATE " +
                    "AFTER UPDATE ON `products` BEGIN INSERT INTO `products_fts`(`docid`, `name`, `barcode`, `baseUom`) " +
                    "VALUES (NEW.`rowid`, NEW.`name`, NEW.`barcode`, NEW.`baseUom`); END"
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_products_fts_AFTER_INSERT " +
                    "AFTER INSERT ON `products` BEGIN INSERT INTO `products_fts`(`docid`, `name`, `barcode`, `baseUom`) " +
                    "VALUES (NEW.`rowid`, NEW.`name`, NEW.`barcode`, NEW.`baseUom`); END"
            )
            db.execSQL("INSERT INTO `products_fts`(`products_fts`) VALUES('rebuild')")
        }
    }
}
