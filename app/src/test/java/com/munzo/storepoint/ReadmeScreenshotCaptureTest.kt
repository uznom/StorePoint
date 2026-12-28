package com.munzo.storepoint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.Product
import com.munzo.storepoint.data.Transaction
import com.munzo.storepoint.data.TransactionItem
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.screens.AdminDashboardScreen
import com.munzo.storepoint.ui.screens.CashierPOSScreen
import com.munzo.storepoint.ui.screens.InventoryPortalScreen
import com.munzo.storepoint.ui.screens.LoginScreen
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real Jetpack Compose screenshots of StorePoint's primary screens for README.md
 * using Robolectric's native Skia renderer — no emulator or ADB required.
 *
 * Run manually when updating README screenshots:
 * `CAPTURE_STOREPOINT_SCREENSHOTS=true ./gradlew :app:testDebugUnitTest --tests "com.munzo.storepoint.ReadmeScreenshotCaptureTest"`
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ReadmeScreenshotCaptureTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val outputDir: File by lazy {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val root = if (cwd.name == "app") cwd.parentFile else cwd
        File(root, "docs/screenshots").apply { mkdirs() }
    }

    private fun isCaptureEnabled(): Boolean =
        System.getenv("CAPTURE_STOREPOINT_SCREENSHOTS")?.equals("true", ignoreCase = true) == true

    @Before
    fun setUp() {
        Assume.assumeTrue(
            "Set CAPTURE_STOREPOINT_SCREENSHOTS=true to capture README screenshots",
            isCaptureEnabled()
        )
        StorePointRobolectricHarness.resetAppState()
    }

    @After
    fun tearDown() {
        if (isCaptureEnabled()) {
            StorePointRobolectricHarness.resetAppState()
        }
    }

    private fun seedRealisticStore(vm: StorePointViewModel): List<Product> {
        StorePointRobolectricHarness.seedConfiguredStore(
            vm = vm,
            storeName = "Munzo Sari-Sari",
            currency = "₱",
            taxPercent = 0.0,
            hasGCash = true,
            hasMaya = true,
            hasLoad = true,
            gcashInitialBalance = 4850.0,
            mayaInitialBalance = 2300.0,
            smartLoadBalance = 850.0,
            globeLoadBalance = 620.0,
            logInAdmin = true
        )
        StorePointRobolectricHarness.openDefaultShift(vm, startingCash = 1500.0)

        return runBlocking {
            val existingCats = vm.db.categoryDao.getAllCategoriesSync().associateBy { it.name.lowercase() }
            listOf(
                Category(name = "Beverages", colorAccent = "#1565C0", iconBadge = "LocalDrink"),
                Category(name = "Noodles & Canned", colorAccent = "#D84315", iconBadge = "Restaurant"),
                Category(name = "Coffee & Milk", colorAccent = "#6D4C41", iconBadge = "LocalCafe"),
                Category(name = "Snacks", colorAccent = "#2E7D32", iconBadge = "Cookie"),
                Category(name = "Household", colorAccent = "#6A1B9A", iconBadge = "CleanHands")
            ).forEach { cat ->
                if (cat.name.lowercase() !in existingCats) {
                    vm.db.categoryDao.insertCategory(cat)
                }
            }
            val catMap = vm.db.categoryDao.getAllCategoriesSync().associateBy { it.name }
            val catBev = catMap["Beverages"]?.id ?: 0
            val catNoodles = catMap["Noodles & Canned"]?.id ?: 0
            val catCoffee = catMap["Coffee & Milk"]?.id ?: 0
            val catSnacks = catMap["Snacks"]?.id ?: 0
            val catHome = catMap["Household"]?.id ?: 0

            val seeded = listOf(
                Product(name = "Coca-Cola Mismo 295ml", categoryId = catBev, price = 22.0, cost = 17.5, stockCount = 48, barcode = "4801981116010", baseUom = "btl", isQuickSellPinned = true),
                Product(name = "Lucky Me Pancit Canton", categoryId = catNoodles, price = 16.0, cost = 12.8, stockCount = 65, barcode = "4807770270017", baseUom = "pack", isQuickSellPinned = true),
                Product(name = "Nescafe 3-in-1 Original", categoryId = catCoffee, price = 15.0, cost = 11.5, stockCount = 90, barcode = "4800361339124", baseUom = "sachet", isQuickSellPinned = true),
                Product(name = "Century Tuna Flakes 155g", categoryId = catNoodles, price = 42.0, cost = 35.0, stockCount = 24, barcode = "4800016644801", baseUom = "can", isQuickSellPinned = true),
                Product(name = "Bear Brand Swak 33g", categoryId = catCoffee, price = 14.0, cost = 10.5, stockCount = 52, barcode = "4800361390804", baseUom = "pack", isQuickSellPinned = true),
                Product(name = "SkyFlakes Crackers Single", categoryId = catSnacks, price = 9.0, cost = 6.75, stockCount = 38, barcode = "4800092110511", baseUom = "pack", isQuickSellPinned = false),
                Product(name = "Royal Tru-Orange 295ml", categoryId = catBev, price = 22.0, cost = 17.5, stockCount = 31, barcode = "4801981116058", baseUom = "btl", isQuickSellPinned = false),
                Product(name = "Kopiko Blanca Twin Pack", categoryId = catCoffee, price = 16.0, cost = 12.2, stockCount = 4, barcode = "8996001600269", baseUom = "pack", isQuickSellPinned = true),
                Product(name = "555 Sardines Tomato 155g", categoryId = catNoodles, price = 27.0, cost = 22.0, stockCount = 19, barcode = "4800016601019", baseUom = "can", isQuickSellPinned = false),
                Product(name = "Surf Powder Sachet 65g", categoryId = catHome, price = 8.0, cost = 6.0, stockCount = 3, barcode = "4800888159120", baseUom = "sachet", isQuickSellPinned = false),
                Product(name = "Piattos Cheese 40g", categoryId = catSnacks, price = 20.0, cost = 16.0, stockCount = 28, barcode = "4800016123016", baseUom = "pack", isQuickSellPinned = false),
                Product(name = "Summit Water 500ml", categoryId = catBev, price = 18.0, cost = 12.0, stockCount = 40, barcode = "4800016052019", baseUom = "btl", isQuickSellPinned = false)
            )
            seeded.forEach { vm.db.productDao.insertProduct(it) }

            val now = System.currentTimeMillis()
            val tx1Id = vm.db.transactionDao.insertTransaction(
                Transaction(
                    timestamp = now - 3_600_000L,
                    cashierUsername = "owner",
                    subtotal = 348.0,
                    taxAmount = 0.0,
                    totalAmount = 348.0,
                    paymentMethod = "CASH",
                    cashPaid = 500.0,
                    changeAmount = 152.0,
                    customerName = "Walk-in"
                )
            ).toInt()
            val tx2Id = vm.db.transactionDao.insertTransaction(
                Transaction(
                    timestamp = now - 1_800_000L,
                    cashierUsername = "owner",
                    subtotal = 615.0,
                    taxAmount = 0.0,
                    totalAmount = 615.0,
                    paymentMethod = "GCASH",
                    cashPaid = 615.0,
                    changeAmount = 0.0,
                    customerName = "Ate Rosa"
                )
            ).toInt()
            val tx3Id = vm.db.transactionDao.insertTransaction(
                Transaction(
                    timestamp = now - 600_000L,
                    cashierUsername = "owner",
                    subtotal = 285.0,
                    taxAmount = 0.0,
                    totalAmount = 285.0,
                    paymentMethod = "CASH",
                    cashPaid = 300.0,
                    changeAmount = 15.0,
                    customerName = "Kuya Ben"
                )
            ).toInt()

            val allProds = vm.db.productDao.getAllProductsSync()
            if (allProds.size >= 5) {
                listOf(
                    TransactionItem(transactionId = tx1Id, productId = allProds[0].id, productName = allProds[0].name, price = allProds[0].price, quantity = 6, cost = allProds[0].cost, uomName = allProds[0].baseUom),
                    TransactionItem(transactionId = tx1Id, productId = allProds[1].id, productName = allProds[1].name, price = allProds[1].price, quantity = 10, cost = allProds[1].cost, uomName = allProds[1].baseUom),
                    TransactionItem(transactionId = tx2Id, productId = allProds[3].id, productName = allProds[3].name, price = allProds[3].price, quantity = 10, cost = allProds[3].cost, uomName = allProds[3].baseUom),
                    TransactionItem(transactionId = tx2Id, productId = allProds[2].id, productName = allProds[2].name, price = allProds[2].price, quantity = 13, cost = allProds[2].cost, uomName = allProds[2].baseUom),
                    TransactionItem(transactionId = tx3Id, productId = allProds[4].id, productName = allProds[4].name, price = allProds[4].price, quantity = 15, cost = allProds[4].cost, uomName = allProds[4].baseUom)
                ).forEach { vm.db.transactionDao.insertTransactionItem(it) }
            }
            allProds
        }
    }

    private fun saveRootPng(fileName: String) {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val rootView = composeRule.activity.findViewById<android.view.View>(android.R.id.content)
        val width = rootView.width.coerceAtLeast(1)
        val height = rootView.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        rootView.draw(canvas)

        val outFile = File(outputDir, fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1200dp-h760dp-xhdpi")
    fun capture_01_cashierPosTablet() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        val products = seedRealisticStore(vm)
        val coke = products.first { it.name.contains("Coca-Cola") }
        val canton = products.first { it.name.contains("Pancit Canton") }
        val tuna = products.first { it.name.contains("Century Tuna") }
        vm.addToCart(coke)
        vm.addToCart(coke)
        vm.addToCart(canton)
        vm.addToCart(tuna)

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalReduceMotion provides true) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        CashierPOSScreen(
                            viewModel = vm,
                            onAdminDashboardNavigate = {},
                            onLogout = {}
                        )
                    }
                }
            }
        }
        composeRule.waitUntilTextExists("Coca-Cola Mismo 295ml")
        saveRootPng("cashier_pos_tablet.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1200dp-h760dp-xhdpi")
    fun capture_02_adminDashboardTablet() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        seedRealisticStore(vm)

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalReduceMotion provides true) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        AdminDashboardScreen(
                            viewModel = vm,
                            onBackToPOS = {},
                            onNavigateToInventoryPortal = {}
                        )
                    }
                }
            }
        }
        composeRule.waitUntilTextExists("Main Dashboard")
        saveRootPng("admin_dashboard_tablet.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h892dp-xxhdpi")
    fun capture_03_cashierPosMobile() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        val products = seedRealisticStore(vm)
        val coke = products.first { it.name.contains("Coca-Cola") }
        val canton = products.first { it.name.contains("Pancit Canton") }
        vm.addToCart(coke)
        vm.addToCart(canton)

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalReduceMotion provides true) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        CashierPOSScreen(
                            viewModel = vm,
                            onAdminDashboardNavigate = {},
                            onLogout = {}
                        )
                    }
                }
            }
        }
        composeRule.waitUntilTextExists("Munzo Sari-Sari")
        saveRootPng("cashier_pos_mobile.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h892dp-xxhdpi")
    fun capture_04_inventoryPortal() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        seedRealisticStore(vm)

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalReduceMotion provides true) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        InventoryPortalScreen(
                            viewModel = vm,
                            onLogout = {},
                            onBack = {}
                        )
                    }
                }
            }
        }
        composeRule.waitUntilTextExists("Inventory & Audit Console")
        saveRootPng("inventory_portal.png")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h892dp-xxhdpi")
    fun capture_05_loginScreen() {
        val vm = StorePointRobolectricHarness.createFreshViewModel()
        StorePointRobolectricHarness.seedConfiguredStore(
            vm = vm,
            storeName = "Munzo Sari-Sari",
            logInAdmin = false
        )

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalReduceMotion provides true) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        LoginScreen(
                            viewModel = vm,
                            onAboutNavigate = {},
                            onPinResetNavigate = {},
                            onLoginSuccess = {}
                        )
                    }
                }
            }
        }
        composeRule.waitUntilTextExists("Munzo Sari-Sari")
        saveRootPng("login_screen.png")
    }
}
