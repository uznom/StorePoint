package com.munzo.storepoint.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.IntOffset

/**
 * Paired horizontal and vertical scale factors for balanced tactile squash-and-stretch.
 */
@Immutable
data class StretchScale(
    val scaleX: Float = 1f,
    val scaleY: Float = 1f
)

/**
 * Material 3 Expressive 1.5.0 Physics-Driven Motion System for StorePoint POS.
 *
 * Implements the official M3E spatial vs. effects spring pairs:
 *  - Spatial springs (overshoot permitted for geometry, position, scale, and shape morphs)
 *  - Effects springs (critically damped, zero overshoot for opacity and color changes)
 *  - Honors [LocalReduceMotion] everywhere by falling back to [snap] and [MotionScheme.standard].
 */
object ExpressiveMotion {

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun motionScheme(reduceMotion: Boolean): MotionScheme =
        if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive()

    // --- M3E 1.5.0 Spatial Springs (overshoot for spatial movement & shape morphs) ---

    fun <T> fastSpatial(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.6f,
        stiffness = 800f
    )

    fun <T> defaultSpatial(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 380f
    )

    fun <T> slowSpatial(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.8f,
        stiffness = 200f
    )

    // --- M3E 1.5.0 Effects Springs (no overshoot for color, alpha, elevation) ---

    fun <T> fastEffects(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 3800f
    )

    fun <T> defaultEffects(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 1600f
    )

    fun <T> slowEffects(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 800f
    )

    // --- Backward-compatible POS motion tokens ---

    fun springBouncy() = spring<Float>(
        dampingRatio = 0.6f,
        stiffness = 340f
    )

    fun springSnappy() = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun springFluid() = spring<Float>(
        dampingRatio = 0.8f,
        stiffness = 240f
    )

    fun pressSpring() = spring<Float>(
        dampingRatio = 0.65f,
        stiffness = 900f
    )

    /**
     * Balanced tactile squash-and-stretch spring: crisp ~180ms settle with a subtle,
     * physically grounded rebound that never slows down high-speed POS tapping.
     */
    fun tactileStretchSpring() = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = 520f
    )

    /**
     * Shared directional stage transition (M3E spatial slide + effects fade) for
     * multi-stage flows: 2-Stage Login, 5-Stage Initial Setup, and Onboarding Slides.
     */
    fun stageTransition(forward: Boolean, reduceMotion: Boolean): ContentTransform {
        if (reduceMotion) {
            return fadeIn(snap()) togetherWith fadeOut(snap())
        }
        val slideSpec: FiniteAnimationSpec<IntOffset> = defaultSpatial()
        val fadeInSpec: FiniteAnimationSpec<Float> = defaultEffects()
        val fadeOutSpec: FiniteAnimationSpec<Float> = fastEffects()

        val enterOffset: (Int) -> Int = { fullWidth ->
            val travel = (fullWidth * 0.28f).toInt().coerceAtLeast(36)
            if (forward) travel else -travel
        }
        val exitOffset: (Int) -> Int = { fullWidth ->
            val travel = (fullWidth * 0.22f).toInt().coerceAtLeast(28)
            if (forward) -travel else travel
        }

        return (slideInHorizontally(animationSpec = slideSpec, initialOffsetX = enterOffset) +
            fadeIn(animationSpec = fadeInSpec)) togetherWith
            (slideOutHorizontally(animationSpec = slideSpec, targetOffsetX = exitOffset) +
                fadeOut(animationSpec = fadeOutSpec))
    }

    /**
     * Returns a press-state driven animated uniform scale for an interactive surface.
     */
    @Composable
    fun rememberPressScale(
        interactionSource: MutableInteractionSource,
        targetDown: Float = 0.94f,
        targetUp: Float = 1f,
        animationSpec: AnimationSpec<Float> = fastSpatial(),
    ): Float {
        val reduceMotion = LocalReduceMotion.current
        val isPressed by interactionSource.collectIsPressedAsState()
        return animateFloatAsState(
            targetValue = if (!reduceMotion && isPressed) targetDown else targetUp,
            animationSpec = if (reduceMotion) snap() else animationSpec,
            label = "pressScale",
        ).value
    }

    /**
     * Returns anisotropic squash-and-stretch scale factors on press:
     * slightly widens horizontally (`pressScaleX > 1`) while compressing vertically
     * (`pressScaleY < 1`), then rebounds elastically via [tactileStretchSpring].
     */
    @Composable
    fun rememberStretchScale(
        interactionSource: MutableInteractionSource,
        pressScaleX: Float = 1.024f,
        pressScaleY: Float = 0.948f,
        animationSpec: AnimationSpec<Float> = tactileStretchSpring()
    ): StretchScale {
        val reduceMotion = LocalReduceMotion.current
        val isPressed by interactionSource.collectIsPressedAsState()
        val effectiveSpec = if (reduceMotion) snap() else animationSpec
        val sx by animateFloatAsState(
            targetValue = if (!reduceMotion && isPressed) pressScaleX else 1f,
            animationSpec = effectiveSpec,
            label = "stretchScaleX"
        )
        val sy by animateFloatAsState(
            targetValue = if (!reduceMotion && isPressed) pressScaleY else 1f,
            animationSpec = effectiveSpec,
            label = "stretchScaleY"
        )
        return StretchScale(scaleX = sx, scaleY = sy)
    }
}

/**
 * CompositionLocal indicating animations should be reduced (accessibility).
 * Provided by [StorePointTheme]; defaults to false so previews stay animated.
 */
val LocalReduceMotion = androidx.compose.runtime.compositionLocalOf { false }

/**
 * Reads the system animator duration scale. A scale of 0 means the user (or the OS,
 * e.g. Remove animations accessibility setting) has disabled animations.
 */
fun readSystemReduceMotion(context: android.content.Context): Boolean =
    try {
        android.provider.Settings.Secure.getFloat(
            context.contentResolver,
            "animator_duration_scale",
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }
