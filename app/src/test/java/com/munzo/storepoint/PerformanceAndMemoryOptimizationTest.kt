package com.munzo.storepoint

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.munzo.storepoint.data.AppDatabase
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.StorePointRepository
import com.munzo.storepoint.util.BackupIntegrityCodec
import com.munzo.storepoint.util.BackupJsonExporter
import com.munzo.storepoint.util.CatalogCsvCodec
import com.munzo.storepoint.util.DatabaseBackupManager
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.StringReader
import java.io.StringWriter

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PerformanceAndMemoryOptimizationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: StorePointRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = StorePointRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun nativeFts4ProductSearch_handles1500SkusWithPrefixMultiTokenAndSubstringFallback() = runBlocking {
        db.categoryDao.insertCategory(Category(id = 1, name = "Beverages"))
        db.categoryDao.insertCategory(Category(id = 2, name = "Groceries"))

        val bulkProducts = (1..1500).map { idx ->
            Product(
                id = idx,
                name = when (idx) {
                    1 -> "San Miguel Pale Pilsen 330ml"
                    2 -> "San Miguel Flavored Beer Apple 330ml"
                    3 -> "Lucky Me Pancit Canton Calamansi"
                    else -> "StorePoint Retail Item #$idx Pack"
                },
                categoryId = if (idx <= 500) 1 else 2,
                price = 25.0 + (idx % 100),
                cost = 18.0,
                stockCount = 50,
                barcode = String.format("4800016%06d", idx),
                baseUom = if (idx % 2 == 0) "bottle" else "pack"
            )
        }
        db.productDao.insertProductsBatch(bulkProducts)

        // 1. Multi-token prefix search hits native FTS4 inverted index
        val ftsHits = repository.getProductsPageSync(query = "san mig 330", limit = 20, offset = 0)
        assertEquals(2, ftsHits.size)
        assertTrue(ftsHits.any { it.name.contains("Pale Pilsen") })
        assertTrue(ftsHits.any { it.name.contains("Flavored Beer") })
        assertEquals(2, repository.getProductsFilteredCountSync(query = "san mig 330"))

        // 2. Barcode prefix search via FTS4
        val barcodePrefixHits = repository.getProductsPageSync(query = "4800016000003", limit = 10, offset = 0)
        assertEquals(1, barcodePrefixHits.size)
        assertEquals("Lucky Me Pancit Canton Calamansi", barcodePrefixHits.first().name)

        // 3. Mid-token substring fallback (suffix of barcode) transparently falls back to LIKE
        val suffixHits = repository.getProductsPageSync(query = "000003", limit = 10, offset = 0)
        assertEquals(1, suffixHits.size)
        assertEquals(3, suffixHits.first().id)
        assertEquals(1, repository.getProductsFilteredCountSync(query = "000003"))

        // 4. Category filter combined with FTS4 search
        val catFiltered = repository.getProductsPageSync(categoryId = 2, query = "san mig", limit = 10, offset = 0)
        assertTrue(catFiltered.isEmpty())
    }

    @Test
    fun streamingBackupExport_matchesCanonicalSha256AndSupportsGzipPeekAndRestore() = runBlocking {
        repository.prePopulateData()
        db.categoryDao.insertCategory(Category(id = 10, name = "Pantry"))
        db.productDao.insertProduct(
            Product(
                id = 777,
                name = "NFA Well-Milled Rice 5kg",
                categoryId = 10,
                price = 250.0,
                cost = 215.0,
                stockCount = 40,
                barcode = "4809999000777",
                baseUom = "sack",
                isBnpcEligible = true,
                isVatExempt = true
            )
        )

        // 1. Streamed JSON export must satisfy BackupIntegrityCodec.verifyChecksum bit-for-bit
        val json = BackupJsonExporter.export(db, "2026-12-25 08:00:00")
        val root = JSONObject(json)
        val tables = root.getJSONObject("tables")
        assertEquals(BackupIntegrityCodec.CHECKSUM_ALGO_CANONICAL, root.getString("checksumAlgorithm"))
        assertTrue(
            "Streaming SHA-256 digest must match BackupIntegrityCodec canonical checksum",
            BackupIntegrityCodec.verifyChecksum(root, tables)
        )

        // 2. Export plain + GZIP-compressed files directly via O(1)-RAM streaming path
        val plainFile = File(tempFolder.root, "streaming_plain.json")
        val gzipFile = File(tempFolder.root, "streaming_compressed.json.gz")
        DatabaseBackupManager.exportBackupToFile(db, plainFile, compressGzip = false)
        DatabaseBackupManager.exportBackupToFile(db, gzipFile, compressGzip = true)

        assertTrue(plainFile.length() > 0L)
        assertTrue(gzipFile.length() > 0L)
        assertTrue(
            "GZIP backup (${gzipFile.length()}B) should be smaller than plain JSON (${plainFile.length()}B)",
            gzipFile.length() < plainFile.length()
        )

        // 3. Streaming O(1)-RAM metadata peeker works identically on plain JSON and GZIP
        val plainMeta = DatabaseBackupManager.peekBackupMetadata(plainFile)
        val gzipMeta = DatabaseBackupManager.peekBackupMetadata(gzipFile)
        assertNotNull(plainMeta)
        assertNotNull(gzipMeta)
        assertEquals(plainMeta!!.storeName, gzipMeta!!.storeName)
        assertEquals(plainMeta.productsCount, gzipMeta.productsCount)
        assertEquals(plainMeta.usersCount, gzipMeta.usersCount)
        assertTrue(gzipMeta.productsCount >= 1)
        assertFalse(gzipMeta.isEncrypted)

        // 4. Wipe database, restore from GZIP file, and confirm FTS4 index is rebuilt & searchable
        db.clearAllTables()
        assertTrue(repository.getAllProductsSync().isEmpty())

        val restoreSummary = DatabaseBackupManager.importAndRestoreFromFile(context, db, gzipFile)
        assertTrue(restoreSummary.message, restoreSummary.success)
        val ftsAfterRestore = repository.getProductsPageSync(query = "well milled rice", limit = 10, offset = 0)
        assertEquals(1, ftsAfterRestore.size)
        assertEquals(777, ftsAfterRestore.first().id)
        assertTrue(ftsAfterRestore.first().isBnpcEligible)
        assertTrue(ftsAfterRestore.first().isVatExempt)
    }

    @Test
    fun streamingCatalogCsvCodec_handles3000RowsWithQuotedFieldsAndBom() {
        val categories = listOf(Category(id = 1, name = "Beverages, Cold & Hot"))
        val products = (1..3000).map { i ->
            Product(
                id = i,
                name = if (i == 1) "Coffee \"Barako\", 250g" else "SKU Item $i",
                categoryId = 1,
                price = 15.50 + (i % 50),
                cost = 10.25,
                stockCount = i % 100,
                barcode = "4801111%06d".format(i),
                baseUom = "pack",
                isQuickSellPinned = (i % 10 == 0),
                isBnpcEligible = (i % 3 == 0),
                isVatExempt = (i % 5 == 0)
            )
        }

        val writer = StringWriter()
        CatalogCsvCodec.exportProductsToWriter(products, categories, writer)
        val csvWithBom = "\uFEFF" + writer.toString()

        val preview = CatalogCsvCodec.parseAndPreview(StringReader(csvWithBom), emptyList())
        assertEquals(3000, preview.rowsToInsert.size)
        assertEquals(0, preview.skippedRows.size)

        val first = preview.rowsToInsert.first()
        assertEquals("Coffee \"Barako\", 250g", first.name)
        assertEquals("Beverages, Cold & Hot", first.categoryName)
        assertEquals(false, first.isBnpcEligible)
        assertEquals(false, first.isVatExempt)

        val fifteenth = preview.rowsToInsert[14] // i = 15 (divisible by 3 and 5)
        assertEquals(true, fifteenth.isBnpcEligible)
        assertEquals(true, fifteenth.isVatExempt)
    }
}
