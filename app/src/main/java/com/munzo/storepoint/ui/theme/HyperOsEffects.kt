package com.munzo.storepoint.ui.theme

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.TiltFeedback
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * Continuous-curvature squircle [Shape] approximating Xiaomi HyperOS G2 rounded rectangles
 * efficiently across API 24–36 with zero extra native shader overhead.
 */
@Immutable
data class HyperOsSquircleShape(
    val radius: Dp,
    val smoothing: Float = 0.6f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val maxR = minOf(w, h) / 2f
        val r = with(density) { radius.toPx() }.coerceIn(0f, maxR)
        val p = (r * (1f + smoothing * 0.58f)).coerceAtMost(maxR)
        val c1 = r * 0.42f
        val path = Path().apply {
            moveTo(p, 0f)
            lineTo(w - p, 0f)
            cubicTo(w - c1, 0f, w, c1, w, p)
            lineTo(w, h - p)
            cubicTo(w, h - c1, w - c1, h, w - p, h)
            lineTo(p, h)
            cubicTo(c1, h, 0f, h - c1, 0f, h - p)
            lineTo(0f, p)
            cubicTo(0f, c1, c1, 0f, p, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * True when the runtime Android version supports native hardware RenderEffect glass blur (API 33+).
 */
val supportsHyperOsBlur: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * Unified HyperOS frosted glass surface modifier.
 * - On Android 13+ (API 33+): renders crisp translucent layered frost with specular hairline rim.
 * - On Android 7.0–12 (API 24–32): safely degrades to a high-opacity HyperOS translucent panel
 *   with a clean hairline separator so older POS terminals stay smooth and crash-free.
 */
@Composable
fun Modifier.hyperOsGlassSurface(
    cornerRadius: Dp = 20.dp,
    alpha: Float = if (supportsHyperOsBlur) 0.82f else 0.96f,
    tintColor: Color = MiuixTheme.colorScheme.surfaceContainer,
    showRim: Boolean = true
): Modifier {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val shape = remember(cornerRadius) { HyperOsSquircleShape(cornerRadius) }
    val bgBrush = remember(tintColor, alpha, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                tintColor.copy(alpha = (alpha + if (isDark) 0.04f else 0.08f).coerceAtMost(1f)),
                tintColor.copy(alpha = alpha)
            )
        )
    }
    val rimStroke = remember(isDark, showRim) {
        if (!showRim) null
        else BorderStroke(
            width = 0.75.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.14f else 0.65f),
                    if (isDark) Color.White.copy(alpha = 0.04f) else OutlineVariantLight.copy(alpha = 0.6f)
                )
            )
        )
    }
    return this
        .clip(shape)
        .background(bgBrush, shape)
        .let { mod -> if (rimStroke != null) mod.border(rimStroke, shape) else mod }
}

/**
 * Authentic Miuix rubber-band vertical overscroll bounce paired with scroll-end haptic cue.
 */
@Composable
fun Modifier.hyperOsOverscrollVertical(enabled: Boolean = true): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (!enabled || reduceMotion) return this
    return this
        .overScrollVertical()
        .let { mod -> if (hapticsEnabled) mod.scrollEndHaptic() else mod }
}

/**
 * Authentic Miuix rubber-band horizontal overscroll bounce.
 */
@Composable
fun Modifier.hyperOsOverscrollHorizontal(enabled: Boolean = true): Modifier {
    val reduceMotion = LocalReduceMotion.current
    if (!enabled || reduceMotion) return this
    return this.overScrollHorizontal()
}

/**
 * Subtle Xiaomi HyperOS press-scale micro-interaction honoring [LocalReduceMotion].
 */
@Composable
fun Modifier.hyperOsPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.965f
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && !reduceMotion && isPressed) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.fastSpatial(),
        label = "hyperOsPressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Authentic Miuix HyperOS tactile [SinkFeedback] indication node for clickable surfaces & chips.
 */
@Composable
fun rememberHyperOsSinkFeedback(): SinkFeedback = remember { SinkFeedback() }

/**
 * Authentic Miuix HyperOS 3D [TiltFeedback] indication node for featured cards and tiles.
 */
@Composable
fun rememberHyperOsTiltFeedback(): TiltFeedback = remember { TiltFeedback() }
