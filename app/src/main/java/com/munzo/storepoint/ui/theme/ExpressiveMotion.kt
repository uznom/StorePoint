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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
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
 * Implements the official M3E spatial vs. effects spring pairs and scales energy across
 * [MotionIntensity] (`SUBTLE`, `EXPRESSIVE`, `PLAYFUL`) while unconditionally honoring
 * [LocalReduceMotion] (falling back to [snap] and [MotionScheme.standard]).
 */
object ExpressiveMotion {

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    fun motionScheme(
        reduceMotion: Boolean,
        intensity: MotionIntensity = MotionIntensity.EXPRESSIVE
    ): MotionScheme =
        if (reduceMotion || intensity == MotionIntensity.SUBTLE) {
            MotionScheme.standard()
        } else {
            MotionScheme.expressive()
        }

    // --- M3E 1.5.0 Spatial Springs (overshoot for spatial movement & shape morphs) ---

    fun <T> fastSpatial(intensity: MotionIntensity = MotionIntensity.EXPRESSIVE): FiniteAnimationSpec<T> =
        when (intensity) {
            MotionIntensity.SUBTLE -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1400f)
            MotionIntensity.EXPRESSIVE -> spring(dampingRatio = 0.6f, stiffness = 800f)
            MotionIntensity.PLAYFUL -> spring(dampingRatio = 0.48f, stiffness = 620f)
        }

    fun <T> defaultSpatial(intensity: MotionIntensity = MotionIntensity.EXPRESSIVE): FiniteAnimationSpec<T> =
        when (intensity) {
            MotionIntensity.SUBTLE -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 750f)
            MotionIntensity.EXPRESSIVE -> spring(dampingRatio = 0.72f, stiffness = 380f)
            MotionIntensity.PLAYFUL -> spring(dampingRatio = 0.54f, stiffness = 310f)
        }

    fun <T> slowSpatial(intensity: MotionIntensity = MotionIntensity.EXPRESSIVE): FiniteAnimationSpec<T> =
        when (intensity) {
            MotionIntensity.SUBTLE -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)
            MotionIntensity.EXPRESSIVE -> spring(dampingRatio = 0.8f, stiffness = 200f)
            MotionIntensity.PLAYFUL -> spring(dampingRatio = 0.6f, stiffness = 175f)
        }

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
     * Balanced tactile squash-and-stretch spring scaled by [MotionIntensity].
     */
    fun tactileStretchSpring(intensity: MotionIntensity = MotionIntensity.EXPRESSIVE) =
        when (intensity) {
            MotionIntensity.SUBTLE -> spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 980f)
            MotionIntensity.EXPRESSIVE -> spring<Float>(dampingRatio = 0.62f, stiffness = 520f)
            MotionIntensity.PLAYFUL -> spring<Float>(dampingRatio = 0.46f, stiffness = 420f)
        }

    /**
     * Shared directional stage transition (M3E spatial slide + effects fade) for
     * multi-stage flows: 2-Stage Login, 5-Stage Initial Setup, and Onboarding Slides.
     */
    fun stageTransition(
        forward: Boolean,
        reduceMotion: Boolean,
        intensity: MotionIntensity = MotionIntensity.EXPRESSIVE
    ): ContentTransform {
        if (reduceMotion) {
            return fadeIn(snap()) togetherWith fadeOut(snap())
        }
        val travelFraction = when (intensity) {
            MotionIntensity.SUBTLE -> 0.12f
            MotionIntensity.EXPRESSIVE -> 0.28f
            MotionIntensity.PLAYFUL -> 0.34f
        }
        val slideSpec: FiniteAnimationSpec<IntOffset> = defaultSpatial(intensity)
        val fadeInSpec: FiniteAnimationSpec<Float> = defaultEffects()
        val fadeOutSpec: FiniteAnimationSpec<Float> = fastEffects()

        val enterOffset: (Int) -> Int = { fullWidth ->
            val travel = (fullWidth * travelFraction).toInt().coerceAtLeast(24)
            if (forward) travel else -travel
        }
        val exitOffset: (Int) -> Int = { fullWidth ->
            val travel = (fullWidth * travelFraction * 0.78f).toInt().coerceAtLeast(18)
            if (forward) -travel else travel
        }

        return (slideInHorizontally(animationSpec = slideSpec, initialOffsetX = enterOffset) +
            fadeIn(animationSpec = fadeInSpec)) togetherWith
            (slideOutHorizontally(animationSpec = slideSpec, targetOffsetX = exitOffset) +
                fadeOut(animationSpec = fadeOutSpec))
    }

    /**
     * Smooth tab transition for Admin modules and Inventory Portal tabs: subtle vertical
     * glide + crossfade (+ slight scale-in on Playful) without aggressive horizontal sweeping.
     */
    fun tabTransition(
        reduceMotion: Boolean,
        intensity: MotionIntensity = MotionIntensity.EXPRESSIVE
    ): ContentTransform {
        if (reduceMotion) {
            return fadeIn(snap()) togetherWith fadeOut(snap())
        }
        if (intensity == MotionIntensity.SUBTLE) {
            return fadeIn(animationSpec = fastEffects()) togetherWith fadeOut(animationSpec = fastEffects())
        }
        val offsetSpec: FiniteAnimationSpec<IntOffset> = fastSpatial(intensity)
        val enterScale = if (intensity == MotionIntensity.PLAYFUL) 0.965f else 0.985f
        return (fadeIn(animationSpec = defaultEffects()) +
            scaleIn(initialScale = enterScale, animationSpec = defaultSpatial(intensity)) +
            slideInVertically(animationSpec = offsetSpec) { (it * 0.03f).toInt().coerceIn(8, 28) }) togetherWith
            (fadeOut(animationSpec = fastEffects()) +
                slideOutVertically(animationSpec = fastEffects()) { -(it * 0.015f).toInt().coerceIn(4, 14) })
    }

    /**
     * Returns a press-state driven animated uniform scale for an interactive surface.
     */
    @Composable
    fun rememberPressScale(
        interactionSource: MutableInteractionSource,
        targetDown: Float = 0.94f,
        targetUp: Float = 1f,
        animationSpec: AnimationSpec<Float>? = null,
    ): Float {
        val reduceMotion = LocalReduceMotion.current
        val intensity = LocalMotionIntensity.current
        val isPressed by interactionSource.collectIsPressedAsState()
        val effectiveDown = when (intensity) {
            MotionIntensity.SUBTLE -> 0.98f
            MotionIntensity.EXPRESSIVE -> targetDown
            MotionIntensity.PLAYFUL -> (targetDown - 0.02f).coerceAtLeast(0.88f)
        }
        return animateFloatAsState(
            targetValue = if (!reduceMotion && isPressed) effectiveDown else targetUp,
            animationSpec = if (reduceMotion) snap() else (animationSpec ?: fastSpatial(intensity)),
            label = "pressScale",
        ).value
    }

    /**
     * Returns anisotropic squash-and-stretch scale factors on press scaled by [LocalMotionIntensity].
     */
    @Composable
    fun rememberStretchScale(
        interactionSource: MutableInteractionSource,
        pressScaleX: Float = 1.024f,
        pressScaleY: Float = 0.948f,
        animationSpec: AnimationSpec<Float>? = null
    ): StretchScale {
        val reduceMotion = LocalReduceMotion.current
        val intensity = LocalMotionIntensity.current
        val isPressed by interactionSource.collectIsPressedAsState()
        val multiplier = when (intensity) {
            MotionIntensity.SUBTLE -> 0.35f
            MotionIntensity.EXPRESSIVE -> 1f
            MotionIntensity.PLAYFUL -> 1.35f
        }
        val targetX = 1f + (pressScaleX - 1f) * multiplier
        val targetY = 1f - (1f - pressScaleY) * multiplier
        val effectiveSpec = if (reduceMotion) snap() else (animationSpec ?: tactileStretchSpring(intensity))
        val sx by animateFloatAsState(
            targetValue = if (!reduceMotion && isPressed) targetX else 1f,
            animationSpec = effectiveSpec,
            label = "stretchScaleX"
        )
        val sy by animateFloatAsState(
            targetValue = if (!reduceMotion && isPressed) targetY else 1f,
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
val LocalReduceMotion = compositionLocalOf { false }

/**
 * CompositionLocal carrying the user-selected [MotionIntensity] tier.
 */
val LocalMotionIntensity = compositionLocalOf { MotionIntensity.EXPRESSIVE }

/**
 * CompositionLocal controlling whether semantic tactile haptics fire across the app.
 */
val LocalHapticsEnabled = compositionLocalOf { true }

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
