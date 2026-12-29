package com.munzo.storepoint.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

/**
 * Semantic haptic feedback roles for StorePoint POS interactions.
 * Keeps tactile cues consistent and unobtrusive across high-speed checkout flows.
 */
enum class TactileHapticRole {
    /** Standard button, chip, or PIN pad tap. */
    Tap,
    /** Barcode scanned or product tile added to cart. */
    ScanSuccess,
    /** Cart quantity incremented/decremented or toggle switched. */
    CartAdjust,
    /** Checkout completed, shift closed, or form saved. */
    ConfirmSuccess,
    /** Wrong PIN, failed scan, out-of-stock, or validation rejection. */
    WarningReject
}

/**
 * Unified haptic dispatcher that maps semantic POS roles to Android haptic constants
 * with clean API-level fallbacks and respects [LocalHapticsEnabled].
 */
class TactileFeedbackController(
    private val view: View,
    private val haptic: HapticFeedback,
    private val enabled: Boolean = true
) {
    fun perform(role: TactileHapticRole) {
        if (!enabled) return
        val constant = when (role) {
            TactileHapticRole.Tap -> HapticFeedbackConstants.KEYBOARD_TAP
            TactileHapticRole.ScanSuccess ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
            TactileHapticRole.CartAdjust -> HapticFeedbackConstants.CLOCK_TICK
            TactileHapticRole.ConfirmSuccess ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
            TactileHapticRole.WarningReject ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
        }
        val handled = runCatching { view.performHapticFeedback(constant) }.getOrDefault(false)
        if (!handled) {
            val fallback = when (role) {
                TactileHapticRole.WarningReject,
                TactileHapticRole.ConfirmSuccess -> HapticFeedbackType.LongPress
                else -> HapticFeedbackType.TextHandleMove
            }
            runCatching { haptic.performHapticFeedback(fallback) }
        }
    }
}

@Composable
fun rememberTactileFeedback(): TactileFeedbackController {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    return remember(view, haptic, hapticsEnabled) {
        TactileFeedbackController(view, haptic, enabled = hapticsEnabled)
    }
}

/**
 * Balanced tactile squash-and-stretch press modifier scaled by [LocalMotionIntensity].
 * Honors [LocalReduceMotion] unconditionally.
 */
@Composable
fun Modifier.springStretchPress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressScaleX: Float = 1.024f,
    pressScaleY: Float = 0.948f,
    pressTranslationY: Float = 1.5f
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = enabled && !reduceMotion && isPressed
    val multiplier = when (intensity) {
        MotionIntensity.SUBTLE -> 0.35f
        MotionIntensity.EXPRESSIVE -> 1f
        MotionIntensity.PLAYFUL -> 1.38f
    }
    val spec = if (reduceMotion) snap<Float>() else ExpressiveMotion.tactileStretchSpring(intensity)

    val targetX = 1f + (pressScaleX - 1f) * multiplier
    val targetY = 1f - (1f - pressScaleY) * multiplier
    val targetTy = pressTranslationY * multiplier

    val sx by animateFloatAsState(
        targetValue = if (active) targetX else 1f,
        animationSpec = spec,
        label = "springStretchX"
    )
    val sy by animateFloatAsState(
        targetValue = if (active) targetY else 1f,
        animationSpec = spec,
        label = "springStretchY"
    )
    val ty by animateFloatAsState(
        targetValue = if (active) targetTy else 0f,
        animationSpec = spec,
        label = "springStretchTY"
    )

    return this.graphicsLayer {
        scaleX = sx
        scaleY = sy
        translationY = ty
    }
}

/**
 * Elastic pop-and-stretch whenever [valueKey] changes (e.g., cart item count, running total,
 * or badge counter). Skips initial composition so screens enter calmly.
 */
@Composable
fun Modifier.elasticValuePop(
    valueKey: Any?,
    enabled: Boolean = true
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val sx = remember { Animatable(1f) }
    val sy = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    val boost = when (intensity) {
        MotionIntensity.SUBTLE -> 0.03f
        MotionIntensity.EXPRESSIVE -> 0.09f
        MotionIntensity.PLAYFUL -> 0.14f
    }
    val springSpec = ExpressiveMotion.tactileStretchSpring(intensity)

    LaunchedEffect(valueKey, enabled, reduceMotion, intensity) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (reduceMotion || !enabled) return@LaunchedEffect
        try {
            sx.snapTo(1f + boost)
            sy.snapTo(1f - boost * 0.72f)
            sx.animateTo(1f, springSpec)
        } finally {
            sx.snapTo(1f)
            sy.snapTo(1f)
        }
    }
    LaunchedEffect(valueKey, enabled, reduceMotion, intensity) {
        if (!initialized || reduceMotion || !enabled) return@LaunchedEffect
        try {
            sy.animateTo(1f + boost * 0.45f, tween(durationMillis = 70))
            sy.animateTo(1f, springSpec)
        } finally {
            sy.snapTo(1f)
        }
    }

    return this.graphicsLayer {
        scaleX = sx.value
        scaleY = sy.value
    }
}

