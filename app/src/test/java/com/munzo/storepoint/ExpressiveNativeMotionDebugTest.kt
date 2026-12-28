package com.munzo.storepoint

import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.theme.ExpressiveInlineLoadingIndicator
import com.munzo.storepoint.ui.theme.ExpressiveMorphingBadge
import com.munzo.storepoint.ui.theme.ExpressiveMorphingLoader
import com.munzo.storepoint.ui.theme.ExpressiveShapeKind
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleCircularProgress
import com.munzo.storepoint.ui.theme.ExpressiveSquiggleLinearProgress
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.StorePointTheme
import com.munzo.storepoint.ui.theme.expressiveMorphShape
import com.munzo.storepoint.ui.theme.rememberExpressiveShape
import com.munzo.storepoint.ui.theme.rememberMorphShape
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Exercises every live Material 3 Expressive 1.5.0-alpha17 loader and MaterialShapes
 * polygon/morph renderer under GraphicsMode.NATIVE with LocalReduceMotion = false.
 * Existing UI tests forced LocalReduceMotion = true, leaving these live code paths untested.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ExpressiveNativeMotionDebugTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test(timeout = 45_000L)
    fun allExpressiveLoadersAndShapes_renderAndAnimateCleanly_withMotionEnabled() {
        var morphFraction by mutableFloatStateOf(0f)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            StorePointTheme(darkTheme = false) {
                CompositionLocalProvider(LocalReduceMotion provides false) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .testTag("expressive_debug_canvas"),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Live ContainedLoadingIndicator + indeterminate LinearWavyProgressIndicator
                            ExpressiveMorphingLoader(label = "Testing M3E Loaders...")

                            // Live determinate LinearWavyProgressIndicator
                            ExpressiveSquiggleLinearProgress(progress = 0.65f)

                            // Live CircularWavyProgressIndicator + LoadingIndicator + MorphingBadge
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ExpressiveSquiggleCircularProgress()
                                ExpressiveInlineLoadingIndicator()
                                ExpressiveMorphingBadge(
                                    text = "LIVE",
                                    icon = Icons.Rounded.CheckCircle
                                )
                            }

                            // Exercise all 9 MaterialShapes wrappers
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ExpressiveShapeKind.entries.forEach { kind ->
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(rememberExpressiveShape(kind))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    )
                                }
                            }

                            // Exercise live polygon morph across fraction 0f -> 1f
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(
                                            expressiveMorphShape(
                                                from = ExpressiveShapeKind.SQUIRCLE,
                                                to = ExpressiveShapeKind.COOKIE,
                                                progress = morphFraction
                                            )
                                        )
                                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(
                                            rememberMorphShape(
                                                target = ExpressiveShapeKind.CLOVER,
                                                initial = ExpressiveShapeKind.SQUIRCLE,
                                                reduceMotion = false
                                            )
                                        )
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Advance across multiple animation frames and morph states to catch any native/M3E draw crash
        for (step in 0..10) {
            morphFraction = step / 10f
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeBy(80L)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }

        composeRule.onNodeWithTag("expressive_debug_canvas").assertExists()
        composeRule.onNodeWithTag("expressive_morphing_loader").assertExists()
        composeRule.onNodeWithTag("expressive_squiggle_circular").assertExists()
    }
}
