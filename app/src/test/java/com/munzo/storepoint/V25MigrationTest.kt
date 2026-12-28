package com.munzo.storepoint

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.munzo.storepoint.data.AppDatabase
import com.munzo.storepoint.data.DatabaseRecoveryManager
import com.munzo.storepoint.data.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V25MigrationTest {

    @Before
    fun setUp() {
        StorePointRobolectricHarness.resetAppState()
    }

    @After
    fun tearDown() {
        StorePointRobolectricHarness.resetAppState()
    }

    @Test
    fun v24OnDiskDatabase_upgradesCleanlyToV25_passesRecoveryAndHealthProbe() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
        dbFile.parentFile?.mkdirs()

        withContext(Dispatchers.IO) {
            val initialDb = AppDatabase.getDatabase(context)
            initialDb.productDao.insertProduct(
                Product(
                    name = "Lucky Me Pancit Canton",
                    categoryId = 1,
                    price = 16.0,
                    stockCount = 25,
                    barcode = "4807770270017",
                    baseUom = "pack"
                )
            )
            AppDatabase.resetInstance()

            val raw = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
            raw.use { sdb ->
                sdb.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_products_fts_BEFORE_UPDATE")
                sdb.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_products_fts_BEFORE_DELETE")
                sdb.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_products_fts_AFTER_UPDATE")
                sdb.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_products_fts_AFTER_INSERT")
                sdb.execSQL("DROP TABLE IF EXISTS `products_fts`")
                sdb.execSQL("PRAGMA user_version = 24")
            }

            val recoveryPrompt = DatabaseRecoveryManager.verifyOrRecoverDatabase(context)
            assertNull("v24->v25 migration should NOT trigger corruption recovery: $recoveryPrompt", recoveryPrompt)

            val health = AppDatabase.checkConnectionHealth(context)
            assertTrue("v25 DB health should be ok: $health", health.isConnected && health.integrityOk)

            val upgraded = AppDatabase.getDatabase(context)
            val ftsHits = upgraded.productDao.searchProductsFtsPageSync(
                categoryId = null,
                ftsQuery = "pancit*",
                limit = 20,
                offset = 0
            )
            assertEquals(1, ftsHits.size)
            assertEquals("Lucky Me Pancit Canton", ftsHits.first().name)

            upgraded.productDao.updateProduct(ftsHits.first().copy(name = "Lucky Me Spicy"))
            val updatedHits = upgraded.productDao.searchProductsFtsPageSync(null, "spicy*", 20, 0)
            assertEquals(1, updatedHits.size)

            upgraded.clearAllTables()
            assertEquals(0, upgraded.productDao.getAllProductsSync().size)
        }
    }
}
