package com.munzo.storepoint.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive 1.5.0 Wavy Linear Progress Indicator.
 * Uses native [LinearWavyProgressIndicator] and falls back to [LinearProgressIndicator]
 * when [LocalReduceMotion] is active.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSquiggleLinearProgress(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 28.dp,
    strokeWidth: Dp = 4.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val taggedModifier = modifier
        .fillMaxWidth()
        .testTag("expressive_squiggle_progress")

    if (reduceMotion) {
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = taggedModifier,
                color = color,
                trackColor = trackColor
            )
        } else {
            LinearProgressIndicator(
                modifier = taggedModifier,
                color = color,
                trackColor = trackColor
            )
        }
    } else if (progress != null) {
        val clamped = progress.coerceIn(0f, 1f)
        LinearWavyProgressIndicator(
            progress = { clamped },
            modifier = taggedModifier,
            color = color,
            trackColor = trackColor,
            wavelength = wavelength
        )
    } else {
        LinearWavyProgressIndicator(
            modifier = taggedModifier,
            color = color,
            trackColor = trackColor,
            wavelength = wavelength
        )
    }
}

/**
 * Material 3 Expressive 1.5.0 Wavy Circular Progress Indicator.
 * Uses native [CircularWavyProgressIndicator] and falls back to [CircularProgressIndicator]
 * when [LocalReduceMotion] is active.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSquiggleCircularProgress(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    lobes: Int = 6,
    strokeWidth: Dp = 4.dp
) {
    val reduceMotion = LocalReduceMotion.current
    val taggedModifier = modifier
        .size(size)
        .testTag("expressive_squiggle_circular")

    if (reduceMotion) {
        CircularProgressIndicator(
            modifier = taggedModifier,
            color = color,
            trackColor = trackColor,
            strokeWidth = strokeWidth
        )
    } else {
        CircularWavyProgressIndicator(
            modifier = taggedModifier,
            color = color,
            trackColor = trackColor
        )
    }
}

/**
 * Material 3 Expressive 1.5.0 Shape-Morphing Loading Indicator.
 * Uses native [ContainedLoadingIndicator] (polygon morphing across MaterialShapes)
 * paired with an optional label and wavy linear progress bar.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMorphingLoader(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    tertiaryColor: Color = MaterialTheme.colorScheme.tertiary,
    label: String? = "StorePoint Initializing..."
) {
    val reduceMotion = LocalReduceMotion.current

    Column(
        modifier = modifier.testTag("expressive_morphing_loader"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (reduceMotion) {
            CircularProgressIndicator(
                modifier = Modifier.size(size * 0.72f),
                color = primaryColor,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )
        } else {
            ContainedLoadingIndicator(
                modifier = Modifier.size(size),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                indicatorColor = primaryColor
            )
        }

        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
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
 * Compact inline M3E 1.5.0 morphing spinner for buttons, inline verification, and dialogs.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveInlineLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        CircularProgressIndicator(
            modifier = modifier.size(size),
            color = color,
            strokeWidth = 2.5.dp
        )
    } else {
        LoadingIndicator(
            modifier = modifier.size(size),
            color = color
        )
    }
}

/**
 * Material 3 Expressive Morphing Status Badge.
 */
@Composable
fun ExpressiveMorphingBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    icon: ImageVector? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val morphCorner = if (reduceMotion) {
        16f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "BadgeMorph")
        val animated by infiniteTransition.animateFloat(
            initialValue = 12f,
            targetValue = 22f,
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
        shape = RoundedCornerShape(morphCorner.dp),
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
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
