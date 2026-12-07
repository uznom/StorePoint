package com.munzo.storepoint.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Forward non-destructive schema migration 22 -> 23 introducing composite B-tree catalog indexes
 * on `products` for 10,000+ SKU zero-lag paging, category filtering, stock-level queries,
 * and quick-sell pinned lookup without temporary B-tree sorting.
 */
object DatabaseMigrationsV23 {

    val MIGRATION_22_23 = object : Migration(22, 23) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_products_isArchived_categoryId_name` " +
                    "ON `products` (`isArchived`, `categoryId`, `name`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_products_isArchived_stockCount` " +
                    "ON `products` (`isArchived`, `stockCount`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_products_isQuickSellPinned_isArchived` " +
                    "ON `products` (`isQuickSellPinned`, `isArchived`)"
            )
        }
    }
}
