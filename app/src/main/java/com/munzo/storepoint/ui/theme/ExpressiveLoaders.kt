package com.munzo.storepoint.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/**
 * HyperOS linear progress bar backed by Miuix [LinearProgressIndicator].
 */
@Composable
fun ExpressiveSquiggleLinearProgress(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = HyperOsTheme.colorScheme.primary,
    trackColor: Color = HyperOsTheme.colorScheme.surfaceContainerHighest,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 28.dp,
    strokeWidth: Dp = 4.dp
) {
    val taggedModifier = modifier
        .fillMaxWidth()
        .testTag("expressive_squiggle_progress")
    val colors = ProgressIndicatorDefaults.progressIndicatorColors(
        foregroundColor = color,
        backgroundColor = trackColor
    )
    LinearProgressIndicator(
        progress = progress?.coerceIn(0f, 1f),
        modifier = taggedModifier,
        colors = colors,
        height = strokeWidth.coerceAtLeast(4.dp)
    )
}

/**
 * HyperOS circular progress indicator backed by Miuix [CircularProgressIndicator] / [InfiniteProgressIndicator].
 */
@Composable
fun ExpressiveSquiggleCircularProgress(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = HyperOsTheme.colorScheme.primary,
    trackColor: Color = HyperOsTheme.colorScheme.surfaceContainerHighest,
    lobes: Int = 6,
    strokeWidth: Dp = 4.dp
) {
    val taggedModifier = modifier
        .size(size)
        .testTag("expressive_squiggle_circular")
    InfiniteProgressIndicator(
        modifier = taggedModifier,
        color = color,
        size = size,
        strokeWidth = strokeWidth
    )
}

/**
 * HyperOS branded loading centerpiece built on Miuix [InfiniteProgressIndicator] + [LinearProgressIndicator].
 */
@Composable
fun ExpressiveMorphingLoader(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    primaryColor: Color = HyperOsTheme.colorScheme.primary,
    tertiaryColor: Color = HyperOsTheme.colorScheme.tertiary,
    label: String? = "StorePoint Initializing..."
) {
    Column(
        modifier = modifier.testTag("expressive_morphing_loader"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(HyperOsSquircleShape(22.dp))
                .background(HyperOsTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            InfiniteProgressIndicator(
                color = primaryColor,
                size = size * 0.52f,
                strokeWidth = 3.dp
            )
        }

        if (label != null) {
            Text(
                text = label,
                style = HyperOsTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = HyperOsTheme.colorScheme.onSurface
            )
            ExpressiveSquiggleLinearProgress(
                modifier = Modifier.width(180.dp),
                color = primaryColor,
                trackColor = tertiaryColor.copy(alpha = 0.16f)
            )
        }
    }
}

/**
 * Compact inline Miuix spinner for buttons, inline verification, and dialogs.
 */
@Composable
fun ExpressiveInlineLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    color: Color = HyperOsTheme.colorScheme.primary
) {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        CircularProgressIndicator(
            progress = 0.65f,
            modifier = modifier.size(size),
            colors = ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = color),
            size = size,
            strokeWidth = 2.5.dp
        )
    } else {
        InfiniteProgressIndicator(
            modifier = modifier.size(size),
            color = color,
            size = size,
            strokeWidth = 2.5.dp
        )
    }
}

/**
 * HyperOS status pill badge with gentle squircle corner breathing (respects reduce-motion).
 */
@Composable
fun ExpressiveMorphingBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = HyperOsTheme.colorScheme.primaryContainer,
    contentColor: Color = HyperOsTheme.colorScheme.onPrimaryContainer,
    icon: ImageVector? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val morphCorner = if (reduceMotion) {
        14f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "BadgeMorph")
        val animated by infiniteTransition.animateFloat(
            initialValue = 10f,
            targetValue = 18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "BadgeCorner"
        )
        animated
    }

    Surface(
        modifier = modifier,
        shape = HyperOsSquircleShape(morphCorner.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = HyperOsTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