/**
 * Horizontally shakes the content whenever [trigger] increments.
 * Used for rejected input (wrong PIN, failed scan, out-of-stock) paired with visible text and color.
 */
@Composable
fun Modifier.shakeOnTrigger(
    trigger: Int,
    amplitude: Float = 8f,
    enabled: Boolean = true
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val offset = remember { Animatable(0f) }
    val scaledAmp = when (intensity) {
        MotionIntensity.SUBTLE -> amplitude * 0.55f
        MotionIntensity.EXPRESSIVE -> amplitude
        MotionIntensity.PLAYFUL -> amplitude * 1.25f
    }

    LaunchedEffect(trigger, enabled, reduceMotion, intensity) {
        if (reduceMotion || !enabled || trigger == 0) return@LaunchedEffect
        try {
            val steps = intArrayOf(1, -1, 1, -1, 0)
            for (factor in steps) {
                offset.animateTo(
                    targetValue = factor * scaledAmp,
                    animationSpec = tween(durationMillis = if (intensity == MotionIntensity.SUBTLE) 34 else 48)
                )
            }
        } finally {
            offset.snapTo(0f)
        }
    }
    return this.graphicsLayer { translationX = offset.value }
}

/**
 * Briefly stretches and settles the content, acknowledging a confirmed sale, save, or preference change.
 */
@Composable
fun Modifier.celebratePulse(
    trigger: Int,
    enabled: Boolean = true
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val sx = remember { Animatable(1f) }
    val sy = remember { Animatable(1f) }
    val peak = when (intensity) {
        MotionIntensity.SUBTLE -> 1.03f
        MotionIntensity.EXPRESSIVE -> 1.07f
        MotionIntensity.PLAYFUL -> 1.12f
    }
    val springSpec = ExpressiveMotion.tactileStretchSpring(intensity)

    LaunchedEffect(trigger, enabled, reduceMotion, intensity) {
        if (reduceMotion || !enabled || trigger == 0) return@LaunchedEffect
        try {
            sx.animateTo(peak, tween(durationMillis = 95))
            sx.animateTo(1f, springSpec)
        } finally {
            sx.snapTo(1f)
        }
    }
    LaunchedEffect(trigger, enabled, reduceMotion, intensity) {
        if (reduceMotion || !enabled || trigger == 0) return@LaunchedEffect
        try {
            sy.animateTo(0.96f, tween(durationMillis = 55))
            sy.animateTo(peak, tween(durationMillis = 85))
            sy.animateTo(1f, springSpec)
        } finally {
            sy.snapTo(1f)
        }
    }
    return this.graphicsLayer {
        scaleX = sx.value
        scaleY = sy.value
    }
}

/**
 * Staggered gentle entrance reveal for dashboard sections and cards.
 * Honors [LocalReduceMotion] and adapts timing to [LocalMotionIntensity].
 */
@Composable
fun ExpressiveStaggeredEntrance(
    index: Int,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    var visible by remember { mutableStateOf(reduceMotion || index == 0) }
    val stepDelayMs = when (intensity) {
        MotionIntensity.SUBTLE -> 18L
        MotionIntensity.EXPRESSIVE -> 38L
        MotionIntensity.PLAYFUL -> 55L
    }

    LaunchedEffect(index, reduceMotion, intensity) {
        if (!reduceMotion && index > 0 && !visible) {
            delay(index * stepDelayMs)
            visible = true
        } else if (reduceMotion) {
            visible = true
        }
    }

    if (reduceMotion) {
        content()
    } else {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = ExpressiveMotion.defaultEffects()) +
                slideInVertically(
                    animationSpec = ExpressiveMotion.fastSpatial(intensity),
                    initialOffsetY = { (it * 0.08f).toInt().coerceIn(12, 36) }
                )
        ) {
            content()
        }
    }
}

/**
 * Lifts the content slightly while pressed, then settles with a snappy spring.
 */
@Composable
fun Modifier.pressLift(pressed: Boolean, lift: Float = 4f): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val shouldAnimate = !reduceMotion
    val translation = animateFloatAsState(
        targetValue = if (shouldAnimate && pressed) -lift else 0f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(intensity),
        label = "pressLift"
    )
    return this.graphicsLayer { translationY = translation.value }
}

/** Returns a [Modifier.Offset]-compatible helper for callers that need raw offsets. */
internal fun Modifier.offsetX(value: Float): Modifier =
    this.graphicsLayer { translationX = value }
