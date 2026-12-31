package com.munzo.storepoint.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * HyperOS glassmorphic panel modifier using continuous squircle corners and API-safe frost.
 */
@Composable
fun Modifier.glassPanel(
    cornerRadius: Dp = 20.dp,
    borderAlpha: Float = 0.25f,
    glareAlpha: Float = 0.08f,
    blurRadius: Dp = 0.dp
): Modifier {
    val glassColor = HyperOsTheme.colorScheme.surfaceContainer.copy(
        alpha = if (supportsHyperOsBlur) 0.85f else 0.96f
    )
    val highlightColor = HyperOsTheme.colorScheme.primary.copy(alpha = 0.22f)
    val shape = remember(cornerRadius) { HyperOsSquircleShape(cornerRadius) }

    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            glassColor,
            glassColor.copy(alpha = if (supportsHyperOsBlur) 0.88f else 0.96f),
            glassColor.copy(alpha = if (supportsHyperOsBlur) 0.65f else 0.92f)
        )
    )

    val blurred = if (blurRadius > 0.dp && supportsHyperOsBlur) {
        this.blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }

    return blurred
        .graphicsLayer {
            clip = true
            this.shape = shape
        }
        .background(brush = gradientBrush, shape = shape)
        .border(
            border = BorderStroke(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = borderAlpha + glareAlpha),
                        highlightColor.copy(alpha = borderAlpha * 0.5f),
                        Color.Transparent
                    )
                )
            ),
            shape = shape
        )
}

/**
 * HyperOS tactile bounce + Miuix press indication modifier.
 */
@Composable
fun Modifier.tactileBounce(
    pressFeedback: Boolean = false,
    hapticRole: TactileHapticRole? = null,
    onClick: (() -> Unit)? = null
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val feedback = rememberTactileFeedback()

    val pressedModifier = if (pressFeedback) {
        this.hyperOsPressScale(interactionSource = interactionSource)
    } else {
        this
    }

    return if (onClick != null) {
        pressedModifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (hapticRole != null) {
                    feedback.perform(hapticRole)
                }
                onClick()
            }
        )
    } else {
        pressedModifier
    }
}

/**
 * HyperOS elevated squircle card modifier backed by [HyperOsTheme] surface luminance tiers.
 */
@Composable
fun Modifier.expressiveCard(
    cornerRadius: Dp = 18.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    elevation: Dp = 0.dp
): Modifier {
    val isDark = HyperOsTheme.colorScheme.background.luminance() < 0.2f
    val bg = containerColor ?: if (isDark) {
        HyperOsTheme.colorScheme.surfaceContainer
    } else {
        HyperOsTheme.colorScheme.surface
    }
    val border = borderColor ?: HyperOsTheme.colorScheme.outlineVariant.copy(
        alpha = if (isDark) 0.55f else 0.7f
    )
    val shape = remember(cornerRadius) { HyperOsSquircleShape(cornerRadius) }

    val baseModifier = if (elevation > 0.dp) {
        this.shadow(elevation, shape, clip = false)
    } else {
        this
    }

    return baseModifier
        .graphicsLayer {
            clip = true
            this.shape = shape
        }
        .background(bg, shape)
        .border(0.75.dp, border, shape)
}

/**
 * HyperOS frosted glass card with subtle refraction rim and API < 33 fallback.
 */
@Composable
fun Modifier.expressiveGlassCard(
    cornerRadius: Dp = 20.dp,
    accentGlow: Color? = null,
    elevation: Dp = 1.dp,
    blurRadius: Dp = 0.dp
): Modifier {
    val glassBg = HyperOsTheme.colorScheme.surfaceContainer.copy(
        alpha = if (supportsHyperOsBlur) 0.88f else 0.97f
    )
    val highlightColor = accentGlow ?: HyperOsTheme.colorScheme.primary.copy(alpha = 0.2f)
    val isDark = HyperOsTheme.colorScheme.surface.luminance() < 0.5f

    val specularBrush = remember(glassBg, highlightColor, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.16f else 0.55f),
                highlightColor,
                Color.Transparent
            )
        )
    }

    val blurred = if (blurRadius > 0.dp && supportsHyperOsBlur) {
        this.blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }

    val cardShape = remember(cornerRadius) { HyperOsSquircleShape(cornerRadius) }
    return blurred
        .shadow(
            elevation = elevation,
            shape = cardShape,
            ambientColor = highlightColor,
            spotColor = highlightColor
        )
        .graphicsLayer {
            clip = true
            shape = cardShape
        }
        .background(glassBg, cardShape)
        .border(0.75.dp, specularBrush, cardShape)
}

/**
 * Frosted translucent HyperOS bar background with safe fallback for API < 33.
 */
@Composable
fun Modifier.frostedGlass(
    cornerRadius: Dp = 20.dp,
    alpha: Float = if (supportsHyperOsBlur) 0.84f else 0.96f,
    blurRadius: Dp = 0.dp
): Modifier {
    val bg = HyperOsTheme.colorScheme.surface.copy(alpha = alpha)
    val isDark = HyperOsTheme.colorScheme.surface.luminance() < 0.5f
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.16f else 0.6f),
            HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    )
    val blurred = if (blurRadius > 0.dp && supportsHyperOsBlur) {
        this.blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }
    val shape = remember(cornerRadius) { HyperOsSquircleShape(cornerRadius) }
    return blurred
        .graphicsLayer {
            clip = true
            this.shape = shape
        }
        .background(bg, shape)
        .border(0.75.dp, borderBrush, shape)
}
