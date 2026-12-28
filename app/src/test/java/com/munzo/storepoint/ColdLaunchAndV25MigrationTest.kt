package com.munzo.storepoint

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ColdLaunchAndV25MigrationTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: org.junit.rules.RuleChain = org.junit.rules.RuleChain
        .outerRule(object : org.junit.rules.ExternalResource() {
            override fun before() {
                StorePointRobolectricHarness.resetAppState()
            }
            override fun after() {
                StorePointRobolectricHarness.resetAppState()
            }
        })
        .around(composeRule)

    @Test
    fun mainActivity_freshColdStart_reachesOnboardingNotSafeMode() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        try {
            composeRule.waitUntil(timeoutMillis = 8_000L) {
                composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("onboarding_next_btn"))
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } catch (t: Throwable) {
            val tree = composeRule.onRoot().printToString()
            val snap = com.munzo.storepoint.util.StartupBootGuard.readSnapshot(ctx)
            val crashes = com.munzo.storepoint.util.CrashDiagnosticsManager.getCrashLogs(ctx)
            throw AssertionError("Timeout! snap=$snap\ncrashes=$crashes\ntree=\n$tree", t)
        }
        composeRule.onNodeWithTag("onboarding_next_btn").assertExists()
        composeRule.onNodeWithText("Live Sales & Offline POS").assertExists()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            val snap = com.munzo.storepoint.util.StartupBootGuard.readSnapshot(ctx)
            !snap.bootInProgress && snap.consecutiveStartupCrashes == 0
        }
        val finalSnap = com.munzo.storepoint.util.StartupBootGuard.readSnapshot(ctx)
        assertEquals(false, finalSnap.bootInProgress)
        assertEquals(0, finalSnap.consecutiveStartupCrashes)
    }

    @Test
    fun bundledFonts_areValidStaticTtfWithoutOrphanedStatTable() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val fontResIds = listOf(
            "inter" to com.example.R.font.inter,
            "plus_jakarta_sans" to com.example.R.font.plus_jakarta_sans
        )
        for ((name, resId) in fontResIds) {
            val bytes = ctx.resources.openRawResource(resId).use { it.readBytes() }
            val buf = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.BIG_ENDIAN)
            val sfnt = buf.getInt(0)
            assertEquals("$name should be TrueType sfnt", 0x00010000, sfnt)
            val numTables = buf.getShort(4).toInt() and 0xFFFF
            val tags = mutableSetOf<String>()
            var headOffset = -1
            for (i in 0 until numTables) {
                val recOff = 12 + i * 16
                val tag = String(bytes, recOff, 4, Charsets.US_ASCII)
                val off = buf.getInt(recOff + 8)
                assertEquals("$name table $tag must be 4-byte aligned", 0, off % 4)
                tags.add(tag)
                if (tag == "head") headOffset = off
            }
            assertTrue("$name must contain head table", headOffset > 0)
            assertEquals("$name head magic must match", 0x5F0F3CF5, buf.getInt(headOffset + 12))
            if (tags.contains("STAT")) {
                assertTrue("$name must not contain STAT without fvar", tags.contains("fvar"))
            }
        }
    }
}
